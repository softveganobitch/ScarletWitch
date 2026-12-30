package dev.caos.caosmod.client;

import dev.caos.caosmod.Net;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.network.PacketDistributor;

/** Roda das ilusoes. */
public class IllusionScreen {
    private static Radial.Entry option(String label, ItemLike icon, int type) {
        return Radial.Entry.of(label, icon, () -> PacketDistributor.sendToServer(new Net.Action(200 + type)));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new Radial("Ilusão", List.of(
                option("Clones de mim", Items.PLAYER_HEAD, 0),
                option("Árvore", Items.OAK_SAPLING, 1),
                option("Aldeões conversando", Items.EMERALD, 2),
                option("Horda de zumbis", Items.ZOMBIE_HEAD, 3),
                option("Casa", Items.OAK_DOOR, 4),
                option("Desfazer ilusões", Items.BARRIER, 9))));
    }
}
