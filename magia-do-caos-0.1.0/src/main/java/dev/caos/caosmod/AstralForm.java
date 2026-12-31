package dev.caos.caosmod;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** O corpo que ficou para tras (BODY) ou a forma astral estudando (STUDY). */
public class AstralForm extends Entity {
    public static final int BODY = 0, STUDY = 1;
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(AstralForm.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(AstralForm.class, EntityDataSerializers.INT);

    public AstralForm(EntityType<? extends AstralForm> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    void setup(UUID owner, int mode) {
        entityData.set(OWNER, Optional.of(owner));
        entityData.set(MODE, mode);
    }

    public UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    public int mode() {
        return entityData.get(MODE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, Optional.empty());
        builder.define(MODE, BODY);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || owner() == null) return false;
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer p && p.getUUID().equals(owner())) return false;
        Grimoire.disturbed(owner());
        Dark.disturbed(owner());
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
