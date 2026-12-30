package dev.caos.caosmod.client;

import dev.caos.caosmod.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class IllusionScreen extends Screen {
    public IllusionScreen() {
        super(Component.literal("Ilusão: mire no alvo ou no chão e escolha"));
    }

    private void option(String label, int type, int row) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            PacketDistributor.sendToServer(new Net.Action(200 + type));
            onClose();
        }).bounds(width / 2 - 100, height / 2 - 70 + row * 22, 200, 20).build());
    }

    @Override
    protected void init() {
        option("Clones de mim", 0, 0);
        option("Árvore", 1, 1);
        option("Aldeões conversando", 2, 2);
        option("Horda de zumbis", 3, 3);
        option("Casa", 4, 4);
        option("Desfazer minhas ilusões", 9, 5);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, height / 2 - 86, 0xFFFF6677);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
