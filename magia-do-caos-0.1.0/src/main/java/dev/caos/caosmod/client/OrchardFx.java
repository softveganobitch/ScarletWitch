package dev.caos.caosmod.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** O pomar ilusorio: blocos trocados so na tela, e devolvidos depois. */
public class OrchardFx {
    private static final int RADIUS = 64, CELL = 9, FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int GROW = 0, DEAD = 1, RESTORE = 2;
    /** Colunas do centro para a borda: o pomar brota em onda. */
    private static final List<int[]> COLUMNS = new ArrayList<>();

    static {
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                if (x * x + z * z <= RADIUS * RADIUS) COLUMNS.add(new int[] {x, z});
            }
        }
        COLUMNS.sort(java.util.Comparator.comparingInt(c -> c[0] * c[0] + c[1] * c[1]));
    }

    private static class Grove {
        ClientLevel level;
        BlockPos center;
        int phase = GROW, cursor, age;
        /** posicao -> {o que havia, o que foi colocado} */
        final Map<BlockPos, BlockState[]> changed = new LinkedHashMap<>();
        List<BlockPos> order;
    }

    private static final Map<Integer, Grove> GROVES = new HashMap<>();

    static void start(int owner, BlockPos center) {
        Minecraft mc = Minecraft.getInstance();
        Grove old = GROVES.get(owner);
        if (old != null && old.level == mc.level && old.center.equals(center)) return;
        if (old != null) restoreAll(old);
        Grove grove = new Grove();
        grove.level = mc.level;
        grove.center = center;
        GROVES.put(owner, grove);
    }

    static void wither(int owner) {
        Grove grove = GROVES.get(owner);
        if (grove == null || grove.phase != GROW) return;
        grove.phase = DEAD;
        grove.cursor = 0;
        grove.age = 0;
        grove.order = new ArrayList<>(grove.changed.keySet());
    }

    static void clear() {
        GROVES.clear();
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        GROVES.values().removeIf(grove -> {
            if (grove.level != mc.level) return true;
            if (grove.phase == GROW) {
                for (int i = 0; i < 420 && grove.cursor < COLUMNS.size(); i++) grow(grove, COLUMNS.get(grove.cursor++));
                petals(mc, grove);
                return false;
            }
            if (grove.phase == DEAD) { // a ilusao apodrece por alguns segundos
                for (int i = 0; i < 1500 && grove.cursor < grove.order.size(); i++) rot(grove, grove.order.get(grove.cursor++));
                if (++grove.age > 120) {
                    grove.phase = RESTORE;
                    grove.cursor = grove.order.size();
                }
                return false;
            }
            for (int i = 0; i < 1800 && grove.cursor > 0; i++) restore(grove, grove.order.get(--grove.cursor));
            return grove.cursor == 0;
        });
    }

    private static int hash(int x, int z, int salt) {
        int h = x * 73428767 ^ z * 912931 ^ salt * 19349663;
        h ^= h >>> 13;
        h *= 1274126177;
        return (h ^ h >>> 16) & 0x7FFFFFFF;
    }

    private static void set(Grove grove, BlockPos pos, BlockState state) {
        BlockState[] record = grove.changed.get(pos);
        if (record == null) grove.changed.put(pos.immutable(), new BlockState[] {grove.level.getBlockState(pos), state});
        else record[1] = state;
        grove.level.setBlock(pos, state, FLAGS);
    }

    private static boolean free(ClientLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && (state.isAir() || state.canBeReplaced());
    }

    private static void grow(Grove grove, int[] column) {
        ClientLevel level = grove.level;
        int x = grove.center.getX() + column[0], z = grove.center.getZ() + column[1];
        if (!level.hasChunk(x >> 4, z >> 4)) return;
        BlockPos ground = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        if (Math.abs(ground.getY() - grove.center.getY()) > 24) return;
        BlockState floor = level.getBlockState(ground);
        if (floor.hasBlockEntity() || !floor.getFluidState().isEmpty() || !floor.isSolidRender(level, ground)
                || floor.is(net.minecraft.tags.BlockTags.LOGS)) return;
        BlockPos above = ground.above();
        if (!free(level, above)) return;
        set(grove, ground, Blocks.GRASS_BLOCK.defaultBlockState());

        int cellX = Math.floorDiv(x, CELL), cellZ = Math.floorDiv(z, CELL);
        if (x == cellX * CELL + 2 + hash(cellX, cellZ, 1) % 5 && z == cellZ * CELL + 2 + hash(cellX, cellZ, 2) % 5
                && column[0] * column[0] + column[1] * column[1] > 20) {
            tree(grove, above, 3 + hash(x, z, 3) % 2);
            return;
        }
        if (!level.getBlockState(above).getFluidState().isEmpty()) return;
        int roll = hash(x, z, 4) % 100;
        BlockState plant = roll < 16 ? Blocks.PINK_PETALS.defaultBlockState()
                        .setValue(PinkPetalsBlock.AMOUNT, 1 + hash(x, z, 5) % 4)
                : roll < 32 ? Blocks.SHORT_GRASS.defaultBlockState()
                : roll < 34 ? Blocks.OXEYE_DAISY.defaultBlockState()
                : roll < 36 ? Blocks.DANDELION.defaultBlockState()
                : roll < 37 ? Blocks.CORNFLOWER.defaultBlockState()
                : Blocks.AIR.defaultBlockState();
        if (!plant.isAir() || !level.getBlockState(above).isAir()) set(grove, above, plant);
    }

    private static void tree(Grove grove, BlockPos base, int trunk) {
        ClientLevel level = grove.level;
        for (int y = 0; y < trunk + 3; y++) {
            if (!free(level, base.above(y))) return; // nao atravessa construcoes
        }
        for (int y = 0; y < trunk; y++) set(grove, base.above(y), Blocks.OAK_LOG.defaultBlockState());
        BlockPos crown = base.above(trunk);
        for (BlockPos pos : BlockPos.betweenClosed(crown.offset(-3, -1, -3), crown.offset(3, 2, 3))) {
            int dx = pos.getX() - crown.getX(), dy = pos.getY() - crown.getY(), dz = pos.getZ() - crown.getZ();
            int noise = hash(pos.getX() * 31 + pos.getY(), pos.getZ(), 6);
            if (dx * dx + dz * dz + dy * dy * 2.5 > 8 + noise % 4 || !level.getBlockState(pos).isAir()) continue;
            Block leaves = noise % 10 < 4 ? Blocks.FLOWERING_AZALEA_LEAVES
                    : noise % 10 < 7 ? Blocks.CHERRY_LEAVES : Blocks.OAK_LEAVES;
            set(grove, pos.immutable(), leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        }
    }

    /** O pomar verdadeiro por baixo da ilusao: seco, escuro e morto. */
    private static void rot(Grove grove, BlockPos pos) {
        BlockState placed = grove.changed.get(pos)[1];
        if (!grove.level.getBlockState(pos).is(placed.getBlock())) return;
        BlockState dead;
        if (placed.is(Blocks.GRASS_BLOCK)) {
            dead = (hash(pos.getX(), pos.getZ(), 7) % 3 == 0 ? Blocks.PODZOL : Blocks.COARSE_DIRT).defaultBlockState();
        } else if (placed.is(Blocks.OAK_LOG)) {
            dead = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        } else if (placed.getBlock() instanceof LeavesBlock) {
            dead = Blocks.AIR.defaultBlockState();
        } else {
            dead = (hash(pos.getX(), pos.getZ(), 8) % 3 == 0 ? Blocks.DEAD_BUSH : Blocks.AIR).defaultBlockState();
        }
        set(grove, pos, dead);
    }

    private static void restore(Grove grove, BlockPos pos) {
        BlockState[] record = grove.changed.get(pos);
        // se o servidor mudou o bloco nesse meio tempo, vale o dele
        if (grove.level.getBlockState(pos).is(record[1].getBlock())) grove.level.setBlock(pos, record[0], FLAGS);
    }

    private static void restoreAll(Grove grove) {
        if (grove.level == Minecraft.getInstance().level) grove.changed.keySet().forEach(pos -> restore(grove, pos));
    }

    private static void petals(Minecraft mc, Grove grove) {
        if (mc.player == null || mc.player.blockPosition().distSqr(grove.center) > RADIUS * RADIUS) return;
        for (int i = 0; i < 4; i++) {
            grove.level.addParticle(ParticleTypes.CHERRY_LEAVES, mc.player.getX() + Math.random() * 24 - 12,
                    mc.player.getY() + 3 + Math.random() * 5, mc.player.getZ() + Math.random() * 24 - 12, 0, 0, 0);
        }
    }
}
