package dev.caos.caosmod;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/** Avisa os clientes para desfazer a vitima (7 po, 8 pedacos, 9 implosao). */
public class Dust {
    static void start(LivingEntity victim) {
        burst(victim, 7, 0);
    }

    static void burst(LivingEntity victim, int kind, int casterId) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(victim,
                new Net.Fx(kind, victim.getId(), new Vector3f(), new Vector3f(), casterId));
        if (!(victim instanceof Player)) victim.discard(); // o saque ja caiu na morte
    }
}
