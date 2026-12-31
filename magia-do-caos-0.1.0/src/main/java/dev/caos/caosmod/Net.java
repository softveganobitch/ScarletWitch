package dev.caos.caosmod;

import io.netty.buffer.ByteBuf;
import org.joml.Vector3f;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public class Net {
    public static final int PRESS = 0, RELEASE = 1, CYCLE = 2, IMPLODE = 3, TEAR = 4, NEAR = 5, FAR = 6, RIP = 7, TIARA = 8, GRIMOIRE = 9;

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

    public record HexInfo(boolean on, int x, int y, int z, int time, int weather, String biome)
            implements CustomPacketPayload {
        public static final Type<HexInfo> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "hex"));
        public static final StreamCodec<ByteBuf, HexInfo> CODEC = StreamCodec.of((buf, h) -> {
            ByteBufCodecs.BOOL.encode(buf, h.on());
            ByteBufCodecs.VAR_INT.encode(buf, h.x());
            ByteBufCodecs.VAR_INT.encode(buf, h.y());
            ByteBufCodecs.VAR_INT.encode(buf, h.z());
            ByteBufCodecs.VAR_INT.encode(buf, h.time());
            ByteBufCodecs.VAR_INT.encode(buf, h.weather());
            ByteBufCodecs.STRING_UTF8.encode(buf, h.biome());
        }, buf -> new HexInfo(ByteBufCodecs.BOOL.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.STRING_UTF8.decode(buf)));

        @Override
        public Type<HexInfo> type() { return TYPE; }
    }



    public record Visual(int entity, int pose, int target, int corruption) implements CustomPacketPayload {
        public static final Type<Visual> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "visual"));
        public static final StreamCodec<ByteBuf, Visual> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Visual::entity,
                ByteBufCodecs.VAR_INT, Visual::pose,
                ByteBufCodecs.VAR_INT, Visual::target,
                ByteBufCodecs.VAR_INT, Visual::corruption,
                Visual::new);

        @Override
        public Type<Visual> type() { return TYPE; }
    }

    /** type 0 = feixe da rajada, 1 = escudo atingido. */
    public record Fx(int kind, int entity, Vector3f from, Vector3f to, float power) implements CustomPacketPayload {
        public static final Type<Fx> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "fx"));
        public static final StreamCodec<ByteBuf, Fx> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Fx::kind,
                ByteBufCodecs.VAR_INT, Fx::entity,
                ByteBufCodecs.VECTOR3F, Fx::from,
                ByteBufCodecs.VECTOR3F, Fx::to,
                ByteBufCodecs.FLOAT, Fx::power,
                Fx::new);

        @Override
        public Type<Fx> type() { return TYPE; }
    }

    public record Form(int entity, net.minecraft.nbt.CompoundTag look) implements CustomPacketPayload {
        public static final Type<Form> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "form"));
        public static final StreamCodec<ByteBuf, Form> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Form::entity,
                ByteBufCodecs.TRUSTED_COMPOUND_TAG, Form::look,
                Form::new);

        @Override
        public Type<Form> type() { return TYPE; }
    }

    public record Recent(net.minecraft.nbt.CompoundTag list) implements CustomPacketPayload {
        public static final Type<Recent> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "recent"));
        public static final StreamCodec<ByteBuf, Recent> CODEC = ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(Recent::new, Recent::list);

        @Override
        public Type<Recent> type() { return TYPE; }
    }

    public record Book(net.minecraft.nbt.CompoundTag data) implements CustomPacketPayload {
        public static final Type<Book> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "book"));
        public static final StreamCodec<ByteBuf, Book> CODEC =
                ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(Book::new, Book::data);

        @Override
        public Type<Book> type() { return TYPE; }
    }

    public record Runes(java.util.List<java.util.List<Vector3f>> groups) implements CustomPacketPayload {
        public static final Type<Runes> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "runes"));
        public static final StreamCodec<ByteBuf, Runes> CODEC = ByteBufCodecs.VECTOR3F
                .apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list()).map(Runes::new, Runes::groups);

        @Override
        public Type<Runes> type() { return TYPE; }
    }

    public static volatile HexInfo hex = new HexInfo(false, 0, 0, 0, -1, 0, "");

    /** Last state received by the client (read by the HUD). */
    public static volatile Sync client = new Sync(0, 0, 0, 0, 100, 0);

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Action.TYPE, Action.CODEC, (msg, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) Powers.handle(player, msg.action());
        });
        registrar.playToClient(Visual.TYPE, Visual.CODEC, (msg, ctx) -> {
            var c = FxState.CASTERS.computeIfAbsent(msg.entity(), k -> new FxState.Caster());
            c.pose = msg.pose();
            c.target = msg.target();
            c.corruption = msg.corruption();
            c.ttl = 20;
        });
        registrar.playToClient(Runes.TYPE, Runes.CODEC, (msg, ctx) -> FxState.runes = msg.groups());
        registrar.playToClient(Form.TYPE, Form.CODEC, (msg, ctx) -> FxState.shape(msg.entity(), msg.look()));
        registrar.playToClient(Book.TYPE, Book.CODEC, (msg, ctx) -> FxState.openBook = msg.data());
        registrar.playToClient(Recent.TYPE, Recent.CODEC, (msg, ctx) -> FxState.recentForms = msg.list());
        registrar.playToClient(Fx.TYPE, Fx.CODEC, (msg, ctx) -> {
            Vector3f a = msg.from(), b = msg.to();
            if (msg.kind() == 0) { // esfera lancada
                var o = new FxState.Orb();
                o.x = a.x; o.y = a.y; o.z = a.z;
                o.vx = b.x; o.vy = b.y; o.vz = b.z;
                o.power = msg.power();
                FxState.ORBS.put(msg.entity(), o);
            } else if (msg.kind() == 2) { // esfera explodiu
                FxState.ORBS.remove(msg.entity());
                var hit = new FxState.Impact();
                hit.x = b.x; hit.y = b.y; hit.z = b.z;
                hit.power = msg.power();
                FxState.IMPACTS.put(msg.entity(), hit);
            } else if (msg.kind() == 11) { // membros que faltam
                FxState.SEVERED.put(msg.entity(), (int) msg.power());
            } else if (msg.kind() == 12) { // tiara
                if (msg.power() > 0) FxState.TIARAS.add(msg.entity());
                else FxState.TIARAS.remove(msg.entity());
            } else if (msg.kind() == 13) { // arrancou um membro agora
                FxState.SEVERED.put(msg.entity(), (int) msg.power());
                var broken = new FxState.Break();
                broken.type = 4;
                broken.victimId = msg.entity();
                broken.casterId = (int) a.x; // qual membro
                broken.victim = ctx.player().level().getEntity(msg.entity());
                FxState.BREAKS.add(broken);
            } else if (msg.kind() == 26) { // o Darkhold flutuando
                var book = FxState.BOOKS.computeIfAbsent(msg.entity(), k -> new FxState.Floating());
                if (book.spell != (int) msg.power()) {
                    book.previous = book.spell;
                    book.spell = (int) msg.power();
                    book.turn = 0;
                }
                book.ttl = 30;
            } else if (msg.kind() == 27) { // um golpe de um feitico
                var s = new FxState.Spell();
                s.spell = (int) msg.power();
                s.hit = true;
                s.entity = s.caster = msg.entity();
                s.x = s.fromX = a.x; s.y = s.fromY = a.y; s.z = s.fromZ = a.z;
                FxState.SPELLS.add(s);
            } else if (msg.kind() >= 30) { // feitico do Darkhold
                var s = new FxState.Spell();
                s.spell = msg.kind() - 30;
                s.entity = msg.entity();
                s.caster = (int) msg.power();
                s.x = a.x; s.y = a.y; s.z = a.z;
                s.fromX = b.x; s.fromY = b.y; s.fromZ = b.z;
                FxState.SPELLS.add(s);
            } else if (msg.kind() == 21) { // escolher o modo astral
                FxState.openAstral = true;
            } else if (msg.kind() >= 22 && msg.kind() <= 25) { // pomar (22, 23) e nevoa (25)
                var w = new FxState.World();
                w.kind = msg.kind();
                w.owner = msg.entity();
                w.x = a.x; w.y = a.y; w.z = a.z;
                w.dx = b.x; w.dz = b.z;
                FxState.WORLD.add(w);
            } else if (msg.kind() >= 7) { // 7 po, 8 despedacar, 9 implodir, 10 soltar
                var broken = new FxState.Break();
                broken.type = msg.kind() - 7;
                broken.victimId = msg.entity();
                broken.casterId = (int) msg.power();
                // pega a criatura agora, antes de ela ser removida
                broken.victim = ctx.player().level().getEntity(msg.entity());
                FxState.BREAKS.add(broken);
            } else if (msg.kind() == 4) { // anel do controle mental
                FxState.CROWNS.put(msg.entity(), 30);
            } else if (msg.kind() == 5) { // nascimento do Hex
                FxState.birthAt = new double[] {a.x, a.y, a.z};
                FxState.birthAge = 0;
            } else if (msg.kind() == 6) { // ilusao
                var r = new FxState.Request();
                r.owner = msg.entity();
                r.type = (int) msg.power();
                r.x = a.x; r.y = a.y; r.z = a.z;
                FxState.REQUESTS.add(r);
            } else {
                var c = FxState.CASTERS.get(msg.entity());
                if (c != null) c.shieldHit = 10;
            }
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
