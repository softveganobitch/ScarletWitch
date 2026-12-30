package dev.caos.caosmod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/** Feiticos do Darkhold. */
public class Grimoire {
    public static final String[] NAMES = {"astral", "sonho", "criaturas", "pomar", "reflexos", "silencio",
            "desfiar", "esmagar", "invasao", "nevoa", "runas_contencao", "ruina"};
    private static final int[] COST = {30, 0, 70, 60, 40, 50, 90, 60, 70, 80, 0, 150};
    /** Feiticos perdidos quando o livro e destruido. */
    private static final int FORBIDDEN = (1 << 2) | (1 << 6) | (1 << 7) | (1 << 8) | (1 << 11);
    private static final int ALL = (1 << NAMES.length) - 1;
    private static final int STARTING = 1 | (1 << 1); // projecao astral e dreamwalking
    private static final int STUDY_TIME = 900;

    private static class Astral {
        boolean study;
        AstralForm form;
        Vec3 origin;
        ServerLevel level;
        float yaw, pitch;
        GameType mode;
        long start;
    }

    private record Channel(int spell, LivingEntity target, long start) {}
    private static class Frozen {
        Mob mob;
        boolean hadNoAi;
        long end;
    }
    private record Mist(ServerLevel level, Vec3 at, UUID owner, long end) {}

    private static final Map<UUID, Astral> ASTRAL = new HashMap<>();
    private static final Map<UUID, Channel> CHANNEL = new HashMap<>();
    private static final Map<UUID, Long> SILENCED = new HashMap<>();
    private static final Map<UUID, int[]> POSE = new HashMap<>(); // pose, ticks restantes
    private static final List<Frozen> FROZEN = new ArrayList<>();
    private static final List<Mist> MISTS = new ArrayList<>();
    private static final List<AbyssSpawn> HUNTERS = new ArrayList<>();

    // ---------- dados guardados no jogador ----------
    private static CompoundTag saved(ServerPlayer p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void store(ServerPlayer p, CompoundTag tag) {
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, tag);
    }

    static boolean silenced(ServerPlayer p) {
        return SILENCED.getOrDefault(p.getUUID(), 0L) > p.level().getGameTime();
    }

    static boolean silenced(Entity e) {
        return SILENCED.getOrDefault(e.getUUID(), 0L) > e.level().getGameTime();
    }

    static int pose(ServerPlayer p) {
        int[] v = POSE.get(p.getUUID());
        return v == null ? FxState.NONE : v[0];
    }

    private static void pose(ServerPlayer p, int pose, int ticks) {
        POSE.put(p.getUUID(), new int[] {pose, ticks});
    }

    static boolean traveling(ServerPlayer p) {
        Astral a = ASTRAL.get(p.getUUID());
        return a != null && !a.study;
    }

    // ---------- livro ----------
    static void read(ServerPlayer p) {
        CompoundTag tag = saved(p);
        boolean first = !tag.getBoolean("caosDarkhold");
        tag.putBoolean("caosDarkhold", true);
        tag.putInt("caosFeiticos", tag.getInt("caosFeiticos") | STARTING);
        store(p, tag);
        ChaosData d = p.getData(CaosMod.DATA);
        if (d.level < ChaosData.MAX_LEVEL) d.setLevel(ChaosData.MAX_LEVEL);
        if (first) {
            d.corruption = Math.min(100, d.corruption + 15);
            p.sendSystemMessage(Component.translatable("caosmod.darkhold_lido"));
            sound(p.serverLevel(), p.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 0.6F, 0.6F);
            fx(p, 10, p, p.position());
            pose(p, FxState.RITUAL, 40);
        }
        Net.sync(p);
        open(p);
    }

    static void unlockAll(ServerPlayer p) {
        CompoundTag tag = saved(p);
        tag.putBoolean("caosDarkhold", true);
        tag.putInt("caosFeiticos", ALL);
        store(p, tag);
        ItemStackGiver.give(p);
        p.sendSystemMessage(Component.translatable("caosmod.tudo_liberado"));
    }

    static void reset(ServerPlayer p) {
        stop(p);
        CompoundTag tag = saved(p);
        tag.remove("caosDarkhold");
        tag.remove("caosFeiticos");
        tag.remove("caosFeitico");
        store(p, tag);
    }

    private static void open(ServerPlayer p) {
        CompoundTag tag = saved(p);
        int mask = tag.getInt("caosFeiticos");
        if (mask == 0) {
            p.displayClientMessage(Component.translatable("caosmod.sem_darkhold"), true);
            return;
        }
        PacketDistributor.sendToPlayer(p, new Net.Fx(20, tag.getInt("caosFeitico"), new Vector3f(),
                new Vector3f(), mask));
    }

    static void action(ServerPlayer p, ChaosData d, int action) {
        if (action == Net.GRIMOIRE) {
            open(p);
        } else if (action >= 400) {
            if (d.level >= 5 && !ASTRAL.containsKey(p.getUUID()) && !silenced(p)) astral(p, d, action == 401);
        } else {
            int spell = action - 300;
            if (spell < 0 || spell >= NAMES.length || d.level < 5
                    || (saved(p).getInt("caosFeiticos") & (1 << spell)) == 0) return;
            CompoundTag tag = saved(p);
            tag.putInt("caosFeitico", spell);
            store(p, tag);
            Powers.drop(p);
            Dark.stop(p);
            d.power = 14;
            Net.sync(p);
            p.displayClientMessage(Component.translatable("caosmod.feitico." + NAMES[spell]), true);
        }
    }

    // ---------- lancar (tecla R) ----------
    static void cast(ServerPlayer p, ChaosData d) {
        if (Dark.isWalking(p)) {
            Dark.stop(p);
            return;
        }
        if (ASTRAL.containsKey(p.getUUID())) {
            stop(p);
            return;
        }
        CompoundTag tag = saved(p);
        int spell = tag.getInt("caosFeitico");
        if ((tag.getInt("caosFeiticos") & (1 << spell)) == 0) {
            open(p);
            return;
        }
        if (spell == 0) {
            PacketDistributor.sendToPlayer(p, new Net.Fx(21, 0, new Vector3f(), new Vector3f(), 0F));
            return;
        }
        if (d.corruption > 60 && p.getRandom().nextFloat() < 0.15F) {
            p.displayClientMessage(Component.translatable("caosmod.falhou"), true);
            return;
        }
        ServerLevel level = p.serverLevel();
        switch (spell) {
            case 1 -> Dark.use(p, d);
            case 2 -> creatures(p, d);
            case 3 -> orchard(p, d);
            case 4 -> reflection(p, d);
            case 5 -> silence(p, d);
            case 6, 7 -> channel(p, d, spell);
            case 8 -> invasion(p, d);
            case 9 -> {
                if (!Powers.spend(p, d, COST[9])) return;
                Vec3 at = p.pick(24, 1F, false).getLocation();
                MISTS.add(new Mist(level, at, p.getUUID(), level.getGameTime() + 300));
                fx(p, 9, p, at);
                sound(level, at, SoundEvents.PHANTOM_AMBIENT, 1.5F, 0.5F);
                cost(p, d, 4);
            }
            case 10 -> {
                if (p.isShiftKeyDown()) {
                    Reality.clearRunes(p);
                } else if (p.pick(48, 1F, false) instanceof BlockHitResult hit
                        && hit.getType() == HitResult.Type.BLOCK && Powers.spend(p, d, 15)) {
                    Reality.addRune(p, hit.getLocation());
                    fx(p, 10, p, hit.getLocation());
                    pose(p, FxState.RITUAL, 15);
                }
            }
            case 11 -> ruin(p, d);
            default -> {}
        }
    }

    private static void cost(ServerPlayer p, ChaosData d, int corruption) {
        Dark.corrupt(p, d, corruption);
        Progression.addXp(p, 10);
    }

    private static LivingEntity target(ServerPlayer p) {
        EntityHitResult hit = Powers.aimEntity(p);
        if (hit != null && hit.getEntity() instanceof LivingEntity living && !Powers.protectedPlayer(p, living)) {
            return living;
        }
        p.displayClientMessage(Component.translatable("caosmod.sem_alvo"), true);
        return null;
    }

    private static void creatures(ServerPlayer p, ChaosData d) {
        LivingEntity victim = target(p);
        if (victim == null || !Powers.spend(p, d, COST[2])) return;
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 3; i++) {
            AbyssSpawn beast = CaosMod.ABYSS.get().create(level);
            if (beast == null) continue;
            double a = i * Math.PI * 2 / 3;
            Vec3 at = victim.position().add(Math.cos(a) * 3.5, 0, Math.sin(a) * 3.5);
            beast.moveTo(at.x, at.y, at.z, 0, 0);
            beast.owner = p.getUUID();
            beast.until = level.getGameTime() + 400;
            level.addFreshEntity(beast);
            beast.setTarget(victim);
            HUNTERS.add(beast);
            fx(p, 2, victim, at);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.5, at.z, 30, 0.5, 0.6, 0.5, 0.02);
        }
        sound(level, victim.position(), SoundEvents.EVOKER_PREPARE_SUMMON, 1.5F, 0.6F);
        pose(p, FxState.RITUAL, 30);
        cost(p, d, 8);
    }

    private static void freeze(LivingEntity victim, int ticks) {
        if (victim instanceof Mob mob) {
            for (Frozen f : FROZEN) {
                if (f.mob == mob) {
                    f.end = Math.max(f.end, mob.level().getGameTime() + ticks);
                    return;
                }
            }
            Frozen f = new Frozen();
            f.mob = mob;
            f.hadNoAi = mob.isNoAi();
            f.end = mob.level().getGameTime() + ticks;
            mob.setTarget(null);
            mob.setNoAi(true);
            FROZEN.add(f);
        } else {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, false));
        }
    }

    private static void orchard(ServerPlayer p, ChaosData d) {
        LivingEntity victim = target(p);
        if (victim == null || Powers.boss(victim) || !Powers.spend(p, d, COST[3])) return;
        ServerLevel level = p.serverLevel();
        freeze(victim, 200);
        for (int i = 0; i < 6; i++) { // arvores ilusorias em volta
            double a = i * Math.PI / 3;
            Vec3 at = victim.position().add(Math.cos(a) * 4, 0, Math.sin(a) * 4);
            var packet = new Net.Fx(6, p.getId(), at.toVector3f(), new Vector3f(), 1F);
            PacketDistributor.sendToPlayer(p, packet);
            if (victim instanceof ServerPlayer other) PacketDistributor.sendToPlayer(other, packet);
            else PacketDistributor.sendToPlayersTrackingEntity(victim, packet);
        }
        fx(p, 3, victim, victim.position());
        sound(level, victim.position(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 2F, 0.8F);
        pose(p, FxState.GRIP, 30);
        cost(p, d, 5);
    }

    private static void reflection(ServerPlayer p, ChaosData d) {
        ServerLevel level = p.serverLevel();
        Vec3 from = p.getEyePosition();
        BlockHitResult look = level.clip(new ClipContext(from, from.add(p.getLookAngle().scale(32)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, p));
        EntityHitResult entity = Powers.aimEntity(p);
        Vec3 near = entity != null ? entity.getEntity().position() : look.getLocation();
        BlockPos center = BlockPos.containing(near), best = null;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, -4, -8), center.offset(8, 4, 8))) {
            var state = level.getBlockState(pos);
            boolean mirror = state.getFluidState().is(net.minecraft.tags.FluidTags.WATER)
                    || state.getSoundType() == net.minecraft.world.level.block.SoundType.GLASS;
            if (mirror && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                    && level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty()
                    && (best == null || pos.distSqr(center) < best.distSqr(center))) {
                best = pos.immutable();
            }
        }
        if (best == null) {
            p.displayClientMessage(Component.translatable("caosmod.sem_reflexo"), true);
            return;
        }
        if (!Powers.spend(p, d, COST[4])) return;
        fx(p, 4, p, p.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-(near.x - best.getX() - 0.5), near.z - best.getZ() - 0.5));
        p.teleportTo(level, best.getX() + 0.5, best.getY() + 1.05, best.getZ() + 0.5, yaw, 0F);
        p.fallDistance = 0;
        Vec3 out = new Vec3(best.getX() + 0.5, best.getY() + 1, best.getZ() + 0.5);
        fx(p, 4, p, out);
        level.sendParticles(ParticleTypes.SPLASH, out.x, out.y, out.z, 60, 0.6, 0.2, 0.6, 0.1);
        sound(level, out, SoundEvents.GLASS_BREAK, 1.2F, 0.6F);
        pose(p, FxState.RITUAL, 20);
        Progression.addXp(p, 5);
    }

    private static void silence(ServerPlayer p, ChaosData d) {
        LivingEntity victim = target(p);
        if (victim == null || Powers.boss(victim) || !Powers.spend(p, d, COST[5])) return;
        SILENCED.put(victim.getUUID(), p.level().getGameTime() + 300);
        victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1));
        if (victim instanceof ServerPlayer other) {
            other.displayClientMessage(Component.translatable("caosmod.silenciado"), false);
            Powers.forget(other);
        }
        fx(p, 5, victim, victim.position());
        sound(p.serverLevel(), victim.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.5F, 0.5F);
        pose(p, FxState.GRIP, 25);
        cost(p, d, 6);
    }

    private static void channel(ServerPlayer p, ChaosData d, int spell) {
        if (CHANNEL.containsKey(p.getUUID())) return;
        LivingEntity victim = target(p);
        if (victim == null) return;
        if (Powers.boss(victim)) {
            p.displayClientMessage(Component.translatable("caosmod.forte_demais"), true);
            return;
        }
        if (!Powers.spend(p, d, COST[spell])) return;
        CHANNEL.put(p.getUUID(), new Channel(spell, victim, p.level().getGameTime()));
        freeze(victim, spell == 6 ? 45 : 35);
        fx(p, spell, victim, victim.position());
        sound(p.serverLevel(), victim.position(), SoundEvents.EVOKER_CAST_SPELL, 1.5F, spell == 6 ? 0.6F : 0.4F);
        pose(p, FxState.GRIP, spell == 6 ? 45 : 35);
    }

    private static void finishChannel(ServerPlayer p, ChaosData d, Channel c) {
        LivingEntity victim = c.target();
        ServerLevel level = p.serverLevel();
        var source = level.damageSources().indirectMagic(p, p);
        if (c.spell() == 6) {
            victim.hurt(source, victim instanceof Player ? 14F : 1000F);
            if (victim.isDeadOrDying()) Dust.start(victim);
            sound(level, victim.position(), SoundEvents.WOOL_BREAK, 2F, 0.5F);
            cost(p, d, 10);
        } else {
            if (p.isShiftKeyDown() && victim instanceof Mob mob) { // esmaga o que o alvo segura
                mob.setItemSlot(EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
                sound(level, victim.position(), SoundEvents.ANVIL_LAND, 1F, 1.6F);
            } else {
                victim.hurt(source, victim instanceof Player ? 10F : 22F);
                sound(level, victim.position(), SoundEvents.GENERIC_EXPLODE.value(), 0.8F, 1.7F);
            }
            cost(p, d, 6);
        }
    }

    private static void invasion(ServerPlayer p, ChaosData d) {
        LivingEntity victim = target(p);
        if (victim == null || !Powers.spend(p, d, COST[8])) return;
        ServerLevel level = p.serverLevel();
        victim.hurt(level.damageSources().indirectMagic(p, p), 14F);
        if (victim.isAlive()) {
            victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160));
            victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200));
            if (!Powers.boss(victim)) freeze(victim, 80);
        }
        fx(p, 8, victim, victim.position());
        sound(level, victim.position(), SoundEvents.WARDEN_HEARTBEAT, 2F, 1.2F);
        pose(p, FxState.GRIP, 30);
        cost(p, d, 8);
    }

    private static void ruin(ServerPlayer p, ChaosData d) {
        if (!p.isShiftKeyDown()) {
            p.displayClientMessage(Component.translatable("caosmod.ruina_aviso"), false);
            return;
        }
        if (!saved(p).getBoolean("caosDarkhold")) {
            p.displayClientMessage(Component.translatable("caosmod.sem_darkhold"), true);
            return;
        }
        if (!Powers.spend(p, d, COST[11])) return;
        ServerLevel level = p.serverLevel();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12),
                e -> e != p && e.isAlive() && !(e instanceof AstralForm) && !Powers.protectedPlayer(p, e))) {
            victim.hurt(level.damageSources().indirectMagic(p, p), Powers.boss(victim) ? 30F : 40F);
            Vec3 push = victim.position().subtract(p.position()).normalize().scale(1.4).add(0, 0.6, 0);
            victim.setDeltaMovement(push);
            victim.hurtMarked = true;
        }
        fx(p, 11, p, p.position());
        sound(level, p.position(), SoundEvents.WITHER_DEATH, 2F, 0.7F);
        pose(p, FxState.RITUAL, 60);

        CompoundTag tag = saved(p);
        tag.putBoolean("caosDarkhold", false);
        tag.putInt("caosFeiticos", tag.getInt("caosFeiticos") & ~FORBIDDEN);
        store(p, tag);
        var inventory = p.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(CaosMod.DARKHOLD.get())) inventory.removeItemNoUpdate(i);
        }
        d.corruption = 0;
        Net.sync(p);
        p.sendSystemMessage(Component.translatable("caosmod.ruina_feita"));
    }

    // ---------- projecao astral ----------
    private static void astral(ServerPlayer p, ChaosData d, boolean study) {
        if (study && !saved(p).getBoolean("caosDarkhold")) {
            p.displayClientMessage(Component.translatable("caosmod.sem_darkhold"), true);
            return;
        }
        ServerLevel level = p.serverLevel();
        AstralForm form = CaosMod.ASTRAL.get().create(level);
        if (form == null || !Powers.spend(p, d, COST[0])) return;
        Powers.forget(p);
        Astral a = new Astral();
        a.study = study;
        a.form = form;
        a.level = level;
        a.origin = p.position();
        a.yaw = p.getYRot();
        a.pitch = p.getXRot();
        a.start = level.getGameTime();
        a.mode = p.gameMode.getGameModeForPlayer();
        Vec3 at = study ? p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.8)).add(0, 0.6, 0)
                : p.position().add(0, 0.5, 0);
        form.setup(p.getUUID(), study ? AstralForm.STUDY : AstralForm.BODY);
        form.moveTo(at.x, at.y, at.z, p.getYRot() + (study ? 180 : 0), 0);
        level.addFreshEntity(form);
        ASTRAL.put(p.getUUID(), a);
        if (!study) {
            CompoundTag tag = saved(p); // para voltar mesmo se o jogo fechar
            tag.putInt("caosAstralModo", a.mode.getId());
            tag.putDouble("caosAstralX", a.origin.x);
            tag.putDouble("caosAstralY", a.origin.y);
            tag.putDouble("caosAstralZ", a.origin.z);
            store(p, tag);
            p.setGameMode(GameType.SPECTATOR);
        }
        fx(p, 0, p, at);
        sound(level, at, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.5F, 0.7F);
        p.displayClientMessage(Component.translatable(study ? "caosmod.astral_estudo" : "caosmod.astral_viagem"),
                false);
    }

    /** Alguem bateu na forma astral ou no corpo. */
    static void disturbed(UUID owner) {
        Astral a = ASTRAL.get(owner);
        if (a == null) return;
        ServerPlayer p = a.level.getServer().getPlayerList().getPlayer(owner);
        if (p != null) stop(p);
    }

    static void stop(ServerPlayer p) {
        Astral a = ASTRAL.remove(p.getUUID());
        if (a == null) return;
        a.form.discard();
        if (!a.study) {
            p.teleportTo(a.level, a.origin.x, a.origin.y, a.origin.z, a.yaw, a.pitch);
            p.setGameMode(a.mode);
            p.fallDistance = 0;
            CompoundTag tag = saved(p);
            tag.remove("caosAstralModo");
            store(p, tag);
        }
        fx(p, 0, p, a.form.position());
        sound(a.level, a.origin, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1F, 1.2F);
    }

    static void login(ServerPlayer p) {
        CompoundTag tag = saved(p);
        if (!tag.contains("caosAstralModo")) return;
        p.teleportTo(tag.getDouble("caosAstralX"), tag.getDouble("caosAstralY"), tag.getDouble("caosAstralZ"));
        p.setGameMode(GameType.byId(tag.getInt("caosAstralModo")));
        tag.remove("caosAstralModo");
        store(p, tag);
    }

    private static void astralTick(ServerPlayer p, ChaosData d, long time) {
        Astral a = ASTRAL.get(p.getUUID());
        if (a == null) return;
        if (a.form.isRemoved() || p.level() != a.level || p.position().distanceTo(a.origin) > (a.study ? 96 : 64)
                || (!a.study && time - a.start > 1200)) {
            stop(p);
            return;
        }
        if (time % 10 == 0 && !a.level.getEntitiesOfClass(Mob.class, a.form.getBoundingBox().inflate(0.8),
                m -> m instanceof net.minecraft.world.entity.monster.Enemy && m.isAlive()).isEmpty()) {
            stop(p); // um monstro alcancou o corpo ou a forma astral
            return;
        }
        if (!a.study) return;
        long age = time - a.start;
        if (age % 100 == 50) sound(a.level, a.form.position(), SoundEvents.BOOK_PAGE_TURN, 1F, 0.8F);
        if (age % 340 == 200) { // vozes de criancas ao longe
            sound(a.level, p.position().add(6, 0, -5), SoundEvents.VILLAGER_AMBIENT, 0.5F, 1.9F);
        }
        if (age > 0 && age % STUDY_TIME == 0) {
            CompoundTag tag = saved(p);
            int mask = tag.getInt("caosFeiticos");
            List<Integer> missing = new ArrayList<>();
            for (int i = 0; i < NAMES.length; i++) {
                if ((mask & (1 << i)) == 0) missing.add(i);
            }
            if (missing.isEmpty()) {
                p.sendSystemMessage(Component.translatable("caosmod.tudo_estudado"));
                stop(p);
                return;
            }
            int spell = missing.get(p.getRandom().nextInt(missing.size()));
            tag.putInt("caosFeiticos", mask | (1 << spell));
            store(p, tag);
            p.sendSystemMessage(Component.translatable("caosmod.aprendeu",
                    Component.translatable("caosmod.feitico." + NAMES[spell])));
            sound(a.level, p.position(), SoundEvents.ENCHANTMENT_TABLE_USE, 1F, 0.7F);
            fx(p, 10, p, p.position());
            Dark.corrupt(p, d, 4);
        }
    }

    // ---------- tick ----------
    static void tick(ServerPlayer p) {
        ChaosData d = p.getData(CaosMod.DATA);
        long time = p.level().getGameTime();
        int[] pose = POSE.get(p.getUUID());
        if (pose != null && --pose[1] <= 0) POSE.remove(p.getUUID());
        Channel c = CHANNEL.get(p.getUUID());
        if (c != null) {
            LivingEntity victim = c.target();
            if (!victim.isAlive() || victim.level() != p.level()) {
                CHANNEL.remove(p.getUUID());
            } else if (time - c.start() >= (c.spell() == 6 ? 40 : 30)) {
                CHANNEL.remove(p.getUUID());
                finishChannel(p, d, c);
            } else if (time % 10 == 0) {
                victim.hurt(p.damageSources().indirectMagic(p, p), 1F);
            }
        }
        astralTick(p, d, time);
    }

    static void serverTick() {
        FROZEN.removeIf(f -> {
            if (f.mob.isAlive() && f.mob.level().getGameTime() < f.end) return false;
            f.mob.setNoAi(f.hadNoAi);
            return true;
        });
        HUNTERS.removeIf(b -> {
            if (b.isRemoved() || !b.isAlive()) return true;
            if (b.level().getGameTime() < b.until) return false;
            b.discard();
            return true;
        });
        MISTS.removeIf(mist -> {
            long time = mist.level().getGameTime();
            if (time >= mist.end()) return true;
            if (time % 10 != 0) return false;
            AABB area = new AABB(mist.at(), mist.at()).inflate(6, 3, 6);
            List<Mob> mobs = mist.level().getEntitiesOfClass(Mob.class, area,
                    m -> m.isAlive() && !(m instanceof AbyssSpawn) && !Powers.boss(m));
            for (Mob mob : mobs) { // confusos: atacam uns aos outros
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
                if (mobs.size() > 1) {
                    Mob other = mobs.get(mob.getRandom().nextInt(mobs.size()));
                    if (other != mob) mob.setTarget(other);
                } else {
                    mob.setTarget(null);
                }
            }
            for (ServerPlayer other : mist.level().players()) {
                if (other.getUUID().equals(mist.owner()) || !area.contains(other.position())) continue;
                if (other.isCreative() || other.isSpectator()) continue;
                other.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40));
                other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
            }
            if (time % 60 == 0) sound(mist.level(), mist.at(), SoundEvents.PHANTOM_AMBIENT, 0.8F, 0.5F);
            return false;
        });
    }

    // ---------- efeitos ----------
    private static void fx(ServerPlayer p, int spell, Entity on, Vec3 at) {
        var packet = new Net.Fx(30 + spell, on.getId(), at.toVector3f(), p.position().toVector3f(), p.getId());
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, packet);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
