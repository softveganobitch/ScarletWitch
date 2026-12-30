package dev.caos.caosmod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Estado visual recebido pelo cliente. Sem classes de cliente aqui. */
public class FxState {
    public static final int NONE = 0, CHARGE = 1, CAST = 2, SHIELD = 3, FLOAT = 4, HOLD = 5, DREAM = 6;

    public static class Caster {
        public int pose, target = -1, corruption, ttl = 20, shieldHit, chargeTicks;
        public boolean flying; // voo rapido, calculado no cliente
    }

    public static class Orb {
        public double x, y, z, vx, vy, vz;
        public float power;
        public int age;
    }

    public static class Impact {
        public double x, y, z;
        public float power;
        public int age;
    }

    public static final Map<Integer, Caster> CASTERS = new ConcurrentHashMap<>();
    public static final Map<Integer, Orb> ORBS = new ConcurrentHashMap<>();
    public static final Map<Integer, Impact> IMPACTS = new ConcurrentHashMap<>();
    public static final Map<Integer, Integer> FORMS = new ConcurrentHashMap<>();
}
