package dev.caos.caosmod.client;

import static dev.caos.caosmod.client.Vfx.*;

import dev.caos.caosmod.FxState;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** O Darkhold queimado, aberto, voando em volta de quem o usa. */
final class BookFx {
    private static final double W = 0.36, H = 0.48; // uma pagina
    private static final int TURN = 14;

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            FxState.BOOKS.clear();
            return;
        }
        FxState.BOOKS.entrySet().removeIf(entry -> {
            FxState.Floating book = entry.getValue();
            book.age++;
            book.turn++;
            return --book.ttl <= 0;
        });
    }

    /** O plano do livro aberto: meio, direita, cima e a frente das paginas. */
    private record Plane(Vec3 at, Vec3 right, Vec3 up, Vec3 normal) {
        Vec3 point(double x, double y, double z) {
            return at.add(right.scale(x)).add(up.scale(y)).add(normal.scale(z));
        }
    }

    private static Plane plane(Minecraft mc, Camera camera, Player p, FxState.Floating book, float pt) {
        double age = book.age + pt, bob = Math.sin(age * 0.11) * 0.08;
        Vec3 at;
        double size = 1;
        if (p == mc.player && mc.options.getCameraType().isFirstPerson()) {
            size = 0.6;
            Vec3 look = p.getViewVector(pt), side = sideOf(look);
            at = p.getEyePosition(pt).add(look.scale(1.25)).add(side.scale(-0.8 + Math.sin(age * 0.05) * 0.08))
                    .add(0, -0.45 + bob, 0);
        } else {
            double a = age * 0.045;
            at = p.getPosition(pt).add(Math.cos(a) * 1.35, 1.25 + bob, Math.sin(a) * 1.35);
        }
        // as paginas se viram para quem olha, um pouco inclinadas
        Vec3 normal = camera.getPosition().subtract(at).normalize().add(0, 0.25, 0).normalize();
        Vec3 right = new Vec3(0, 1, 0).cross(normal);
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
        return new Plane(at, right.scale(size), normal.cross(right).scale(size), normal.scale(size));
    }

    private static double noise(int i) {
        double v = Math.sin(i * 127.1) * 43758.5453;
        return v - Math.floor(v);
    }

    private static void flat(Plane p, double x1, double y1, double x2, double y2, double z, int r, int g, int b) {
        quad(p.point(x1, y1, z), p.point(x2, y1, z), p.point(x2, y2, z), p.point(x1, y2, z), r, g, b, 255);
    }

    private static void ink(Plane p, double x1, double y1, double x2, double y2, double width, double z,
                            int r, int g, int b) {
        double dx = x2 - x1, dy = y2 - y1, length = Math.hypot(dx, dy);
        if (length < 1.0E-5) return;
        double sx = -dy / length * width, sy = dx / length * width;
        quad(p.point(x1 + sx, y1 + sy, z), p.point(x2 + sx, y2 + sy, z), p.point(x2 - sx, y2 - sy, z),
                p.point(x1 - sx, y1 - sy, z), r, g, b, 255);
    }

    /** Uma pagina em tiras, com a borda de fora rasgada e chamuscada. */
    private static void page(Plane p, int side) {
        int strips = 9;
        for (int i = 0; i < strips; i++) {
            double x1 = side * W * i / strips, x2 = side * W * (i + 1) / strips;
            double top = H / 2 - noise(i + side * 20) * 0.035 - (i == strips - 1 ? 0.04 : 0);
            double bottom = -H / 2 + noise(i + side * 40) * 0.035 + (i == strips - 1 ? 0.05 : 0);
            int shade = 150 - i * 6 + (int) (noise(i + side * 7) * 20);
            flat(p, x1, bottom, x2, top, 0, shade, shade * 4 / 5, shade * 3 / 5);
            flat(p, x1, top - 0.03 - noise(i + 3) * 0.02, x2, top, 0.002, 28, 14, 10);
            flat(p, x1, bottom, x2, bottom + 0.03 + noise(i + 9) * 0.02, 0.002, 28, 14, 10);
        }
        flat(p, side * (W - 0.035), -H / 2 + 0.06, side * W, H / 2 - 0.05, 0.003, 34, 18, 12);
        for (int i = 0; i < 9; i++) { // manchas de queimado
            double x = side * (0.03 + noise(i + side * 61) * (W - 0.07));
            double y = (noise(i + side * 83) - 0.5) * (H - 0.08), r = 0.008 + noise(i + 5) * 0.014;
            flat(p, x - r, y - r * 0.7, x + r, y + r * 0.7, 0.0035, 92, 58, 40);
        }
    }

    private static void writing(Plane p, int side, int seed, double fromY, int rows) {
        for (int row = 0; row < rows; row++) {
            double y = fromY - row * 0.032, x = 0.045;
            for (int word = 0; x < W - 0.07; word++) {
                double length = 0.015 + noise(seed * 31 + row * 11 + word) * 0.05;
                double end = Math.min(W - 0.06, x + length);
                ink(p, side * x, y, side * end, y + (noise(seed + word + row) - 0.5) * 0.008, 0.0045, 0.006,
                        46, 14, 10);
                x = end + 0.014;
            }
        }
    }

    static void paper(Minecraft mc, Camera camera, float pt) {
        FxState.BOOKS.forEach((id, book) -> {
            if (!(mc.level.getEntity(id) instanceof Player player)) return;
            Plane p = plane(mc, camera, player, book, pt);
            // capa escura, maior que as paginas
            flat(p, -W - 0.05, -H / 2 - 0.035, W + 0.05, H / 2 + 0.035, -0.02, 26, 10, 9);
            flat(p, -0.03, -H / 2 - 0.05, 0.03, H / 2 + 0.05, -0.015, 45, 16, 12);
            page(p, -1);
            page(p, 1);
            ink(p, 0, -H / 2 + 0.02, 0, H / 2 - 0.02, 0.008, 0.008, 40, 20, 14);
            writing(p, -1, book.spell, H / 2 - 0.07, 11);
            for (double[] l : Sigil.lines(book.spell)) {
                double cx = W / 2 - 0.005, cy = 0.06, r = 0.125;
                ink(p, cx + l[0] * r, cy + l[1] * r, cx + l[2] * r, cy + l[3] * r, 0.0042, 0.007, 70, 6, 8);
            }
            writing(p, 1, book.spell + 50, -0.1, 3);
            if (book.turn < TURN && book.previous >= 0) { // a folha virando sozinha
                double k = (book.turn + pt) / TURN, a = Math.PI * Math.min(1, k * k * (3 - 2 * k));
                Vec3 across = p.right.scale(Math.cos(a)).add(p.normal.scale(Math.sin(a)));
                Vec3 bend = p.normal.scale(Math.sin(a) * 0.06);
                for (int i = 0; i < 6; i++) {
                    double u1 = i / 6.0, u2 = (i + 1) / 6.0;
                    Vec3 one = p.point(0, 0, 0.012).add(across.scale(W * u1)).add(bend.scale(Math.sin(u1 * Math.PI)));
                    Vec3 two = p.point(0, 0, 0.012).add(across.scale(W * u2)).add(bend.scale(Math.sin(u2 * Math.PI)));
                    Vec3 half = p.up.scale(H / 2 - 0.035);
                    int shade = 165 - i * 8;
                    quad(one.subtract(half), two.subtract(half), two.add(half), one.add(half),
                            shade, shade * 4 / 5, shade * 3 / 5, 255);
                }
            }
        });
    }

    /** Brasas saindo das bordas e um brilho fraco atras. */
    static void embers(Minecraft mc, Camera camera, double time, float pt) {
        FxState.BOOKS.forEach((id, book) -> {
            if (!(mc.level.getEntity(id) instanceof Player player)) return;
            Plane p = plane(mc, camera, player, book, pt);
            for (int i = 0; i < 18; i++) {
                double life = (time * 0.025 + noise(i)) % 1.0;
                double x = (noise(i + 100) - 0.5) * 2 * (W + 0.03);
                double y = (i % 2 == 0 ? 1 : -1) * H / 2 + life * 0.3;
                Vec3 at = p.point(x + Math.sin(time * 0.1 + i) * 0.03, y, 0.01);
                double r = 0.012 * (1 - life);
                quad(at.add(p.up.scale(r * 1.6)), at.add(p.right.scale(r)), at.subtract(p.up.scale(r * 1.6)),
                        at.subtract(p.right.scale(r)), 255, 100 + (int) (noise(i + 7) * 80), 30,
                        (int) (255 * (1 - life)));
            }
            if (book.turn < TURN) { // contorno aceso na troca de pagina
                double x = W + 0.07, y = H / 2 + 0.06;
                Vec3[] edge = {p.point(-x, -y, 0), p.point(x, -y, 0), p.point(x, y, 0), p.point(-x, y, 0)};
                for (int i = 0; i < 4; i++) stroke(edge[i], edge[(i + 1) % 4], 0.012, 220 - book.turn * 15);
            }
        });
    }
}
