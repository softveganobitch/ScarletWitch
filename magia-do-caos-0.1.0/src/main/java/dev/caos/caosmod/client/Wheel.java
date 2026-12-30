package dev.caos.caosmod.client;

import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** Roda de poderes. */
public class Wheel extends Screen {
    static final String[] NAMES = {"rajada", "telecinese", "escudo", "levitacao", "leitura_mental", "ilusao",
            "controle", "desintegracao", "runas", "hex", "companheiro", "dreamwalk", "metamorfose", "feixe", "darkhold"};
    private static final int[] LEVELS = {1, 1, 2, 2, 3, 3, 3, 4, 4, 4, 5, 5, 3, 2, 5};
    private static final int RADIUS = 92;
    private int hovered = -1;

    public Wheel() {
        super(Component.literal("Poderes"));
    }

    static ResourceLocation icon(int power) {
        return ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "textures/gui/" + NAMES[power] + ".png");
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x88100004);
    }

    private static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int y = -r; y <= r; y++) {
            int x = (int) Math.sqrt(r * r - y * y);
            g.fill(cx - x, cy + y, cx + x + 1, cy + y + 1, color);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int cx = width / 2, cy = height / 2;
        int level = Net.client.tier(), current = Net.client.power() & 15;
        hovered = -1;
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        for (int i = 0; i < NAMES.length; i++) {
            double a = -Math.PI / 2 + i * Math.PI * 2 / NAMES.length;
            int x = cx + (int) (Math.cos(a) * RADIUS), y = cy + (int) (Math.sin(a) * RADIUS);
            boolean open = level >= LEVELS[i];
            boolean over = open && Math.hypot(mouseX - x, mouseY - y) < 19;
            if (over) hovered = i;
            int r = over ? 21 : 19;
            disc(g, x, y, r, over ? 0xFFFF3350 : i == current ? 0xFFC01030 : 0xFF50101C);
            disc(g, x, y, r - 2, 0xF0180509);
            if (!open) g.setColor(0.3F, 0.3F, 0.3F, 0.8F);
            g.blit(icon(i), x - 14, y - 14, 28, 28, 0, 0, 64, 64, 64, 64);
            g.setColor(1F, 1F, 1F, 1F);
        }
        int shown = hovered >= 0 ? hovered : current;
        g.blit(icon(shown), cx - 20, cy - 30, 40, 40, 0, 0, 64, 64, 64, 64);
        g.drawCenteredString(font, Component.translatable("caosmod." + NAMES[shown]), cx, cy + 16, 0xFFFF8090);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (hovered >= 0) {
            PacketDistributor.sendToServer(new Net.Action(100 + hovered));
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
