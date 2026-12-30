package dev.caos.caosmod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

class ItemStackGiver {
    static void give(ServerPlayer p) {
        ItemStack book = new ItemStack(CaosMod.DARKHOLD.get());
        if (p.getInventory().contains(book)) return;
        if (!p.getInventory().add(book)) p.drop(book, false);
    }
}
