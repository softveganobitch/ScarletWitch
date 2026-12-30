package dev.caos.caosmod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

/** Metamorfose: muda a aparencia para a de uma criatura vista. */
public class Morph {
    private static final Map<UUID, Integer> FORMS = new HashMap<>();

    static void use(ServerPlayer p, ChaosData d) {
        if (p.isShiftKeyDown()) {
            clear(p);
            return;
        }
        EntityHitResult hit = Powers.aimEntity(p);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity target) || target instanceof Player
                || target.getType().is(Tags.EntityTypes.BOSSES)) {
            p.displayClientMessage(Component.translatable("caosmod.sem_alvo"), true);
            return;
        }
        if (!Powers.spend(p, d, 30)) return;
        FORMS.put(p.getUUID(), BuiltInRegistries.ENTITY_TYPE.getId(target.getType()));
        send(p);
    }

    static void send(ServerPlayer p) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,
                new Net.Form(p.getId(), FORMS.getOrDefault(p.getUUID(), -1)));
    }

    static void tick(ServerPlayer p) {
        if (p.level().getGameTime() % 20 == 0 && FORMS.containsKey(p.getUUID())) send(p);
    }

    static void clear(ServerPlayer p) {
        if (FORMS.remove(p.getUUID()) != null) send(p);
    }
}
