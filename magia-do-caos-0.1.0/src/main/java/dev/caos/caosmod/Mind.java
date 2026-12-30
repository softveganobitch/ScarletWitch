package dev.caos.caosmod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.Tags;

/** Poderes mentais (nivel 3): 4 leitura, 5 ilusao, 6 controle. */
public class Mind {
    private record Control(Mob mob, long end) {}
    private static final Map<UUID, Control> CONTROLLED = new HashMap<>();

    static void use(ServerPlayer p, ChaosData d) {
        EntityHitResult hit = Powers.aimEntity(p);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity target)
                || Powers.protectedPlayer(p, target)) return;
        boolean boss = target.getType().is(Tags.EntityTypes.BOSSES);

        if (d.power == 4) {
            if (!Powers.spend(p, d, 10)) return;
            p.sendSystemMessage(Component.translatable("caosmod.leitura", target.getDisplayName(),
                    Math.round(target.getHealth()), Math.round(target.getMaxHealth()),
                    target.getArmorValue(), target.getMainHandItem().getHoverName()));
            if (target instanceof Player other) {
                for (int i = 0; i < 9; i++) {
                    var stack = other.getInventory().getItem(i);
                    if (!stack.isEmpty()) p.sendSystemMessage(
                            Component.literal(" - " + stack.getCount() + "x ").append(stack.getHoverName()));
                }
            }
        } else if (boss) {
            p.displayClientMessage(Component.translatable("caosmod.forte_demais"), true);
            return;
        } else {
            if (!(target instanceof Mob mob) || !(target instanceof Enemy)) {
                p.displayClientMessage(Component.translatable("caosmod.so_hostis"), true);
                return;
            }
            if (!Powers.spend(p, d, 40)) return;
            CONTROLLED.put(p.getUUID(), new Control(mob, p.level().getGameTime() + 400));
            mob.setTarget(null);
            crown(mob);
            Progression.addXp(p, 12);
        }
        p.serverLevel().sendParticles(Powers.RED, target.getX(), target.getEyeY() + 0.3, target.getZ(),
                25, 0.25, 0.15, 0.25, 0);
    }

    private static void crown(Mob mob) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntity(mob,
                new Net.Fx(4, mob.getId(), new org.joml.Vector3f(), new org.joml.Vector3f(), 0F));
    }

    /** Ilusao no alvo (so um jogador atingido ve) ou no terreno (todos veem). */
    static void illusion(ServerPlayer p, ChaosData d, int type) {
        var level = p.serverLevel();
        if (type != 9 && !Powers.spend(p, d, 25)) return;
        EntityHitResult hit = Powers.aimEntity(p);
        LivingEntity target = hit != null && hit.getEntity() instanceof LivingEntity living
                && !Powers.protectedPlayer(p, living) ? living : null;
        var at = target != null ? target.position() : p.pick(32, 1F, false).getLocation();
        var packet = new Net.Fx(6, p.getId(), at.toVector3f(), new org.joml.Vector3f(), type);
        if (type != 9 && target instanceof ServerPlayer victim) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(victim, packet);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, packet);
            victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120));
        } else {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayersInDimension(level, packet);
        }
        if (type == 9) return;
        // criaturas perdem o alvo e vao atras da ilusao
        for (Mob mob : level.getEntitiesOfClass(Mob.class,
                new net.minecraft.world.phys.AABB(at, at).inflate(10), m -> m instanceof Enemy)) {
            mob.setTarget(null);
            mob.getNavigation().moveTo(at.x, at.y, at.z, 1);
        }
        Progression.addXp(p, 8);
    }

    static void tick(ServerPlayer p) {
        Control c = CONTROLLED.get(p.getUUID());
        if (c == null) return;
        Mob mob = c.mob();
        long time = p.level().getGameTime();
        if (time % 20 == 0 && mob.isAlive()) crown(mob);
        if (!mob.isAlive() || mob.level() != p.level() || time > c.end()) {
            release(p);
            return;
        }
        if (time % 5 != 0) return;
        p.serverLevel().sendParticles(Powers.RED, mob.getX(), mob.getEyeY() + 0.4, mob.getZ(), 4, 0.2, 0.1, 0.2, 0);
        LivingEntity current = mob.getTarget();
        if (current == null || !current.isAlive() || current == p) {
            var near = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(16),
                    other -> other != mob && other.isAlive() && other instanceof Enemy);
            near.sort((a, b) -> Double.compare(a.distanceToSqr(mob), b.distanceToSqr(mob)));
            mob.setTarget(near.isEmpty() ? null : near.get(0));
        }
    }

    static boolean isControlledBy(LivingEntity mob, LivingEntity owner) {
        Control c = CONTROLLED.get(owner.getUUID());
        return c != null && c.mob() == mob;
    }

    static void release(ServerPlayer p) {
        Control c = CONTROLLED.remove(p.getUUID());
        if (c != null) c.mob().setTarget(null);
    }
}
