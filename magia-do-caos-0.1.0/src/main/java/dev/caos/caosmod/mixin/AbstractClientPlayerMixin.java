package dev.caos.caosmod.mixin;

import dev.caos.caosmod.FxState;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Metamorfose em outro jogador: usa a skin dele. */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void caos$skin(CallbackInfoReturnable<PlayerSkin> cir) {
        var look = FxState.SHAPES.get(((AbstractClientPlayer) (Object) this).getId());
        var connection = Minecraft.getInstance().getConnection();
        if (look == null || !look.contains("skin") || connection == null) return;
        var info = connection.getPlayerInfo(UUID.fromString(look.getString("skin")));
        if (info != null) cir.setReturnValue(info.getSkin());
    }
}
