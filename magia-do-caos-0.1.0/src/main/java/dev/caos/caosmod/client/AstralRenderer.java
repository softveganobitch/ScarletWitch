package dev.caos.caosmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.caos.caosmod.AstralForm;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** O jogador sentado no ar: corpo em transe ou forma astral translucida com o livro. */
public class AstralRenderer extends EntityRenderer<AstralForm> {
    private final PlayerModel<LivingEntity> wide, slim;

    public AstralRenderer(EntityRendererProvider.Context context) {
        super(context);
        wide = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false);
        slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    private static PlayerSkin skin(AstralForm form) {
        UUID id = form.owner() == null ? form.getUUID() : form.owner();
        var connection = Minecraft.getInstance().getConnection();
        var info = connection == null ? null : connection.getPlayerInfo(id);
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
    }

    @Override
    public ResourceLocation getTextureLocation(AstralForm form) {
        return skin(form).texture();
    }

    @Override
    public void render(AstralForm form, float yaw, float partial, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        PlayerSkin skin = skin(form);
        PlayerModel<LivingEntity> model = skin.model() == PlayerSkin.Model.SLIM ? slim : wide;
        boolean study = form.mode() == AstralForm.STUDY;
        float age = form.tickCount + partial;
        float wave = Mth.sin(age * 0.07F);
        model.young = false;
        model.head.xRot = study ? 0.45F : 0.15F;
        model.head.yRot = study ? Mth.sin(age * 0.025F) * 0.12F : 0;
        model.body.xRot = 0;
        arm(model, study);
        model.rightLeg.xRot = -1.45F;
        model.rightLeg.yRot = -0.55F;
        model.leftLeg.xRot = -1.35F;
        model.leftLeg.yRot = 0.55F;
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);

        pose.pushPose();
        pose.translate(0, wave * 0.08, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - form.getYRot()));
        pose.scale(-0.94F, -0.94F, 0.94F);
        pose.translate(0, -1.501F, 0);
        int alpha = study ? 140 + (int) (25 * Mth.sin(age * 0.2F)) : 255;
        int color = alpha << 24 | (study ? 0xFFA8B4 : 0xFFFFFF);
        VertexConsumer vertices = buffers.getBuffer(RenderType.entityTranslucent(skin.texture()));
        model.renderToBuffer(pose, vertices, study ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY,
                color);
        pose.popPose();
        super.render(form, yaw, partial, pose, buffers, light);
    }

    private static void arm(PlayerModel<LivingEntity> model, boolean study) {
        model.rightArm.xRot = study ? -0.95F : -0.65F;
        model.rightArm.yRot = study ? -0.35F : 0.15F;
        model.rightArm.zRot = study ? 0 : 0.3F;
        model.leftArm.xRot = study ? -0.95F : -0.65F;
        model.leftArm.yRot = study ? 0.35F : -0.15F;
        model.leftArm.zRot = study ? 0 : -0.3F;
    }
}
