package dev.caos.caosmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.FxState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Ilusoes: so existem na tela, nao tem colisao nem dano. */
@EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT)
public class Illusions {
    private static class Fake {
        LivingEntity body;
        Vec3 offset;
    }

    private static class Scene {
        int owner, type, age;
        Vec3 at;
        final List<Fake> actors = new ArrayList<>();
        final List<BlockPos> positions = new ArrayList<>();
        final List<BlockState> blocks = new ArrayList<>();

        void block(int x, int y, int z, BlockState state) {
            positions.add(BlockPos.containing(at).offset(x, y, z));
            blocks.add(state);
        }
    }

    private static final List<Scene> SCENES = new ArrayList<>();

    private static void actor(Scene s, LivingEntity body, double x, double z) {
        if (body == null) return;
        Fake f = new Fake();
        f.body = body;
        f.offset = new Vec3(x, 0, z);
        body.setPos(s.at.add(f.offset));
        s.actors.add(f);
    }

    private static Scene create(Minecraft mc, FxState.Request r) {
        Scene s = new Scene();
        s.owner = r.owner;
        s.type = r.type;
        s.at = new Vec3(r.x, r.y, r.z);
        if (s.type == 0 && mc.level.getEntity(r.owner) instanceof AbstractClientPlayer owner) { // clones
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2;
                actor(s, new RemotePlayer(mc.level, owner.getGameProfile()), Math.cos(a) * 2.5, Math.sin(a) * 2.5);
            }
        } else if (s.type == 1) { // arvore
            BlockState log = Blocks.OAK_LOG.defaultBlockState(), leaves = Blocks.OAK_LEAVES.defaultBlockState();
            for (int y = 0; y < 5; y++) s.block(0, y, 0, log);
            for (int x = -2; x <= 2; x++) {
                for (int y = 3; y <= 6; y++) {
                    for (int z = -2; z <= 2; z++) {
                        if (x * x + z * z + (y - 4) * (y - 4) <= 6 && (x != 0 || z != 0 || y > 4)) s.block(x, y, z, leaves);
                    }
                }
            }
        } else if (s.type == 2) { // conversa de aldeoes
            actor(s, EntityType.VILLAGER.create(mc.level), -0.9, 0);
            actor(s, EntityType.VILLAGER.create(mc.level), 0.9, 0);
            actor(s, EntityType.VILLAGER.create(mc.level), 0, 1.2);
        } else if (s.type == 3) { // horda
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3;
                actor(s, EntityType.ZOMBIE.create(mc.level), Math.cos(a) * 3, Math.sin(a) * 3);
            }
        } else if (s.type == 4) { // casa
            BlockState wall = Blocks.OAK_PLANKS.defaultBlockState(), corner = Blocks.OAK_LOG.defaultBlockState();
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                    for (int y = 0; y < 3 && edge; y++) {
                        if (x == 0 && z == -2 && y < 2) continue; // porta
                        boolean window = y == 1 && (x == 0 || z == 0);
                        s.block(x, y, z, window ? Blocks.GLASS.defaultBlockState()
                                : Math.abs(x) == 2 && Math.abs(z) == 2 ? corner : wall);
                    }
                    s.block(x, 3, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                    if (!edge) s.block(x, 4, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
            }
        }
        return s;
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SCENES.clear();
            FxState.REQUESTS.clear();
            return;
        }
        FxState.Request r;
        while ((r = FxState.REQUESTS.poll()) != null) {
            int owner = r.owner;
            if (r.type == 9) SCENES.removeIf(s -> s.owner == owner);
            else SCENES.add(create(mc, r));
        }
        if (mc.isPaused()) return;
        SCENES.removeIf(s -> ++s.age > 1200);
        for (Scene s : SCENES) {
            var master = mc.level.getEntity(s.owner);
            for (int i = 0; i < s.actors.size(); i++) {
                Fake f = s.actors.get(i);
                LivingEntity b = f.body;
                b.tickCount++;
                b.yHeadRotO = b.yHeadRot;
                b.yBodyRotO = b.yBodyRot;
                b.xRotO = b.getXRot();
                float yaw;
                if (s.type == 0 && master instanceof LivingEntity m) { // clones imitam o dono
                    yaw = m.yHeadRot;
                    b.setXRot(m.getXRot());
                    b.walkAnimation.update((float) Math.min(1, Math.hypot(m.getX() - m.xo, m.getZ() - m.zo) * 4), 0.4F);
                } else { // olham para o centro
                    yaw = (float) (Math.atan2(-f.offset.z, -f.offset.x) * 180 / Math.PI) - 90;
                    b.setXRot((float) Math.sin((s.age + i * 17) * 0.25) * 8);
                }
                b.setYRot(yaw);
                b.yBodyRot = yaw;
                b.yHeadRot = yaw;
            }
            if (s.type == 2 && s.age % 30 == 0) {
                mc.level.playLocalSound(s.at.x, s.at.y + 1, s.at.z,
                        s.age % 60 == 0 ? SoundEvents.VILLAGER_AMBIENT : SoundEvents.VILLAGER_TRADE,
                        SoundSource.NEUTRAL, 0.8F, 0.9F + mc.level.random.nextFloat() * 0.3F, false);
            }
        }
    }

    @SubscribeEvent
    static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || SCENES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = e.getCamera().getPosition();
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack pose = e.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        for (Scene s : SCENES) {
            for (Fake f : s.actors) {
                Vec3 p = f.body.position();
                mc.getEntityRenderDispatcher().render(f.body, p.x, p.y, p.z, f.body.getYRot(), pt, pose, buffers,
                        LevelRenderer.getLightColor(mc.level, BlockPos.containing(p).above()));
            }
            for (int i = 0; i < s.positions.size(); i++) {
                BlockPos pos = s.positions.get(i);
                pose.pushPose();
                pose.translate(pos.getX(), pos.getY(), pos.getZ());
                mc.getBlockRenderer().renderSingleBlock(s.blocks.get(i), pose, buffers,
                        LevelRenderer.getLightColor(mc.level, pos), OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
        buffers.endBatch();
        pose.popPose();
    }
}
