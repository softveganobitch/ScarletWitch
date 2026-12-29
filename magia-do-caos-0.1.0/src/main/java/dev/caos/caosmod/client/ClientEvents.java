package dev.caos.caosmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.Net;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public class ClientEvents {
    static final KeyMapping USE = new KeyMapping("key.caosmod.usar",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.caosmod");
    static final KeyMapping CYCLE = new KeyMapping("key.caosmod.trocar",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.caosmod");

    @EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static class Setup {
        @SubscribeEvent
        static void keys(RegisterKeyMappingsEvent e) {
            e.register(USE);
            e.register(CYCLE);
        }

        @SubscribeEvent
        static void hud(RegisterGuiLayersEvent e) {
            e.registerAboveAll(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "hud"), (g, delta) -> {
                Net.Sync s = Net.client;
                Minecraft mc = Minecraft.getInstance();
                if (s.level() < 1 || mc.options.hideGui) return;
                int x = 8, y = g.guiHeight() - 30;
                g.fill(x, y, x + 102, y + 8, 0xAA000000);
                g.fill(x + 1, y + 1, x + 1 + 100 * s.energy() / Math.max(1, s.max()), y + 7, 0xFFD0102A);
                String[] names = {"rajada", "telecinese", "escudo", "levitacao", "leitura_mental", "ilusao", "controle"};
                Component power = Component.translatable("caosmod." + names[s.power() & 7]);
                g.drawString(mc.font, power, x, y - 11, 0xFFFF5566);
                g.drawString(mc.font, Component.translatable("caosmod.hud", s.level(), s.xp(), s.needed()),
                        x, y + 11, 0xFFFFFFFF);
            });
        }
    }

    @EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT)
    public static class Input {
        private static boolean wasDown;

        @SubscribeEvent
        static void tick(ClientTickEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                wasDown = false;
                Net.client = new Net.Sync(0, 0, 0, 0, 100, 0);
                return;
            }
            while (CYCLE.consumeClick()) PacketDistributor.sendToServer(new Net.Action(Net.CYCLE));
            // levitacao: pulo sobe, shift desce, sem nada fica parado no ar
            if ((Net.client.power() & 8) != 0) {
                var v = mc.player.getDeltaMovement();
                double y = mc.options.keyJump.isDown() ? 0.25 : mc.options.keyShift.isDown() ? -0.25 : 0;
                if (mc.options.keySprint.isDown() && mc.options.keyUp.isDown()) {
                    mc.player.setDeltaMovement(mc.player.getLookAngle().scale(0.8)); // voo rapido
                } else {
                    mc.player.setDeltaMovement(v.x, y, v.z);
                }
            }
            boolean down = USE.isDown();
            if (down != wasDown) {
                PacketDistributor.sendToServer(new Net.Action(down ? Net.PRESS : Net.RELEASE));
                wasDown = down;
            }
        }
    }
}
