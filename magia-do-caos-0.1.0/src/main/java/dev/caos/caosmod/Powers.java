package dev.caos.caosmod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
    static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.9F, 0.02F, 0.08F), 1.2F);
    private static final double RANGE = 24;

    private static final Map<UUID, Long> CHARGING = new HashMap<>();
    private static final Map<UUID, Entity> HELD = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();
    private static final Set<UUID> SHIELD = new HashSet<>();
    private static final Set<UUID> LEVITATING = new HashSet<>();
    private static final Set<UUID> GLIDING = new HashSet<>();

    public static boolean isShielding(ServerPlayer p) { return SHIELD.contains(p.getUUID()); }
    public static boolean isLevitating(ServerPlayer p) { return LEVITATING.contains(p.getUUID()); }

    public static void handle(ServerPlayer p, int action) {
        ChaosData d = p.getData(CaosMod.DATA);
        if (d.level < 1 || p.isSpectator() || !p.isAlive()) return;

        if (action == Net.CYCLE) {
            drop(p);
            Dark.stop(p);
            CHARGING.remove(p.getUUID());
            SHIELD.remove(p.getUUID());
            int count = d.level >= 5 ? 12 : d.level >= 4 ? 10 : d.level >= 3 ? 7 : d.level >= 2 ? 4 : 2;
            d.power = (d.power + (p.isShiftKeyDown() ? count - 1 : 1)) % count; // shift volta
            Net.sync(p);
        } else if (action == Net.PRESS && Reality.blockedByRunes(p)) {
            p.displayClientMessage(Component.translatable("caosmod.bloqueado"), true);
        } else if (d.power == 0) {
            if (action == Net.PRESS) {
                CHARGING.put(p.getUUID(), p.level().getGameTime());
            } else if (action == Net.RELEASE) {
                Long start = CHARGING.remove(p.getUUID());
                if (start != null) blast(p, d, Math.min(1F, (p.level().getGameTime() - start) / 30F));
            }
        } else if (d.power == 2 && d.level >= 2) {
            if (action == Net.PRESS && d.energy > 0) SHIELD.add(p.getUUID());
            else SHIELD.remove(p.getUUID());
        } else if (d.power == 3 && d.level >= 2) {
            if (action == Net.PRESS) {
                if (LEVITATING.remove(p.getUUID())) land(p);
                else if (spend(p, d, 10)) {
                    GLIDING.remove(p.getUUID());
                    p.removeEffect(MobEffects.SLOW_FALLING);
                    LEVITATING.add(p.getUUID());
                }
                Net.sync(p);
            }
        } else if (action == Net.PRESS && d.corruption > 60 && !Dark.isWalking(p) && p.getRandom().nextFloat() < 0.15F) {
            p.displayClientMessage(Component.translatable("caosmod.falhou"), true);
        } else if (d.power >= 10 && d.level >= 5) {
            if (action == Net.PRESS) Dark.use(p, d);
        } else if (d.power >= 7 && d.power <= 9 && d.level >= 4) {
            if (action == Net.PRESS) Zones.use(p, d);
        } else if (d.power >= 4 && d.power <= 6 && d.level >= 3) {
            if (action == Net.PRESS) Mind.use(p, d);
        } else if (d.power == 1 && action == Net.PRESS) {
            if (HELD.containsKey(p.getUUID())) throwHeld(p, d);
            else grab(p, d);
        }
    }

    static boolean spend(ServerPlayer p, ChaosData d, int cost) {
        if (d.energy < cost) {
            p.displayClientMessage(Component.translatable("caosmod.sem_energia"), true);
            return false;
        }
        d.energy -= cost;
        Net.sync(p);
        return true;
    }

    static EntityHitResult aimEntity(ServerPlayer p) {
        Vec3 from = p.getEyePosition();
        Vec3 to = from.add(p.getLookAngle().scale(RANGE));
        BlockHitResult wall = p.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
        AABB area = new AABB(from, to).inflate(1);
        return ProjectileUtil.getEntityHitResult(p.level(), p, from, to, area,
                e -> !e.isSpectator() && (e instanceof LivingEntity || e instanceof ItemEntity), 0.3F);
    }

    static boolean protectedPlayer(ServerPlayer p, Entity e) {
        return e instanceof Player other && (!p.canHarmPlayer(other) || other.isCreative());
    }

    private static void blast(ServerPlayer p, ChaosData d, float charge) {
        long now = p.level().getGameTime();
        if (now < COOLDOWN.getOrDefault(p.getUUID(), 0L)) return;
        if (!spend(p, d, 10 + Math.round(20 * charge))) return;
        COOLDOWN.put(p.getUUID(), now + 20);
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
                && target.hurt(level.damageSources().indirectMagic(p, p), 2F + 4F * charge)) {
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
                    || e.getBbWidth() > (d.level >= 2 ? 2.5F : 1.5F)
                    || e.getBbHeight() > (d.level >= 2 ? 3.5F : 2.5F)) {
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

    private static void land(ServerPlayer p) {
        p.removeEffect(MobEffects.LEVITATION);
        GLIDING.add(p.getUUID()); // plana ate tocar o chao
    }

    public static void forget(ServerPlayer p) {
        drop(p);
        SHIELD.remove(p.getUUID());
        if (LEVITATING.remove(p.getUUID())) p.removeEffect(MobEffects.LEVITATION);
        GLIDING.remove(p.getUUID());
        Mind.release(p);
        Dark.stop(p);
        CHARGING.remove(p.getUUID());
    }

    public static void tick(ServerPlayer p) {
        ChaosData d = p.getData(CaosMod.DATA);
        if (d.level < 1) return;
        long time = p.level().getGameTime();
        UUID id = p.getUUID();
        if (SHIELD.contains(id)) {
            Vec3 look = p.getLookAngle();
            Vec3 side = new Vec3(-look.z, 0, look.x).normalize();
            Vec3 up = side.cross(look).normalize();
            Vec3 center = p.getEyePosition().add(look.scale(1.3)).add(0, -0.3, 0);
            if (time % 3 == 0) {
                for (int i = 0; i < 20; i++) {
                    double a = i * Math.PI / 10;
                    Vec3 v = center.add(side.scale(Math.cos(a))).add(up.scale(Math.sin(a)));
                    p.serverLevel().sendParticles(RED, v.x, v.y, v.z, 1, 0, 0, 0, 0);
                }
            }
            if (time % 2 == 0) d.energy--;
            if (d.energy <= 0) SHIELD.remove(id);
        }
        if (LEVITATING.contains(id)) {
            // o efeito evita que o servidor expulse o jogador por voar
            p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 10, 0, false, false, false));
            p.fallDistance = 0;
            p.serverLevel().sendParticles(RED, p.getX(), p.getY(), p.getZ(), 3, 0.25, 0.05, 0.25, 0);
            if (time % ((p.isSprinting() ? 2 : 4) * (d.level >= 4 ? 3 : 1)) == 0) d.energy--;
            if (d.energy <= 0) {
                LEVITATING.remove(id);
                land(p);
                Net.sync(p);
            }
        }
        if (GLIDING.contains(id)) {
            if (p.onGround() || p.isInWater()) {
                GLIDING.remove(id);
                p.removeEffect(MobEffects.SLOW_FALLING);
            } else {
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, false, false, true));
            }
        }
        Mind.tick(p);
        Dark.tick(p);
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
        } else if (!SHIELD.contains(id) && !LEVITATING.contains(id) && time % 2 == 0 && d.energy < d.maxEnergy()) {
            d.energy++;
        }
        if (time % 5 == 0) Net.sync(p);
    }
}
