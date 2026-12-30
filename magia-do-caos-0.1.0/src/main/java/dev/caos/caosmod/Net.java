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

        public int tier() { return level & 15; }
        public int corruption() { return level >> 4; }

        @Override
        public Type<Sync> type() { return TYPE; }
    }

    public record HexInfo(boolean on, int x, int z) implements CustomPacketPayload {
        public static final Type<HexInfo> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "hex"));
        public static final StreamCodec<ByteBuf, HexInfo> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, HexInfo::on,
                ByteBufCodecs.VAR_INT, HexInfo::x,
                ByteBufCodecs.VAR_INT, HexInfo::z,
                HexInfo::new);

        @Override
        public Type<HexInfo> type() { return TYPE; }
    }

    public record Dream(int entity) implements CustomPacketPayload {
        public static final Type<Dream> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "dream"));
        public static final StreamCodec<ByteBuf, Dream> CODEC =
                ByteBufCodecs.VAR_INT.map(Dream::new, Dream::entity);

        @Override
        public Type<Dream> type() { return TYPE; }
    }

    public record DreamInput(float forward, float strafe, boolean jump, boolean attack)
            implements CustomPacketPayload {
        public static final Type<DreamInput> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "dream_input"));
        public static final StreamCodec<ByteBuf, DreamInput> CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, DreamInput::forward,
                ByteBufCodecs.FLOAT, DreamInput::strafe,
                ByteBufCodecs.BOOL, DreamInput::jump,
                ByteBufCodecs.BOOL, DreamInput::attack,
                DreamInput::new);

        @Override
        public Type<DreamInput> type() { return TYPE; }
    }

    public static volatile int dream = -1;

    public static volatile HexInfo hex = new HexInfo(false, 0, 0);

    /** Last state received by the client (read by the HUD). */
    public static volatile Sync client = new Sync(0, 0, 0, 0, 100, 0);

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Action.TYPE, Action.CODEC, (msg, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) Powers.handle(player, msg.action());
        });
        registrar.playToClient(Dream.TYPE, Dream.CODEC, (msg, ctx) -> dream = msg.entity());
        registrar.playToServer(DreamInput.TYPE, DreamInput.CODEC, (msg, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) Dark.input(player, msg);
        });
        registrar.playToClient(Sync.TYPE, Sync.CODEC, (msg, ctx) -> client = msg);
        registrar.playToClient(HexInfo.TYPE, HexInfo.CODEC, (msg, ctx) -> hex = msg);
    }

    public static void sync(ServerPlayer player) {
        ChaosData d = player.getData(CaosMod.DATA);
        PacketDistributor.sendToPlayer(player,
                new Sync(d.level + 16 * d.corruption, d.xp, d.xpNeeded(), d.energy, d.maxEnergy(),
                        d.power + (Powers.isLevitating(player) ? 16 : 0)));
    }
}
