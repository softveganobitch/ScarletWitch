package dev.caos.caosmod;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod(CaosMod.ID)
public class CaosMod {
    public static final String ID = "caosmod";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredItem<Item> RELIQUIA =
            ITEMS.register("reliquia", () -> new RelicItem(new Item.Properties().stacksTo(1)));

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ChaosData>> DATA =
            ATTACHMENTS.register("caos", () -> AttachmentType.builder(() -> new ChaosData())
                    .serialize(ChaosData.CODEC).copyOnDeath().build());

    public CaosMod(IEventBus bus) {
        ITEMS.register(bus);
        ATTACHMENTS.register(bus);
        bus.addListener(Net::register);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) e.accept(RELIQUIA.get());
        });
    }
}
