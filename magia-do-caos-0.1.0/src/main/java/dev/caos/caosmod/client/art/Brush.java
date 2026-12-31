package dev.caos.caosmod.client.art;

import net.minecraft.world.phys.Vec3;

/** Formas usadas para desenhar os feiticos. Tudo vira quadrilateros entregues ao Sink. */
public final class Brush {
    public interface Sink {
        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int red, int green, int blue, int alpha);
    }

    public static Sink sink;
    public static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);
    private static final double TAU = Math.PI * 2;

    public static double noise(double i) {
        double v = Math.sin(i * 127.1 + 311.7) * 43758.5453;
        return v - Math.floor(v);
    }

    public static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** Vai de 0 a 1 entre os instantes a e b. */
    public static double span(double v, double a, double b) {
        return Math.max(0, Math.min(1, (v - a) / (b - a)));
    }

    public static void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, double alpha) {
        int al = (int) Math.max(0, Math.min(255, alpha));
        if (al > 3) sink.quad(a, b, c, d, color >> 16 & 255, color >> 8 & 255, color & 255, al);
    }

    public static void tri(Vec3 a, Vec3 b, Vec3 c, int color, double alpha) {
        quad(a, b, c, c, color, alpha);
    }

    /** Um vetor perpendicular a direcao. */
    public static Vec3 side(Vec3 dir) {
        Vec3 s = dir.cross(Y);
        return s.lengthSqr() < 1.0E-4 ? X : s.normalize();
    }

    public static Vec3 polar(double angle, double r) {
        return new Vec3(Math.cos(angle) * r, 0, Math.sin(angle) * r);
    }

    /** Direcao espalhada de forma regular numa esfera. */
    public static Vec3 dir(int i, int n) {
        double y = 1 - 2 * (i + 0.5) / n, r = Math.sqrt(1 - y * y), a = i * 2.39996;
        return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    public static void taper(Vec3 a, Vec3 b, double w0, double w1, int color, double alpha) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < 1.0E-6) return;
        d = d.normalize();
        Vec3 u = side(d), v = u.cross(d);
        quad(a.add(u.scale(w0)), b.add(u.scale(w1)), b.subtract(u.scale(w1)), a.subtract(u.scale(w0)), color, alpha);
        quad(a.add(v.scale(w0)), b.add(v.scale(w1)), b.subtract(v.scale(w1)), a.subtract(v.scale(w0)), color, alpha);
    }

    public static void line(Vec3 a, Vec3 b, double width, int color, double alpha) {
        taper(a, b, width, width, color, alpha);
    }

    /** Raio quebrado; muda de forma quando a semente muda. */
    public static void bolt(Vec3 a, Vec3 b, double jitter, double width, int color, double alpha, double seed) {
        Vec3 last = a;
        for (int i = 1; i <= 10; i++) {
            Vec3 next = a.lerp(b, i / 10.0);
            if (i < 10) {
                next = next.add((noise(seed + i) - 0.5) * jitter, (noise(seed + i * 3) - 0.5) * jitter,
                        (noise(seed + i * 7) - 0.5) * jitter);
            }
            line(last, next, width, color, alpha);
            last = next;
        }
    }

    /** Fio ondulado, mais fino na ponta. */
    public static void wisp(Vec3 a, Vec3 b, double wave, double width, double phase, int color, double alpha) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < 1.0E-6) return;
        Vec3 u = side(d.normalize()), v = u.cross(d.normalize());
        Vec3 last = a;
        for (int i = 1; i <= 12; i++) {
            double k = i / 12.0, w = Math.sin(k * Math.PI) * wave;
            Vec3 next = a.lerp(b, k).add(u.scale(Math.sin(k * 9 - phase) * w)).add(v.scale(Math.cos(k * 7 - phase) * w));
            taper(last, next, width * (1 - (i - 1) / 14.0), width * (1 - i / 14.0), color, alpha);
            last = next;
        }
    }

    public static void ring(Vec3 c, Vec3 u, Vec3 v, double r, double width, int sides, double spin, int color,
                            double alpha) {
        if (r <= 0) return;
        for (int i = 0; i < sides; i++) {
            double a = spin + i * TAU / sides, b = spin + (i + 1) * TAU / sides;
            Vec3 da = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
            Vec3 db = u.scale(Math.cos(b)).add(v.scale(Math.sin(b)));
            quad(c.add(da.scale(r)), c.add(da.scale(r + width)), c.add(db.scale(r + width)), c.add(db.scale(r)),
                    color, alpha);
        }
    }

    /** Aro deitado no chao. */
    public static void halo(Vec3 c, double r, double width, int color, double alpha) {
        ring(c, X, Z, r, width, 40, 0, color, alpha);
    }

    public static void disc(Vec3 c, Vec3 u, Vec3 v, double r, int sides, int color, double alpha) {
        for (int i = 0; i < sides; i++) {
            double a = i * TAU / sides, b = (i + 1) * TAU / sides;
            tri(c, c.add(u.scale(Math.cos(a) * r)).add(v.scale(Math.sin(a) * r)),
                    c.add(u.scale(Math.cos(b) * r)).add(v.scale(Math.sin(b) * r)), color, alpha);
        }
    }

    public static void ball(Vec3 c, double r, int color, double alpha) {
        if (r <= 0) return;
        for (int i = 0; i < 6; i++) {
            double p = -Math.PI / 2 + i * Math.PI / 6, q = p + Math.PI / 6;
            for (int j = 0; j < 12; j++) {
                double a = j * TAU / 12, b = (j + 1) * TAU / 12;
                quad(c.add(polar(a, Math.cos(p) * r)).add(0, Math.sin(p) * r, 0),
                        c.add(polar(b, Math.cos(p) * r)).add(0, Math.sin(p) * r, 0),
                        c.add(polar(b, Math.cos(q) * r)).add(0, Math.sin(q) * r, 0),
                        c.add(polar(a, Math.cos(q) * r)).add(0, Math.sin(q) * r, 0), color, alpha);
            }
        }
    }

    /** Nucleo claro com brilho em volta. */
    public static void glow(Vec3 c, double r, int color, double alpha) {
        ball(c, r * 0.4, 0xFFE8E8, alpha);
        ball(c, r, color, alpha * 0.45);
        ball(c, r * 1.8, color, alpha * 0.14);
    }

    public static void cube(Vec3 c, double s, double yaw, int color, double alpha) {
        Vec3 u = polar(yaw, s / 2), w = polar(yaw + Math.PI / 2, s / 2), h = Y.scale(s / 2);
        Vec3[] p = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            p[i] = c.add(u.scale((i & 1) == 0 ? -1 : 1)).add(w.scale((i & 2) == 0 ? -1 : 1))
                    .add(h.scale((i & 4) == 0 ? -1 : 1));
        }
        int dark = (color >> 1) & 0x7F7F7F;
        quad(p[0], p[1], p[5], p[4], dark, alpha);
        quad(p[2], p[3], p[7], p[6], dark, alpha);
        quad(p[0], p[2], p[6], p[4], color, alpha);
        quad(p[1], p[3], p[7], p[5], color, alpha);
        quad(p[4], p[5], p[7], p[6], color, alpha);
        quad(p[0], p[1], p[3], p[2], dark, alpha);
    }

    public static void frame(Vec3 c, double s, double yaw, double width, int color, double alpha) {
        Vec3 u = polar(yaw, s / 2), w = polar(yaw + Math.PI / 2, s / 2), h = Y.scale(s / 2);
        Vec3[] p = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            p[i] = c.add(u.scale((i & 1) == 0 ? -1 : 1)).add(w.scale((i & 2) == 0 ? -1 : 1))
                    .add(h.scale((i & 4) == 0 ? -1 : 1));
        }
        for (int i = 0; i < 8; i++) {
            for (int bit = 1; bit <= 4; bit <<= 1) {
                if ((i & bit) == 0) line(p[i], p[i | bit], width, color, alpha);
            }
        }
    }

    /** Estaca ou cristal pontudo. */
    public static void spike(Vec3 base, Vec3 tip, double r, int color, double alpha) {
        Vec3 d = tip.subtract(base);
        if (d.lengthSqr() < 1.0E-6) return;
        Vec3 u = side(d.normalize()), v = u.cross(d.normalize());
        int dark = (color >> 1) & 0x7F7F7F;
        for (int i = 0; i < 4; i++) {
            double a = i * TAU / 4, b = (i + 1) * TAU / 4;
            tri(base.add(u.scale(Math.cos(a) * r)).add(v.scale(Math.sin(a) * r)),
                    base.add(u.scale(Math.cos(b) * r)).add(v.scale(Math.sin(b) * r)), tip,
                    i % 2 == 0 ? color : dark, alpha);
        }
    }

    public static void crystal(Vec3 c, Vec3 dir, double length, double r, int color, double alpha) {
        Vec3 d = dir.normalize().scale(length / 2);
        spike(c, c.add(d), r, color, alpha);
        spike(c, c.subtract(d), r, color, alpha);
    }

    public static void spiral(Vec3 base, double height, double r0, double r1, double turns, double phase,
                              double width, int color, double alpha) {
        Vec3 last = null;
        for (int i = 0; i <= 36; i++) {
            double k = i / 36.0, a = k * turns * TAU + phase, r = r0 + (r1 - r0) * k;
            Vec3 next = base.add(polar(a, r)).add(0, k * height, 0);
            if (last != null) line(last, next, width, color, alpha);
            last = next;
        }
    }

    /** Cilindro aberto de luz que some para cima. */
    public static void column(Vec3 base, double r, double height, int color, double alpha) {
        for (int i = 0; i < 14; i++) {
            double a = i * TAU / 14, b = (i + 1) * TAU / 14;
            for (int j = 0; j < 4; j++) {
                Vec3 low = Y.scale(height * j / 4), high = Y.scale(height * (j + 1) / 4);
                quad(base.add(polar(a, r)).add(low), base.add(polar(b, r)).add(low), base.add(polar(b, r)).add(high),
                        base.add(polar(a, r)).add(high), color, alpha * (1 - j / 4.0));
            }
        }
    }

    /** Grade de cupula. */
    public static void dome(Vec3 c, double r, double spin, double width, int color, double alpha) {
        for (int i = 0; i < 5; i++) {
            double p = i * Math.PI / 11;
            ring(c.add(0, Math.sin(p) * r, 0), X, Z, Math.cos(p) * r, width, 32, 0, color, alpha);
        }
        for (int i = 0; i < 6; i++) {
            ring(c, polar(spin + i * Math.PI / 6, 1), Y, r, width, 32, 0, color, alpha);
        }
    }

    /** Rachaduras no chao. */
    public static void cracks(Vec3 c, double radius, int arms, double seed, double width, int color, double alpha) {
        for (int i = 0; i < arms; i++) {
            Vec3 last = c;
            double a = i * TAU / arms + noise(seed + i);
            for (int j = 1; j <= 4; j++) {
                a += (noise(seed + i * 9 + j) - 0.5) * 1.1;
                Vec3 next = last.add(polar(a, radius / 4));
                taper(last, next, width * (1 - (j - 1) / 4.5), width * (1 - j / 4.5), color, alpha);
                last = next;
            }
        }
    }

    /** Corrente de elos alternados. */
    public static void chain(Vec3 a, Vec3 b, double size, int color, double alpha) {
        Vec3 d = b.subtract(a);
        double length = d.length();
        if (length < 0.05) return;
        d = d.scale(1 / length);
        Vec3 u = side(d), v = u.cross(d);
        int links = (int) Math.min(40, length / (size * 1.5)) + 1;
        for (int i = 0; i < links; i++) {
            Vec3 c = a.add(d.scale(length * (i + 0.5) / links));
            ring(c, d, i % 2 == 0 ? u : v, size * 0.8, size * 0.3, 8, 0, color, alpha);
        }
    }

    /** Uma folha ou petala. */
    public static void leaf(Vec3 c, Vec3 dir, double size, double twist, int color, double alpha) {
        Vec3 d = dir.normalize(), u = side(d), v = u.cross(d);
        Vec3 w = u.scale(Math.cos(twist)).add(v.scale(Math.sin(twist))).scale(size * 0.4);
        quad(c.subtract(d.scale(size / 2)), c.add(w), c.add(d.scale(size / 2)), c.subtract(w), color, alpha);
    }

    /** Desenho plano. Cada linha e uma sequencia x, y, x, y... entre -1 e 1. */
    public static void icon(double[][] art, Vec3 c, Vec3 right, Vec3 up, double size, double width, int color,
                            double alpha) {
        for (double[] path : art) {
            for (int i = 0; i + 3 < path.length; i += 2) {
                Vec3 a = c.add(right.scale(path[i] * size)).add(up.scale(path[i + 1] * size));
                Vec3 b = c.add(right.scale(path[i + 2] * size)).add(up.scale(path[i + 3] * size));
                line(a, b, width, color, alpha);
            }
        }
    }

    /** Runa sorteada pela semente. */
    public static void rune(int seed, Vec3 c, Vec3 right, Vec3 up, double size, double width, int color,
                            double alpha) {
        double x = 0, y = 1;
        for (int i = 0; i < 5; i++) {
            double nx = Math.floor(noise(seed * 13 + i) * 3) - 1, ny = Math.floor(noise(seed * 31 + i) * 5) / 2 - 1;
            line(c.add(right.scale(x * size * 0.6)).add(up.scale(y * size)),
                    c.add(right.scale(nx * size * 0.6)).add(up.scale(ny * size)), width, color, alpha);
            x = nx;
            y = ny;
        }
    }
}
