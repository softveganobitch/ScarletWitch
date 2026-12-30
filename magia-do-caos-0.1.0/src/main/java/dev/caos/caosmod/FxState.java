package dev.caos.caosmod;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Estado visual recebido pelo cliente. Sem classes de cliente aqui. */
public class FxState {
    public static final int NONE = 0, CHARGE = 1, CAST = 2, SHIELD = 3, FLOAT = 4, HOLD = 5, DREAM = 6;

    public static class Caster {
        public int pose, target = -1, corruption, ttl = 20, shieldHit, chargeTicks;
    }

    public static class Beam {
        public final float[] from, to;
        public final float power;
        public int age;

        public Beam(float[] from, float[] to, float power) {
            this.from = from;
            this.to = to;
            this.power = power;
        }
    }

    public static final Map<Integer, Caster> CASTERS = new ConcurrentHashMap<>();
    public static final List<Beam> BEAMS = new CopyOnWriteArrayList<>();
}
