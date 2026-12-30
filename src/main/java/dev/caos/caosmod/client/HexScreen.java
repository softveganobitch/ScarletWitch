package dev.caos.caosmod.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Rodas do Hex. */
public class HexScreen {
    private static void command(String command) {
        Minecraft.getInstance().player.connection.sendCommand("hex " + command);
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new Radial("Realidade", List.of(
                Radial.Entry.of("Mudar bioma", Items.OAK_SAPLING, () -> biomes(0)),
                Radial.Entry.of("Invocar construção", Items.BRICKS, HexScreen::structures),
                Radial.Entry.of("Modo construção", Items.DIAMOND_PICKAXE, () -> command("construir")),
                Radial.Entry.of("Prender jogadores", Items.IRON_BARS, () -> command("prender")),
                Radial.Entry.of("Dia", Items.SUNFLOWER, () -> command("dia")),
                Radial.Entry.of("Noite", Items.CLOCK, () -> command("noite")),
                Radial.Entry.of("Sol", Items.GLOWSTONE, () -> command("sol")),
                Radial.Entry.of("Chuva", Items.WATER_BUCKET, () -> command("chuva")),
                Radial.Entry.of("Finalizar o Hex", Items.BARRIER, () -> command("finalizar")))));
    }

    private static void biomes(int page) {
        Minecraft mc = Minecraft.getInstance();
        List<ResourceLocation> all = mc.level.registryAccess().registryOrThrow(Registries.BIOME).keySet()
                .stream().sorted().toList();
        int size = 9, pages = (all.size() + size - 1) / size;
        List<Radial.Entry> entries = new ArrayList<>();
        for (ResourceLocation id : all.subList(page * size, Math.min(all.size(), (page + 1) * size))) {
            entries.add(new Radial.Entry(Component.translatable(id.toLanguageKey("biome")),
                    new ItemStack(Items.GRASS_BLOCK), () -> command("bioma " + id)));
        }
        entries.add(Radial.Entry.of("Próxima página", Items.ARROW, () -> biomes((page + 1) % pages)));
        entries.add(Radial.Entry.of("Voltar", Items.BARRIER, HexScreen::open));
        entries.add(Radial.Entry.of("Página anterior", Items.SPECTRAL_ARROW, () -> biomes((page + pages - 1) % pages)));
        mc.setScreen(new Radial("Bioma " + (page + 1) + "/" + pages, entries));
    }

    private static Radial.Entry structure(String label, net.minecraft.world.level.ItemLike icon, String id) {
        return Radial.Entry.of(label, icon, () -> command("estrutura minecraft:" + id));
    }

    private static void structures() {
        Minecraft.getInstance().setScreen(new Radial("Construção", List.of(
                structure("Vila da planície", Items.HAY_BLOCK, "village_plains"),
                structure("Vila do deserto", Items.SANDSTONE, "village_desert"),
                structure("Vila da savana", Items.ACACIA_LOG, "village_savanna"),
                structure("Vila da neve", Items.SNOW_BLOCK, "village_snowy"),
                structure("Vila da taiga", Items.SPRUCE_LOG, "village_taiga"),
                structure("Mansão", Items.DARK_OAK_LOG, "mansion"),
                structure("Posto saqueador", Items.CROSSBOW, "pillager_outpost"),
                structure("Cabana da bruxa", Items.CAULDRON, "swamp_hut"),
                structure("Iglu", Items.ICE, "igloo"),
                structure("Templo do deserto", Items.CHISELED_SANDSTONE, "desert_pyramid"),
                structure("Templo da selva", Items.MOSSY_COBBLESTONE, "jungle_pyramid"),
                structure("Portal em ruínas", Items.CRYING_OBSIDIAN, "ruined_portal"),
                Radial.Entry.of("Voltar", Items.BARRIER, HexScreen::open))));
    }
}
