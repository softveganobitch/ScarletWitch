package dev.caos.caosmod.client.art;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** O registro das animacoes, uma para cada feitico. */
public final class Art {
    /** De onde saem as particulas. */
    public enum Where { AT, MID, HEAD, FROM, HAND, ABOVE, ORIGIN }

    public record Cue(String sound, int tick, float volume, float pitch) {}

    public record Spray(String particle, Where where, int from, int to, int count, double spread, double speed) {}

    public static final class Anim {
        public final int life;
        public String body = "lancar";
        /** Ate onde procurar outros seres para o desenho. */
        public double reach = 10;
        /** O ponto fica onde estava, mesmo que o alvo se mova. */
        public boolean fixed;
        public final List<Cue> sounds = new ArrayList<>();
        public final List<Spray> sprays = new ArrayList<>();
        /** Clarao na tela: cor, forca (0-255), inicio e duracao. */
        public int flashColor, flashAlpha, flashAt, flashLength;
        public float shake;
        public int shakeAt, shakeLength;
        public Consumer<S> glow = s -> {}, solid = s -> {};

        private Anim(int life) {
            this.life = life;
        }

        public Anim body(String name) {
            body = name;
            return this;
        }

        public Anim reach(double blocks) {
            reach = blocks;
            return this;
        }

        public Anim fixed() {
            fixed = true;
            return this;
        }

        public Anim snd(String sound, int tick, double volume, double pitch) {
            sounds.add(new Cue(sound, tick, (float) volume, (float) pitch));
            return this;
        }

        public Anim dust(String particle, Where where, int from, int to, int count, double spread, double speed) {
            sprays.add(new Spray(particle, where, from, to, count, spread, speed));
            return this;
        }

        public Anim flash(int color, int alpha, int at, int length) {
            flashColor = color;
            flashAlpha = alpha;
            flashAt = at;
            flashLength = length;
            return this;
        }

        public Anim shake(double strength, int at, int length) {
            shake = (float) strength;
            shakeAt = at;
            shakeLength = length;
            return this;
        }

        public Anim glow(Consumer<S> draw) {
            glow = draw;
            return this;
        }

        public Anim solid(Consumer<S> draw) {
            solid = draw;
            return this;
        }
    }

    public static final Map<String, Anim> ALL = new HashMap<>();

    static Anim anim(String id, int life) {
        Anim anim = new Anim(life);
        ALL.put(id, anim);
        return anim;
    }

    static {
        Destruction.add();
        Protection.add();
        Mind.add();
        Curses.add();
        Change.add();
        Summon.add();
        Travel.add();
        Nature.add();
        Matter.add();
        Forbidden.add();
    }
}
