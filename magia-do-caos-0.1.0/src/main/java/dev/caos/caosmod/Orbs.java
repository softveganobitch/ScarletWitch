package dev.caos.caosmod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/** Esferas de energia da rajada. */
public class Orbs {
    private static class Orb {
        ServerPlayer owner;
        ServerLevel level;
        Vec3 pos, velocity;
        float power;
        int id, age;
    }

    private static final List<Orb> ORBS = new ArrayList<>();
    private static int nextId;

    static void launch(ServerPlayer p, float charge) {
        Orb o = new Orb();
        o.owner = p;
        o.level = p.serverLevel();
        o.pos = p.getEyePosition().add(p.getLookAngle().scale(0.8)).add(0, -0.25, 0);
        Vec3 goal = p.pick(32, 1F, false).getLocation(); // converge para a mira
        o.velocity = goal.subtract(o.pos).normalize().scale(1.3);
        o.power = charge;
        o.id = ++nextId;
        ORBS.add(o);
        send(o, 0, o.velocity);
    }

    private static void send(Orb o, int kind, Vec3 second) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(o.owner, new Net.Fx(kind, o.id,
                new Vector3f((float) o.pos.x, (float) o.pos.y, (float) o.pos.z),
                new Vector3f((float) second.x, (float) second.y, (float) second.z), o.power));
    }

    static void tick() {
        ORBS.removeIf(o -> {
            if (o.owner.hasDisconnected() || o.owner.level() != o.level) return true;
            Vec3 to = o.pos.add(o.velocity);
            HitResult wall = o.level.clip(new ClipContext(o.pos, to,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, o.owner));
            if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(o.level, o.owner, o.pos, to,
                    new AABB(o.pos, to).inflate(1),
                    e -> e instanceof LivingEntity && !e.isSpectator() && e != o.owner, 0.4F);
            if (hit != null && hit.getEntity() instanceof LivingEntity target) {
                to = target.getBoundingBox().getCenter();
                if (!Powers.protectedPlayer(o.owner, target) && target.hurt(
                        o.level.damageSources().indirectMagic(o.owner, o.owner), 2F + 4F * o.power)) {
                    Vec3 push = o.velocity.normalize();
                    target.knockback(0.5 + o.power, -push.x, -push.z);
                    target.hurtMarked = true;
                    Progression.addXp(o.owner, 10);
                }
            }
            o.pos = to;
            boolean end = hit != null || wall.getType() != HitResult.Type.MISS || ++o.age > 30;
            if (end) {
                send(o, 2, o.pos);
                o.level.playSound(null, o.pos.x, o.pos.y, o.pos.z, SoundEvents.FIREWORK_ROCKET_BLAST,
                        SoundSource.PLAYERS, 1F, 0.7F);
            }
            return end;
        });
    }
}
