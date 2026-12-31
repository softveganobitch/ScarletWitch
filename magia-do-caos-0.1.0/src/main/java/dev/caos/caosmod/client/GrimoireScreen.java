package dev.caos.caosmod.client;

import dev.caos.caosmod.FxState;
import dev.caos.caosmod.Grimoire;
import dev.caos.caosmod.Net;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.network.PacketDistributor;

/** Rodas do Darkhold. */
public class GrimoireScreen {
    private static final ItemLike[] ICONS = {Items.ENDER_EYE, Items.PHANTOM_MEMBRANE, Items.ECHO_SHARD,
            Items.APPLE, Items.GLASS_PANE, Items.BARRIER, Items.STRING, Items.ANVIL, Items.FERMENTED_SPIDER_EYE,
            Items.RED_DYE, Items.REDSTONE, Items.WITHER_SKELETON_SKULL};

    static void open(int mask) {
        List<Radial.Entry> entries = new ArrayList<>();
        for (int i = 0; i < Grimoire.NAMES.length; i++) {
            int spell = i;
            if ((Grimoire.REMOVED & (1 << i)) != 0) continue;
            boolean known = (mask & (1 << i)) != 0;
            Component label = known ? Component.translatable("caosmod.feitico." + Grimoire.NAMES[i])
                    : Component.translatable("caosmod.feitico_oculto");
            entries.add(new Radial.Entry(label, new ItemStack(known ? ICONS[i] : Items.GRAY_DYE), () -> {
                if (known) PacketDistributor.sendToServer(new Net.Action(300 + spell));
            }));
        }
        Minecraft.getInstance().setScreen(new Radial("Darkhold", entries));
    }

    static void astral() {
        FxState.openAstral = false;
        Minecraft.getInstance().setScreen(new Radial("Projeção Astral", List.of(
                Radial.Entry.of("Viagem: sair do corpo", Items.ELYTRA,
                        () -> PacketDistributor.sendToServer(new Net.Action(400))),
                Radial.Entry.of("Estudo: ler o Darkhold", Items.BOOK,
                        () -> PacketDistributor.sendToServer(new Net.Action(401))))));
    }
}
