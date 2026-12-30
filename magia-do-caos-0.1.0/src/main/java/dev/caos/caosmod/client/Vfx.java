package dev.caos.caosmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.FxState;
import dev.caos.caosmod.Net;
import dev.caos.caosmod.Reality;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustColorTransitionOptions;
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

/** Efeitos da magia do caos: fumaca escarlate com nucleo claro. */
@EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT)
public class Vfx {
    private static VertexConsumer vc;
    private static Matrix4f m;

    private static Vec3 sideOf(Vec3 dir) {
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        return side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
    }

    private static Vec3 hand(Player p, FxState.Caster c, int side, float pt) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 look = p.getViewVector(pt);
        Vec3 right = sideOf(look);
        if (p == mc.player && mc.options.getCameraType().isFirstPerson()) {
            Vec3 up = right.cross(look);
            return p.getEyePosition(pt).add(look.scale(0.75)).add(right.scale(0.42 * side)).add(up.scale(-0.3));
        }
        Vec3 body = sideOf(Vec3.directionFromRotation(0, p.yBodyRot));
        Vec3 shoulder = p.getPosition(pt).add(0, 1.35, 0).add(body.scale(0.36 * side));
        if (c.flying) return p.getPosition(pt).add(0, 0.9, 0).add(look.scale(side > 0 ? 1.4 : -0.3));
        if (c.pose == FxState.DREAM) return shoulder.add(0, 0.4, 0);
        if (c.pose == FxState.NONE || c.pose == FxState.FLOAT) return shoulder.add(body.scale(0.3 * side)).add(0, -0.5, 0);
        return shoulder.add(look.scale(0.62));
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            FxState.CASTERS.clear();
            FxState.ORBS.clear();
            FxState.IMPACTS.clear();
            FxState.CLOUDS.clear();
            FxState.CROWNS.clear();
            FxState.runes = java.util.List.of();
            FxState.birthAt = null;
            return;
        }
        if (mc.isPaused()) return;
        for (FxState.Cloud cloud : FxState.CLOUDS) {
            if (++cloud.age > 65) FxState.CLOUDS.remove(cloud);
        }
        FxState.CROWNS.forEach((id, ttl) -> {
            if (ttl <= 1) FxState.CROWNS.remove(id);
            else FxState.CROWNS.put(id, ttl - 1);
        });
        if (FxState.birthAt != null && ++FxState.birthAge > 90) FxState.birthAt = null;
        FxState.ORBS.forEach((id, o) -> {
            o.x += o.vx;
            o.y += o.vy;
            o.z += o.vz;
            if (++o.age > 32) FxState.ORBS.remove(id);
        });
        FxState.IMPACTS.forEach((id, i) -> {
            if (++i.age > 10) FxState.IMPACTS.remove(id);
        });
        FxState.CASTERS.forEach((id, c) -> {
            if (--c.ttl <= 0) {
                FxState.CASTERS.remove(id);
                return;
            }
            if (c.shieldHit > 0) c.shieldHit--;
            c.chargeTicks = c.pose == FxState.CHARGE ? Math.min(30, c.chargeTicks + 1) : 0;
            if (!(mc.level.getEntity(id) instanceof Player p)) return;
            boolean first = p == mc.player && mc.options.getCameraType().isFirstPerson();
            if (!first && (c.pose != FxState.NONE || c.corruption > 60)) { // olhos
                Vec3 look = p.getViewVector(1F);
                var glow = new DustColorTransitionOptions(new Vector3f(1F, 0.1F, 0.15F),
                        new Vector3f(0.4F, 0F, 0F), 0.2F);
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 eye = p.getEyePosition().add(look.scale(0.29)).add(sideOf(look).scale(0.11 * side));
                    mc.level.addParticle(glow, eye.x, eye.y, eye.z, 0, 0, 0);
                }
            }
        });
    }

    // ---------- formas basicas ----------
    private static void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int red, int green, int blue, int alpha) {
        Vec3[] order = {a, b, c, d, d, c, b, a}; // os dois lados
        for (Vec3 v : order) {
            vc.addVertex(m, (float) v.x, (float) v.y, (float) v.z).setColor(red, green, blue, alpha);
        }
    }

    private static void red(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int alpha) {
        quad(a, b, c, d, 230, 12, 40, alpha);
    }

    private static void sphere(Vec3 c, double r, int red, int green, int blue, int alpha) {
        int stacks = 6, slices = 10;
        for (int i = 0; i < stacks; i++) {
            double a = Math.PI * i / stacks, b = Math.PI * (i + 1) / stacks;
            for (int j = 0; j < slices; j++) {
                double u = Math.PI * 2 * j / slices, w = Math.PI * 2 * (j + 1) / slices;
                quad(c.add(Math.sin(a) * Math.cos(u) * r, Math.cos(a) * r, Math.sin(a) * Math.sin(u) * r),
                        c.add(Math.sin(a) * Math.cos(w) * r, Math.cos(a) * r, Math.sin(a) * Math.sin(w) * r),
                        c.add(Math.sin(b) * Math.cos(w) * r, Math.cos(b) * r, Math.sin(b) * Math.sin(w) * r),
                        c.add(Math.sin(b) * Math.cos(u) * r, Math.cos(b) * r, Math.sin(b) * Math.sin(u) * r),
                        red, green, blue, alpha);
            }
        }
    }

    /** Lingua de energia ondulante, grossa na origem e fina na ponta. */
    private static void flame(Vec3 from, Vec3 to, double width, double sway, double phase, int alpha) {
        Vec3 line = to.subtract(from);
        if (line.lengthSqr() < 0.001) return;
        Vec3 dir = line.normalize(), u = sideOf(dir), v = u.cross(dir);
        int steps = 14;
        Vec3 last = from;
        double lastWidth = width;
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            double wave = sway * Math.sin(Math.PI * t * 0.9);
            Vec3 next = from.add(line.scale(t))
                    .add(u.scale(Math.sin(phase + t * 9) * wave))
                    .add(v.scale(Math.cos(phase * 1.3 + t * 7) * wave));
            double w = width * (1 - t) * (1 + 0.4 * Math.sin(phase * 2 + t * 14));
            int a = (int) (alpha * (1 - t * 0.75));
            red(last.add(u.scale(lastWidth)), next.add(u.scale(w)), next.subtract(u.scale(w)),
                    last.subtract(u.scale(lastWidth)), a);
            red(last.add(v.scale(lastWidth)), next.add(v.scale(w)), next.subtract(v.scale(w)),
                    last.subtract(v.scale(lastWidth)), a);
            last = next;
            lastWidth = w;
        }
    }

    private static void glow(Vec3 at, double r) {
        sphere(at, r * 0.45, 255, 190, 200, 200);
        sphere(at, r, 240, 20, 50, 90);
        sphere(at, r * 1.8, 200, 0, 30, 30);
    }

    private static void ring(Vec3 center, Vec3 u, Vec3 v, double inner, double outer, int sides,
                             double spin, int alpha) {
        for (int i = 0; i < sides; i++) {
            double a = spin + i * Math.PI * 2 / sides, b = spin + (i + 1) * Math.PI * 2 / sides;
            Vec3 da = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
            Vec3 db = u.scale(Math.cos(b)).add(v.scale(Math.sin(b)));
            red(center.add(da.scale(inner)), center.add(da.scale(outer)),
                    center.add(db.scale(outer)), center.add(db.scale(inner)), alpha);
        }
    }

    private static void handFire(Player p, FxState.Caster c, double time, float pt) {
        boolean active = c.pose != FxState.NONE || c.flying;
        if (!active && c.corruption <= 30) return;
        boolean first = p == Minecraft.getInstance().player
                && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        double size = (first ? 0.6 : 1) * (active ? 1 : 0.6);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 h = hand(p, c, side, pt);
            int strands = 6 + c.chargeTicks / 6;
            for (int i = 0; i < strands; i++) {
                double a = i * Math.PI * 2 / strands + time * 0.09 * side;
                double life = (time * 0.045 + i * 0.37) % 1.0;
                Vec3 start = h.add(Math.cos(a) * 0.07 * size, -0.05 * size, Math.sin(a) * 0.07 * size);
                Vec3 tip = h.add(Math.cos(a + 1.4) * 0.24 * size, (life * 0.6 - 0.25) * size,
                        Math.sin(a + 1.4) * 0.24 * size);
                flame(start, tip, 0.022 * size, 0.11 * size, time * 0.5 + i * 1.7 + side, (int) (230 * (1 - life * 0.6)));
                if (i % 2 == 0) {
                    flame(start, start.add(0, -0.42 * size, 0), 0.016 * size, 0.08 * size, -time * 0.4 + i, 150);
                }
            }
        }
    }

    /** Aura de fumaca vermelha que envolve o alvo preso. */
    private static void held(Player p, FxState.Caster c, Entity target, double time, float pt) {
        Vec3 base = target.getPosition(pt);
        double height = target.getBbHeight(), radius = target.getBbWidth() * 0.7 + 0.15;
        Vec3 mid = base.add(0, height / 2, 0);
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9 + time * 0.09;
            Vec3 low = base.add(Math.cos(a) * radius, -0.2, Math.sin(a) * radius);
            Vec3 high = base.add(Math.cos(a + 1.6) * radius * 0.8, height + 0.35, Math.sin(a + 1.6) * radius * 0.8);
            flame(low, high, 0.09, 0.22, time * 0.35 + i, 120);
        }
        sphere(mid, Math.max(radius, height * 0.55), 210, 0, 35, 22);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 h = hand(p, c, side, pt);
            for (int i = 0; i < 2; i++) flame(h, mid, 0.03, 0.3, -time * 0.5 + i * 3 + side, 200);
        }
    }

    /** Parede do Hex: favos vermelhos, linhas de varredura e chiado de TV. */
    private static void hexWall(Player viewer, double time) {
        Net.HexInfo h = Net.hex;
        if (!h.on()) return;
        double grow = FxState.birthAt != null ? Math.min(1, (FxState.birthAge + 0.0) / 90) : 1;
        double radius = Math.max(3, Reality.HALF * grow * grow * (3 - 2 * grow)); // expande ao nascer
        double dx = viewer.getX() - h.x(), dz = viewer.getZ() - h.z();
        if (Math.abs(Math.hypot(dx, dz) - radius) > 96) return;
        double cell = 2.4; // lado do hexagono
        double columnStep = cell * 1.5 / radius, rowStep = cell * Math.sqrt(3);
        int center = (int) Math.round(Math.atan2(dz, dx) / columnStep);
        int baseRow = (int) Math.floor(viewer.getY() / rowStep);
        for (int col = center - 11; col <= center + 11; col++) {
            for (int row = baseRow - 4; row <= baseRow + 9; row++) {
                double angle = col * columnStep, y = row * rowStep + (col % 2 == 0 ? 0 : rowStep / 2);
                int noise = Math.floorMod((col * 7349 + row * 1931 + (int) (time / 3) * 877), 97);
                int alpha = 50 + (int) (35 * Math.sin(time * 0.07 + col * 0.5 + row * 0.8));
                Vec3[] corner = new Vec3[6];
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3;
                    double at = angle + Math.cos(a) * cell / radius;
                    corner[i] = new Vec3(h.x() + Math.cos(at) * radius, y + Math.sin(a) * cell,
                            h.z() + Math.sin(at) * radius);
                }
                Vec3 middle = new Vec3(h.x() + Math.cos(angle) * radius, y, h.z() + Math.sin(angle) * radius);
                for (int i = 0; i < 6; i++) {
                    Vec3 a = corner[i], b = corner[(i + 1) % 6];
                    red(a, b, b.lerp(middle, 0.07), a.lerp(middle, 0.07), alpha + 40);
                }
                if (noise < 4) { // falha de sinal, como uma TV antiga
                    double yy = y + (noise - 2) * 0.5;
                    Vec3 a = new Vec3(corner[3].x, yy, corner[3].z), b = new Vec3(corner[0].x, yy, corner[0].z);
                    int[] color = noise == 0 ? new int[] {60, 120, 255} : noise == 1
                            ? new int[] {60, 255, 160} : new int[] {255, 220, 230};
                    quad(a, b, b.add(0, 0.18, 0), a.add(0, 0.18, 0), color[0], color[1], color[2], 90);
                } else {
                    red(corner[4], corner[5], corner[1], corner[2], 10); // veu translucido
                }
            }
        }
    }

    // ---------- runas ----------
    private static final double[][][] GLYPHS = { // tracos (x1, z1, x2, z2) no estilo das runas nordicas
            {{0, -1, 0, 1}, {0, -1, .6, -.4}, {0, -.3, .6, .3}},
            {{-.5, -1, -.5, 1}, {-.5, -1, .5, -.3}, {.5, -.3, .5, 1}},
            {{0, -1, 0, 1}, {0, -1, -.6, -.3}, {0, -1, .6, -.3}},
            {{-.5, -1, .5, 0}, {.5, 0, -.5, 1}, {-.5, -1, -.5, 1}}};

    private static void stroke(Vec3 a, Vec3 b, double width, int alpha) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1.0E-5) return;
        Vec3 side = sideOf(dir.normalize()).scale(width);
        red(a.add(side), b.add(side), b.subtract(side), a.subtract(side), alpha);
    }

    private static void runes(double time) {
        Vec3 flatX = new Vec3(1, 0, 0), flatZ = new Vec3(0, 0, 1);
        for (var group : FxState.runes) {
            for (int n = 0; n < group.size(); n++) {
                Vec3 at = new Vec3(group.get(n).x, group.get(n).y + 0.04, group.get(n).z);
                int alpha = 180 + (int) (60 * Math.sin(time * 0.15 + n));
                ring(at, flatX, flatZ, 0.78, 0.84, 24, 0, alpha);
                ring(at, flatX, flatZ, 0.98, 1.0, 24, 0, alpha / 2);
                for (int k = 0; k < 8; k++) { // marcas girando entre os circulos
                    double a = k * Math.PI / 4 + time * 0.02;
                    stroke(at.add(Math.cos(a) * 0.86, 0, Math.sin(a) * 0.86),
                            at.add(Math.cos(a + 0.12) * 0.96, 0, Math.sin(a + 0.12) * 0.96), 0.02, alpha);
                }
                for (double[] l : GLYPHS[n % 4]) {
                    stroke(at.add(l[0] * 0.55, 0, l[1] * 0.6), at.add(l[2] * 0.55, 0, l[3] * 0.6), 0.045, 255);
                }
                flame(at, at.add(0, 0.9, 0), 0.06, 0.2, time * 0.2 + n, 90);
            }
            if (group.size() < 4) continue;
            for (int n = 0; n < 4; n++) {
                Vec3 a = new Vec3(group.get(n).x, group.get(n).y + 0.3, group.get(n).z);
                Vec3 b = new Vec3(group.get((n + 1) % 4).x, group.get((n + 1) % 4).y + 0.3, group.get((n + 1) % 4).z);
                for (int strand = 0; strand < 2; strand++) {
                    Vec3 last = a;
                    for (int k = 1; k <= 40; k++) {
                        double t = k / 40.0;
                        double wave = Math.sin(t * Math.PI);
                        Vec3 next = a.lerp(b, t).add(0, Math.sin(t * 25 - time * 0.4 + strand * 3) * 0.18 * wave, 0);
                        stroke(last, next, 0.035, 190);
                        last = next;
                    }
                }
                red(a.add(0, -0.3, 0), b.add(0, -0.3, 0), b.add(0, 1.6, 0), a.add(0, 1.6, 0), 18);
            }
        }
    }

    /** Anel de energia preso na cabeca de quem esta sendo controlado. */
    private static void crowns(Minecraft mc, double time, float pt) {
        FxState.CROWNS.forEach((id, ttl) -> {
            Entity target = mc.level.getEntity(id);
            if (target == null) return;
            Vec3 head = target.getPosition(pt).add(0, target.getEyeHeight() + 0.12, 0);
            double r = target.getBbWidth() * 0.55 + 0.08;
            Vec3 x = new Vec3(1, 0, 0), z = new Vec3(0, 0, 1);
            ring(head, x, z, r, r + 0.05, 24, time * 0.1, 220);
            ring(head.add(0, 0.05, 0), x, z, r + 0.07, r + 0.09, 24, -time * 0.2, 120);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + time * 0.15;
                Vec3 rim = head.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                flame(rim, rim.add(0, 0.3, 0), 0.025, 0.08, time * 0.4 + i, 180);
            }
        });
    }

    /** Explosao de energia que sai do corpo quando o Hex nasce. */
    private static void birth(double time) {
        double[] b = FxState.birthAt;
        if (b == null) return;
        Vec3 chest = new Vec3(b[0], b[1] + 1.2, b[2]);
        double t = FxState.birthAge / 90.0;
        int alpha = (int) (230 * (1 - t * 0.7));
        for (int i = 0; i < 36; i++) {
            double a = i * 2.39996 + time * 0.03, y = 1 - (i + 0.5) / 36.0 * 1.3;
            double rr = Math.sqrt(Math.max(0, 1 - y * y));
            Vec3 tip = chest.add(new Vec3(Math.cos(a) * rr, y, Math.sin(a) * rr).scale(3 + 14 * t));
            flame(chest, tip, 0.18, 0.7, time * 0.5 + i, alpha);
        }
        double r = Reality.HALF * t * t * (3 - 2 * t);
        for (int i = 0; i < 64; i++) { // onda que varre o chao
            double a = i * Math.PI / 32, a2 = (i + 1) * Math.PI / 32;
            Vec3 p = new Vec3(b[0] + Math.cos(a) * r, b[1], b[2] + Math.sin(a) * r);
            Vec3 q = new Vec3(b[0] + Math.cos(a2) * r, b[1], b[2] + Math.sin(a2) * r);
            red(p, q, q.add(0, 3, 0), p.add(0, 3, 0), alpha / 2);
        }
    }

    /** Fragmentos solidos que se soltam de cima para baixo e voam com o vento. */
    private static void clouds(VertexConsumer solid, float pt) {
        for (FxState.Cloud c : FxState.CLOUDS) {
            var random = new java.util.Random(Double.doubleToLongBits(c.x + c.z));
            double age = c.age + pt;
            for (int i = 0; i < 450; i++) {
                double rx = (random.nextDouble() - 0.5) * c.width, ry = random.nextDouble() * c.height;
                double rz = (random.nextDouble() - 0.5) * c.width;
                double release = (1 - ry / c.height) * 22 + random.nextDouble() * 6;
                double fly = Math.max(0, age - release);
                double size = 0.035 * Math.max(0, 1 - fly / 35);
                if (size <= 0) continue;
                Vec3 p = new Vec3(c.x + rx + fly * 0.045 + Math.sin(fly * 0.3 + i) * fly * 0.006,
                        c.y + ry + fly * fly * 0.0012 + fly * 0.006,
                        c.z + rz + fly * 0.02 + Math.cos(fly * 0.25 + i) * fly * 0.006);
                int shade = 45 + random.nextInt(70);
                Vec3[][] faces = {
                        {p.add(-size, -size, 0), p.add(size, -size, 0), p.add(size, size, 0), p.add(-size, size, 0)},
                        {p.add(0, -size, -size), p.add(0, -size, size), p.add(0, size, size), p.add(0, size, -size)},
                        {p.add(-size, 0, -size), p.add(size, 0, -size), p.add(size, 0, size), p.add(-size, 0, size)}};
                for (Vec3[] face : faces) {
                    for (Vec3 v : face) {
                        solid.addVertex(m, (float) v.x, (float) v.y, (float) v.z)
                                .setColor(shade + 12, shade, shade - 8, 255);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = mc.level.getGameTime() % 24000 + pt;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        m = pose.last().pose();
        var buffers = mc.renderBuffers().bufferSource();
        vc = buffers.getBuffer(RenderType.lightning());

        hexWall(mc.player, time);
        birth(time);
        runes(time);
        crowns(mc, time, pt);
        FxState.ORBS.forEach((id, o) -> {
            Vec3 at = new Vec3(o.x + o.vx * pt, o.y + o.vy * pt, o.z + o.vz * pt);
            Vec3 back = new Vec3(o.vx, o.vy, o.vz).normalize().scale(-1);
            double r = 0.22 + 0.22 * o.power;
            glow(at, r);
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI * 2 / 7 + time * 0.6;
                Vec3 u = sideOf(back), v = u.cross(back);
                Vec3 start = at.add(u.scale(Math.cos(a) * r * 0.8)).add(v.scale(Math.sin(a) * r * 0.8));
                flame(start, at.add(back.scale(1.2 + r * 3)), r * 0.35, r * 0.7, time * 0.8 + i, 180);
            }
        });
        FxState.IMPACTS.forEach((id, i) -> {
            Vec3 at = new Vec3(i.x, i.y, i.z);
            double t = (i.age + pt) / 11;
            int alpha = (int) (200 * Math.max(0, 1 - t));
            sphere(at, 0.3 + t * (1 + i.power), 230, 20, 50, alpha / 3);
            for (int k = 0; k < 10; k++) {
                Vec3 dir = new Vec3(Math.cos(k * 2.4), Math.sin(k * 1.7), Math.sin(k * 2.4)).normalize();
                flame(at, at.add(dir.scale(0.5 + t * (1.5 + i.power))), 0.1, 0.2, time + k, alpha);
            }
        });

        FxState.CASTERS.forEach((id, c) -> {
            if (!(mc.level.getEntity(id) instanceof Player p)) return;
            handFire(p, c, time, pt);
            if (c.pose == FxState.SHIELD) {
                Vec3 look = p.getViewVector(pt);
                Vec3 u = sideOf(look), v = u.cross(look);
                Vec3 center = p.getEyePosition(pt).add(look.scale(1.25)).add(0, -0.35, 0);
                double pulse = c.shieldHit > 0 ? Math.sin(c.shieldHit * 1.3) * 0.12 : Math.sin(time * 0.2) * 0.02;
                int flash = c.shieldHit > 0 ? 60 : 0;
                ring(center, u, v, 0, 1.05 + pulse, 24, 0, 25 + flash);
                ring(center, u, v, 1.0 + pulse, 1.08 + pulse, 24, 0, 150 + flash);
                ring(center, u, v, 0.66 + pulse, 0.69 + pulse, 6, time * 0.04, 110 + flash);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4 + time * 0.05;
                    Vec3 rim = center.add(u.scale(Math.cos(a) * 1.05)).add(v.scale(Math.sin(a) * 1.05));
                    flame(rim, center, 0.05, 0.2, time * 0.4 + i, 90);
                }
            } else if (c.pose == FxState.HOLD) {
                Entity target = mc.level.getEntity(c.target);
                if (target != null) held(p, c, target, time, pt);
            }
        });
        buffers.endBatch(RenderType.lightning());
        if (!FxState.CLOUDS.isEmpty()) {
            clouds(buffers.getBuffer(RenderType.debugQuads()), pt);
            buffers.endBatch(RenderType.debugQuads());
        }
        pose.popPose();
    }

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
