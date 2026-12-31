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
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public class ClientEvents {
    static final KeyMapping USE = new KeyMapping("key.caosmod.usar",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.caosmod");
    static final KeyMapping CYCLE = new KeyMapping("key.caosmod.trocar",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.caosmod");

    static final KeyMapping MENU = new KeyMapping("key.caosmod.menu",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.caosmod");

    static final KeyMapping TIARA = new KeyMapping("key.caosmod.tiara",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.caosmod");

    static final KeyMapping BOOK = new KeyMapping("key.caosmod.grimorio",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.caosmod");

    @EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static class Setup {
        @SubscribeEvent
        static void keys(RegisterKeyMappingsEvent e) {
            e.register(USE);
            e.register(CYCLE);
            e.register(MENU);
            e.register(TIARA);
            e.register(BOOK);
        }

        @SubscribeEvent
        static void renderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(CaosMod.ABYSS.get(), AbyssRenderer::new);
            e.registerEntityRenderer(CaosMod.ASTRAL.get(), AstralRenderer::new);
        }

        @SubscribeEvent
        static void layers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions e) {
            e.registerLayerDefinition(AbyssRenderer.LAYER, AbyssRenderer::layer);
        }

        @SubscribeEvent
        static void hud(RegisterGuiLayersEvent e) {
            e.registerAboveAll(ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "hud"), (g, delta) -> {
                Net.Sync s = Net.client;
                Minecraft mc = Minecraft.getInstance();
                if (s.tier() < 1 || mc.options.hideGui) return;
                if (s.corruption() > 20) {
                    g.fill(0, 0, g.guiWidth(), g.guiHeight(), (s.corruption() - 20) << 24 | 0x140006);
                    g.drawString(mc.font, Component.translatable("caosmod.corrupcao", s.corruption()),
                            8, g.guiHeight() - 52, 0xFFB03060);
                }
                int x = 8, y = g.guiHeight() - 30;
                g.fill(x, y, x + 102, y + 8, 0xAA000000);
                g.fill(x + 1, y + 1, x + 1 + 100 * s.energy() / Math.max(1, s.max()), y + 7, 0xFFD0102A);
                int chosen = Math.min(s.power() & 15, Wheel.NAMES.length - 1);
                Component power = Component.translatable("caosmod." + Wheel.NAMES[chosen]);
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                g.blit(Wheel.icon(chosen), x + 106, y - 12, 24, 24, 0, 0, 64, 64, 64, 64);
                g.drawString(mc.font, power, x, y - 11, 0xFFFF5566);
                g.drawString(mc.font, Component.translatable("caosmod.hud", s.tier(), s.xp(), s.needed()),
                        x, y + 11, 0xFFFFFFFF);
            });
        }
    }

    @EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT)
    public static class Input {
        /** latched: a roda de membros foi aberta e o alvo continua preso ate apertar R de novo. */
        private static boolean wantLimbWheel, latched;

        private static void limbWheel(Minecraft mc) {
            mc.setScreen(new Radial("Arrancar", java.util.List.of(
                    limb("Braço direito", net.minecraft.world.item.Items.IRON_SWORD, 0),
                    limb("Perna direita", net.minecraft.world.item.Items.IRON_BOOTS, 2),
                    limb("Perna esquerda", net.minecraft.world.item.Items.LEATHER_BOOTS, 3),
                    limb("Braço esquerdo", net.minecraft.world.item.Items.SHIELD, 1))));
        }

        private static Radial.Entry limb(String label, net.minecraft.world.item.Item icon, int which) {
            return Radial.Entry.of(label, icon, () -> PacketDistributor.sendToServer(new Net.Action(20 + which)));
        }

        private static boolean wasDown;

        /** Roda das formas guardadas pela metamorfose. */
        private static void forms(net.minecraft.nbt.ListTag list) {
            java.util.List<Radial.Entry> entries = new java.util.ArrayList<>();
            for (int i = 0; i < list.size(); i++) {
                var form = list.getCompound(i);
                int index = i;
                var type = form.getString("tipo");
                var label = type.isEmpty() ? Component.literal(form.getString("nome"))
                        : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                                .get(net.minecraft.resources.ResourceLocation.parse(type)).getDescription();
                var egg = type.isEmpty() ? null : net.minecraft.world.item.SpawnEggItem.byId(
                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                                .get(net.minecraft.resources.ResourceLocation.parse(type)));
                var icon = type.isEmpty() ? net.minecraft.world.item.Items.PLAYER_HEAD
                        : egg != null ? egg : net.minecraft.world.item.Items.PHANTOM_MEMBRANE;
                entries.add(new Radial.Entry(label, new net.minecraft.world.item.ItemStack(icon),
                        () -> PacketDistributor.sendToServer(new Net.Action(500 + index))));
            }
            entries.add(Radial.Entry.of("Voltar ao normal", net.minecraft.world.item.Items.MILK_BUCKET,
                    () -> PacketDistributor.sendToServer(new Net.Action(599))));
            Minecraft.getInstance().setScreen(new Radial("Metamorfose", entries));
        }

        private static boolean holding() {
            var player = Minecraft.getInstance().player;
            if (player == null) return false;
            var c = dev.caos.caosmod.FxState.CASTERS.get(player.getId());
            return c != null && c.pose == dev.caos.caosmod.FxState.HOLD;
        }

        /** Rolar o mouse aproxima ou afasta o que esta preso. */
        @SubscribeEvent
        static void scroll(InputEvent.MouseScrollingEvent e) {
            var me = Minecraft.getInstance().player;
            // com o Darkhold aberto, shift + roda troca entre os favoritos
            if (!holding() && me != null && me.isShiftKeyDown() && e.getScrollDeltaY() != 0
                    && dev.caos.caosmod.FxState.BOOKS.containsKey(me.getId())) {
                PacketDistributor.sendToServer(new Net.Action(e.getScrollDeltaY() > 0 ? 3001 : 3000));
                e.setCanceled(true);
                return;
            }
            if (!holding() || e.getScrollDeltaY() == 0) return;
            PacketDistributor.sendToServer(new Net.Action(e.getScrollDeltaY() > 0 ? Net.FAR : Net.NEAR));
            e.setCanceled(true);
        }

        @SubscribeEvent
        static void click(InputEvent.InteractionKeyMappingTriggered e) {
            if (holding()) {
                if (e.isAttack()) PacketDistributor.sendToServer(new Net.Action(Net.IMPLODE));
                else if (e.isUseItem()) {
                    if (Minecraft.getInstance().options.keyShift.isDown()) wantLimbWheel = true;
                    else PacketDistributor.sendToServer(new Net.Action(Net.TEAR));
                }
                e.setCanceled(true);
                e.setSwingHand(false);
                return;
            }
        }

        @SubscribeEvent
        static void tick(ClientTickEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                latched = false;
                wasDown = false;
                Net.hex = new Net.HexInfo(false, 0, 0, 0, -1, 0, "");
                Net.client = new Net.Sync(0, 0, 0, 0, 100, 0);
                return;
            }
            while (TIARA.consumeClick()) PacketDistributor.sendToServer(new Net.Action(Net.TIARA));
            while (BOOK.consumeClick()) {
                if (mc.screen == null) PacketDistributor.sendToServer(new Net.Action(Net.GRIMOIRE));
            }
            if (dev.caos.caosmod.FxState.openBook != null) {
                var data = dev.caos.caosmod.FxState.openBook;
                dev.caos.caosmod.FxState.openBook = null;
                GrimoireScreen.open(data);
            }
            if (dev.caos.caosmod.FxState.openAstral) {
                dev.caos.caosmod.FxState.openAstral = false;
                GrimoireScreen.astral();
            }
            if (dev.caos.caosmod.FxState.recentForms != null) {
                var list = dev.caos.caosmod.FxState.recentForms.getList("formas", 10);
                dev.caos.caosmod.FxState.recentForms = null;
                forms(list);
            }
            while (MENU.consumeClick()) {
                if (mc.screen == null && Net.client.tier() >= 4) HexScreen.open();
            }
            while (CYCLE.consumeClick()) {
                if (mc.screen == null && Net.client.tier() >= 1) mc.setScreen(new Wheel());
            }
            // levitacao: pulo sobe, shift desce, sem nada fica parado no ar
            if ((Net.client.power() & 16) != 0) {
                var v = mc.player.getDeltaMovement();
                double y = mc.options.keyJump.isDown() ? 0.25 : mc.options.keyShift.isDown() ? -0.25 : 0;
                if (mc.options.keySprint.isDown() && mc.options.keyUp.isDown()) {
                    mc.player.setDeltaMovement(mc.player.getLookAngle().scale(Net.client.tier() >= 4 ? 1.3 : 0.8)); // voo rapido
                } else {
                    mc.player.setDeltaMovement(v.x, y, v.z);
                }
            }
            boolean down = USE.isDown();
            if (wantLimbWheel) {
                wantLimbWheel = false;
                if (mc.screen == null) {
                    latched = true;
                    limbWheel(mc);
                }
            }
            if (latched) {
                if (mc.screen != null) return;
                if (down) { // apertou R de novo: ao soltar, o alvo e liberado
                    latched = false;
                    wasDown = true;
                } else if (!holding()) {
                    latched = false;
                    wasDown = false;
                }
                return;
            }
            if (down && !wasDown && (Net.client.power() & 15) == 5 && Net.client.tier() >= 3 && mc.screen == null) {
                IllusionScreen.open(); // a ilusao abre uma roda
            } else if (down != wasDown) {
                PacketDistributor.sendToServer(new Net.Action(down ? Net.PRESS : Net.RELEASE));
                wasDown = down;
            }
        }
    }
}
