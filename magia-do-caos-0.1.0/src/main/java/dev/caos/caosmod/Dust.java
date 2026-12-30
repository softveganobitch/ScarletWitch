package dev.caos.caosmod;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/** A vitima se desfaz em fragmentos (desenhados no cliente). */
public class Dust {
    static void start(LivingEntity victim) {
        var box = victim.getBoundingBox();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(victim, new Net.Fx(3, victim.getId(),
                new Vector3f((float) victim.getX(), (float) victim.getY(), (float) victim.getZ()),
                new Vector3f((float) box.getXsize(), (float) box.getYsize(), 0), 0F));
        if (!(victim instanceof Player)) victim.discard(); // o saque ja caiu na morte
    }
}
