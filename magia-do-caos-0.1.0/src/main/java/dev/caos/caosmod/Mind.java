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
        } else if (d.power == 5) {
            if (!Powers.spend(p, d, 25)) return;
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160));
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
            if (target instanceof Mob mob) mob.setTarget(null);
            Progression.addXp(p, 8);
        } else {
            if (!(target instanceof Mob mob) || !(target instanceof Enemy)) {
                p.displayClientMessage(Component.translatable("caosmod.so_hostis"), true);
                return;
            }
            if (!Powers.spend(p, d, 40)) return;
            CONTROLLED.put(p.getUUID(), new Control(mob, p.level().getGameTime() + 400));
            mob.setTarget(null);
            Progression.addXp(p, 12);
        }
        p.serverLevel().sendParticles(Powers.RED, target.getX(), target.getEyeY() + 0.3, target.getZ(),
                25, 0.25, 0.15, 0.25, 0);
    }

    static void tick(ServerPlayer p) {
        Control c = CONTROLLED.get(p.getUUID());
        if (c == null) return;
        Mob mob = c.mob();
        long time = p.level().getGameTime();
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
