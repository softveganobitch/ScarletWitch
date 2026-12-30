package dev.caos.caosmod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.caos.caosmod.client.Glow;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Envolve em energia a criatura presa pela telecinese. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Shadow protected M model;

    @org.spongepowered.asm.mixin.Unique
    private final java.util.List<net.minecraft.client.model.geom.ModelPart> caos$hidden = new java.util.ArrayList<>();

    /** Esconde os membros arrancados logo depois da animacao. */
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V",
                    shift = At.Shift.AFTER), require = 0)
    private void caos$hide(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
                           int light, CallbackInfo ci) {
        int missing = dev.caos.caosmod.FxState.SEVERED.getOrDefault(entity.getId(), 0);
        if (missing <= 0) return;
        for (int i = 0; i < 4; i++) {
            if ((missing & (1 << i)) == 0) continue;
            var limb = dev.caos.caosmod.client.Limbs.slot(model, i);
            if (limb == null) continue;
            for (var part : limb.parts()) {
                if (part.visible) {
                    part.visible = false;
                    caos$hidden.add(part);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"), require = 0)
    private void caos$glow(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
                           int light, CallbackInfo ci) {
        if (Glow.isHeld(entity.getId())) caos$energy(entity, partialTick, pose, buffers);
        caos$hidden.forEach(part -> part.visible = true); // o modelo e compartilhado: devolve
        caos$hidden.clear();
    }

    @SuppressWarnings("unchecked")
    @org.spongepowered.asm.mixin.Unique
    private void caos$energy(T entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        var texture = ((EntityRenderer<T>) (Object) this).getTextureLocation(entity);
        Glow.wrap(pose, buffers, texture, entity.tickCount + partialTick,
                (stack, consumer, color) -> model.renderToBuffer(stack, consumer, Glow.FULL_BRIGHT,
                        net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, color));
    }
}
