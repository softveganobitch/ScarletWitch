package dev.caos.caosmod.client;

import dev.caos.caosmod.FxState;
import dev.caos.caosmod.Net;
import dev.caos.caosmod.Spells;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/** O Darkhold aberto: capitulos na pagina esquerda, feiticos na direita. */
public class GrimoireScreen extends Screen {
    private static final int PAGE = 150, HEIGHT = 208, ROW = 14;
    private static int chapter = 1; // 0 = favoritos

    private List<Integer> known;
    private List<Integer> favorites;
    private int selected, scroll;

    private GrimoireScreen(CompoundTag data) {
        super(Component.literal("Darkhold"));
        load(data);
    }

    private void load(CompoundTag data) {
        known = Arrays.stream(data.getIntArray("sabidos")).boxed().toList();
        favorites = Arrays.stream(data.getIntArray("favoritos")).boxed().toList();
        selected = data.getInt("escolhido");
    }

    static void open(CompoundTag data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof GrimoireScreen book) book.load(data); // so atualiza os favoritos
        else mc.setScreen(new GrimoireScreen(data));
    }

    static void astral() {
        FxState.openAstral = false;
        Minecraft.getInstance().setScreen(new Radial("Projeção Astral", List.of(
                Radial.Entry.of("Viagem: sair do corpo", Items.ELYTRA,
                        () -> PacketDistributor.sendToServer(new Net.Action(400))),
                Radial.Entry.of("Estudo: ler o Darkhold", Items.BOOK,
                        () -> PacketDistributor.sendToServer(new Net.Action(401))))));
    }

    private List<Integer> spells() {
        if (chapter == 0) return favorites;
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < Spells.ALL.size(); i++) {
            if (Spells.ALL.get(i).category() == chapter - 1) list.add(i);
        }
        return list;
    }

    private int left() {
        return width / 2 - PAGE;
    }

    private int top() {
        return Math.max(4, height / 2 - HEIGHT / 2);
    }

    private static boolean inside(double x, double y, int bx, int by, int w, int h) {
        return x >= bx && x < bx + w && y >= by && y < by + h;
    }

    private void page(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + PAGE, y + HEIGHT, 0xFFB9A68A);
        g.fill(x + 3, y + 3, x + PAGE - 3, y + HEIGHT - 3, 0xFFD3C3A4);
        for (int i = 0; i < 70; i++) { // bordas queimadas
            int h = i * 7919 % 997;
            int bx = x + (i % 2 == 0 ? h % PAGE : (i % 4 == 1 ? 0 : PAGE - 5));
            int by = y + (i % 2 == 0 ? (i % 4 == 0 ? 0 : HEIGHT - 5) : h % HEIGHT);
            g.fill(bx, by, Math.min(x + PAGE, bx + 3 + h % 6), Math.min(y + HEIGHT, by + 2 + h % 5), 0xFF241410);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xAA080002);
        int x = left(), y = top();
        g.fill(x - 8, y - 6, x + PAGE * 2 + 8, y + HEIGHT + 8, 0xFF1A0C0A);
        page(g, x, y);
        page(g, x + PAGE, y);
        g.fill(x + PAGE - 3, y, x + PAGE + 3, y + HEIGHT, 0xFF2B1812);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left(), y = top();
        g.drawString(font, "DARKHOLD", x + 14, y + 12, 0x5A0A10, false);
        g.drawString(font, known.size() + " de " + Spells.ALL.size() + " feitiços", x + 14, y + 23, 0x6A4A3A, false);
        for (int i = 0; i <= Spells.CATEGORIES.length; i++) {
            int row = y + 40 + i * ROW;
            boolean over = inside(mouseX, mouseY, x + 8, row - 2, PAGE - 16, ROW);
            if (i == chapter || over) g.fill(x + 8, row - 2, x + PAGE - 8, row + 11, i == chapter ? 0x557A0814 : 0x337A0814);
            g.drawString(font, i == 0 ? "★ Favoritos" : Spells.CATEGORIES[i - 1], x + 14, row, 0x2A0E0A, false);
        }
        List<Integer> list = spells();
        String tip = null;
        for (int i = 0; i < list.size() && i < 12; i++) {
            int spell = list.get(i), row = y + 14 + i * ROW;
            boolean has = known.contains(spell);
            boolean over = inside(mouseX, mouseY, x + PAGE + 8, row - 2, PAGE - 16, ROW);
            if (spell == selected || over) g.fill(x + PAGE + 8, row - 2, x + PAGE * 2 - 8, row + 11,
                    spell == selected ? 0x557A0814 : 0x337A0814);
            String name = has ? Spells.ALL.get(spell).name() : "? ? ?";
            g.drawString(font, font.plainSubstrByWidth((favorites.contains(spell) ? "★ " : "") + name, PAGE - 24),
                    x + PAGE + 14, row, has ? 0x2A0E0A : 0x8A766A, false);
            if (over) {
                var s = Spells.ALL.get(spell);
                tip = has ? s.about() + "  (energia " + s.cost() + ")" : "Estude com a forma astral.";
            }
        }
        if (list.isEmpty()) g.drawString(font, "Botão direito marca.", x + PAGE + 14, y + 14, 0x6A4A3A, false);
        g.drawCenteredString(font, tip != null ? tip : "Clique: escolher  ·  Botão direito: favorito  ·  "
                + "Shift + roda: trocar favorito", width / 2, Math.min(height - 10, y + HEIGHT + 12), 0xFFE8C8C0);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = left(), y = top();
        for (int i = 0; i <= Spells.CATEGORIES.length; i++) {
            if (inside(mouseX, mouseY, x + 8, y + 38 + i * ROW, PAGE - 16, ROW)) {
                chapter = i;
                Minecraft.getInstance().player.playSound(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1F, 0.9F);
                return true;
            }
        }
        List<Integer> list = spells();
        for (int i = 0; i < list.size() && i < 12; i++) {
            int spell = list.get(i);
            if (!inside(mouseX, mouseY, x + PAGE + 8, y + 12 + i * ROW, PAGE - 16, ROW) || !known.contains(spell)) {
                continue;
            }
            if (button == 1) {
                PacketDistributor.sendToServer(new Net.Action(2000 + spell));
            } else {
                PacketDistributor.sendToServer(new Net.Action(1000 + spell));
                onClose();
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
