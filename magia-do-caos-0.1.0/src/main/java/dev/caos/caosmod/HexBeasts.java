package dev.caos.caosmod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

/** Dentro do Hex, monstros viram animais; fora dele, voltam a ser o que eram. */
public class HexBeasts {
    private static final String KEY = "caosOriginal";

    private static boolean insideAny(Reality r, ServerLevel level, Entity e) {
        String dim = Reality.dimOf(level);
        for (Reality.Hex h : r.hexes.values()) {
            double dx = e.getX() - h.x, dz = e.getZ() - h.z;
            if (h.dim.equals(dim) && dx * dx + dz * dz <= (double) Reality.HALF * Reality.HALF) return true;
        }
        return false;
    }

    static void sweep(MinecraftServer server, Reality r) {
        for (ServerLevel level : server.getAllLevels()) {
            List<Mob> monsters = new ArrayList<>(), disguised = new ArrayList<>();
            for (Entity e : level.getAllEntities()) {
                if (!(e instanceof Mob mob) || !mob.isAlive()) continue;
                boolean inside = insideAny(r, level, mob);
                if (mob.getPersistentData().contains(KEY)) {
                    if (!inside) disguised.add(mob);
                } else if (inside && mob instanceof Enemy && !(mob instanceof AbyssSpawn) && !Powers.boss(mob)) {
                    monsters.add(mob);
                }
            }
            monsters.forEach(m -> disguise(level, m));
            disguised.forEach(m -> reveal(level, m));
        }
    }

    private static void disguise(ServerLevel level, Mob monster) {
        CompoundTag original = new CompoundTag();
        monster.stopRiding();
        if (!monster.saveAsPassenger(original)) return;
        EntityType<?>[] kinds = {EntityType.CHICKEN, EntityType.COW, EntityType.PIG, EntityType.SHEEP};
        Entity made = kinds[monster.getRandom().nextInt(kinds.length)].create(level);
        if (!(made instanceof Mob animal)) return;
        animal.moveTo(monster.getX(), monster.getY(), monster.getZ(), monster.getYRot(), 0);
        animal.getPersistentData().put(KEY, original);
        animal.setPersistenceRequired();
        puff(level, monster);
        monster.discard();
        level.addFreshEntity(animal);
    }

    private static void reveal(ServerLevel level, Mob animal) {
        CompoundTag original = animal.getPersistentData().getCompound(KEY).copy();
        original.remove("UUID");
        var made = EntityType.create(original, level);
        if (made.isEmpty()) return;
        Entity monster = made.get();
        monster.moveTo(animal.getX(), animal.getY(), animal.getZ(), animal.getYRot(), 0);
        puff(level, animal);
        animal.discard();
        level.addFreshEntity(monster);
    }

    private static void puff(ServerLevel level, Entity at) {
        level.sendParticles(Powers.RED, at.getX(), at.getY() + at.getBbHeight() / 2, at.getZ(),
                25, 0.35, 0.5, 0.35, 0);
    }
}
