package dev.caos.caosmod.client;

import static dev.caos.caosmod.client.Vfx.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** A nevoa escarlate: uma massa enorme que avanca rente ao chao. */
public class MistFx {
    private static final int LIFE = 600, PUFFS = 420;

    private static class Cloud {
        Vec3 origin, dir;
        int age;
    }

    private record Puff(Vec3 at, double size, int red, int alpha, double distance) {}

    private static final List<Cloud> CLOUDS = new ArrayList<>();

    static void start(Vec3 origin, Vec3 dir) {
        Cloud cloud = new Cloud();
        cloud.origin = origin;
        cloud.dir = dir;
        CLOUDS.add(cloud);
    }

    static void clear() {
        CLOUDS.clear();
    }

    static void tick() {
        CLOUDS.removeIf(cloud -> ++cloud.age > LIFE);
    }

    private static Vec3 center(Cloud cloud, double age) {
        return cloud.origin.add(cloud.dir.scale(Math.min(age * 0.05, 20)));
    }

    private static double radius(double age) {
        return 4 + 28 * Math.min(1, age / 100.0);
    }

    private static double fade(double age) {
        return Math.max(0, Math.min(1, Math.min(age / 30, (LIFE - age) / 80)));
    }

    private static double ground(Minecraft mc, double x, double z, double fallback) {
        int y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        return Math.abs(y - fallback) > 14 ? fallback : y;
    }

    /** Clareiras vermelhas dentro da massa (passe aditivo). */
    static void flashes(Minecraft mc, double time, float pt) {
        for (Cloud cloud : CLOUDS) {
            double age = cloud.age + pt, radius = radius(age), strength = fade(age);
            Vec3 center = center(cloud, age);
            long beat = (long) (time / 5);
            for (int i = 0; i < 7; i++) {
                double seed = ((beat * 31 + i * 17) * 0.6180339887) % 1.0;
                double a = seed * Math.PI * 2 + i, r = radius * ((seed * 7 + i * 0.13) % 1.0);
                double x = center.x + Math.cos(a) * r, z = center.z + Math.sin(a) * r;
                Vec3 from = new Vec3(x, ground(mc, x, z, center.y) + 0.6, z);
                int alpha = (int) (200 * strength * (1 - (time % 5) / 5));
                for (int k = 0; k < 2; k++) {
                    flame(from, from.add(Math.cos(a + k * 2.5) * 4, 0.5 + k, Math.sin(a + k * 2.5) * 4),
                            0.09, 0.7, time * 0.6 + i + k, alpha);
                }
            }
        }
    }

    /** O corpo da nevoa: milhares de baforadas macias, desenhadas de tras para frente. */
    static void body(Minecraft mc, Camera camera, double time, float pt) {
        if (CLOUDS.isEmpty()) return;
        Vec3 eye = camera.getPosition();
        Vec3 right = new Vec3(camera.getLeftVector()).scale(-1), up = new Vec3(camera.getUpVector());
        List<Puff> puffs = new ArrayList<>();
        for (Cloud cloud : CLOUDS) {
            double age = cloud.age + pt, radius = radius(age), strength = fade(age);
            Vec3 center = center(cloud, age);
            for (int i = 0; i < PUFFS; i++) {
                double seed = (i * 0.6180339887) % 1.0;
                double a = i * 2.39996 + time * 0.0025 * (i % 2 == 0 ? 1 : -1);
                double r = radius * Math.sqrt((i + 0.5) / PUFFS);
                double x = center.x + Math.cos(a) * r + Math.sin(time * 0.02 + i) * 0.8;
                double z = center.z + Math.sin(a) * r + Math.cos(time * 0.017 + i * 2) * 0.8;
                double billow = 0.5 + 0.5 * Math.sin(time * 0.03 + i * 1.7);
                double size = 2.2 + seed * 2.6 + billow;
                double lift = 0.5 + seed * seed * 4 + billow * 0.8; // algumas sobem como colunas
                Vec3 at = new Vec3(x, ground(mc, x, z, center.y) + lift, z);
                double distance = at.distanceTo(eye);
                double near = Math.min(1, Math.max(0.08, (distance - 2) / 9)); // nao tapa a tela toda
                int alpha = (int) (105 * strength * near * (1 - 0.45 * seed * seed));
                puffs.add(new Puff(at, size, 70 + (int) (120 * billow * (1 - seed)), alpha, distance));
            }
        }
        puffs.sort((a, b) -> Double.compare(b.distance(), a.distance()));
        int sides = 10;
        for (Puff puff : puffs) {
            for (int s = 0; s < sides; s++) {
                double a = s * Math.PI * 2 / sides, b = (s + 1) * Math.PI * 2 / sides, m = (a + b) / 2;
                softVertex(puff.at(), puff.red(), 4, 10, puff.alpha());
                softVertex(rim(puff, right, up, a), puff.red() / 2, 0, 4, 0);
                softVertex(rim(puff, right, up, m), puff.red() / 2, 0, 4, 0);
                softVertex(rim(puff, right, up, b), puff.red() / 2, 0, 4, 0);
            }
        }
    }

    private static Vec3 rim(Puff puff, Vec3 right, Vec3 up, double angle) {
        return puff.at().add(right.scale(Math.cos(angle) * puff.size()))
                .add(up.scale(Math.sin(angle) * puff.size() * 0.75));
    }
}
