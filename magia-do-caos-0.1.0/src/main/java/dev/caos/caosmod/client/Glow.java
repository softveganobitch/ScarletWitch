package dev.caos.caosmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.FxState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Camadas de energia rosa-avermelhada sobre um modelo. */
public class Glow {
    public static final int FULL_BRIGHT = 0xF000F0;
    private static final ResourceLocation VEINS =
            ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "textures/entity/veins.png");

    public interface Draw {
        void draw(PoseStack pose, VertexConsumer consumer, int color);
    }

    public static boolean isHeld(int id) {
        for (FxState.Caster c : FxState.CASTERS.values()) {
            if (c.pose == FxState.HOLD && c.target == id) return true;
        }
        return false;
    }

    public static void wrap(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, float time, Draw draw) {
        // 1. tinge o proprio modelo
        draw.draw(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(texture)), 0xA0FF1048);
        // 2. veias de energia correndo pela superficie
        draw.draw(pose, buffers.getBuffer(RenderType.energySwirl(VEINS, (time * 0.01F) % 1F, (time * 0.013F) % 1F)),
                0xFFFF3070);
        // 3. halo um pouco maior que o corpo
        pose.pushPose();
        pose.translate(0, 0.75, 0);
        pose.scale(1.09F, 1.06F, 1.09F);
        pose.translate(0, -0.75, 0);
        draw.draw(pose, buffers.getBuffer(RenderType.energySwirl(VEINS, (-time * 0.008F) % 1F, (time * 0.006F) % 1F)),
                0xFF90103C);
        pose.popPose();
    }
}
