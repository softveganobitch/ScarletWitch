package dev.caos.caosmod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

/** Nivel 5: 10 companheiro, 11 dreamwalking, e a corrupcao. */
public class Dark {
    private static final String COMPANION = "caos_companheiro_";

    private static class Walk {
        Mob mob;
        boolean hadNoAi;
        float forward, strafe;
        boolean jump;
        double fall;
        long end, attackAt;
    }

    private static final Map<UUID, Walk> WALKS = new HashMap<>();

    static void corrupt(ServerPlayer p, ChaosData d, int amount) {
        d.corruption = Math.min(100, d.corruption + amount);
        Net.sync(p);
    }

    static void use(ServerPlayer p, ChaosData d) {
        if (d.power == 10) companion(p, d);
        else if (WALKS.containsKey(p.getUUID())) stop(p);
        else dreamwalk(p, d);
    }

    private static void companion(ServerPlayer p, ChaosData d) {
        ServerLevel level = p.serverLevel();
        String tag = COMPANION + p.getUUID();
        List<? extends Wolf> mine = level.getEntities(EntityType.WOLF, w -> w.getTags().contains(tag));
        if (p.isShiftKeyDown()) {
            mine.forEach(Wolf::discard);
            return;
        }
        if (mine.size() >= 2) {
            p.displayClientMessage(Component.translatable("caosmod.limite"), true);
            return;
        }
        Wolf wolf = EntityType.WOLF.create(level);
        if (wolf == null || !Powers.spend(p, d, 80)) return;
        wolf.moveTo(p.getX() + 1, p.getY(), p.getZ() + 1, p.getYRot(), 0);
        wolf.tame(p);
        wolf.addTag(tag);
        wolf.setCustomName(Component.translatable("caosmod.companheiro"));
        level.addFreshEntity(wolf);
        level.sendParticles(Powers.RED, wolf.getX(), wolf.getY() + 0.5, wolf.getZ(), 60, 0.4, 0.5, 0.4, 0);
        corrupt(p, d, 10);
    }

    private static void dreamwalk(ServerPlayer p, ChaosData d) {
        EntityHitResult hit = Powers.aimEntity(p);
        if (hit == null || !(hit.getEntity() instanceof Mob mob) || mob.getType().is(Tags.EntityTypes.BOSSES)) {
            p.displayClientMessage(Component.translatable("caosmod.sem_alvo"), true);
            return;
        }
        if (WALKS.values().stream().anyMatch(w -> w.mob == mob) || !Powers.spend(p, d, 60)) return;
        Walk w = new Walk();
        w.mob = mob;
        w.hadNoAi = mob.isNoAi();
        w.end = p.level().getGameTime() + 1200;
        mob.setNoAi(true);
        WALKS.put(p.getUUID(), w);
        PacketDistributor.sendToPlayer(p, new Net.Dream(mob.getId()));
    }

    static boolean isWalking(ServerPlayer p) {
        return WALKS.containsKey(p.getUUID());
    }

    static void input(ServerPlayer p, Net.DreamInput in) {
        Walk w = WALKS.get(p.getUUID());
        if (w == null) return;
        w.forward = Math.max(-1, Math.min(1, in.forward()));
        w.strafe = Math.max(-1, Math.min(1, in.strafe()));
        w.jump = in.jump();
        long now = p.level().getGameTime();
        if (in.attack() && now >= w.attackAt) {
            w.attackAt = now + 15;
            Vec3 front = w.mob.position().add(Vec3.directionFromRotation(0, w.mob.getYRot()).scale(1.5));
            p.level().getEntitiesOfClass(LivingEntity.class, w.mob.getBoundingBox().move(front.subtract(w.mob.position())),
                            e -> e != w.mob && e != p && !Powers.protectedPlayer(p, e))
                    .stream().findFirst()
                    .ifPresent(e -> e.hurt(p.damageSources().mobAttack(w.mob), 6F));
        }
    }

    static void tick(ServerPlayer p) {
        ChaosData d = p.getData(CaosMod.DATA);
        long now = p.level().getGameTime();
        if (now % 100 == 0 && d.corruption > 0 && !isWalking(p)) d.corruption--;

        Walk w = WALKS.get(p.getUUID());
        if (w == null) return;
        Mob mob = w.mob;
        if (!mob.isAlive() || mob.level() != p.level() || now > w.end || mob.distanceTo(p) > 64) {
            stop(p);
            return;
        }
        mob.setYRot(p.getYRot());
        mob.setXRot(p.getXRot());
        mob.setYHeadRot(p.getYRot());
        mob.setYBodyRot(p.getYRot());
        double yaw = Math.toRadians(p.getYRot());
        double x = (-Math.sin(yaw) * w.forward + Math.cos(yaw) * w.strafe) * 0.22;
        double z = (Math.cos(yaw) * w.forward + Math.sin(yaw) * w.strafe) * 0.22;
        if (mob.onGround()) w.fall = w.jump ? 0.45 : -0.08;
        else w.fall = Math.max(-1, w.fall - 0.08);
        mob.move(MoverType.SELF, new Vec3(x, w.fall, z));
        mob.fallDistance = 0;
        if (now % 20 == 0) corrupt(p, d, 1);
    }

    static void stop(ServerPlayer p) {
        Walk w = WALKS.remove(p.getUUID());
        if (w == null) return;
        w.mob.setNoAi(w.hadNoAi);
        if (!p.hasDisconnected()) PacketDistributor.sendToPlayer(p, new Net.Dream(-1));
    }
}
