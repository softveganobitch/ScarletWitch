package dev.caos.caosmod.client;

import com.mojang.blaze3d.systems.RenderSystem;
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

    static Vec3 sideOf(Vec3 dir) {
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
            FxState.CROWNS.clear();
            FxState.TIARAS.clear();
            FxState.SEVERED.clear();
            FxState.runes = java.util.List.of();
            FxState.birthAt = null;
            FxState.SPELLS.clear();
            TRAILS.clear();
            OrchardFx.clear();
            MistFx.clear();
            FxState.WORLD.clear();
            return;
        }
        if (mc.isPaused()) return;
        SpellFx.tick();
        BookFx.tick();
        trailTick(mc);
        for (var w = FxState.WORLD.poll(); w != null; w = FxState.WORLD.poll()) {
            if (w.kind == 22) OrchardFx.start(w.owner, net.minecraft.core.BlockPos.containing(w.x, w.y, w.z));
            else if (w.kind == 23) OrchardFx.wither(w.owner);
            else if (w.kind == 25) MistFx.start(new Vec3(w.x, w.y, w.z), new Vec3(w.dx, 0, w.dz));
        }
        OrchardFx.tick();
        MistFx.tick();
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

    // ---------- cauda de energia do voo ----------
    private static final int TRAIL_LENGTH = 26;
    private static final java.util.Map<Integer, java.util.LinkedList<Vec3>> TRAILS = new java.util.HashMap<>();

    private static void trailTick(Minecraft mc) {
        for (Player p : mc.level.players()) {
            FxState.Caster c = FxState.CASTERS.get(p.getId());
            var trail = TRAILS.get(p.getId());
            if (c != null && c.flying) {
                if (trail == null) TRAILS.put(p.getId(), trail = new java.util.LinkedList<>());
                trail.addFirst(p.position().add(0, 0.9, 0));
                if (trail.size() > TRAIL_LENGTH) trail.removeLast();
            } else if (trail != null) { // parou: a cauda se recolhe
                for (int i = 0; i < 3 && !trail.isEmpty(); i++) trail.removeLast();
                if (trail.isEmpty()) TRAILS.remove(p.getId());
            }
        }
    }

    private static void trails(Minecraft mc, double time, float pt) {
        TRAILS.forEach((id, points) -> {
            if (!(mc.level.getEntity(id) instanceof Player p) || points.size() < 3) return;
            var path = new java.util.ArrayList<Vec3>(points);
            path.set(0, p.getPosition(pt).add(0, 0.9, 0));
            boolean first = p == mc.player && mc.options.getCameraType().isFirstPerson();
            int n = path.size();
            Vec3[] last = null;
            for (int i = first ? 4 : 1; i < n; i++) {
                double t = (double) i / (n - 1), fade = 1 - t;
                Vec3 dir = path.get(i - 1).subtract(path.get(i));
                if (dir.lengthSqr() < 1.0E-4) continue;
                dir = dir.normalize();
                Vec3 u = sideOf(dir), v = u.cross(dir);
                double wave = 0.08 + t * 0.35; // ondula mais na ponta
                Vec3 at = path.get(i)
                        .add(u.scale(Math.sin(time * 0.5 - i * 0.55) * wave * 0.5))
                        .add(v.scale(Math.cos(time * 0.4 - i * 0.6) * wave * 0.5));
                double turn = time * 0.45 - i * 0.6, radius = 0.25 + 0.45 * Math.sin(Math.PI * Math.min(1, t * 1.2));
                Vec3[] now = {at,
                        at.add(u.scale(Math.cos(turn) * radius)).add(v.scale(Math.sin(turn) * radius)),
                        at.add(u.scale(Math.cos(turn + 2.1) * radius)).add(v.scale(Math.sin(turn + 2.1) * radius)),
                        at.add(u.scale(Math.cos(turn + 4.2) * radius)).add(v.scale(Math.sin(turn + 4.2) * radius))};
                if (last != null) {
                    ribbon(last[0], now[0], 0.32 * fade, 200, 0, 30, (int) (70 * fade));
                    ribbon(last[0], now[0], 0.16 * fade, 240, 20, 50, (int) (170 * fade));
                    ribbon(last[0], now[0], 0.05 * fade, 255, 180, 195, (int) (230 * fade));
                    for (int s = 1; s < 4; s++) ribbon(last[s], now[s], 0.035 * fade, 235, 15, 45, (int) (210 * fade));
                    if ((i + (int) (time / 2)) % 4 == 0) glow(now[1 + i % 3], 0.045 * fade);
                }
                last = now;
            }
        });
    }

    /** Fita cruzada, visivel de qualquer angulo. */
    private static void ribbon(Vec3 a, Vec3 b, double width, int red, int green, int blue, int alpha) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1.0E-5) return;
        dir = dir.normalize();
        Vec3 u = sideOf(dir), v = u.cross(dir);
        for (Vec3 side : new Vec3[] {u.scale(width), v.scale(width)}) {
            quad(a.add(side), b.add(side), b.subtract(side), a.subtract(side), red, green, blue, alpha);
        }
    }

    /** Energia sob os pes enquanto levita: jatos ondulando, fios em espiral e um aro pulsando. */
    private static void footEnergy(Player p, double time, float pt) {
        Vec3 base = p.getPosition(pt);
        double yaw = Math.toRadians(p.yBodyRot);
        Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        for (int s = -1; s <= 1; s += 2) {
            Vec3 foot = base.add(side.scale(0.13 * s)).add(0, 0.12, 0);
            glow(foot, 0.07);
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2 + time * 0.12 * s;
                double length = 0.7 + 0.35 * Math.sin(time * 0.2 + i * 1.7 + s);
                flame(foot, foot.add(Math.cos(a) * 0.28, -length, Math.sin(a) * 0.28), 0.045, 0.13,
                        time * 0.35 + i * 2 + s, 210);
            }
        }
        for (int strand = 0; strand < 3; strand++) { // fios subindo em volta das pernas
            Vec3 last = null;
            for (int i = 0; i <= 18; i++) {
                double t = i / 18.0, a = strand * Math.PI * 2 / 3 + time * 0.15 + t * 5;
                double radius = 0.55 - 0.3 * t;
                Vec3 at = base.add(Math.cos(a) * radius, -0.5 + t * 1.4, Math.sin(a) * radius);
                if (last != null) stroke(last, at, 0.018, (int) (200 * Math.sin(Math.PI * t)));
                last = at;
            }
        }
        double beat = (time * 0.04) % 1.0;
        ring(base.add(0, -0.55, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                0.2 + beat * 0.7, 0.24 + beat * 0.72, 28, 0, (int) (150 * (1 - beat)));
    }

    // ---------- barreira do caos (escudo) ----------
    private static final double BARRIER = 3.2;

    /** Ponto na cupula em volta do jogador; height vai de 0 (chao) a 1 (topo). */
    private static Vec3 dome(Vec3 center, double angle, double height, double radius) {
        double lift = height * Math.PI / 2;
        return center.add(Math.cos(angle) * Math.cos(lift) * radius, Math.sin(lift) * radius,
                Math.sin(angle) * Math.cos(lift) * radius);
    }

    private static boolean seenFromInside(Player p) {
        Minecraft mc = Minecraft.getInstance();
        return p == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    /** Muralha de energia turbulenta: chamas compridas correndo e subindo pela cupula, com fagulhas. */
    private static void barrier(Player p, FxState.Caster c, double time, float pt) {
        Vec3 center = p.getPosition(pt);
        double strength = (seenFromInside(p) ? 0.45 : 1) * (c.shieldHit > 0 ? 1.4 : 1);
        double shake = c.shieldHit > 0 ? Math.sin(c.shieldHit * 2.0) * 0.18 : 0;
        for (int w = 0; w < 46; w++) {
            double seed = w * 0.6180339887 % 1.0, other = w * 0.7548776662 % 1.0;
            double age = (time * (0.008 + other * 0.01) + seed) % 1.0; // nasce, corre e se apaga
            double life = Math.sin(Math.PI * age);
            if (life < 0.05) continue;
            double direction = w % 2 == 0 ? 1 : -1;
            double start = w * 2.39996 + age * direction * 1.6;
            double base = other * 0.62;
            Vec3 last = null;
            for (int i = 0; i <= 16; i++) {
                double t = i / 16.0;
                double angle = start + direction * t * (0.8 + seed * 0.7)
                        + Math.sin(time * 0.11 + t * 9 + w) * 0.09;
                double height = Math.max(0, Math.min(1, base + t * (0.18 + seed * 0.3)
                        + age * 0.12 + Math.sin(time * 0.17 + t * 13 + w * 2) * 0.045));
                double radius = BARRIER + shake + Math.sin(time * 0.13 + t * 11 + w * 3) * 0.22;
                Vec3 at = dome(center, angle, height, radius);
                if (last != null) {
                    double body = Math.sin(Math.PI * t) * life;
                    ribbon(last, at, 0.17 * body, 130, 5, 5, alpha(55 * life * strength));
                    ribbon(last, at, 0.055 * body, 225, 30, 15, alpha(150 * life * strength));
                    ribbon(last, at, 0.015 * body, 255, 140, 90, alpha(230 * life * strength));
                }
                last = at;
            }
        }
        for (int i = 0; i < 40; i++) { // fagulhas
            double seed = i * 0.6180339887 % 1.0;
            double rise = (time * 0.012 + seed * 3) % 1.0;
            Vec3 at = dome(center, i * 2.39996 + time * 0.02 * (i % 2 == 0 ? 1 : -1), rise * 0.8,
                    BARRIER + Math.sin(time * 0.1 + i) * 0.3);
            sphere(at, 0.028 * (1 - rise), 255, 110, 50, alpha(230 * strength));
        }
        // arrasto no chao, marcando a borda
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12 + time * 0.025;
            flame(dome(center, a, 0.01, BARRIER), dome(center, a + 0.45, 0.06, BARRIER + 0.25),
                    0.07, 0.16, time * 0.3 + i, alpha(150 * strength));
        }
    }

    /** Veu vermelho-escuro e manchado, que da o ar pesado da barreira. */
    private static void barrierHaze(Player p, FxState.Caster c, double time, float pt) {
        Vec3 center = p.getPosition(pt);
        double strength = (seenFromInside(p) ? 0.35 : 1) * (c.shieldHit > 0 ? 1.6 : 1);
        int rows = 7, columns = 32;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                double a = col * Math.PI * 2 / columns, b = (col + 1) * Math.PI * 2 / columns;
                double low = (double) row / rows, high = (row + 1.0) / rows;
                quad(dome(center, a, low, BARRIER), dome(center, b, low, BARRIER),
                        dome(center, b, high, BARRIER), dome(center, a, high, BARRIER),
                        120, 8, 6, alpha(haze(a + b, low + high, time) * strength * (1 - low * 0.6)));
            }
        }
    }

    private static double haze(double angle, double height, double time) {
        double n = Math.sin(angle * 2.5 + time * 0.05 + height * 4) * Math.sin(angle * 1.5 - time * 0.035 - height * 7);
        return 12 + 38 * Math.max(0, n);
    }

    private static int alpha(double value) {
        return (int) Math.max(0, Math.min(255, value));
    }

    // ---------- formas basicas ----------
    static void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int red, int green, int blue, int alpha) {
        Vec3[] order = {a, b, c, d, d, c, b, a}; // os dois lados
        for (Vec3 v : order) {
            vc.addVertex(m, (float) v.x, (float) v.y, (float) v.z).setColor(red, green, blue, alpha);
        }
    }

    static void softVertex(Vec3 v, int red, int green, int blue, int alpha) {
        vc.addVertex(m, (float) v.x, (float) v.y, (float) v.z).setColor(red, green, blue, alpha);
    }

    /** Redemoinho da metamorfose: fios subindo dos pes a cabeca e um clarao na troca. */
    private static void morphSwirl(Player p, double age, double time, float pt) {
        Vec3 base = p.getPosition(pt);
        double rise = Math.min(1, age / 14), fade = Math.min(1, Math.max(0, (24 - age) / 8));
        for (int strand = 0; strand < 7; strand++) {
            Vec3 last = null;
            for (int i = 0; i <= 20; i++) {
                double t = i / 20.0, a = strand * Math.PI * 2 / 7 + time * 0.35 + t * 7;
                double radius = 0.75 - 0.25 * Math.sin(t * Math.PI);
                Vec3 at = base.add(Math.cos(a) * radius, t * 2.4 * rise, Math.sin(a) * radius);
                if (last != null) {
                    ribbon(last, at, 0.06 * Math.sin(Math.PI * t), 230, 15, 45, alpha(220 * fade));
                    ribbon(last, at, 0.015, 255, 170, 190, alpha(230 * fade));
                }
                last = at;
            }
        }
        for (int i = 0; i < 4; i++) {
            ring(base.add(0, Math.max(0, 2.2 * rise - i * 0.25), 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                    0.55, 0.68, 24, 0, alpha(160 * fade * (1 - i * 0.22)));
        }
        double burst = 1 - Math.abs(age - 10) / 5;
        if (burst > 0) {
            for (int i = 0; i < 4; i++) {
                sphere(base.add(0, 0.3 + i * 0.5, 0), 0.55 * burst, 240, 30, 60, alpha(110 * burst));
            }
        }
    }

    static void red(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int alpha) {
        quad(a, b, c, d, 230, 12, 40, alpha);
    }

    static void sphere(Vec3 c, double r, int red, int green, int blue, int alpha) {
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
    static void flame(Vec3 from, Vec3 to, double width, double sway, double phase, int alpha) {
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

    static void glow(Vec3 at, double r) {
        sphere(at, r * 0.45, 255, 190, 200, 200);
        sphere(at, r, 240, 20, 50, 90);
        sphere(at, r * 1.8, 200, 0, 30, 30);
    }

    static void ring(Vec3 center, Vec3 u, Vec3 v, double inner, double outer, int sides,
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

    private static void band(Vec3 from, Vec3 to, double width, double wave, double phase,
                             int red, int green, int blue, int alpha) {
        Vec3 line = to.subtract(from);
        if (line.lengthSqr() < 0.01) return;
        Vec3 u = sideOf(line.normalize()), v = u.cross(line.normalize());
        int steps = (int) Math.max(10, line.length() * 5);
        Vec3 last = from;
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps, x = t * line.length() * 3 - phase;
            double amp = wave * Math.sin(Math.PI * t);
            Vec3 next = from.add(line.scale(t)).add(u.scale(Math.sin(x) * amp)).add(v.scale(Math.cos(x * 0.8) * amp));
            double w = width * (1 + 0.3 * Math.sin(x * 2.3));
            quad(last.add(u.scale(w)), next.add(u.scale(w)), next.subtract(u.scale(w)), last.subtract(u.scale(w)),
                    red, green, blue, alpha);
            quad(last.add(v.scale(w)), next.add(v.scale(w)), next.subtract(v.scale(w)), last.subtract(v.scale(w)),
                    red, green, blue, alpha);
            last = next;
        }
    }

    private static void beam(Player p, FxState.Caster c, double time, float pt) {
        Vec3 eye = p.getEyePosition(pt), end = eye.add(p.getViewVector(pt).scale(24));
        var wall = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        end = wall.getLocation();
        var hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(p.level(), p, eye, end,
                new net.minecraft.world.phys.AABB(eye, end).inflate(1),
                e -> e instanceof net.minecraft.world.entity.LivingEntity && !e.isSpectator(), 0.3F);
        if (hit != null) end = hit.getEntity().getBoundingBox().getCenter();
        Vec3 start = hand(p, c, 1, pt).lerp(hand(p, c, -1, pt), 0.5);
        band(start, end, 0.035, 0.02, time * 1.6, 255, 195, 205, 230); // nucleo
        band(start, end, 0.11, 0.03, time * 1.1, 235, 15, 45, 110);    // halo
        for (int i = 0; i < 4; i++) {
            band(start, end, 0.02, 0.22, time * 0.9 + i * 1.57, 230, 12, 40, 200);
        }
        sphere(end, 0.18 + 0.05 * Math.sin(time), 255, 60, 90, 130);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + time * 0.3;
            flame(end, end.add(Math.cos(a) * 0.55, Math.sin(a * 1.7) * 0.45, Math.sin(a) * 0.55),
                    0.05, 0.12, time + i, 190);
        }
    }

    // ---------- visao de fora e cenario de dentro ----------
    private static void solid(VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb) {
        for (Vec3 v : new Vec3[] {a, b, c, d}) {
            vc.addVertex(m, (float) v.x, (float) v.y, (float) v.z)
                    .setColor((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, 255);
        }
    }

    private static Vec3 rim(Net.HexInfo h, double angle, double radius, double y) {
        return new Vec3(h.x() + Math.cos(angle) * radius, y, h.z() + Math.sin(angle) * radius);
    }

    /** Domo opaco: quem esta fora nao ve nada do que acontece dentro. */
    private static void shell(VertexConsumer vc, Net.HexInfo h, double radius, double time) {
        int slices = 96;
        double bottom = h.y() - 64, shoulder = h.y() + 30, height = 50;
        for (int i = 0; i < slices; i++) {
            double a = Math.PI * 2 * i / slices, b = Math.PI * 2 * (i + 1) / slices;
            for (int row = 0; row < 18; row++) {
                double y0, y1, r0 = radius, r1 = radius;
                if (row < 10) {
                    y0 = bottom + (shoulder - bottom) * row / 10;
                    y1 = bottom + (shoulder - bottom) * (row + 1) / 10;
                } else {
                    double t0 = (row - 10) / 8.0 * Math.PI / 2, t1 = (row - 9) / 8.0 * Math.PI / 2;
                    y0 = shoulder + Math.sin(t0) * height;
                    y1 = shoulder + Math.sin(t1) * height;
                    r0 = radius * Math.cos(t0);
                    r1 = radius * Math.cos(t1);
                }
                double glow = 0.5 + 0.5 * Math.sin(time * 0.06 + i * 0.4 + row * 0.9);
                boolean flicker = Math.floorMod(i * 7349 + row * 1931 + (int) (time / 3) * 877, 211) == 0;
                int rgb = flicker ? 0xE0808C : ((int) (60 + 70 * glow) << 16) | ((int) (4 + 8 * glow) << 8)
                        | (int) (18 + 18 * glow);
                solid(vc, rim(h, a, r0, y0), rim(h, b, r0, y0), rim(h, b, r1, y1), rim(h, a, r1, y1), rgb);
            }
        }
    }

    private static int shade(int rgb, float factor) {
        return ((int) (((rgb >> 16) & 255) * factor) << 16) | ((int) (((rgb >> 8) & 255) * factor) << 8)
                | (int) ((rgb & 255) * factor);
    }

    /** Ilusao pintada na borda: o horizonte continua no bioma escolhido. */
    private static void scenery(VertexConsumer vc, Net.HexInfo h, double radius, float light) {
        String id = h.biome();
        int ground = 0x5E9D34, far = 0x8FB4C8, leaf = 0x3C7A28, trunk = 0x6B5130, snow = 0;
        int tree = 1; // 0 nada, 1 carvalho, 2 pinheiro, 3 cacto, 4 acacia, 5 cogumelo
        double hill = 7;
        if (id.contains("desert") || id.contains("beach")) {
            ground = 0xDBCF8E; far = 0xE3CFA8; leaf = 0x4F8A32; tree = 3; hill = 4;
        } else if (id.contains("badlands")) {
            ground = 0xB4602A; far = 0xC98A66; tree = 3; hill = 13;
        } else if (id.contains("snow") || id.contains("frozen") || id.contains("ice") || id.contains("peaks")
                || id.contains("grove") || id.contains("slopes")) {
            ground = 0xE8F0F4; far = 0x9DB4CC; leaf = 0x3E6650; tree = 2; snow = 0xF4F8FC; hill = 14;
        } else if (id.contains("taiga")) {
            ground = 0x4F7A45; far = 0x7C9AA8; leaf = 0x2F5A3A; tree = 2; hill = 10;
        } else if (id.contains("jungle")) {
            ground = 0x3F9A1E; far = 0x6FA38C; leaf = 0x1F6E12; hill = 10;
        } else if (id.contains("savanna")) {
            ground = 0xB5AD52; far = 0xC2BC9A; leaf = 0x7C8A2C; tree = 4; hill = 5;
        } else if (id.contains("swamp")) {
            ground = 0x5A6B38; far = 0x7D8F80; leaf = 0x44582C; hill = 3;
        } else if (id.contains("mushroom")) {
            ground = 0x776A72; far = 0x9A93A8; leaf = 0xB0302A; trunk = 0xD8CFC0; tree = 5;
        } else if (id.contains("ocean") || id.contains("river")) {
            ground = 0x2F5FB0; far = 0x7DA8D8; tree = 0; hill = 1;
        } else if (id.contains("cherry")) {
            ground = 0x74B04A; far = 0xC6A8BC; leaf = 0xF0A0C0;
        } else if (id.contains("crimson") || id.contains("nether")) {
            ground = 0x6E2424; far = 0x3A1012; leaf = 0x8E1A1A; trunk = 0x5C1E30; tree = 5; hill = 12;
        } else if (id.contains("warped")) {
            ground = 0x23605C; far = 0x1C2A34; leaf = 0x169C8E; trunk = 0x3A2C48; tree = 5; hill = 12;
        } else if (id.contains("soul") || id.contains("basalt")) {
            ground = 0x55453A; far = 0x23282C; tree = 0; hill = 12;
        } else if (id.contains("end")) {
            ground = 0xDADC9C; far = 0x2A1E38; leaf = 0x1A1026; trunk = 0x1A1026; hill = 6;
        } else if (id.contains("plains") || id.contains("meadow")) {
            hill = 4;
        }
        int columns = 240;
        double step = Math.PI * 2 / columns;
        for (int i = 0; i < columns; i++) {
            double a = i * step, b = (i + 1) * step;
            // camada distante (azulada) e camada proxima, em degraus como blocos
            double back = Math.round(hill * (1.3 + 0.55 * Math.sin(a * 5 + 1.7) + 0.35 * Math.sin(a * 11)));
            double front = Math.round(hill * (0.6 + 0.3 * Math.sin(a * 7) + 0.2 * Math.sin(a * 17 + 2)));
            column(vc, h, radius, a, b, h.y() - 64, h.y() + back, shade(far, light));
            if (snow != 0 && back > hill * 1.4) {
                column(vc, h, radius - 0.05, a, b, h.y() + back - 3, h.y() + back, shade(snow, light));
            }
            column(vc, h, radius - 0.1, a, b, h.y() - 64, h.y() + front, shade(ground, 0.8F * light));
            column(vc, h, radius - 0.15, a, b, h.y() + front - 1, h.y() + front, shade(ground, light));
        }
        for (int i = 0; i < columns && tree != 0; i += 6) {
            if (Math.floorMod(i * 31, 7) < 2) continue;
            double a = i * step;
            double base = h.y() + Math.round(hill * (0.6 + 0.3 * Math.sin(a * 7) + 0.2 * Math.sin(a * 17 + 2)));
            int tall = 3 + Math.floorMod(i * 13, 4);
            double r = radius - 0.2, block = step * 0.5;
            if (tree == 3) {
                column(vc, h, r, a, a + block, base, base + tall, shade(leaf, light));
                column(vc, h, r, a - block, a, base + 2, base + 3, shade(leaf, light));
                column(vc, h, r, a + block, a + 2 * block, base + tall - 2, base + tall - 1, shade(leaf, light));
                continue;
            }
            column(vc, h, r, a, a + block, base, base + tall, shade(trunk, light));
            double top = base + tall, middle = a + block / 2;
            if (tree == 2) {
                for (int layer = 0; layer < 4; layer++) {
                    double w = block * (2.6 - layer * 0.6);
                    column(vc, h, r - 0.05, middle - w, middle + w, top - 2 + layer * 1.3, top - 0.9 + layer * 1.3,
                            shade(leaf, light));
                }
            } else if (tree == 4) {
                column(vc, h, r - 0.05, middle - block * 4, middle + block * 4, top, top + 1.5, shade(leaf, light));
            } else if (tree == 5) {
                column(vc, h, r - 0.05, middle - block * 3, middle + block * 3, top, top + 2, shade(leaf, light));
            } else {
                column(vc, h, r - 0.05, middle - block * 3, middle + block * 3, top - 1, top + 1.5, shade(leaf, light));
                column(vc, h, r - 0.05, middle - block * 1.7, middle + block * 1.7, top + 1.5, top + 3,
                        shade(leaf, light));
            }
        }
    }

    private static void column(VertexConsumer vc, Net.HexInfo h, double radius, double a, double b,
                               double bottom, double top, int rgb) {
        solid(vc, rim(h, a, radius, bottom), rim(h, b, radius, bottom), rim(h, b, radius, top),
                rim(h, a, radius, top), rgb);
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

    static void stroke(Vec3 a, Vec3 b, double width, int alpha) {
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

    /** Venda de energia agarrada na cabeca de quem esta sendo controlado. */
    private static void crowns(Minecraft mc, double time, float pt) {
        FxState.CROWNS.forEach((id, ttl) -> {
            if (!(mc.level.getEntity(id) instanceof net.minecraft.world.entity.LivingEntity target)) return;
            double yaw = Math.toRadians(net.minecraft.util.Mth.rotLerp(pt, target.yHeadRotO, target.yHeadRot));
            Vec3 front = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
            double half = Math.min(0.34, target.getBbWidth() * 0.45) + 0.02;
            Vec3 head = target.getPosition(pt).add(0, target.getEyeHeight(), 0);
            if (target.getBbWidth() > target.getBbHeight() * 0.8) { // cabeca para a frente
                head = head.add(front.scale(target.getBbWidth() * 0.5));
            }
            Vec3[] corner = {
                    head.add(front.scale(half)).add(side.scale(half)), head.add(front.scale(half)).add(side.scale(-half)),
                    head.add(front.scale(-half)).add(side.scale(-half)), head.add(front.scale(-half)).add(side.scale(half))};
            for (int i = 0; i < 4; i++) {
                Vec3 a = corner[i], b = corner[(i + 1) % 4];
                for (int k = 0; k < 6; k++) { // faixa ondulante em volta dos olhos
                    Vec3 p = a.lerp(b, k / 6.0), q = a.lerp(b, (k + 1) / 6.0);
                    double w0 = 0.07 + 0.025 * Math.sin(time * 0.6 + k + i * 2);
                    double w1 = 0.07 + 0.025 * Math.sin(time * 0.6 + k + 1 + i * 2);
                    red(p.add(0, -w0, 0), q.add(0, -w1, 0), q.add(0, w1, 0), p.add(0, w0, 0), 210);
                    quad(p.add(0, -0.015, 0), q.add(0, -0.015, 0), q.add(0, 0.015, 0), p.add(0, 0.015, 0),
                            255, 190, 200, 230);
                }
            }
            for (int i = -2; i <= 2; i++) { // dedos de energia segurando a cabeca por tras
                Vec3 palm = head.add(front.scale(-half - 0.25)).add(0, half + 0.15, 0);
                Vec3 knuckle = head.add(side.scale(i * half * 0.55)).add(0, half + 0.08, 0);
                Vec3 tip = head.add(front.scale(half + 0.03)).add(side.scale(i * half * 0.6)).add(0, 0.05, 0);
                flame(palm, knuckle, 0.04, 0.03, time * 0.3 + i, 230);
                flame(knuckle, tip, 0.035, 0.02, -time * 0.3 + i, 230);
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

        Net.HexInfo dome = Net.hex;
        if (dome.on()) {
            double grow = FxState.birthAt != null ? Math.min(1, FxState.birthAge / 90.0) : 1;
            double radius = Math.max(3, Reality.HALF * grow * grow * (3 - 2 * grow));
            boolean outside = Math.hypot(cam.x - dome.x(), cam.z - dome.z()) > radius;
            if (outside || !dome.biome().isEmpty()) {
                VertexConsumer painted = buffers.getBuffer(RenderType.debugQuads());
                if (outside) {
                    shell(painted, dome, radius, time);
                } else {
                    float light = 0.3F + 0.7F * Math.max(0, Math.min(1, (mc.level.getSkyDarken(pt) - 0.2F) / 0.8F));
                    scenery(painted, dome, radius - 0.1, light);
                }
                buffers.endBatch(RenderType.debugQuads());
                vc = buffers.getBuffer(RenderType.lightning());
            }
        }
        // o que e opaco vem antes, para a energia nao recortar livro, pedra ou sombra
        vc = buffers.getBuffer(RenderType.debugQuads());
        SpellFx.solid(mc, time, pt);
        BookFx.paper(mc, e.getCamera(), pt);
        buffers.endBatch(RenderType.debugQuads());
        vc = buffers.getBuffer(RenderType.lightning());
        hexWall(mc.player, time);
        birth(time);
        SpellFx.render(mc, time, pt);
        runes(time);
        crowns(mc, time, pt);
        trails(mc, time, pt);
        MistFx.flashes(mc, time, pt);
        FxState.CHANGES.forEach((id, change) -> {
            if (mc.level.getEntity(id) instanceof Player p) morphSwirl(p, change.age + pt, time, pt);
        });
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
            if (c.pose != FxState.NONE && !c.flying && !p.onGround()) footEnergy(p, time, pt);
            if (c.pose == FxState.BEAM) beam(p, c, time, pt);
            if (c.pose == FxState.SHIELD) barrier(p, c, time, pt);
        });
        BookFx.embers(mc, e.getCamera(), time, pt);
        RenderSystem.depthMask(false);
        buffers.endBatch(RenderType.lightning());
        RenderSystem.depthMask(true);
        // nevoa vermelha por ultimo, para nao esconder as chamas do outro lado
        vc = buffers.getBuffer(RenderType.debugQuads());
        FxState.CASTERS.forEach((id, c) -> {
            if (c.pose == FxState.SHIELD && mc.level.getEntity(id) instanceof Player p) barrierHaze(p, c, time, pt);
        });
        MistFx.body(mc, e.getCamera(), time, pt);
        buffers.endBatch(RenderType.debugQuads());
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
        else if (c.pose == FxState.SHIELD) e.getPoseStack().translate(-0.18, 0.1, -0.12);
        else if (c.pose == FxState.RITUAL) e.getPoseStack().translate(-0.2, 0.32, -0.1);
        else if (c.pose == FxState.GRIP) e.getPoseStack().translate(-0.22, 0.22, -0.3);
        else if (c.pose == FxState.HOLD) { // braco erguido, como quem puxa o alvo
            e.getPoseStack().translate(-0.16, 0.3 + Math.sin(mc.player.tickCount * 0.15) * 0.015, -0.2);
        }
    }
}
