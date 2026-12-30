package dev.caos.caosmod;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

/** Monte Wundagore: um por mundo, erguido quando alguem chega perto. */
public class Wundagore extends SavedData {
    public static final String GUARDIAN = "caosGuardiao";
    private boolean built;
    private int x, z;
    private boolean placed;
    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

    static Wundagore get(MinecraftServer server) {
        Wundagore w = server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(Wundagore::new, Wundagore::load), "caos_wundagore");
        if (!w.placed) { // posicao sorteada pela semente do mundo
            Random random = new Random(server.overworld().getSeed() ^ 0x5CA41E7L);
            double angle = random.nextDouble() * Math.PI * 2, distance = 600 + random.nextInt(600);
            BlockPos spawn = server.overworld().getSharedSpawnPos();
            w.x = spawn.getX() + (int) (Math.cos(angle) * distance);
            w.z = spawn.getZ() + (int) (Math.sin(angle) * distance);
            w.placed = true;
            w.setDirty();
        }
        return w;
    }

    static Wundagore load(CompoundTag tag, HolderLookup.Provider provider) {
        Wundagore w = new Wundagore();
        w.x = tag.getInt("x");
        w.z = tag.getInt("z");
        w.built = tag.getBoolean("built");
        w.placed = tag.getBoolean("placed");
        return w;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt("x", x);
        tag.putInt("z", z);
        tag.putBoolean("built", built);
        tag.putBoolean("placed", placed);
        return tag;
    }

    static int x(MinecraftServer server) { return get(server).x; }
    static int z(MinecraftServer server) { return get(server).z; }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        Wundagore w = get(server);
        ServerLevel level = server.overworld();
        if (!w.built) {
            for (ServerPlayer p : level.players()) {
                if (Math.hypot(p.getX() - w.x, p.getZ() - w.z) < 96 && loaded(level, w.x, w.z)) {
                    int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, w.x, w.z);
                    build(level, new BlockPos(w.x, ground - 1, w.z));
                    w.built = true;
                    w.setDirty();
                    break;
                }
            }
        }
        bars(server);
    }

    private static boolean loaded(ServerLevel level, int x, int z) {
        for (int cx = (x - 16) >> 4; cx <= (x + 16) >> 4; cx++) {
            for (int cz = (z - 16) >> 4; cz <= (z + 16) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) return false;
            }
        }
        return true;
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), 2);
    }

    /** Montanha escura em degraus com o templo no topo. */
    static void build(ServerLevel level, BlockPos base) {
        Random random = new Random(base.asLong());
        int height = 16, top = 8;
        for (int y = -4; y <= height; y++) {
            int radius = top + height - Math.max(0, y);
            for (int dx = -radius - 1; dx <= radius + 1; dx++) {
                for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                    if (Math.hypot(dx, dz) > radius + random.nextDouble() * 0.6) continue;
                    BlockPos pos = base.offset(dx, y, dz);
                    int pick = random.nextInt(10);
                    set(level, pos, pick < 5 ? Blocks.BLACKSTONE : pick < 8 ? Blocks.DEEPSLATE
                            : pick < 9 ? Blocks.BASALT : Blocks.TUFF);
                }
            }
        }
        BlockPos floor = base.above(height);
        for (int dx = -top; dx <= top; dx++) {
            for (int dz = -top; dz <= top; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > top) continue;
                set(level, floor.offset(dx, 0, dz), Math.abs(dist - 5) < 0.6 ? Blocks.CRYING_OBSIDIAN
                        : Blocks.POLISHED_BLACKSTONE_BRICKS);
                for (int y = 1; y <= 8; y++) set(level, floor.offset(dx, y, dz), Blocks.AIR);
            }
        }
        for (int i = 0; i < 8; i++) { // pilares com lanternas
            double a = i * Math.PI / 4;
            BlockPos pillar = floor.offset((int) Math.round(Math.cos(a) * 7), 0, (int) Math.round(Math.sin(a) * 7));
            for (int y = 1; y <= 5; y++) {
                set(level, pillar.above(y), y == 3 ? Blocks.CHISELED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS);
            }
            set(level, pillar.above(6), Blocks.SOUL_LANTERN);
        }
        for (int dx = -1; dx <= 1; dx++) { // altar
            for (int dz = -1; dz <= 1; dz++) set(level, floor.offset(dx, 1, dz), Blocks.POLISHED_BLACKSTONE_SLAB);
        }
        set(level, floor.above(1), Blocks.CHISELED_POLISHED_BLACKSTONE);
        set(level, floor.above(2), Blocks.LECTERN);
        BlockPos statue = floor.offset(0, 0, -5); // estatua da feiticeira
        for (int y = 1; y <= 4; y++) set(level, statue.above(y), Blocks.RED_NETHER_BRICKS);
        set(level, statue.offset(-1, 3, 0), Blocks.RED_NETHER_BRICK_WALL);
        set(level, statue.offset(1, 3, 0), Blocks.RED_NETHER_BRICK_WALL);
        set(level, statue.above(5), Blocks.CHISELED_NETHER_BRICKS);
        set(level, statue.offset(-1, 6, 0), Blocks.RED_NETHER_BRICK_WALL);
        set(level, statue.offset(1, 6, 0), Blocks.RED_NETHER_BRICK_WALL);
        guardian(level, floor.offset(0, 1, 4));
    }

    private static void guardian(ServerLevel level, BlockPos at) {
        Mob mob = EntityType.WITHER_SKELETON.create(level);
        if (mob == null) return;
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(250);
        mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(10);
        mob.getAttribute(Attributes.SCALE).setBaseValue(1.6);
        mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        mob.setHealth(250);
        mob.setCustomName(Component.translatable("caosmod.guardiao"));
        mob.setPersistenceRequired();
        mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        mob.setDropChance(EquipmentSlot.MAINHAND, 0F);
        mob.getPersistentData().putBoolean(GUARDIAN, true);
        level.addFreshEntity(mob);
    }

    private static void bars(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            for (Mob mob : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(40),
                    m -> m.getPersistentData().getBoolean(GUARDIAN) && m.isAlive())) {
                BARS.computeIfAbsent(mob.getUUID(), k -> new ServerBossEvent(
                        Component.translatable("caosmod.guardiao"), BossEvent.BossBarColor.RED,
                        BossEvent.BossBarOverlay.NOTCHED_10)).addPlayer(p);
            }
        }
        BARS.entrySet().removeIf(entry -> {
            ServerBossEvent bar = entry.getValue();
            for (ServerLevel level : server.getAllLevels()) {
                if (level.getEntity(entry.getKey()) instanceof LivingEntity guard && guard.isAlive()) {
                    bar.setProgress(guard.getHealth() / guard.getMaxHealth());
                    for (ServerPlayer p : java.util.List.copyOf(bar.getPlayers())) {
                        if (p.distanceTo(guard) > 48 || p.level() != level) bar.removePlayer(p);
                    }
                    return false;
                }
            }
            bar.removeAllPlayers();
            return true;
        });
    }

    static void defeated(LivingEntity guard) {
        ItemEntity book = new ItemEntity(guard.level(), guard.getX(), guard.getY() + 1, guard.getZ(),
                new ItemStack(CaosMod.DARKHOLD.get()));
        book.setUnlimitedLifetime();
        book.setGlowingTag(true);
        guard.level().addFreshEntity(book);
    }
}
