package dev.caos.caosmod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Transforma o terreno do Hex e ergue construcoes. */
public class Shaper {
    private static boolean plant(BlockState s) {
        return !s.isAir() && s.getFluidState().isEmpty() && (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES)
                || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.canBeReplaced()
                || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.BAMBOO)
                || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.MUSHROOM_STEM));
    }

    private static boolean soil(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.TERRACOTTA)
                || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.NYLIUM) || s.is(Blocks.GRAVEL)
                || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.SNOW_BLOCK)
                || s.is(Blocks.NETHERRACK) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.SOUL_SOIL)
                || s.is(Blocks.BASALT) || s.is(Blocks.END_STONE);
    }

    static void newBiome(ServerPlayer p, Reality.Hex h, Holder<Biome> biome) {
        Snapshot.restore(p.serverLevel(), p.getUUID(), h.x, h.z, true);
        h.biome = biome.unwrapKey().map(k -> k.location().toString()).orElse("");
        biome(p, h, biome);
    }

    private static void biome(ServerPlayer p, Reality.Hex h, Holder<Biome> biome) {
        ServerLevel level = p.serverLevel();
        BlockState top = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState under = Blocks.DIRT.defaultBlockState();
        if (biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_BEACH)) {
            top = Blocks.SAND.defaultBlockState();
            under = Blocks.SANDSTONE.defaultBlockState();
        } else if (biome.is(BiomeTags.IS_BADLANDS)) {
            top = Blocks.RED_SAND.defaultBlockState();
            under = Blocks.TERRACOTTA.defaultBlockState();
        } else if (biome.is(Biomes.MUSHROOM_FIELDS)) {
            top = Blocks.MYCELIUM.defaultBlockState();
        } else if (biome.is(Biomes.CRIMSON_FOREST)) {
            top = Blocks.CRIMSON_NYLIUM.defaultBlockState();
            under = Blocks.NETHERRACK.defaultBlockState();
        } else if (biome.is(Biomes.WARPED_FOREST)) {
            top = Blocks.WARPED_NYLIUM.defaultBlockState();
            under = Blocks.NETHERRACK.defaultBlockState();
        } else if (biome.is(Biomes.SOUL_SAND_VALLEY)) {
            top = Blocks.SOUL_SAND.defaultBlockState();
            under = Blocks.SOUL_SOIL.defaultBlockState();
        } else if (biome.is(BiomeTags.IS_NETHER)) {
            top = under = Blocks.NETHERRACK.defaultBlockState();
        } else if (biome.is(BiomeTags.IS_END)) {
            top = under = Blocks.END_STONE.defaultBlockState();
        }

        // 1. limpa a vegetacao e troca o solo
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = h.x - Reality.HALF; x < h.x + Reality.HALF; x++) {
            for (int z = h.z - Reality.HALF; z < h.z + Reality.HALF; z++) {
                if (Math.hypot(x + 0.5 - h.x, z + 0.5 - h.z) > Reality.HALF - 0.5) continue;
                int y = level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                pos.set(x, y, z);
                while (y > level.getMinBuildHeight()) {
                    BlockState s = level.getBlockState(pos.setY(y));
                    if (plant(s)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
                    else if (!s.isAir()) break;
                    y--;
                }
                for (int depth = 0; depth < 4 && soil(level.getBlockState(pos.setY(y - depth))); depth++) {
                    level.setBlock(pos, depth == 0 ? top : under, 2 | 16);
                }
            }
        }

        // 2. muda o bioma so dentro do quadrado
        List<ChunkAccess> chunks = new ArrayList<>();
        var sampler = level.getChunkSource().randomState().sampler();
        for (int cx = (h.x - Reality.HALF) >> 4; cx <= (h.x + Reality.HALF - 1) >> 4; cx++) {
            for (int cz = (h.z - Reality.HALF) >> 4; cz <= (h.z + Reality.HALF - 1) >> 4; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                chunk.fillBiomesFromNoise((qx, qy, qz, s) ->
                        Math.hypot(qx * 4 + 2 - h.x, qz * 4 + 2 - h.z) <= Reality.HALF
                                ? biome : chunk.getNoiseBiome(qx, qy, qz), sampler);
                chunk.setUnsaved(true);
                chunks.add(chunk);
            }
        }
        level.getChunkSource().chunkMap.resendBiomesForChunks(chunks);

        // 3. gera a vegetacao e a neve naturais do bioma
        var steps = biome.value().getGenerationSettings().features();
        for (ChunkAccess chunk : chunks) {
            BlockPos origin = new BlockPos(chunk.getPos().getMinBlockX(), level.getMinBuildHeight(),
                    chunk.getPos().getMinBlockZ());
            for (var step : new GenerationStep.Decoration[] {
                    GenerationStep.Decoration.VEGETAL_DECORATION, GenerationStep.Decoration.TOP_LAYER_MODIFICATION}) {
                if (step.ordinal() >= steps.size()) continue;
                for (var feature : steps.get(step.ordinal())) {
                    feature.value().placeWithBiomeCheck(level, level.getChunkSource().getGenerator(),
                            level.getRandom(), origin);
                }
            }
        }
    }

    static void structure(ServerPlayer p, Reality.Hex h, ResourceKey<?> key) {
        ServerLevel level = p.serverLevel();
        var found = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOptional(key.location());
        if (found.isEmpty()) return;
        Structure structure = found.get();
        BlockPos at = p.pick(64, 1F, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                ? hit.getBlockPos() : p.blockPosition();
        // apaga a construcao anterior e mantem o bioma escolhido
        Snapshot.restore(level, p.getUUID(), h.x, h.z, true);
        if (!h.biome.isEmpty()) {
            level.registryAccess().registryOrThrow(Registries.BIOME)
                    .getHolder(ResourceKey.create(Registries.BIOME, ResourceLocation.parse(h.biome)))
                    .ifPresent(b -> biome(p, h, b));
        }

        var generator = level.getChunkSource().getGenerator();
        StructureStart start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(),
                level.getChunkSource().randomState(), level.getStructureManager(), level.getRandom().nextLong(),
                new ChunkPos(at), 0, level, b -> true);
        if (!start.isValid()) {
            p.sendSystemMessage(Component.translatable("caosmod.sem_construcao"));
            return;
        }

        Set<UUID> before = new HashSet<>();
        level.getEntitiesOfClass(Entity.class, Snapshot.area(level, h.x, h.z), e -> true)
                .forEach(e -> before.add(e.getUUID()));

        for (StructurePiece piece : start.getPieces()) adapt(level, h, piece);

        BoundingBox box = start.getBoundingBox();
        int fromX = Math.max(box.minX() >> 4, (h.x - Reality.HALF) >> 4);
        int toX = Math.min(box.maxX() >> 4, (h.x + Reality.HALF - 1) >> 4);
        int fromZ = Math.max(box.minZ() >> 4, (h.z - Reality.HALF) >> 4);
        int toZ = Math.min(box.maxZ() >> 4, (h.z + Reality.HALF - 1) >> 4);
        for (int cx = fromX; cx <= toX; cx++) {
            for (int cz = fromZ; cz <= toZ; cz++) {
                ChunkPos c = new ChunkPos(cx, cz);
                start.placeInChunk(level, level.structureManager(), generator, level.getRandom(),
                        new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(),
                                c.getMaxBlockX(), level.getMaxBuildHeight(), c.getMaxBlockZ()), c);
            }
        }
        level.getEntitiesOfClass(Entity.class, Snapshot.area(level, h.x, h.z),
                e -> !(e instanceof ServerPlayer) && !before.contains(e.getUUID()))
                .forEach(e -> e.addTag(Snapshot.SPAWNED));
    }

    /** Imita a adaptacao de terreno: tira o que atravessa a peca e cria base embaixo dela. */
    private static void adapt(ServerLevel level, Reality.Hex h, StructurePiece piece) {
        BoundingBox b = piece.getBoundingBox();
        int floor = b.minY() + (piece instanceof PoolElementStructurePiece pool ? pool.getGroundLevelDelta() : 1);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(b.minX(), h.x - Reality.HALF); x <= Math.min(b.maxX(), h.x + Reality.HALF - 1); x++) {
            for (int z = Math.max(b.minZ(), h.z - Reality.HALF); z <= Math.min(b.maxZ(), h.z + Reality.HALF - 1); z++) {
                for (int y = floor; y <= b.maxY() + 3; y++) {
                    if (!level.getBlockState(pos.set(x, y, z)).isAir()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
                    }
                }
                for (int y = floor - 1; y > floor - 14; y--) {
                    BlockState s = level.getBlockState(pos.set(x, y, z));
                    if (!s.isAir() && !plant(s) && s.getFluidState().isEmpty()) break;
                    level.setBlock(pos, (y == floor - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), 2 | 16);
                }
            }
        }
    }
}
