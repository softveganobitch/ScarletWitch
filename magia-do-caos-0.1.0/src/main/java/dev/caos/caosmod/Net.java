package dev.caos.caosmod;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public class Net {
    public static final int PRESS = 0, RELEASE = 1, CYCLE = 2;

    public record Action(int action) implements CustomPacketPayload {
        public static final Type<Action> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "action"));
        public static final StreamCodec<ByteBuf, Action> CODEC =
                ByteBufCodecs.VAR_INT.map(Action::new, Action::action);

        @Override
        public Type<Action> type() { return TYPE; }
    }

    public record Sync(int level, int xp, int needed, int energy, int max, int power) implements CustomPacketPayload {
        public static final Type<Sync> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "sync"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Sync::level,
                ByteBufCodecs.VAR_INT, Sync::xp,
                ByteBufCodecs.VAR_INT, Sync::needed,
                ByteBufCodecs.VAR_INT, Sync::energy,
                ByteBufCodecs.VAR_INT, Sync::max,
                ByteBufCodecs.VAR_INT, Sync::power,
                Sync::new);

        @Override
        public Type<Sync> type() { return TYPE; }
    }

    /** Last state received by the client (read by the HUD). */
    public static volatile Sync client = new Sync(0, 0, 0, 0, 100, 0);

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Action.TYPE, Action.CODEC, (msg, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) Powers.handle(player, msg.action());
        });
        registrar.playToClient(Sync.TYPE, Sync.CODEC, (msg, ctx) -> client = msg);
    }

    public static void sync(ServerPlayer player) {
        ChaosData d = player.getData(CaosMod.DATA);
        PacketDistributor.sendToPlayer(player,
                new Sync(d.level, d.xp, d.xpNeeded(), d.energy, d.maxEnergy(),
                        d.power + (Powers.isLevitating(player) ? 8 : 0)));
    }
}
