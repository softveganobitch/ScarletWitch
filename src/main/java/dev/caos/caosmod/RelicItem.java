package dev.caos.caosmod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class RelicItem extends Item {
    public RelicItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            ChaosData data = sp.getData(CaosMod.DATA);
            if (data.level > 0) {
                sp.displayClientMessage(Component.translatable("caosmod.ja_desperto"), true);
                return InteractionResultHolder.fail(stack);
            }
            data.setLevel(1);
            stack.consume(1, sp);
            sp.displayClientMessage(Component.translatable("caosmod.despertou"), false);
            Net.sync(sp);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
