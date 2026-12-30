package dev.caos.caosmod.mixin;

import dev.caos.caosmod.FxState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses do personagem ao usar os poderes. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void caos$pose(T entity, float swing, float amount, float age, float yaw, float pitch, CallbackInfo ci) {
        if (!(entity instanceof Player)) return;
        FxState.Caster c = FxState.CASTERS.get(entity.getId());
        if (c == null || c.pose == FxState.NONE) return;
        float wave = Mth.sin(age * 0.15F) * 0.08F;
        float aim = -Mth.HALF_PI + head.xRot;
        switch (c.pose) {
            case FxState.CHARGE -> {
                caos$arm(rightArm, aim + 0.2F, head.yRot - 0.35F, wave);
                caos$arm(leftArm, -0.9F, 0.6F, -0.3F - wave);
            }
            case FxState.CAST -> {
                caos$arm(rightArm, aim, head.yRot, 0);
                caos$arm(leftArm, 0.5F, 0, -0.35F);
            }
            case FxState.SHIELD -> {
                caos$arm(rightArm, aim + 0.25F, -0.45F, wave);
                caos$arm(leftArm, aim + 0.25F, 0.45F, -wave);
            }
            case FxState.FLOAT -> {
                caos$arm(rightArm, -0.2F + wave, 0, 0.55F + wave);
                caos$arm(leftArm, -0.2F - wave, 0, -0.55F - wave);
                rightLeg.xRot = 0.1F + wave;
                leftLeg.xRot = 0.35F - wave;
            }
            case FxState.HOLD -> {
                caos$arm(rightArm, aim, head.yRot - 0.1F, wave);
                caos$arm(leftArm, -0.8F + wave, 0.3F, -0.4F);
            }
            default -> {
                caos$arm(rightArm, -2.3F, -0.5F, -0.2F + wave);
                caos$arm(leftArm, -2.3F, 0.5F, 0.2F - wave);
            }
        }
    }

    private static void caos$arm(ModelPart arm, float x, float y, float z) {
        arm.xRot = x;
        arm.yRot = y;
        arm.zRot = z;
    }
}
