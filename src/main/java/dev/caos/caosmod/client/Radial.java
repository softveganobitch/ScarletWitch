package dev.caos.caosmod.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Menu em roda, usado pelo Hex e pela ilusao. */
public class Radial extends Screen {
    public record Entry(Component label, ItemStack icon, Runnable action) {
        static Entry of(String label, ItemLike icon, Runnable action) {
            return new Entry(Component.literal(label), new ItemStack(icon), action);
        }
    }

    private final List<Entry> entries;
    private int hovered = -1;

    public Radial(String title, List<Entry> entries) {
        super(Component.literal(title));
        this.entries = entries;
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
        int radius = Math.min(92, height / 2 - 24);
        hovered = -1;
        for (int i = 0; i < entries.size(); i++) {
            double a = -Math.PI / 2 + i * Math.PI * 2 / entries.size();
            int x = cx + (int) (Math.cos(a) * radius), y = cy + (int) (Math.sin(a) * radius);
            boolean over = Math.hypot(mouseX - x, mouseY - y) < 18;
            if (over) hovered = i;
            disc(g, x, y, over ? 21 : 18, over ? 0xFFFF3350 : 0xFF70101F);
            disc(g, x, y, over ? 19 : 16, 0xF0180509);
            g.pose().pushPose();
            g.pose().translate(x - 12, y - 12, 0);
            g.pose().scale(1.5F, 1.5F, 1F);
            g.renderItem(entries.get(i).icon(), 0, 0);
            g.pose().popPose();
        }
        g.drawCenteredString(font, title, cx, cy - 14, 0xFFFF5566);
        if (hovered >= 0) g.drawCenteredString(font, entries.get(hovered).label(), cx, cy + 4, 0xFFFFD0D5);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (hovered >= 0) {
            Entry entry = entries.get(hovered);
            onClose();
            entry.action().run(); // um submenu pode abrir outra roda
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
