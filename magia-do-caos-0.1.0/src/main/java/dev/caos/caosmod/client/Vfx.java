package dev.caos.caosmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.FxState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT)
public class Vfx {
    private static ParticleOptions dust(float size) {
        return new DustColorTransitionOptions(new Vector3f(1F, 0.08F, 0.15F), new Vector3f(0.25F, 0F, 0.02F), size);
    }

    private static Vec3 sideOf(Vec3 dir) {
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        return side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
    }

    /** Posicao aproximada da mao: side 1 = direita, -1 = esquerda. */
    private static Vec3 hand(Player p, FxState.Caster c, int side, float pt) {
        boolean first = p == Minecraft.getInstance().player
                && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        Vec3 look = p.getViewVector(pt);
        Vec3 right = sideOf(look);
        if (first) {
            Vec3 up = right.cross(look);
            return p.getEyePosition(pt).add(look.scale(0.7)).add(right.scale(0.38 * side)).add(up.scale(-0.3));
        }
        Vec3 body = sideOf(Vec3.directionFromRotation(0, p.yBodyRot));
        Vec3 shoulder = p.getPosition(pt).add(0, 1.35, 0).add(body.scale(0.36 * side));
        if (c.pose == FxState.DREAM) return shoulder.add(0, 0.4, 0);
        if (c.pose == FxState.NONE || c.pose == FxState.FLOAT) return shoulder.add(body.scale(0.2 * side)).add(0, -0.55, 0);
        return shoulder.add(look.scale(0.65));
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            FxState.CASTERS.clear();
            FxState.BEAMS.clear();
            return;
        }
        if (mc.isPaused()) return;
        FxState.BEAMS.forEach(b -> {
            if (b.age == 0) burst(mc, new Vec3(b.to[0], b.to[1], b.to[2]), b.power);
            if (++b.age > 8) FxState.BEAMS.remove(b);
        });
        long time = mc.level.getGameTime();
        FxState.CASTERS.forEach((id, c) -> {
            if (--c.ttl <= 0) {
                FxState.CASTERS.remove(id);
                return;
            }
            if (c.shieldHit > 0) c.shieldHit--;
            c.chargeTicks = c.pose == FxState.CHARGE ? Math.min(30, c.chargeTicks + 1) : 0;
            if (!(mc.level.getEntity(id) instanceof Player p)) return;
            boolean active = c.pose != FxState.NONE;
            if (!active && c.corruption <= 30) return;

            // fiapos girando em volta das maos
            float radius = 0.09F + c.chargeTicks * 0.005F;
            for (int side = -1; side <= 1; side += 2) {
                Vec3 h = hand(p, c, side, 1F);
                int strands = active ? 3 : 1;
                for (int i = 0; i < strands; i++) {
                    double a = time * 0.55 * side + i * Math.PI * 2 / strands;
                    Vec3 v = h.add(Math.cos(a) * radius, Math.sin(a * 0.7) * radius, Math.sin(a) * radius);
                    mc.level.addParticle(dust(0.25F + c.corruption * 0.002F), v.x, v.y, v.z, 0, 0.01, 0);
                }
            }
            // olhos brilhando (so visivel por fora)
            boolean first = p == mc.player && mc.options.getCameraType().isFirstPerson();
            if (!first && (active || c.corruption > 60)) {
                Vec3 look = p.getViewVector(1F);
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 eye = p.getEyePosition().add(look.scale(0.29)).add(sideOf(look).scale(0.11 * side));
                    mc.level.addParticle(dust(0.2F), eye.x, eye.y, eye.z, 0, 0, 0);
                }
            }
        });
    }

    private static void burst(Minecraft mc, Vec3 at, float power) {
        var random = mc.level.random;
        for (int i = 0; i < 25 + (int) (50 * power); i++) {
            Vec3 d = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())
                    .normalize().scale(random.nextDouble() * (0.4 + power));
            mc.level.addParticle(dust(0.8F), at.x + d.x, at.y + d.y, at.z + d.z, d.x, d.y, d.z);
        }
    }

    // ---------- desenho das energias ----------
    private static void quad(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int alpha) {
        Vec3[] order = {a, b, c, d, d, c, b, a}; // os dois lados
        for (Vec3 v : order) {
            vc.addVertex(m, (float) v.x, (float) v.y, (float) v.z).setColor(235, 20, 45, alpha);
        }
    }

    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 from, Vec3 to, double twist,
                               double width, double phase, int alpha) {
        Vec3 line = to.subtract(from);
        if (line.lengthSqr() < 0.01) return;
        Vec3 u = sideOf(line.normalize());
        Vec3 v = u.cross(line.normalize());
        int steps = (int) Math.min(80, Math.max(8, line.length() * 5));
        Vec3 last = from;
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            double a = phase + t * line.length() * 2.2;
            double r = twist * Math.sin(Math.PI * t);
            Vec3 next = from.add(line.scale(t)).add(u.scale(Math.cos(a) * r)).add(v.scale(Math.sin(a) * r));
            quad(vc, m, last.add(u.scale(width)), next.add(u.scale(width)),
                    next.subtract(u.scale(width)), last.subtract(u.scale(width)), alpha);
            quad(vc, m, last.add(v.scale(width)), next.add(v.scale(width)),
                    next.subtract(v.scale(width)), last.subtract(v.scale(width)), alpha);
            last = next;
        }
    }

    private static void ring(VertexConsumer vc, Matrix4f m, Vec3 center, Vec3 u, Vec3 v,
                             double inner, double outer, int sides, double spin, int alpha) {
        for (int i = 0; i < sides; i++) {
            double a = spin + i * Math.PI * 2 / sides, b = spin + (i + 1) * Math.PI * 2 / sides;
            Vec3 da = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
            Vec3 db = u.scale(Math.cos(b)).add(v.scale(Math.sin(b)));
            quad(vc, m, center.add(da.scale(inner)), center.add(da.scale(outer)),
                    center.add(db.scale(outer)), center.add(db.scale(inner)), alpha);
        }
    }

    @SubscribeEvent
    static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || (FxState.CASTERS.isEmpty() && FxState.BEAMS.isEmpty())) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = mc.level.getGameTime() + pt;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = pose.last().pose();
        var buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());

        for (FxState.Beam b : FxState.BEAMS) {
            Vec3 from = new Vec3(b.from[0], b.from[1], b.from[2]);
            Vec3 to = new Vec3(b.to[0], b.to[1], b.to[2]);
            int alpha = Math.max(0, (int) (220 * (1 - (b.age + pt) / 9)));
            ribbon(vc, m, from, to, 0, 0.05 + 0.06 * b.power, 0, alpha);
            for (int i = 0; i < 3; i++) {
                ribbon(vc, m, from, to, 0.18 + 0.25 * b.power, 0.02, time * 0.9 + i * 2.1, alpha);
            }
        }

        FxState.CASTERS.forEach((id, c) -> {
            if (!(mc.level.getEntity(id) instanceof Player p)) return;
            if (c.pose == FxState.SHIELD) {
                Vec3 look = p.getViewVector(pt);
                Vec3 u = sideOf(look), v = u.cross(look);
                Vec3 center = p.getEyePosition(pt).add(look.scale(1.25)).add(0, -0.35, 0);
                double pulse = c.shieldHit > 0 ? Math.sin(c.shieldHit * 1.3) * 0.12 : Math.sin(time * 0.2) * 0.02;
                int flash = c.shieldHit > 0 ? 60 : 0;
                ring(vc, m, center, u, v, 0, 1.05 + pulse, 6, 0, 30 + flash);
                ring(vc, m, center, u, v, 1.0 + pulse, 1.08 + pulse, 6, 0, 160 + flash);
                ring(vc, m, center, u, v, 0.66 + pulse, 0.69 + pulse, 6, time * 0.04, 110 + flash);
                ring(vc, m, center, u, v, 0.32 - pulse, 0.35 - pulse, 6, -time * 0.07, 110 + flash);
                if (c.shieldHit > 0) {
                    double r = (10 - c.shieldHit) * 0.11;
                    ring(vc, m, center, u, v, r, r + 0.06, 24, 0, c.shieldHit * 20);
                }
            } else if (c.pose == FxState.HOLD) {
                Entity target = mc.level.getEntity(c.target);
                if (target == null) return;
                Vec3 mid = target.getPosition(pt).add(0, target.getBbHeight() / 2, 0);
                Vec3 from = hand(p, c, 1, pt);
                for (int i = 0; i < 3; i++) {
                    ribbon(vc, m, from, mid, 0.16, 0.012, time * 0.5 + i * 2.1, 170);
                }
                double radius = Math.max(target.getBbWidth(), target.getBbHeight()) * 0.65;
                for (int i = 0; i < 3; i++) { // aura
                    double a = time * 0.12 + i * Math.PI / 3;
                    Vec3 u = new Vec3(Math.cos(a), 0, Math.sin(a));
                    Vec3 v = new Vec3(0, Math.cos(a * 0.5), Math.sin(a * 0.5));
                    ring(vc, m, mid, u, v.normalize(), radius, radius + 0.035, 24, time * 0.1, 130);
                }
            }
        });
        buffers.endBatch(RenderType.lightning());
        pose.popPose();
    }

    /** Animacao em primeira pessoa: a mao avanca ao conjurar. */
    @SubscribeEvent
    static void firstPerson(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getHand() != InteractionHand.MAIN_HAND || mc.player == null) return;
        FxState.Caster c = FxState.CASTERS.get(mc.player.getId());
        if (c == null) return;
        if (c.pose == FxState.CAST) e.getPoseStack().translate(-0.15, 0.12, -0.25);
        else if (c.pose == FxState.CHARGE) e.getPoseStack().translate(-0.1, 0.08 + Math.sin(c.chargeTicks) * 0.006, 0.05);
        else if (c.pose == FxState.HOLD || c.pose == FxState.SHIELD) e.getPoseStack().translate(-0.18, 0.1, -0.12);
    }
}
