package dev.caos.caosmod.client;

import static dev.caos.caosmod.client.Vfx.*;

import dev.caos.caosmod.AstralForm;
import dev.caos.caosmod.FxState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Animacoes dos feiticos do Darkhold. */
public class SpellFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);
    /** Duracao em ticks de cada efeito, na ordem de Grimoire.NAMES. */
    private static final int[] LIFE = {25, 25, 40, 200, 25, 300, 40, 30, 35, 300, 30, 60};

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        for (FxState.Spell s : FxState.SPELLS) {
            if (s.spell < 0 || s.spell >= LIFE.length || ++s.age > LIFE[s.spell]) {
                FxState.SPELLS.remove(s);
                continue;
            }
        }
    }

    private static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** Circulo ritual girando no chao. */
    private static void circle(Vec3 at, double radius, double time, int alpha) {
        ring(at, X, Z, radius * 0.93, radius, 40, 0, alpha);
        ring(at, X, Z, radius * 0.62, radius * 0.66, 40, 0, alpha * 2 / 3);
        ring(at, X, Z, radius * 0.6, radius * 0.63, 3, time * 0.05, alpha);
        ring(at, X, Z, radius * 0.6, radius * 0.63, 3, time * 0.05 + Math.PI / 3, alpha);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 - time * 0.03;
            Vec3 in = at.add(Math.cos(a) * radius * 0.72, 0, Math.sin(a) * radius * 0.72);
            Vec3 out = at.add(Math.cos(a + 0.1) * radius * 0.88, 0, Math.sin(a + 0.1) * radius * 0.88);
            stroke(in, out, radius * 0.025, alpha);
            stroke(in, at.add(Math.cos(a + 0.2) * radius * 0.74, 0, Math.sin(a + 0.2) * radius * 0.74),
                    radius * 0.018, alpha);
        }
    }

    private static void thread(Vec3 from, Vec3 to, double time, int strands, int alpha) {
        for (int i = 0; i < strands; i++) {
            flame(from, to, 0.04, 0.35, time * 0.4 + i * 2.1, alpha);
        }
    }

    static void render(Minecraft mc, double time, float pt) {
        for (FxState.Spell s : FxState.SPELLS) {
            if (s.spell < 0 || s.spell >= LIFE.length) continue;
            double age = s.age + pt, t = Math.min(1, age / LIFE[s.spell]);
            double fade = Math.min(1, Math.min(age / 5, (LIFE[s.spell] - age) / 10));
            if (fade <= 0) continue;
            int alpha = (int) (220 * fade);
            Entity target = mc.level.getEntity(s.entity);
            Vec3 at = target != null && s.spell != 0 && s.spell != 2 && s.spell != 4 && s.spell != 11
                    && s.spell != 9 && s.spell != 10 ? target.getPosition(pt) : new Vec3(s.x, s.y, s.z);
            double height = target != null ? target.getBbHeight() : 1.8;
            double width = target != null ? Math.max(0.6, target.getBbWidth()) : 0.8;
            Vec3 middle = at.add(0, height / 2, 0), head = at.add(0, height * 0.88, 0);
            Vec3 caster = new Vec3(s.fromX, s.fromY, s.fromZ);
            Entity source = mc.level.getEntity(s.caster);
            if (source != null) caster = source.getPosition(pt);
            if (age < 24) { // todo feitico comeca com um circulo sob quem lanca
                circle(caster.add(0, 0.06, 0), 0.4 + 1.2 * ease(age / 8), time, (int) (200 * (1 - age / 24)));
            }
            Vec3 chest = caster.add(0, 1.2, 0);
            switch (s.spell) {
                case 0 -> { // duplo que se separa
                    for (int i = 0; i < 3; i++) {
                        double rise = ease(t * 1.4 - i * 0.2);
                        ring(at.add(0, rise * 2, 0), X, Z, 0.55, 0.62, 28, 0, (int) (alpha * (1 - rise * 0.6)));
                    }
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4 + time * 0.2;
                        Vec3 low = at.add(Math.cos(a) * 0.6, 0, Math.sin(a) * 0.6);
                        flame(low, low.add(0, 2.2 * ease(t * 2), 0), 0.05, 0.15, time * 0.5 + i, alpha);
                    }
                }
                case 1 -> thread(chest, head, time, 3, alpha);
                case 2 -> { // portais de onde saem as criaturas
                    double r = 1.6 * ease(age / 10) * fade;
                    Vec3 ground = at.add(0, 0.08, 0);
                    circle(ground, r, time * 3, alpha);
                    for (int i = 0; i < 14; i++) {
                        double a = i * Math.PI * 2 / 14 + time * 0.12;
                        Vec3 rim = ground.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        flame(rim, rim.add(0, 1.4 + Math.sin(time * 0.3 + i), 0), 0.12, 0.25, time * 0.6 + i, alpha);
                    }
                }
                case 4 -> { // espelho que se abre e estilhaca
                    Vec3 mirror = at.add(0, 1, 0);
                    Vec3 face = chest.subtract(mirror).multiply(1, 0, 1);
                    Vec3 u = face.lengthSqr() < 0.01 ? X : sideOf(face.normalize());
                    double open = ease(age / 6) * fade;
                    ring(mirror, u.scale(0.7), Y.scale(1.25), 0.92 * open, open, 32, 0, alpha);
                    ring(mirror, u.scale(0.7), Y.scale(1.25), 0, 0.92 * open, 32, 0, alpha / 4);
                    for (int i = 0; i < 16; i++) {
                        double a = i * 2.39996;
                        Vec3 shard = mirror.add(u.scale(Math.cos(a) * (0.5 + t * 2)))
                                .add(0, Math.sin(a) * (0.8 + t * 1.5) - t * t, 0);
                        stroke(shard, shard.add(u.scale(0.15)).add(0, 0.22, 0), 0.04, alpha);
                    }
                }
                case 10 -> circle(at.add(0, 0.05, 0), 1.4 * ease(age / 10), time, alpha);
                case 11 -> { // ruina: ondas de choque e colunas
                    Vec3 ground = at.add(0, 0.1, 0);
                    for (int w = 0; w < 3; w++) {
                        double k = ease(t * 1.6 - w * 0.25);
                        if (k <= 0 || k >= 1) continue;
                        ring(ground, X, Z, 13 * k, 13 * k + 0.6, 64, 0, (int) (alpha * (1 - k)));
                    }
                    for (int i = 0; i < 24; i++) {
                        double a = i * 2.39996, r = 2 + (i % 6) * 1.7;
                        double rise = ease((t - (r - 2) / 20.0) * 3);
                        Vec3 foot = at.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        flame(foot, foot.add(0, 4 * rise, 0), 0.35, 0.3, time * 0.4 + i, alpha);
                    }
                    sphere(at.add(0, 1, 0), 1 + 4 * ease(t * 2), 230, 20, 50, (int) (60 * (1 - t)));
                }
                default -> {}
            }
        }
        forms(mc, time, pt);
    }

    /** Livro aberto, paginas e runas ao redor da forma astral que estuda. */
    private static void forms(Minecraft mc, double time, float pt) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof AstralForm form)) continue;
            Vec3 at = form.getPosition(pt).add(0, Math.sin((form.tickCount + pt) * 0.07) * 0.08, 0);
            circle(at.add(0, 0.05, 0), 0.9, time, 110);
            if (form.mode() != AstralForm.STUDY) continue;
            Vec3 look = Vec3.directionFromRotation(0, form.getYRot());
            Vec3 side = sideOf(look);
            Vec3 book = at.add(look.scale(0.65)).add(0, 0.95, 0);
            for (int half = -1; half <= 1; half += 2) {
                Vec3 outer = side.scale(0.32 * half);
                Vec3 near = book.add(look.scale(-0.2)), far = book.add(look.scale(0.2)).add(0, 0.1, 0);
                quad(near, far, far.add(outer).add(0, 0.08, 0), near.add(outer).add(0, 0.08, 0), 90, 8, 14, 230);
                for (int line = 1; line <= 4; line++) { // linhas escritas
                    Vec3 from = near.lerp(far, line / 5.0).add(outer.scale(0.15)).add(0, 0.03, 0);
                    stroke(from, from.add(outer.scale(0.7)).add(0, 0.05, 0), 0.008, 220);
                }
            }
            double flip = (time * 0.04) % 1.0; // pagina virando
            Vec3 tip = side.scale(Math.cos(flip * Math.PI) * 0.3).add(0, Math.sin(flip * Math.PI) * 0.3 + 0.08, 0);
            quad(book.add(look.scale(-0.18)), book.add(look.scale(0.18)).add(0, 0.09, 0),
                    book.add(look.scale(0.18)).add(tip), book.add(look.scale(-0.18)).add(tip), 255, 170, 180, 90);
            for (int i = 0; i < 5; i++) { // runas orbitando
                double a = i * Math.PI * 2 / 5 + time * 0.04;
                Vec3 rune = at.add(Math.cos(a) * 1.25, 1.2 + Math.sin(time * 0.07 + i) * 0.25, Math.sin(a) * 1.25);
                Vec3 u = new Vec3(-Math.sin(a), 0, Math.cos(a));
                ring(rune, u, Y, 0.15, 0.17, 12, 0, 200);
                stroke(rune.add(0, -0.11, 0), rune.add(0, 0.11, 0), 0.012, 230);
                stroke(rune.add(0, 0.11, 0), rune.add(u.scale(0.08)).add(0, 0.02, 0), 0.012, 230);
                if (i % 2 == 0) stroke(rune, rune.add(u.scale(-0.09)).add(0, -0.06, 0), 0.012, 230);
            }
        }
    }
}
