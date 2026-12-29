package dev.caos.caosmod;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.ResourceKeyArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Controle da realidade: so funciona para o dono, dentro do proprio Hex. */
public class HexCommands {
    private interface Action {
        void run(ServerPlayer player, Reality data, Reality.Hex hex) throws CommandSyntaxException;
    }

    private static int inHex(CommandContext<CommandSourceStack> c, Action action) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Reality r = Reality.get(p.server);
        Reality.Hex h = r.hexes.get(p.getUUID());
        if (h == null || !h.contains(p)) {
            c.getSource().sendFailure(Component.translatable("caosmod.fora_do_hex"));
            return 0;
        }
        action.run(p, r, h);
        r.setDirty();
        return 1;
    }

    private static int world(CommandContext<CommandSourceStack> c, String command) throws CommandSyntaxException {
        return inHex(c, (p, r, h) -> p.server.getCommands().performPrefixedCommand(
                p.createCommandSourceStack().withPermission(2), command));
    }

    static void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("hex")
                .then(Commands.literal("bioma")
                        .then(Commands.argument("bioma", ResourceArgument.resource(e.getBuildContext(), Registries.BIOME))
                                .executes(c -> {
                                    var biome = ResourceArgument.getResource(c, "bioma", Registries.BIOME);
                                    return inHex(c, (p, r, h) -> {
                                        h.biome = biome.key().location().toString();
                                        h.done.clear();
                                    });
                                })))
                .then(Commands.literal("construir").executes(c -> inHex(c, (p, r, h) -> {
                    Integer old = r.building.remove(p.getUUID());
                    if (old != null) {
                        p.setGameMode(GameType.byId(old));
                    } else {
                        r.building.put(p.getUUID(), p.gameMode.getGameModeForPlayer().getId());
                        p.setGameMode(GameType.CREATIVE);
                    }
                })))
                .then(Commands.literal("estrutura")
                        .then(Commands.argument("nome", ResourceKeyArgument.key(Registries.STRUCTURE))
                                .executes(c -> world(c, "place structure "
                                        + c.getArgument("nome", ResourceKey.class).location()))))
                .then(Commands.literal("dia").executes(c -> world(c, "time set day")))
                .then(Commands.literal("noite").executes(c -> world(c, "time set night")))
                .then(Commands.literal("sol").executes(c -> world(c, "weather clear")))
                .then(Commands.literal("chuva").executes(c -> world(c, "weather rain")))
                .then(Commands.literal("prender").executes(c -> inHex(c, (p, r, h) -> {
                    h.trap = !h.trap;
                    p.sendSystemMessage(Component.translatable(h.trap ? "caosmod.prende" : "caosmod.libera"));
                })))
                .then(Commands.literal("finalizar").executes(c -> {
                    Reality.endHex(c.getSource().getPlayerOrException());
                    return 1;
                })));
    }
}
