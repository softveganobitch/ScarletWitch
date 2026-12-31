package dev.caos.caosmod.client;

import static dev.caos.caosmod.client.Vfx.*;

import dev.caos.caosmod.AstralForm;
import dev.caos.caosmod.FxState;
import dev.caos.caosmod.SpellKit;
import dev.caos.caosmod.Spells;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Animacoes dos feiticos do Darkhold. */
public class SpellFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);
    /** Duracao em ticks dos efeitos especiais, na ordem da lista de Spells; os demais duram 40. */
    private static final int[] LIFE = {25, 25, 40, 200, 300, 60};

    private static int life(int spell) {
        return spell < LIFE.length ? LIFE[spell] : 40;
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        for (FxState.Spell s : FxState.SPELLS) {
            if (s.spell < 0 || s.spell >= Spells.ALL.size() || ++s.age > life(s.spell)) {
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

    /** O selo do feitico flutuando acima de onde ele age. */
    private static void seal(Minecraft mc, int spell, Vec3 at, double height, double width, double time,
                             double fade, int alpha) {
        Vec3 centre = at.add(0, height + 0.75, 0);
        Vec3 face = mc.gameRenderer.getMainCamera().getPosition().subtract(centre).multiply(1, 0, 1);
        Vec3 side = face.lengthSqr() < 0.01 ? X : sideOf(face.normalize());
        double r = (0.35 + width * 0.25) * ease(fade), c = Math.cos(time * 0.08), n = Math.sin(time * 0.08);
        for (double[] l : Sigil.lines(spell)) {
            Vec3 a = centre.add(side.scale((l[0] * c - l[1] * n) * r)).add(0, (l[0] * n + l[1] * c) * r, 0);
            Vec3 b = centre.add(side.scale((l[2] * c - l[3] * n) * r)).add(0, (l[2] * n + l[3] * c) * r, 0);
            stroke(a, b, 0.014, alpha);
        }
    }

    /** Cada capitulo do livro tem o seu movimento. */
    private static void chapter(int category, Vec3 at, double height, double width, double time, double t,
                                int alpha) {
        Vec3 middle = at.add(0, height / 2, 0);
        double grow = ease(t * 2);
        switch (category) {
            case 0 -> { // destruicao: estacas convergindo e um estouro
                for (int i = 0; i < 12; i++) {
                    double a = i * 2.39996;
                    Vec3 dir = new Vec3(Math.cos(a), Math.sin(i * 1.7) * 0.8, Math.sin(a)).normalize();
                    flame(middle.add(dir.scale(3 * (1 - grow) + 0.2)), middle.add(dir.scale(4 * (1 - grow) + 0.9)),
                            0.09, 0.15, time + i, alpha);
                }
                sphere(middle, 0.2 + 2.2 * ease((t - 0.45) * 2), 230, 20, 50, (int) (alpha * 0.4 * (1 - t)));
            }
            case 1 -> { // protecao: aros formando uma cupula
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 6 + time * 0.05;
                    ring(middle, new Vec3(Math.cos(a), 0, Math.sin(a)), Y, grow * (width + 0.7),
                            grow * (width + 0.76), 28, 0, alpha / 2);
                }
                sphere(middle, grow * (width + 0.72), 200, 10, 40, alpha / 6);
            }
            case 2 -> { // mente: fios rodando a cabeca e aneis subindo
                Vec3 head = at.add(0, height * 0.9, 0);
                for (int i = 0; i < 3; i++) {
                    double k = (t * 2 + i / 3.0) % 1.0;
                    ring(head.add(0, k * 0.8 - 0.2, 0), X, Z, width * (0.3 + k * 0.5), width * (0.34 + k * 0.5),
                            24, 0, (int) (alpha * (1 - k)));
                }
                for (int i = 0; i < 6; i++) {
                    double a = time * 0.25 + i * Math.PI / 3;
                    flame(head.add(Math.cos(a) * width, 0, Math.sin(a) * width),
                            head.add(Math.cos(a + 1.4) * width * 0.7, 0.2, Math.sin(a + 1.4) * width * 0.7),
                            0.03, 0.12, time + i, alpha);
                }
            }
            case 3 -> { // maldicoes: correntes escorrendo de cima
                for (int i = 0; i < 9; i++) {
                    double a = i * Math.PI * 2 / 9 + time * 0.04, r = width * 0.75;
                    Vec3 top = at.add(Math.cos(a) * r, height + 0.6, Math.sin(a) * r);
                    Vec3 low = top.add(0, -(height + 0.6) * grow, 0);
                    flame(top, low, 0.035, 0.18, time * 0.3 + i, alpha);
                    ring(low, X, Y, 0.07, 0.1, 8, time * 0.2, alpha);
                }
            }
            case 4 -> { // transformacao: espiral dupla dos pes a cabeca
                for (int strand = 0; strand < 2; strand++) {
                    Vec3 last = null;
                    for (int i = 0; i <= 26; i++) {
                        double u = i / 26.0 * grow, a = u * Math.PI * 5 + strand * Math.PI + time * 0.3;
                        double r = width * 0.8 * (1 - 0.3 * u);
                        Vec3 next = at.add(Math.cos(a) * r, u * (height + 0.3), Math.sin(a) * r);
                        if (last != null) flame(last, next, 0.08, 0.02, time + i, alpha);
                        last = next;
                    }
                }
                sphere(middle, width * (0.5 + t), 255, 90, 110, (int) (120 * Math.max(0, 1 - Math.abs(t - 0.5) * 4)));
            }
            case 5 -> { // invocacao: circulos no chao e colunas
                circle(at.add(0, 0.07, 0), 2.6 * grow, time * 2, alpha);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    Vec3 foot = at.add(Math.cos(a) * 2.2 * grow, 0, Math.sin(a) * 2.2 * grow);
                    flame(foot, foot.add(0, 2.4 * Math.sin(Math.PI * t), 0), 0.22, 0.2, time * 0.5 + i, alpha);
                }
            }
            case 6 -> { // movimento: riscos de velocidade
                for (int i = 0; i < 14; i++) {
                    double a = i * 2.39996, k = (t * 2.5 + i * 0.13) % 1.0;
                    Vec3 low = at.add(Math.cos(a) * width, k * height * 1.6 - 0.3, Math.sin(a) * width);
                    flame(low, low.add(0, 0.7, 0), 0.04, 0.05, time + i, (int) (alpha * (1 - k)));
                }
                ring(at.add(0, 0.1, 0), X, Z, 2 * grow, 2 * grow + 0.15, 40, 0, (int) (alpha * (1 - t)));
            }
            case 7 -> { // natureza: petalas em redemoinho
                for (int i = 0; i < 28; i++) {
                    double a = i * 2.39996 + time * 0.12, r = 0.4 + 2.2 * grow * ((i % 7) / 7.0 + 0.2);
                    Vec3 p = at.add(Math.cos(a) * r, 0.2 + (i % 5) * 0.35 + Math.sin(time * 0.1 + i) * 0.2,
                            Math.sin(a) * r);
                    Vec3 u = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(0.1);
                    red(p.subtract(u), p.add(0, 0.06, 0), p.add(u), p.add(0, -0.06, 0), alpha);
                }
            }
            case 8 -> { // materia: blocos de luz se montando
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5 + time * 0.06, r = 0.5 + 2 * (1 - grow);
                    Vec3 p = middle.add(Math.cos(a) * r, Math.sin(i * 1.9) * height * 0.5, Math.sin(a) * r);
                    Vec3 u = new Vec3(Math.cos(a + time * 0.1), 0, Math.sin(a + time * 0.1));
                    Vec3 v = new Vec3(-u.z, 0, u.x);
                    ring(p, u, Y, 0.12, 0.17, 4, Math.PI / 4, alpha);
                    ring(p, v, Y, 0.12, 0.17, 4, Math.PI / 4, alpha);
                    ring(p.add(0, 0.11, 0), u, v, 0.12, 0.17, 4, Math.PI / 4, alpha);
                    ring(p.add(0, -0.11, 0), u, v, 0.12, 0.17, 4, Math.PI / 4, alpha);
                }
            }
            default -> { // proibidos: tudo escurece e racha
                sphere(middle, 0.3 + 5 * grow, 150, 0, 20, (int) (alpha * 0.25 * (1 - t)));
                for (int i = 0; i < 16; i++) {
                    double a = i * 2.39996, r = (1.5 + i % 4) * grow;
                    Vec3 mid = at.add(Math.cos(a) * r * 0.5, 0.1, Math.sin(a) * r * 0.5);
                    Vec3 end = at.add(Math.cos(a + 0.35) * r, 0.1, Math.sin(a + 0.35) * r);
                    stroke(at.add(0, 0.1, 0), mid, 0.05, alpha);
                    stroke(mid, end, 0.03, alpha);
                    flame(end, end.add(0, 2.5 * Math.sin(Math.PI * t), 0), 0.15, 0.25, time * 0.6 + i, alpha);
                }
                circle(at.add(0, 0.06, 0), 3 * grow, -time, alpha);
            }
        }
    }

    static void render(Minecraft mc, double time, float pt) {
        for (FxState.Spell s : FxState.SPELLS) {
            if (s.spell < 0 || s.spell >= Spells.ALL.size()) continue;
            double age = s.age + pt, t = Math.min(1, age / life(s.spell));
            double fade = Math.min(1, Math.min(age / 5, (life(s.spell) - age) / 10));
            if (fade <= 0) continue;
            int alpha = (int) (220 * fade);
            Entity target = mc.level.getEntity(s.entity);
            var effect = Spells.ALL.get(s.spell).effect();
            SpellKit.Aim aim = effect == null ? null : effect.aim();
            Vec3 at = new Vec3(s.x, s.y, s.z);
            if (target != null && (s.spell == Spells.SONHO || s.spell == Spells.POMAR || aim == SpellKit.Aim.SELF
                    || aim == SpellKit.Aim.ENTITY || aim == SpellKit.Aim.CONTROL)) {
                at = target.getPosition(pt);
            }
            if (aim == SpellKit.Aim.POINT) target = null; // o ponto nao tem o tamanho de quem lanca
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
                case Spells.ASTRAL -> { // duplo que se separa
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
                case Spells.SONHO -> thread(chest, head, time, 3, alpha);
                case Spells.CRIATURAS -> { // portais de onde saem as criaturas
                    double r = 1.6 * ease(age / 10) * fade;
                    Vec3 ground = at.add(0, 0.08, 0);
                    circle(ground, r, time * 3, alpha);
                    for (int i = 0; i < 14; i++) {
                        double a = i * Math.PI * 2 / 14 + time * 0.12;
                        Vec3 rim = ground.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        flame(rim, rim.add(0, 1.4 + Math.sin(time * 0.3 + i), 0), 0.12, 0.25, time * 0.6 + i, alpha);
                    }
                }
                case Spells.POMAR -> circle(at.add(0, 0.05, 0), 2 * ease(age / 20), time, alpha);
                case Spells.NEVOA -> circle(at.add(0, 0.05, 0), 2.5 * ease(age / 20), time, alpha);
                case Spells.RUINA -> { // ruina: ondas de choque e colunas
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
                default -> {
                    boolean onSelf = aim == SpellKit.Aim.SELF;
                    Vec3 centre = onSelf ? caster : at;
                    double h = onSelf ? 1.8 : height, w = onSelf ? 0.8 : width;
                    if (!onSelf) thread(chest, centre.add(0, h / 2, 0), time, 2, (int) (alpha * (1 - t)));
                    seal(mc, s.spell, centre, h, w, time, fade, alpha);
                    chapter(Spells.ALL.get(s.spell).category(), centre, h, w, time, t, alpha);
                }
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
