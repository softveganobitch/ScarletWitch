package dev.caos.caosmod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Estado visual recebido pelo cliente. Sem classes de cliente aqui. */
public class FxState {
    public static final int NONE = 0, CHARGE = 1, CAST = 2, SHIELD = 3, FLOAT = 4, HOLD = 5, DREAM = 6, BIRTH = 7, BEAM = 8, RITUAL = 9, GRIP = 10;

    public static class Spell {
        public int spell, entity, caster, age;
        public double x, y, z, fromX, fromY, fromZ;
        /** Impacto de um feitico de varios golpes. */
        public boolean hit;
        public double height = 1.8, width = 0.8;
        public double lastX, lastY, lastZ;
        public boolean placed;
        public java.util.List<Integer> near = new java.util.ArrayList<>();
        public java.util.List<net.minecraft.world.phys.Vec3> nearAt = new java.util.ArrayList<>();
    }

    public static final java.util.List<Spell> SPELLS = new java.util.concurrent.CopyOnWriteArrayList<>();
    public static volatile net.minecraft.nbt.CompoundTag openBook;

    public static class Floating {
        public int spell = -1, previous = -1, turn = 100, ttl, age;
    }

    public static final Map<Integer, Floating> BOOKS = new ConcurrentHashMap<>();
    public static volatile boolean openAstral;

    public static class Request {
        public int owner, type;
        public double x, y, z;
    }

    /** type 0 = po, 1 = despedacar, 2 = implodir, 3 = soltar os pedacos. */
    public static class Break {
        public net.minecraft.world.entity.Entity victim;
        public int type, victimId, casterId;
    }

    public static final java.util.Set<Integer> TIARAS = ConcurrentHashMap.newKeySet();
    public static final Map<Integer, Integer> SEVERED = new ConcurrentHashMap<>();
    public static final java.util.Queue<Break> BREAKS = new java.util.concurrent.ConcurrentLinkedQueue<>();
    public static final java.util.Queue<Request> REQUESTS = new java.util.concurrent.ConcurrentLinkedQueue<>();
    public static final Map<Integer, Integer> CROWNS = new ConcurrentHashMap<>();
    public static volatile java.util.List<java.util.List<org.joml.Vector3f>> runes = java.util.List.of();
    public static volatile double[] birthAt;
    public static volatile int birthAge;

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

    /** Aparencia assumida (tag vazia = normal) e a troca em andamento. */
    public static class Change {
        public net.minecraft.nbt.CompoundTag look;
        public int age;
    }

    public static final Map<Integer, net.minecraft.nbt.CompoundTag> SHAPES = new ConcurrentHashMap<>();
    public static final Map<Integer, Change> CHANGES = new ConcurrentHashMap<>();
    public static volatile net.minecraft.nbt.CompoundTag recentForms;

    public static void shape(int entity, net.minecraft.nbt.CompoundTag look) {
        Change pending = CHANGES.get(entity);
        var current = pending != null && pending.age < 10 ? pending.look
                : SHAPES.getOrDefault(entity, new net.minecraft.nbt.CompoundTag());
        if (current.equals(look)) return;
        Change change = new Change();
        change.look = look;
        CHANGES.put(entity, change);
    }

    /** Pomar e nevoa: avisos do servidor para o cliente montar. */
    public static class World {
        public int kind, owner;
        public double x, y, z, dx, dz;
    }

    public static final java.util.Queue<World> WORLD = new java.util.concurrent.ConcurrentLinkedQueue<>();
}
