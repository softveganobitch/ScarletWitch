package dev.caos.caosmod.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Menu do Hex. Cada botao executa a acao correspondente no servidor. */
public class HexScreen extends Screen {
    private static final String[][] STRUCTURES = {
            {"Vila (planície)", "village_plains"}, {"Vila (deserto)", "village_desert"},
            {"Vila (savana)", "village_savanna"}, {"Vila (neve)", "village_snowy"},
            {"Vila (taiga)", "village_taiga"}, {"Mansão", "mansion"},
            {"Posto saqueador", "pillager_outpost"}, {"Cabana da bruxa", "swamp_hut"},
            {"Iglu", "igloo"}, {"Templo do deserto", "desert_pyramid"},
            {"Templo da selva", "jungle_pyramid"}, {"Portal em ruínas", "ruined_portal"}};
    private static final int PER_PAGE = 12;

    private int tab; // 0 principal, 1 biomas, 2 construcoes
    private int page;

    public HexScreen() {
        super(Component.literal("Controle da Realidade"));
    }

    private void button(String label, int column, int row, Runnable action) {
        button(Component.literal(label), column, row, action);
    }

    private void button(Component label, int column, int row, Runnable action) {
        addRenderableWidget(Button.builder(label, b -> action.run())
                .bounds(width / 2 - 154 + column * 156, 36 + row * 22, 152, 20).build());
    }

    private void command(String command) {
        minecraft.player.connection.sendCommand("hex " + command);
        onClose();
    }

    private void open(int newTab) {
        tab = newTab;
        page = 0;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        if (tab == 0) {
            button("Mudar bioma...", 0, 0, () -> open(1));
            button("Invocar construção...", 1, 0, () -> open(2));
            button("Modo construção (ligar/desligar)", 0, 1, () -> command("construir"));
            button("Prender jogadores (ligar/desligar)", 1, 1, () -> command("prender"));
            button("Dia", 0, 2, () -> command("dia"));
            button("Noite", 1, 2, () -> command("noite"));
            button("Sol", 0, 3, () -> command("sol"));
            button("Chuva", 1, 3, () -> command("chuva"));
            button("Finalizar o Hex", 0, 5, () -> command("finalizar"));
            button("Fechar", 1, 5, this::onClose);
            return;
        }
        List<Component> labels = new ArrayList<>();
        List<String> commands = new ArrayList<>();
        if (tab == 1) {
            minecraft.level.registryAccess().registryOrThrow(Registries.BIOME).keySet().stream()
                    .sorted().forEach((ResourceLocation id) -> {
                        labels.add(Component.translatable(id.toLanguageKey("biome")));
                        commands.add("bioma " + id);
                    });
        } else {
            for (String[] s : STRUCTURES) {
                labels.add(Component.literal(s[0]));
                commands.add("estrutura minecraft:" + s[1]);
            }
        }
        int pages = Math.max(1, (labels.size() + PER_PAGE - 1) / PER_PAGE);
        for (int i = page * PER_PAGE; i < Math.min(labels.size(), (page + 1) * PER_PAGE); i++) {
            String command = commands.get(i);
            int slot = i - page * PER_PAGE;
            button(labels.get(i), slot % 2, slot / 2, () -> command(command));
        }
        button("< Anterior", 0, 6, () -> { page = (page + pages - 1) % pages; rebuildWidgets(); });
        button("Próxima >", 1, 6, () -> { page = (page + 1) % pages; rebuildWidgets(); });
        button("Voltar", 0, 7, () -> open(0));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, 18, 0xFFFF5566);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
