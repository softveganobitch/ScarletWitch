package dev.caos.caosmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.FxState;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Tiara escarlate pontuda, presa na cabeca do jogador. */
public class Tiara extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "textures/entity/tiara.png");
    private final ModelPart root = build();

    public Tiara(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    /** Coordenadas da cabeca: y vai de -8 (topo) a 0 (queixo), frente em z = -4. */
    private static ModelPart build() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeListBuilder band = CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.7F, -7.4F, -4.7F, 9.4F, 1, 0.6F)   // testa
                .addBox(-4.7F, -7.4F, -4.1F, 0.6F, 1, 8.2F)   // lateral
                .addBox(4.1F, -7.4F, -4.1F, 0.6F, 1, 8.2F)
                .addBox(-1, -8.2F, -4.75F, 2, 0.8F, 0.6F)     // bico central
                .addBox(-0.5F, -9, -4.75F, 1, 0.8F, 0.6F)
                .addBox(-0.5F, -6.4F, -4.75F, 1, 0.8F, 0.6F);
        root.addOrReplaceChild("band", band, PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) { // duas pontas altas e duas abas no rosto
            String name = side < 0 ? "right" : "left";
            root.addOrReplaceChild(name + "_point", CubeListBuilder.create().texOffs(0, 0)
                            .addBox(-1.2F, -2, -0.3F, 2.4F, 2, 0.6F)
                            .addBox(-0.8F, -3.8F, -0.3F, 1.6F, 1.8F, 0.6F)
                            .addBox(-0.4F, -5.4F, -0.3F, 0.8F, 1.6F, 0.6F),
                    PartPose.offsetAndRotation(side * 3.3F, -7.2F, -4.4F, 0, 0, side * 0.22F));
            root.addOrReplaceChild(name + "_wing", CubeListBuilder.create().texOffs(0, 0)
                            .addBox(-0.4F, 0, -0.3F, 0.8F, 3.2F, 0.6F)
                            .addBox(-0.2F, 3.2F, -0.3F, 0.4F, 1.4F, 0.6F),
                    PartPose.offsetAndRotation(side * 4.4F, -6.6F, -4.4F, 0, 0, side * 0.12F));
        }
        return LayerDefinition.create(mesh, 32, 32).bakeRoot();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float swing, float amount, float partialTick, float age, float yaw, float pitch) {
        if (!FxState.TIARAS.contains(player.getId()) || player.isInvisible()) return;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static class Register {
        @SubscribeEvent
        static void layers(EntityRenderersEvent.AddLayers e) {
            for (var skin : e.getSkins()) {
                if (e.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new Tiara(renderer));
            }
        }
    }
}
