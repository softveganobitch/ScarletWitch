package dev.caos.caosmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.caos.caosmod.AbyssSpawn;
import dev.caos.caosmod.CaosMod;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class AbyssRenderer extends MobRenderer<AbyssSpawn, AbyssRenderer.Model> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "abyss"), "main");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "textures/entity/abyss.png");

    public AbyssRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(LAYER)), 0.9F);
    }

    @Override
    public ResourceLocation getTextureLocation(AbyssSpawn entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(AbyssSpawn entity, PoseStack pose, float partialTick) {
        pose.scale(1.3F, 1.3F, 1.3F);
        pose.translate(0, -0.34F, 0); // mantem os tentaculos no chao
    }

    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-7, -6, -7, 14, 12, 14), PartPose.offset(0, 6, 0));
        body.addOrReplaceChild("eye", CubeListBuilder.create().texOffs(0, 30).addBox(-4, -4, -8, 8, 8, 1)
                .texOffs(20, 30).addBox(-1, -3, -8.5F, 2, 6, 1), PartPose.ZERO);
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6 + 0.5F;
            PartDefinition upper = root.addOrReplaceChild("t" + i,
                    CubeListBuilder.create().texOffs(40, 30).addBox(-1.5F, 0, -1.5F, 3, 8, 3),
                    PartPose.offset(Mth.cos(a) * 5, 11, Mth.sin(a) * 5));
            upper.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(52, 30).addBox(-1, 0, -1, 2, 8, 2),
                    PartPose.offset(0, 7, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static class Model extends HierarchicalModel<AbyssSpawn> {
        private final ModelPart root;

        Model(ModelPart root) {
            this.root = root;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(AbyssSpawn e, float swing, float amount, float age, float yaw, float pitch) {
            root.getChild("body").y = 6 + Mth.sin(age * 0.12F);
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6 + 0.5F;
                float wave = Mth.sin(age * 0.18F + i) * 0.3F + Mth.sin(swing * 0.8F + i) * amount * 0.5F;
                ModelPart t = root.getChild("t" + i);
                t.xRot = Mth.sin(a) * (0.6F + wave);
                t.zRot = -Mth.cos(a) * (0.6F + wave);
                t.getChild("tip").xRot = -Mth.sin(a) * (0.5F - wave);
                t.getChild("tip").zRot = Mth.cos(a) * (0.5F - wave);
            }
        }
    }
}
