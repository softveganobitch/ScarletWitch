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

    public static final DeferredItem<Item> DARKHOLD = ITEMS.register("darkhold",
            () -> new DarkholdItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ChaosData>> DATA =
            ATTACHMENTS.register("caos", () -> AttachmentType.builder(() -> new ChaosData())
                    .serialize(ChaosData.CODEC).copyOnDeath().build());

    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, ID);
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>,
            net.minecraft.world.entity.EntityType<AbyssSpawn>> ABYSS = ENTITIES.register("abyss",
            () -> net.minecraft.world.entity.EntityType.Builder
                    .<AbyssSpawn>of(AbyssSpawn::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1.4F, 2F).build("abyss"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>,
            net.minecraft.world.entity.EntityType<AstralForm>> ASTRAL = ENTITIES.register("astral",
            () -> net.minecraft.world.entity.EntityType.Builder
                    .<AstralForm>of(AstralForm::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.7F, 1.6F).clientTrackingRange(8).updateInterval(2).noSave().build("astral"));

    public CaosMod(IEventBus bus) {
        ENTITIES.register(bus);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) ->
                e.put(ABYSS.get(), AbyssSpawn.attributes().build()));
        ITEMS.register(bus);
        ATTACHMENTS.register(bus);
        bus.addListener(Net::register);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                e.accept(RELIQUIA.get());
                e.accept(DARKHOLD.get());
            }
        });
    }
}
