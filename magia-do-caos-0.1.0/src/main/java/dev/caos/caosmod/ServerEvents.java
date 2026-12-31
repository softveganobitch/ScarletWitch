package dev.caos.caosmod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.warden.Warden;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = CaosMod.ID)
public class ServerEvents {
    @SubscribeEvent
    static void tick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Powers.tick(p);
            Grimoire.tick(p);
        }
    }

    @SubscribeEvent
    static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Powers.forget(p);
    }

    @SubscribeEvent
    static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Grimoire.login(p);
            Dark.login(p);
        }
    }

    @SubscribeEvent
    static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Powers.forget(p);
        if (!e.getEntity().level().isClientSide
                && e.getEntity().getPersistentData().getBoolean(Wundagore.GUARDIAN)) {
            Wundagore.defeated(e.getEntity());
        }
        if (e.getSource().getEntity() instanceof ServerPlayer p) {
            int level = p.getData(CaosMod.DATA).level;
            if ((level == 1 && e.getEntity() instanceof Evoker) || (level == 2 && e.getEntity() instanceof Ravager)
                    || (level == 3 && e.getEntity() instanceof WitherBoss)
                    || (level == 4 && e.getEntity() instanceof Warden)) {
                Progression.completeChallenge(p);
            }
        }
    }

    @SubscribeEvent
    static void shield(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !Powers.isShielding(p)) return;
        Vec3 origin = e.getSource().getSourcePosition();
        if (origin == null) return;
        ChaosData d = p.getData(CaosMod.DATA);
        d.energy = Math.max(0, d.energy - Math.round(e.getAmount() * 2));
        e.setCanceled(true);
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,
                new Net.Fx(1, p.getId(), new org.joml.Vector3f(), new org.joml.Vector3f(), 0F));
        Net.sync(p);
    }

    @SubscribeEvent
    static void target(LivingChangeTargetEvent e) {
        var victim = e.getNewAboutToBeSetTarget();
        if (victim != null && Mind.isControlledBy(e.getEntity(), victim)) e.setCanceled(true);
    }

    @SubscribeEvent
    static void stopping(net.neoforged.neoforge.event.server.ServerStoppingEvent e) {
        SpellKit.shutdown();
    }

    /** Criaturas invocadas e aliados nao se voltam contra quem os chamou. */
    @SubscribeEvent
    static void loyal(LivingChangeTargetEvent e) {
        var victim = e.getNewAboutToBeSetTarget();
        if (victim != null && victim.getUUID().toString()
                .equals(e.getEntity().getPersistentData().getString("caosAliado"))) e.setCanceled(true);
    }

    /** Sobrou de uma sessao anterior: a invocacao temporaria nao volta. */
    @SubscribeEvent
    static void leftover(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.loadedFromDisk()
                && e.getEntity().getPersistentData().getBoolean("caosTemporario")) e.setCanceled(true);
    }

    @SubscribeEvent
    static void serverTick(ServerTickEvent.Post e) {
        Reality.tick(e.getServer());
        Orbs.tick();
        Grimoire.serverTick();
        Orchard.tick();
        SpellKit.tick();
        Wundagore.tick(e.getServer());
    }

    @SubscribeEvent
    static void hurtWhileDreaming(LivingIncomingDamageEvent e) {
        Dark.hurt(e);
    }

    @SubscribeEvent
    static void tracking(PlayerEvent.StartTracking e) {
        int count = e.getTarget().getPersistentData().getInt("caosMembros");
        if (count > 0 && e.getEntity() instanceof ServerPlayer p) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new Net.Fx(11, e.getTarget().getId(),
                    new org.joml.Vector3f(), new org.joml.Vector3f(), count));
        }
    }

    private interface Change {
        void apply(ServerPlayer player, ChaosData data);
    }

    private static int run(CommandContext<CommandSourceStack> c, Change change) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ChaosData d = p.getData(CaosMod.DATA);
        change.apply(p, d);
        Net.sync(p);
        c.getSource().sendSuccess(() -> Component.translatable("caosmod.status",
                d.level, d.xp, d.xpNeeded(), d.energy, d.maxEnergy()), false);
        return 1;
    }

    @SubscribeEvent
    static void commands(RegisterCommandsEvent e) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("caos")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("status").executes(c -> run(c, (p, d) -> {})))
                .then(Commands.literal("nivel")
                        .then(Commands.argument("n", IntegerArgumentType.integer(0, ChaosData.MAX_LEVEL))
                                .executes(c -> run(c, (p, d) -> {
                                    Powers.forget(p);
                                    d.setLevel(IntegerArgumentType.getInteger(c, "n"));
                                }))))
                .then(Commands.literal("xp")
                        .then(Commands.argument("n", IntegerArgumentType.integer(1))
                                .executes(c -> run(c, (p, d) ->
                                        Progression.addXp(p, IntegerArgumentType.getInteger(c, "n"))))))
                .then(Commands.literal("desafio")
                        .executes(c -> run(c, (p, d) -> Progression.completeChallenge(p))))
                .then(Commands.literal("energia")
                        .executes(c -> run(c, (p, d) -> d.energy = d.maxEnergy())))
                .then(Commands.literal("infinito")
                        .executes(c -> run(c, (p, d) -> {
                            boolean on = !p.getPersistentData().getBoolean("caosInfinito");
                            p.getPersistentData().putBoolean("caosInfinito", on);
                            d.energy = d.maxEnergy();
                            p.sendSystemMessage(Component.literal(on ? "Energia infinita ligada." : "Energia infinita desligada."));
                        })))
                .then(Commands.literal("liberar")
                        .executes(c -> run(c, (p, d) -> d.setLevel(ChaosData.MAX_LEVEL))))
                .then(Commands.literal("reset")
                        .executes(c -> run(c, (p, d) -> {
                            Powers.forget(p);
                            d.setLevel(0);
                            d.power = 0;
                            Grimoire.reset(p);
                        })));
        root.then(Commands.literal("feiticos").executes(c -> run(c, (p, d) -> {
            Powers.forget(p);
            d.setLevel(ChaosData.MAX_LEVEL);
            Grimoire.unlockAll(p);
        })));
        root.then(Commands.literal("wundagore")
                .executes(c -> run(c, (p, d) -> p.sendSystemMessage(Component.translatable("caosmod.wundagore_onde",
                        Wundagore.x(p.server), Wundagore.z(p.server)))))
                .then(Commands.literal("ir").executes(c -> run(c, (p, d) ->
                        p.teleportTo(p.server.overworld(), Wundagore.x(p.server) + 0.5, 150,
                                Wundagore.z(p.server) + 30.5, 180F, 20F))))
                .then(Commands.literal("aqui").executes(c -> run(c, (p, d) ->
                        Wundagore.build(p.serverLevel(), p.blockPosition().offset(0, -1, -30))))));
        e.getDispatcher().register(root);
        HexCommands.register(e);
    }
}
