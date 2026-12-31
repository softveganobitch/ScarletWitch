package dev.caos.caosmod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

/** Metamorfose: assume a aparencia de qualquer ser visto, inclusive outros jogadores. */
public class Morph {
    private static final int COST = 30, MEMORY = 6;
    private static final Map<UUID, CompoundTag> FORMS = new HashMap<>();

    static void use(ServerPlayer p, ChaosData d) {
        if (p.isShiftKeyDown()) {
            clear(p);
            return;
        }
        EntityHitResult hit = Powers.aimEntity(p);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity target) || target instanceof AstralForm) {
            openMemory(p); // olhando para o nada: escolher entre as formas guardadas
            return;
        }
        if (target.getType().is(Tags.EntityTypes.BOSSES)) {
            p.displayClientMessage(Component.translatable("caosmod.forte_demais"), true);
            return;
        }
        if (!Powers.spend(p, d, COST)) return;
        CompoundTag look = look(target);
        remember(p, look);
        become(p, look);
    }

    /** Escolha na roda; um numero fora da lista volta ao normal. */
    static void pick(ServerPlayer p, ChaosData d, int index) {
        if (d.level < 3) return;
        ListTag memory = memory(p);
        if (index < 0 || index >= memory.size()) {
            clear(p);
        } else if (Powers.spend(p, d, COST)) {
            become(p, memory.getCompound(index).copy());
        }
    }

    static CompoundTag look(LivingEntity target) {
        CompoundTag look = new CompoundTag();
        if (target instanceof Player player) {
            look.putString("skin", player.getUUID().toString());
            look.putString("nome", player.getGameProfile().getName());
            return look;
        }
        CompoundTag data = target.saveWithoutId(new CompoundTag()); // variante, profissao, cor...
        for (String key : new String[] {"Pos", "Motion", "Rotation", "UUID", "Passengers", "Brain", "attributes",
                "Attributes", "Offers", "Inventory", "Gossips", "Leash", "leash", "NeoForgeData"}) {
            data.remove(key);
        }
        look.putString("tipo", BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString());
        look.put("dados", data);
        return look;
    }

    static void become(ServerPlayer p, CompoundTag look) {
        FORMS.put(p.getUUID(), look);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                SoundSource.PLAYERS, 1.2F, 0.8F);
        send(p);
    }

    private static ListTag memory(ServerPlayer p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getList("caosFormas", Tag.TAG_COMPOUND);
    }

    private static String key(CompoundTag look) {
        return look.getString("tipo") + look.getString("skin");
    }

    private static void remember(ServerPlayer p, CompoundTag look) {
        ListTag memory = memory(p);
        memory.removeIf(old -> key((CompoundTag) old).equals(key(look)));
        memory.add(0, look.copy());
        while (memory.size() > MEMORY) memory.remove(memory.size() - 1);
        CompoundTag saved = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        saved.put("caosFormas", memory);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, saved);
    }

    private static void openMemory(ServerPlayer p) {
        ListTag names = new ListTag();
        for (Tag tag : memory(p)) {
            CompoundTag look = (CompoundTag) tag, entry = new CompoundTag();
            entry.putString("tipo", look.getString("tipo"));
            entry.putString("nome", look.getString("nome"));
            names.add(entry);
        }
        if (names.isEmpty()) {
            p.displayClientMessage(Component.translatable("caosmod.sem_alvo"), true);
            return;
        }
        CompoundTag list = new CompoundTag();
        list.put("formas", names);
        PacketDistributor.sendToPlayer(p, new Net.Recent(list));
    }

    static void send(ServerPlayer p) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,
                new Net.Form(p.getId(), FORMS.getOrDefault(p.getUUID(), new CompoundTag())));
    }

    static void tick(ServerPlayer p) {
        if (p.level().getGameTime() % 20 == 0 && FORMS.containsKey(p.getUUID())) send(p);
    }

    static void clear(ServerPlayer p) {
        if (FORMS.remove(p.getUUID()) != null) send(p);
    }
}
