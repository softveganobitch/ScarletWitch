package dev.caos.caosmod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.FxState;
import dev.caos.caosmod.mixin.ModelPartAccessor;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Desintegrar, despedacar e implodir usando o proprio modelo da criatura. */
@EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT)
public class Shatter {
    private static final int DUST = 0, TEAR = 1, IMPLODE = 2;
    private static final Vec3 WIND = new Vec3(1, 0, 0.45).normalize();

    private static class Tile {
        final Vec3[] corners = new Vec3[4];
        Vec3 center;
        int red, green, blue;
        float release, seed;
    }

    private static class Effect {
        int type, age, victim, caster, releasedAt = -1;
        float height, yaw;
        double distance, floor;
        Vec3 pos, previous;
        LivingEntity entity;
        EntityModel<LivingEntity> model;
        ResourceLocation texture;
        List<ModelPart> parts;
        Limbs.Limb limb;
        List<Tile> tiles;
    }

    private static final List<Effect> EFFECTS = new ArrayList<>();

    // ---------- criacao ----------
    @SuppressWarnings("unchecked")
    private static void create(Minecraft mc, FxState.Break request) {
        if (request.type == 3) { // soltou R: os pedacos caem
            for (Effect e : EFFECTS) {
                if (e.victim == request.victimId && e.type == TEAR && e.releasedAt < 0) {
                    e.releasedAt = e.age;
                    Vec3 from = e.pos.add(0, e.height / 2 + 0.5, 0); // chao de verdade embaixo de onde soltou
                    e.floor = mc.level.clip(new ClipContext(from, from.add(0, -64, 0), ClipContext.Block.COLLIDER,
                            ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getLocation().y;
                }
            }
            return;
        }
        if (!(request.victim instanceof LivingEntity living)) return;
        Object found = mc.getEntityRenderDispatcher().getRenderer(living);
        if (!(found instanceof LivingEntityRenderer<?, ?> renderer)) return;
        Effect e = new Effect();
        e.type = request.type;
        e.victim = request.victimId;
        e.caster = request.casterId;
        e.entity = living;
        e.pos = e.previous = living.position();
        e.yaw = living.yBodyRot;
        e.height = living.getBbHeight();
        e.model = (EntityModel<LivingEntity>) (Object) renderer.getModel();
        e.texture = ((net.minecraft.client.renderer.entity.EntityRenderer<LivingEntity>) (Object) renderer)
                .getTextureLocation(living);
        var ground = mc.level.clip(new ClipContext(e.pos.add(0, 0.5, 0), e.pos.add(0, -64, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, living));
        e.floor = ground.getLocation().y;
        pose(e);
        if (request.type == 4) { // um unico membro caindo
            e.limb = Limbs.slot(e.model, request.casterId);
            if (e.limb == null) return;
            e.releasedAt = 0;
        }
        if (e.type == DUST) e.tiles = tiles(mc, e);
        if (e.type == TEAR) {
            e.parts = parts(e.model);
            var caster = mc.level.getEntity(e.caster);
            e.distance = caster == null ? 4 : Math.max(3, caster.getEyePosition().distanceTo(e.pos.add(0, e.height / 2, 0)));
        }
        EFFECTS.add(e);
    }

    private static void pose(Effect e) {
        e.model.young = false;
        e.model.attackTime = 0;
        e.model.riding = false;
        e.model.prepareMobModel(e.entity, 0, 0, 0);
        e.model.setupAnim(e.entity, 0, 0, e.entity.tickCount, 0, 0);
    }

    /** Leva do espaco do modelo para o mundo (relativo aos pes). */
    private static void orient(PoseStack stack, Effect e) {
        stack.mulPose(Axis.YP.rotationDegrees(180 - e.yaw));
        float scale = e.entity instanceof Slime slime ? slime.getSize() : e.entity.isBaby() ? 0.5F : 1F;
        stack.scale(-scale, -scale, scale);
        stack.translate(0, -1.501F, 0);
    }

    // ---------- quadradinhos da desintegracao ----------
    private static class Capture implements VertexConsumer {
        final List<float[]> vertices = new ArrayList<>();

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light,
                              float nx, float ny, float nz) {
            vertices.add(new float[] {x, y, z, u, v, ny});
        }

        @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    }

    private static Vec3 bilinear(float[][] q, double s, double t) {
        Vec3 a = new Vec3(q[0][0], q[0][1], q[0][2]).lerp(new Vec3(q[1][0], q[1][1], q[1][2]), s);
        Vec3 b = new Vec3(q[3][0], q[3][1], q[3][2]).lerp(new Vec3(q[2][0], q[2][1], q[2][2]), s);
        return a.lerp(b, t);
    }

    private static List<Tile> tiles(Minecraft mc, Effect e) {
        Capture capture = new Capture();
        PoseStack stack = new PoseStack();
        orient(stack, e);
        e.model.renderToBuffer(stack, capture, Glow.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);

        NativeImage image = null;
        try (InputStream in = mc.getResourceManager().open(e.texture)) {
            image = NativeImage.read(in);
        } catch (Exception ignored) { // skins de jogadores nao estao nos recursos
        }
        Random random = new Random(e.victim);
        List<Tile> tiles = new ArrayList<>();
        for (int i = 0; i + 3 < capture.vertices.size() && tiles.size() < 6000; i += 4) {
            float[][] q = {capture.vertices.get(i), capture.vertices.get(i + 1),
                    capture.vertices.get(i + 2), capture.vertices.get(i + 3)};
            int columns = (int) Math.max(1, Math.min(16, Math.round(bilinear(q, 0, 0).distanceTo(bilinear(q, 1, 0)) / 0.085)));
            int rows = (int) Math.max(1, Math.min(16, Math.round(bilinear(q, 0, 0).distanceTo(bilinear(q, 0, 1)) / 0.085)));
            for (int c = 0; c < columns; c++) {
                for (int r = 0; r < rows; r++) {
                    double s = (c + 0.5) / columns, t = (r + 0.5) / rows;
                    double u = (q[0][3] * (1 - s) + q[1][3] * s) * (1 - t) + (q[3][3] * (1 - s) + q[2][3] * s) * t;
                    double v = (q[0][4] * (1 - s) + q[1][4] * s) * (1 - t) + (q[3][4] * (1 - s) + q[2][4] * s) * t;
                    int red = 150, green = 110, blue = 105;
                    if (image != null) {
                        int px = Math.floorMod((int) (u * image.getWidth()), image.getWidth());
                        int py = Math.floorMod((int) (v * image.getHeight()), image.getHeight());
                        int abgr = image.getPixelRGBA(px, py);
                        if ((abgr >>> 24) < 128) continue;
                        red = abgr & 255;
                        green = (abgr >> 8) & 255;
                        blue = (abgr >> 16) & 255;
                    }
                    Tile tile = new Tile();
                    tile.corners[0] = bilinear(q, (double) c / columns, (double) r / rows);
                    tile.corners[1] = bilinear(q, (c + 1.0) / columns, (double) r / rows);
                    tile.corners[2] = bilinear(q, (c + 1.0) / columns, (r + 1.0) / rows);
                    tile.corners[3] = bilinear(q, (double) c / columns, (r + 1.0) / rows);
                    tile.center = bilinear(q, s, t);
                    double shade = 0.8 + 0.2 * Math.abs(q[0][5]);
                    tile.red = (int) (red * shade);
                    tile.green = (int) (green * shade);
                    tile.blue = (int) (blue * shade);
                    // quem esta a favor do vento se solta primeiro
                    double across = Math.max(0, Math.min(1, 0.5 - tile.center.dot(WIND) / Math.max(0.6, e.entity.getBbWidth() * 1.6)));
                    tile.release = (float) (across * 30 + random.nextDouble() * 7);
                    tile.seed = random.nextFloat() * 6.28F;
                    tiles.add(tile);
                }
            }
        }
        if (image != null) image.close();
        return tiles;
    }

    // ---------- pecas do corpo ----------
    private static List<ModelPart> parts(EntityModel<?> model) {
        List<ModelPart> found = new ArrayList<>();
        if (model instanceof HierarchicalModel<?> tree) {
            ModelPart root = tree.root();
            var children = ((ModelPartAccessor) (Object) root).caos$children();
            while (children.size() == 1) {
                root = children.values().iterator().next();
                children = ((ModelPartAccessor) (Object) root).caos$children();
            }
            found.addAll(children.isEmpty() ? List.of(root) : children.values());
            return found;
        }
        for (Class<?> type = model.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.getType() != ModelPart.class) continue;
                if (model instanceof PlayerModel<?> && (field.getName().equals("cloak") || field.getName().equals("ear"))) continue;
                try {
                    field.setAccessible(true);
                    ModelPart part = (ModelPart) field.get(model);
                    if (part != null && !found.contains(part)) found.add(part);
                } catch (Exception ignored) {
                }
            }
        }
        List<ModelPart> nested = new ArrayList<>();
        for (ModelPart part : found) nested.addAll(((ModelPartAccessor) (Object) part).caos$children().values());
        found.removeAll(nested);
        return found;
    }

    // ---------- tempo ----------
    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            EFFECTS.clear();
            FxState.BREAKS.clear();
            return;
        }
        FxState.Break request;
        while ((request = FxState.BREAKS.poll()) != null) create(mc, request);
        if (mc.isPaused()) return;
        EFFECTS.removeIf(e -> {
            e.age++;
            e.previous = e.pos;
            if (e.type == DUST) return e.age > 85;
            if (e.type == IMPLODE) return e.age > 32;
            if (e.releasedAt >= 0) return e.age - e.releasedAt > 1200; // ficam 1 minuto no chao
            if (mc.level.getEntity(e.caster) instanceof Player p && p.isAlive()) {
                Vec3 goal = p.getEyePosition().add(p.getLookAngle().scale(e.distance)).add(0, -e.height / 2, 0);
                e.pos = e.pos.lerp(goal, 0.2);
            } else {
                e.releasedAt = e.age;
            }
            return false;
        });
    }

    // ---------- desenho ----------
    @SubscribeEvent
    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || EFFECTS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack stack = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        for (Effect e : EFFECTS) {
            Vec3 at = e.previous.lerp(e.pos, pt);
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(at.add(0, e.height / 2, 0)));
            stack.pushPose();
            stack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            if (e.type == DUST) {
                float bright = 0.35F + 0.65F * mc.level.getMaxLocalRawBrightness(BlockPos.containing(at.add(0, 1, 0))) / 15F;
                dust(stack.last().pose(), buffers, e, e.age + pt, bright);
            } else if (e.limb != null) {
                limb(stack, buffers, e, e.age + pt, light);
            } else if (e.type == TEAR) {
                tear(stack, buffers, e, e.age + pt, at, light);
            } else {
                implode(stack, buffers, e, e.age + pt, light);
            }
            stack.popPose();
        }
        buffers.endBatch();
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Vec3 v, int red, int green, int blue, int alpha) {
        vc.addVertex(m, (float) v.x, (float) v.y, (float) v.z).setColor(red, green, blue, alpha);
    }

    private static void dust(Matrix4f m, MultiBufferSource buffers, Effect e, float age, float bright) {
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        for (Tile t : e.tiles) {
            double fly = Math.max(0, age - t.release);
            double size = Math.max(0, 1 - fly / 45);
            if (size <= 0) continue;
            Vec3 drift = WIND.scale(fly * 0.035 + fly * fly * 0.0009).add(
                    Math.sin(fly * 0.2 + t.seed) * fly * 0.009,
                    fly * 0.012 + Math.sin(t.seed * 3) * fly * 0.012,
                    Math.cos(fly * 0.17 + t.seed) * fly * 0.009);
            Vec3 center = t.center.add(drift);
            for (Vec3 corner : t.corners) {
                Vec3 v = center.add(corner.subtract(t.center).scale(size));
                vertex(vc, m, v, (int) (t.red * bright), (int) (t.green * bright), (int) (t.blue * bright), 255);
            }
        }
    }

    private static void tear(PoseStack stack, MultiBufferSource buffers, Effect e, float age, Vec3 at, int light) {
        pose(e);
        orient(stack, e);
        boolean falling = e.releasedAt >= 0;
        float since = falling ? age - e.releasedAt : 0;
        float split = Math.min(1, age / 14F);
        float shrink = since > 1180 ? Math.max(0.01F, 1 - (since - 1180) / 20F) : 1;
        double centerY = 1.501 - e.height / 2;
        double ground = 1.501 + at.y - e.floor - 0.2;
        Random random = new Random(e.victim);
        for (ModelPart part : e.parts) {
            double px = part.x / 16.0, py = part.y / 16.0, pz = part.z / 16.0;
            // pecas com o mesmo pivo (cabeca e chapeu) andam juntas
            random.setSeed(e.victim * 31L + Math.round(part.x * 7 + part.y * 131 + part.z * 1777));
            Vec3 away = new Vec3(px, py - centerY, pz);
            if (away.lengthSqr() < 0.02) away = new Vec3(random.nextDouble() - 0.5, -0.6, random.nextDouble() - 0.5);
            away = away.normalize().scale((0.55 + random.nextDouble() * 0.5) * split * Math.max(1, e.height / 2));
            double bob = falling ? 0 : Math.sin(age * 0.09 + random.nextDouble() * 6) * 0.09 * split;
            double y = py + away.y + bob + (falling ? since * since * 0.02 : 0);
            boolean landed = falling && y >= ground;
            if (landed) y = ground;
            float turn = landed ? 90 : (age * (1.2F + random.nextFloat() * 2) * split) % 360;

            stack.pushPose();
            stack.translate(px + away.x, y, pz + away.z);
            stack.mulPose(Axis.XP.rotationDegrees(turn * (random.nextBoolean() ? 1 : -1)));
            stack.mulPose(Axis.ZP.rotationDegrees(turn * 0.6F));
            stack.scale(shrink, shrink, shrink);
            stack.translate(-px, -py, -pz);
            part.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(e.texture)), light, OverlayTexture.NO_OVERLAY);
            if (!falling) {
                Glow.wrap(stack, buffers, e.texture, age, (s, vc, color) ->
                        part.render(s, vc, Glow.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color));
            }
            stack.popPose();
        }
    }

    private static void limb(PoseStack stack, MultiBufferSource buffers, Effect e, float age, int light) {
        pose(e);
        ModelPart first = e.limb.parts().get(0);
        double height = 1.501;
        for (ModelPart parent : e.limb.chain()) height -= parent.y / 16.0;
        height -= first.y / 16.0;
        double fall = Math.min(age * age * 0.02, Math.max(0, height + e.pos.y - e.floor - 0.15));
        double slide = Math.min(age, 12) * 0.06 * (e.limb.name().contains("right") ? 1 : -1);
        double side = Math.toRadians(e.yaw);
        stack.translate(-Math.cos(side) * slide, -fall, -Math.sin(side) * slide);
        orient(stack, e);
        for (ModelPart parent : e.limb.chain()) parent.translateAndRotate(stack);
        stack.translate(first.x / 16.0, first.y / 16.0, first.z / 16.0);
        stack.mulPose(Axis.XP.rotationDegrees(Math.min(90, age * 9)));
        stack.translate(-first.x / 16.0, -first.y / 16.0, -first.z / 16.0);
        for (ModelPart part : e.limb.parts()) {
            boolean visible = part.visible;
            part.visible = true;
            part.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(e.texture)), light, OverlayTexture.NO_OVERLAY);
            part.visible = visible;
        }
    }

    private static void implode(PoseStack stack, MultiBufferSource buffers, Effect e, float age, int light) {
        double middle = e.height / 2;
        if (age < 14) {
            float t = age / 14F;
            float size = Math.max(0.02F, 1 - t * t * t);
            pose(e);
            stack.translate(0, middle, 0);
            stack.mulPose(Axis.YP.rotationDegrees(t * t * 540));
            stack.scale(size, size, size);
            stack.translate(0, -middle, 0);
            orient(stack, e);
            e.model.renderToBuffer(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(e.texture)), light,
                    OverlayTexture.NO_OVERLAY, -1);
            Glow.wrap(stack, buffers, e.texture, age * 3, (s, vc, color) ->
                    e.model.renderToBuffer(s, vc, Glow.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color));
            return;
        }
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = stack.last().pose();
        Random random = new Random(e.victim);
        double t = age - 14;
        for (int i = 0; i < 140; i++) {
            Vec3 dir = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            double reach = (0.4 + random.nextDouble() * 1.4) * (1 - Math.exp(-t / 5.0));
            Vec3 p = dir.scale(reach).add(0, middle - t * t * 0.001, 0);
            double s = 0.045 * Math.max(0, 1 - t / 18.0);
            Vec3[] face = {p.add(-s, -s, 0), p.add(s, -s, 0), p.add(s, s, 0), p.add(-s, s, 0)};
            for (Vec3 v : face) vertex(vc, m, v, 255, 40, 100, 220);
            for (int k = 3; k >= 0; k--) vertex(vc, m, face[k], 255, 40, 100, 220);
        }
    }
}
