package dev.caos.caosmod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

/** Fotografa a area do Hex ao criar e devolve tudo ao finalizar. */
public class Snapshot {
    static final String SPAWNED = "caos_hex";

    /** Chunks cobertos: o quadrado de 150x150 mais um chunk de folga. */
    static int min(int center) { return ((center - Reality.HALF) >> 4) - 1; }
    static int max(int center) { return ((center + Reality.HALF) >> 4) + 1; }

    private static Path file(ServerLevel level, UUID owner) {
        return level.getServer().getWorldPath(LevelResource.ROOT).resolve("caos_hex_" + owner + ".dat");
    }

    static boolean save(ServerLevel level, UUID owner, int x, int z) {
        List<BlockState> palette = new ArrayList<>();
        Map<BlockState, Integer> ids = new HashMap<>();
        ListTag sections = new ListTag();
        ListTag entities = new ListTag();
        for (int cx = min(x); cx <= max(x); cx++) {
            for (int cz = min(z); cz <= max(z); cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (int s = 0; s < chunk.getSectionsCount(); s++) {
                    var section = chunk.getSection(s);
                    CompoundTag tag = new CompoundTag();
                    tag.putInt("x", cx);
                    tag.putInt("z", cz);
                    tag.putInt("s", s);
                    if (!section.hasOnlyAir()) {
                        int[] data = new int[4096];
                        for (int i = 0; i < 4096; i++) {
                            BlockState state = section.getBlockState(i & 15, i >> 8, (i >> 4) & 15);
                            data[i] = ids.computeIfAbsent(state, k -> {
                                palette.add(k);
                                return palette.size() - 1;
                            });
                        }
                        tag.putIntArray("data", data);
                    }
                    sections.add(tag);
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    CompoundTag tag = be.saveWithFullMetadata(level.registryAccess());
                    entities.add(tag);
                }
            }
        }
        CompoundTag root = new CompoundTag();
        ListTag states = new ListTag();
        palette.forEach(state -> states.add(NbtUtils.writeBlockState(state)));
        root.put("palette", states);
        root.put("sections", sections);
        root.put("entities", entities);
        try {
            NbtIo.writeCompressed(root, file(level, owner));
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    static void restore(ServerLevel level, UUID owner, int x, int z, boolean keep) {
        Path path = file(level, owner);
        if (!Files.exists(path)) return;
        CompoundTag root;
        try {
            root = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
        } catch (IOException e) {
            return;
        }
        var blocks = level.registryAccess().lookupOrThrow(Registries.BLOCK);
        List<BlockState> palette = new ArrayList<>();
        for (Tag t : root.getList("palette", Tag.TAG_COMPOUND)) {
            palette.add(NbtUtils.readBlockState(blocks, (CompoundTag) t));
        }
        BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Tag t : root.getList("sections", Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) t;
            LevelChunk chunk = level.getChunk(tag.getInt("x"), tag.getInt("z"));
            int s = tag.getInt("s");
            int[] data = tag.getIntArray("data");
            if (data.length == 0 && chunk.getSection(s).hasOnlyAir()) continue;
            int baseY = level.getMinBuildHeight() + s * 16;
            for (int i = 0; i < 4096; i++) {
                pos.set(chunk.getPos().getMinBlockX() + (i & 15), baseY + (i >> 8),
                        chunk.getPos().getMinBlockZ() + ((i >> 4) & 15));
                BlockState old = data.length == 0 ? air : palette.get(data[i]);
                if (level.getBlockState(pos) == old) continue;
                if (level.getBlockEntity(pos) instanceof Clearable container) container.clearContent();
                level.setBlock(pos, old, 2 | 16 | 32); // sem atualizar vizinhos nem soltar itens
            }
        }
        for (Tag t : root.getList("entities", Tag.TAG_COMPOUND)) {
            CompoundTag tag = (CompoundTag) t;
            BlockPos at = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
            BlockEntity be = level.getBlockEntity(at);
            if (be != null) {
                be.loadWithComponents(tag, level.registryAccess());
                be.setChanged();
                level.sendBlockUpdated(at, be.getBlockState(), be.getBlockState(), 2);
            }
        }

        // biomas originais
        var source = level.getChunkSource();
        List<net.minecraft.world.level.chunk.ChunkAccess> chunks = new ArrayList<>();
        for (int cx = min(x); cx <= max(x); cx++) {
            for (int cz = min(z); cz <= max(z); cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                chunk.fillBiomesFromNoise(source.getGenerator().getBiomeSource(), source.randomState().sampler());
                chunk.setUnsaved(true);
                chunks.add(chunk);
            }
        }
        source.chunkMap.resendBiomesForChunks(chunks);

        AABB area = area(level, x, z);
        for (Entity e : level.getEntitiesOfClass(Entity.class, area,
                e -> e instanceof ItemEntity || e.getTags().contains(SPAWNED))) {
            e.discard();
        }
        for (ServerPlayer p : level.players()) {
            if (area.contains(p.position()) && !level.noCollision(p)) {
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ());
                p.teleportTo(p.getX(), top, p.getZ());
            }
        }
        if (keep) return;
        try {
            Files.delete(path);
        } catch (IOException ignored) {
        }
    }

    static AABB area(ServerLevel level, int x, int z) {
        return new AABB(min(x) * 16, level.getMinBuildHeight(), min(z) * 16,
                max(x) * 16 + 16, level.getMaxBuildHeight(), max(z) * 16 + 16);
    }
}
