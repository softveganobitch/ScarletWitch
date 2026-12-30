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
    @Shadow @Final public ModelPart hat;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void caos$pose(T entity, float swing, float amount, float age, float yaw, float pitch, CallbackInfo ci) {
        if (!(entity instanceof Player)) return;
        FxState.Caster c = FxState.CASTERS.get(entity.getId());
        if (c == null || (c.pose == FxState.NONE && !c.flying)) return;
        float wave = Mth.sin(age * 0.15F) * 0.08F;
        float aim = -Mth.HALF_PI + head.xRot;
        if (c.flying) {
            // corpo deitado (girado no render): um braco a frente, outro junto ao corpo
            head.xRot = -1.2F;
            hat.copyFrom(head);
            caos$arm(rightArm, -Mth.PI + 0.1F, 0, 0.05F);
            caos$arm(leftArm, 0.15F, 0, -0.15F);
            rightLeg.xRot = 0.05F + wave * 0.5F;
            leftLeg.xRot = 0.15F - wave * 0.5F;
            return;
        }
        switch (c.pose) {
            case FxState.CHARGE -> {
                caos$arm(rightArm, -1.1F, -0.55F, 0.35F + wave);
                caos$arm(leftArm, -1.1F, 0.55F, -0.35F - wave);
            }
            case FxState.CAST -> {
                caos$arm(rightArm, aim, head.yRot, 0);
                caos$arm(leftArm, -0.5F, 0.2F, -0.7F);
            }
            case FxState.SHIELD -> {
                caos$arm(rightArm, aim + 0.25F, -0.45F, wave);
                caos$arm(leftArm, aim + 0.25F, 0.45F, -wave);
            }
            case FxState.FLOAT -> {
                caos$arm(rightArm, -0.2F + wave, 0, 0.75F + wave);
                caos$arm(leftArm, -0.2F - wave, 0, -0.75F - wave);
                rightLeg.xRot = 0.1F + wave;
                leftLeg.xRot = 0.35F - wave;
            }
            case FxState.HOLD -> {
                caos$arm(rightArm, aim + wave, head.yRot - 0.1F, wave);
                caos$arm(leftArm, -1.0F - wave, 0.4F, -0.5F);
            }
            case FxState.BEAM -> { // duas maos empurrando o feixe
                caos$arm(rightArm, aim, head.yRot - 0.3F, wave * 0.3F);
                caos$arm(leftArm, aim, head.yRot + 0.3F, -wave * 0.3F);
            }
            case FxState.BIRTH -> { // bracos abertos, cabeca para tras
                caos$arm(rightArm, -0.6F, 0, 1.7F + wave);
                caos$arm(leftArm, -0.6F, 0, -1.7F - wave);
                head.xRot = -0.7F;
                hat.copyFrom(head);
            }
            case FxState.RITUAL -> { // maos erguidas ao lado da cabeca
                caos$arm(rightArm, -2.3F + wave, -0.2F, 0.55F + wave);
                caos$arm(leftArm, -2.3F - wave, 0.2F, -0.55F - wave);
                head.xRot = -0.35F;
                hat.copyFrom(head);
            }
            case FxState.GRIP -> { // uma mao estendida fechando sobre o alvo
                caos$arm(rightArm, aim + Mth.sin(age * 0.9F) * 0.04F, head.yRot, 0.1F);
                caos$arm(leftArm, -0.35F, 0.1F, -0.55F - wave);
            }
            default -> { // dreamwalking: pernas cruzadas, maos sobre os joelhos
                caos$arm(rightArm, -0.65F + wave * 0.3F, 0.15F, 0.3F);
                caos$arm(leftArm, -0.65F - wave * 0.3F, -0.15F, -0.3F);
                rightLeg.xRot = -1.45F;
                rightLeg.yRot = -0.55F;
                leftLeg.xRot = -1.35F;
                leftLeg.yRot = 0.55F;
                head.xRot = 0.15F;
                head.yRot = 0;
                hat.copyFrom(head);
            }
        }
    }

    private static void caos$arm(ModelPart arm, float x, float y, float z) {
        arm.xRot = x;
        arm.yRot = y;
        arm.zRot = z;
    }
}
