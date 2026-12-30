package dev.caos.caosmod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.caos.caosmod.FxState;
import dev.caos.caosmod.client.Glow;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Braco vermelho brilhante em primeira pessoa. */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "renderHand", at = @At("TAIL"), require = 0)
    private void caos$glow(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                           ModelPart arm, ModelPart sleeve, CallbackInfo ci) {
        FxState.Caster caster = FxState.CASTERS.get(player.getId());
        if (caster == null || caster.pose == FxState.NONE) return;
        Glow.wrap(pose, buffers, player.getSkin().texture(), player.tickCount,
                (stack, consumer, color) -> arm.render(stack, consumer, Glow.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color));
    }
}
