package dev.caos.caosmod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/** Pomar ilusorio: so os olhos veem (os blocos mudam apenas no cliente). */
public class Orchard {
    private static final int LIFE = 6000, RADIUS = 64;

    private record Grove(ServerLevel level, Vec3 center, int owner, long end) {}

    private static final Map<UUID, Grove> GROVES = new HashMap<>();

    static void cast(ServerPlayer p, ChaosData d, int cost) {
        if (GROVES.containsKey(p.getUUID())) {
            dispel(GROVES.remove(p.getUUID()));
            return;
        }
        if (!Powers.spend(p, d, cost)) return;
        ServerLevel level = p.serverLevel();
        Grove grove = new Grove(level, p.position(), p.getId(), level.getGameTime() + LIFE);
        GROVES.put(p.getUUID(), grove);
        send(grove, 22);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM,
                SoundSource.PLAYERS, 2F, 0.8F);
        Dark.corrupt(p, d, 5);
        Progression.addXp(p, 10);
    }

    private static void send(Grove grove, int kind) {
        var packet = new Net.Fx(kind, grove.owner(), grove.center().toVector3f(), new Vector3f(), 0F);
        for (ServerPlayer other : grove.level().players()) {
            if (other.position().distanceTo(grove.center()) < 160) PacketDistributor.sendToPlayer(other, packet);
        }
    }

    private static void dispel(Grove grove) {
        send(grove, 23);
        Vec3 c = grove.center();
        grove.level().playSound(null, c.x, c.y, c.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 3F, 0.6F);
    }

    static void tick() {
        GROVES.entrySet().removeIf(entry -> {
            Grove grove = entry.getValue();
            long time = grove.level().getGameTime();
            var owner = grove.level().getServer().getPlayerList().getPlayer(entry.getKey());
            if (time >= grove.end() || owner == null || owner.level() != grove.level()) {
                dispel(grove);
                return true;
            }
            if (time % 40 == 0) send(grove, 22); // para quem chegar depois
            if (time % 20 == 0) { // ninguem briga no pomar
                for (Mob mob : grove.level().getEntitiesOfClass(Mob.class,
                        new AABB(grove.center(), grove.center()).inflate(RADIUS, 24, RADIUS),
                        m -> m instanceof Enemy && !Powers.boss(m))) {
                    mob.setTarget(null);
                }
            }
            return false;
        });
    }
}
