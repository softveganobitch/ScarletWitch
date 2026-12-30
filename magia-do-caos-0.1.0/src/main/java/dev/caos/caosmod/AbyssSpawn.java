package dev.caos.caosmod;

import java.util.UUID;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Criatura do abismo invocada pela magia do caos. Nao e salva no mundo. */
public class AbyssSpawn extends PathfinderMob {
    UUID owner;
    long until; // diferente de 0: enviado contra um alvo

    public AbyssSpawn(EntityType<? extends AbyssSpawn> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || tickCount % 10 != 0 || owner == null) return;
        Player master = level().getPlayerByUUID(owner);
        if (master == null) {
            discard();
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            target = master.getLastHurtMob() != null && master.getLastHurtMob().isAlive()
                    ? master.getLastHurtMob() : master.getLastHurtByMob();
            if (target == null || !target.isAlive()) {
                target = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(16),
                        m -> m instanceof Enemy && m.isAlive()).stream().findFirst().orElse(null);
            }
            if (target != master && !(target instanceof AbyssSpawn)) setTarget(target);
        }
        if (getTarget() == null && distanceTo(master) > 6) getNavigation().moveTo(master, 1.2);
        if (distanceTo(master) > 32) teleportTo(master.getX(), master.getY(), master.getZ());
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
