package dev.caos.caosmod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.joml.Vector3f;

public class Powers {
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.9F, 0.02F, 0.08F), 1.2F);
    private static final double RANGE = 24;

    private static final Map<UUID, Long> CHARGING = new HashMap<>();
    private static final Map<UUID, Entity> HELD = new HashMap<>();

    public static void handle(ServerPlayer p, int action) {
        ChaosData d = p.getData(CaosMod.DATA);
        if (d.level < 1 || p.isSpectator() || !p.isAlive()) return;

        if (action == Net.CYCLE) {
            drop(p);
            CHARGING.remove(p.getUUID());
            d.power = (d.power + 1) % 2;
            Net.sync(p);
        } else if (d.power == 0) {
            if (action == Net.PRESS) {
                CHARGING.put(p.getUUID(), p.level().getGameTime());
            } else if (action == Net.RELEASE) {
                Long start = CHARGING.remove(p.getUUID());
                if (start != null) blast(p, d, Math.min(1F, (p.level().getGameTime() - start) / 30F));
            }
        } else if (action == Net.PRESS) {
            if (HELD.containsKey(p.getUUID())) throwHeld(p, d);
            else grab(p, d);
        }
    }

    private static boolean spend(ServerPlayer p, ChaosData d, int cost) {
        if (d.energy < cost) {
            p.displayClientMessage(Component.translatable("caosmod.sem_energia"), true);
            return false;
        }
        d.energy -= cost;
        Net.sync(p);
        return true;
    }

    private static EntityHitResult aimEntity(ServerPlayer p) {
        Vec3 from = p.getEyePosition();
        Vec3 to = from.add(p.getLookAngle().scale(RANGE));
        BlockHitResult wall = p.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
        AABB area = new AABB(from, to).inflate(1);
        return ProjectileUtil.getEntityHitResult(p.level(), p, from, to, area,
                e -> !e.isSpectator() && (e instanceof LivingEntity || e instanceof ItemEntity), 0.3F);
    }

    private static boolean protectedPlayer(ServerPlayer p, Entity e) {
        return e instanceof Player other && (!p.canHarmPlayer(other) || other.isCreative());
    }

    private static void blast(ServerPlayer p, ChaosData d, float charge) {
        if (!spend(p, d, 10 + Math.round(20 * charge))) return;
        ServerLevel level = p.serverLevel();
        EntityHitResult hit = aimEntity(p);
        Vec3 from = p.getEyePosition().add(0, -0.3, 0);
        Vec3 end = hit != null ? hit.getEntity().getBoundingBox().getCenter()
                : p.pick(RANGE, 1F, false).getLocation();
        Vec3 line = end.subtract(from);
        int steps = (int) (line.length() * 3);
        for (int i = 2; i < steps; i++) {
            Vec3 point = from.add(line.scale((double) i / steps));
            level.sendParticles(RED, point.x, point.y, point.z, 2, 0.05, 0.05, 0.05, 0);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1F, 1.2F);

        if (hit != null && hit.getEntity() instanceof LivingEntity target && !protectedPlayer(p, target)
                && target.hurt(level.damageSources().indirectMagic(p, p), 4F + 8F * charge)) {
            target.knockback(0.5 + charge, -p.getLookAngle().x, -p.getLookAngle().z);
            target.hurtMarked = true;
            Progression.addXp(p, 10);
        }
    }

    private static void grab(ServerPlayer p, ChaosData d) {
        EntityHitResult hit = aimEntity(p);
        Entity target = null;
        if (hit != null) {
            Entity e = hit.getEntity();
            if (e.getType().is(Tags.EntityTypes.BOSSES) || protectedPlayer(p, e)
                    || e.getBbWidth() > 1.5F || e.getBbHeight() > 2.5F) {
                p.displayClientMessage(Component.translatable("caosmod.forte_demais"), true);
                return;
            }
            if (!spend(p, d, 5)) return;
            target = e;
        } else if (p.pick(RANGE, 1F, false) instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK) {
            ServerLevel level = p.serverLevel();
            BlockPos pos = block.getBlockPos();
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness < 0 || hardness > 3 || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                    || !p.mayBuild() || !level.mayInteract(p, pos)) return;
            if (!spend(p, d, 5)) return;
            target = FallingBlockEntity.fall(level, pos, state);
        }
        if (target != null) {
            target.setNoGravity(true);
            HELD.put(p.getUUID(), target);
        }
    }

    private static void throwHeld(ServerPlayer p, ChaosData d) {
        Entity e = HELD.get(p.getUUID());
        drop(p);
        if (e == null || !e.isAlive() || !spend(p, d, 5)) return;
        e.setDeltaMovement(p.getLookAngle().scale(1.8));
        e.hurtMarked = true;
        if (e instanceof FallingBlockEntity block) block.setHurtsEntities(2F, 20);
        if (e instanceof LivingEntity living
                && living.hurt(p.damageSources().indirectMagic(p, p), 3F)) {
            e.setDeltaMovement(p.getLookAngle().scale(1.8));
            Progression.addXp(p, 8);
        }
    }

    public static void drop(ServerPlayer p) {
        Entity e = HELD.remove(p.getUUID());
        if (e != null) e.setNoGravity(false);
    }

    public static void forget(ServerPlayer p) {
        drop(p);
        CHARGING.remove(p.getUUID());
    }

    public static void tick(ServerPlayer p) {
        ChaosData d = p.getData(CaosMod.DATA);
        if (d.level < 1) return;
        long time = p.level().getGameTime();
        Entity e = HELD.get(p.getUUID());
        if (e != null) {
            if (!e.isAlive() || e.level() != p.level() || e.distanceTo(p) > RANGE + 8 || d.energy <= 0) {
                drop(p);
            } else {
                Vec3 goal = p.getEyePosition().add(p.getLookAngle().scale(4)).add(0, -e.getBbHeight() / 2, 0);
                e.setDeltaMovement(goal.subtract(e.position()).scale(0.35));
                e.hurtMarked = true;
                e.fallDistance = 0;
                p.serverLevel().sendParticles(RED, e.getX(), e.getY(0.5), e.getZ(), 3, 0.3, 0.3, 0.3, 0);
                if (time % 4 == 0) d.energy--;
            }
        } else if (time % 2 == 0 && d.energy < d.maxEnergy()) {
            d.energy++;
        }
        if (time % 5 == 0) Net.sync(p);
    }
}
