package dev.caos.caosmod.client;

import static dev.caos.caosmod.client.Vfx.*;

import dev.caos.caosmod.AstralForm;
import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.client.art.Art;
import dev.caos.caosmod.client.art.Brush;
import dev.caos.caosmod.client.art.S;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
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

    /** Gesto do corpo de cada jogador: nome e ate quando. */
    private static final Map<Integer, Gesture> GESTURES = new HashMap<>();

    private record Gesture(String name, int ticks) {}

    static String gesture(int player) {
        Gesture g = GESTURES.get(player);
        return g == null ? null : g.name;
    }

    private static Art.Anim art(FxState.Spell s) {
        if (s.spell < 0 || s.spell >= Spells.ALL.size()) return null;
        return Art.ALL.get(Spells.ALL.get(s.spell).id() + (s.hit ? "#hit" : ""));
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        Brush.sink = Vfx::quad;
        GESTURES.entrySet().removeIf(e -> e.getValue().ticks <= 1);
        GESTURES.replaceAll((id, g) -> new Gesture(g.name, g.ticks - 1));
        if (mc.level == null) {
            FxState.SPELLS.clear();
            return;
        }
        for (FxState.Spell s : FxState.SPELLS) {
            Art.Anim anim = art(s);
            if (s.spell < 0 || s.spell >= Spells.ALL.size() || ++s.age > (anim != null ? anim.life : life(s.spell))) {
                FxState.SPELLS.remove(s);
                continue;
            }
            if (anim == null) continue;
            if (s.age == 1) start(mc, s, anim);
            Entity on = mc.level.getEntity(s.entity);
            // efeitos duradouros acabam se o alvo sumir
            if (s.age > 60 && (on == null || !on.isAlive()) && !s.hit) {
                FxState.SPELLS.remove(s);
                continue;
            }
            S where = scene(mc, s, anim, 0, 0);
            int now = s.age - 1;
            for (Art.Cue cue : anim.sounds) {
                if (cue.tick() != now) continue;
                SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.parse(cue.sound()));
                if (sound != null) {
                    mc.level.playLocalSound(where.at.x, where.at.y, where.at.z, sound, SoundSource.PLAYERS,
                            cue.volume(), cue.pitch(), false);
                }
            }
            for (Art.Spray spray : anim.sprays) {
                if (now >= spray.from() && now < spray.to()) spray(mc, spray, where);
            }
        }
    }

    private static void start(Minecraft mc, FxState.Spell s, Art.Anim anim) {
        if (s.hit) return;
        // lancar de novo substitui o efeito anterior
        FxState.SPELLS.removeIf(o -> o != s && !o.hit && o.spell == s.spell && o.caster == s.caster);
        GESTURES.put(s.caster, new Gesture(anim.body, 22));
        Vec3 centre = new Vec3(s.x, s.y, s.z);
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof LivingEntity && e.isAlive() && e.getId() != s.caster && e.getId() != s.entity
                    && e.distanceToSqr(centre) <= anim.reach * anim.reach && s.near.size() < 24) {
                s.near.add(e.getId());
                s.nearAt.add(e.position().add(0, e.getBbHeight() / 2, 0));
            }
        }
    }

    private static void spray(Minecraft mc, Art.Spray spray, S where) {
        if (!(BuiltInRegistries.PARTICLE_TYPE.get(ResourceLocation.parse(spray.particle()))
                instanceof SimpleParticleType type)) {
            return;
        }
        Vec3 base = switch (spray.where()) {
            case AT -> where.at.add(0, 0.2, 0);
            case MID -> where.mid();
            case HEAD -> where.head();
            case FROM -> where.from.add(0, 0.8, 0);
            case HAND -> where.hand();
            case ABOVE -> where.at.add(0, 3, 0);
            case ORIGIN -> where.origin.add(0, 0.8, 0);
        };
        var random = mc.level.random;
        double spread = spray.spread(), speed = spray.speed();
        for (int i = 0; i < spray.count(); i++) {
            mc.level.addParticle(type, base.x + (random.nextDouble() * 2 - 1) * spread,
                    base.y + (random.nextDouble() * 2 - 1) * spread * 0.4,
                    base.z + (random.nextDouble() * 2 - 1) * spread, (random.nextDouble() * 2 - 1) * speed,
                    (random.nextDouble() * 2 - 1) * speed, (random.nextDouble() * 2 - 1) * speed);
        }
    }

    /** Junta tudo que o desenho precisa saber neste instante. */
    private static S scene(Minecraft mc, FxState.Spell s, Art.Anim anim, double time, float pt) {
        S out = new S();
        out.age = Math.max(0, s.age - 1 + pt);
        out.life = anim.life;
        out.time = time;
        out.fade = Math.max(0, Math.min(1, Math.min(out.age / 3, (anim.life - out.age) / 8)));
        out.origin = new Vec3(s.fromX, s.fromY, s.fromZ);
        Entity source = s.hit ? null : mc.level.getEntity(s.caster);
        out.from = source != null ? source.getPosition(pt) : out.origin;
        out.look = source != null ? source.getViewVector(pt) : new Vec3(0, 0, 1);
        out.camera = mc.gameRenderer.getMainCamera().getPosition();

        var effect = Spells.ALL.get(s.spell).effect();
        boolean point = s.hit || anim.fixed || effect != null && effect.aim() == SpellKit.Aim.POINT;
        Entity target = point ? null : mc.level.getEntity(s.entity);
        if (target != null) {
            out.at = target.getPosition(pt);
            out.h = s.height = target.getBbHeight();
            out.w = s.width = Math.max(0.6, target.getBbWidth());
            s.lastX = out.at.x;
            s.lastY = out.at.y;
            s.lastZ = out.at.z;
            s.placed = true;
        } else if (s.placed) { // o alvo morreu: fica onde estava
            out.at = new Vec3(s.lastX, s.lastY, s.lastZ);
            out.h = s.height;
            out.w = s.width;
        } else {
            out.at = new Vec3(s.x, s.y, s.z);
        }
        for (int i = 0; i < s.near.size(); i++) {
            Entity e = mc.level.getEntity(s.near.get(i));
            if (e != null && e.isAlive()) s.nearAt.set(i, e.getPosition(pt).add(0, e.getBbHeight() / 2, 0));
            out.near.add(s.nearAt.get(i));
        }
        return out;
    }

    /** As partes opacas (fumaca, pedra, sombra), desenhadas depois da energia. */
    static void solid(Minecraft mc, double time, float pt) {
        for (FxState.Spell s : FxState.SPELLS) {
            Art.Anim anim = art(s);
            if (anim != null && s.age > 0) anim.solid.accept(scene(mc, s, anim, time, pt));
        }
    }

    /** Forca do clarao ou do tremor para quem esta olhando. */
    private static double closeness(Minecraft mc, FxState.Spell s) {
        double d = mc.player.position().distanceTo(new Vec3(s.x, s.y, s.z));
        if (s.caster == mc.player.getId()) return 1;
        return Math.max(0, Math.min(1, (40 - d) / 24));
    }

    @EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT)
    public static class Screen {
        @SubscribeEvent
        static void flash(RenderGuiEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
            var g = e.getGuiGraphics();
            for (FxState.Spell s : FxState.SPELLS) {
                Art.Anim anim = art(s);
                if (anim == null || anim.flashAlpha == 0) continue;
                double k = (s.age - 1 + pt - anim.flashAt) / anim.flashLength;
                if (k < 0 || k >= 1) continue;
                double strength = Math.min(1, Math.min(k * 6, (1 - k) * 1.6));
                int alpha = (int) (anim.flashAlpha * strength * closeness(mc, s));
                if (alpha > 3) g.fill(0, 0, g.guiWidth(), g.guiHeight(), alpha << 24 | anim.flashColor);
            }
        }

        @SubscribeEvent
        static void shake(ViewportEvent.ComputeCameraAngles e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            double total = 0, t = mc.player.tickCount + e.getPartialTick();
            for (FxState.Spell s : FxState.SPELLS) {
                Art.Anim anim = art(s);
                if (anim == null || anim.shake == 0) continue;
                double k = (s.age - 1 + e.getPartialTick() - anim.shakeAt) / anim.shakeLength;
                if (k >= 0 && k < 1) total += anim.shake * (1 - k) * closeness(mc, s);
            }
            total = Math.min(total, 5);
            if (total <= 0) return;
            e.setPitch(e.getPitch() + (float) (Math.sin(t * 3.7) * total * 0.6));
            e.setYaw(e.getYaw() + (float) (Math.sin(t * 2.9 + 1) * total * 0.4));
            e.setRoll(e.getRoll() + (float) (Math.sin(t * 4.3 + 2) * total * 0.5));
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
        Brush.sink = Vfx::quad;
        for (FxState.Spell s : FxState.SPELLS) {
            if (s.spell < 0 || s.spell >= Spells.ALL.size()) continue;
            Art.Anim anim = art(s);
            if (anim != null) {
                if (s.age == 0) continue;
                S scene = scene(mc, s, anim, time, pt);
                anim.glow.accept(scene);
                if (!s.hit && scene.age < 12) { // o selo do livro pisca na mao
                    Vec3 c = scene.hand().add(scene.look.scale(0.25)), side = sideOf(scene.look);
                    Vec3 up = side.cross(scene.look).normalize();
                    double r = 0.3 * ease(scene.age / 6);
                    for (double[] l : Sigil.lines(s.spell)) {
                        stroke(c.add(side.scale(l[0] * r)).add(up.scale(l[1] * r)),
                                c.add(side.scale(l[2] * r)).add(up.scale(l[3] * r)), 0.008,
                                (int) (220 * (1 - scene.age / 12)));
                    }
                }
                continue;
            }
            if (s.spell >= LIFE.length) continue;
            double age = s.age + pt, t = Math.min(1, age / life(s.spell));
            double fade = Math.min(1, Math.min(age / 5, (life(s.spell) - age) / 10));
            if (fade <= 0) continue;
            int alpha = (int) (220 * fade);
            Entity target = mc.level.getEntity(s.entity);
            Vec3 at = new Vec3(s.x, s.y, s.z);
            if (target != null && (s.spell == Spells.SONHO || s.spell == Spells.POMAR)) at = target.getPosition(pt);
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
