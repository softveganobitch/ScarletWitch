package dev.caos.caosmod;

import dev.caos.caosmod.SpellKit.Aim;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/** Feiticos do Darkhold. */
public class Grimoire {
    private static final int STUDY_TIME = 900;

    private static class Astral {
        boolean study;
        AstralForm form;
        Vec3 origin;
        ServerLevel level;
        float yaw, pitch;
        GameType mode;
        long start;
    }

    private record Mist(ServerLevel level, Vec3 origin, Vec3 dir, UUID owner, long start) {}

    private static final Map<UUID, Astral> ASTRAL = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();
    private static final int FAVORITES = 8;
    private static final Map<UUID, int[]> POSE = new HashMap<>(); // pose, ticks restantes
    private static final List<Mist> MISTS = new ArrayList<>();
    private static final List<AbyssSpawn> HUNTERS = new ArrayList<>();

    // ---------- dados guardados no jogador ----------
    private static CompoundTag saved(ServerPlayer p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void store(ServerPlayer p, CompoundTag tag) {
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, tag);
    }

    static int pose(ServerPlayer p) {
        int[] v = POSE.get(p.getUUID());
        return v == null ? FxState.NONE : v[0];
    }

    private static void pose(ServerPlayer p, int pose, int ticks) {
        POSE.put(p.getUUID(), new int[] {pose, ticks});
    }

    /** Feiticos conhecidos, guardados pelo nome (versoes antigas usavam um numero). */
    private static CompoundTag known(ServerPlayer p) {
        CompoundTag tag = saved(p);
        if (tag.contains("caosFeiticos")) {
            int mask = tag.getInt("caosFeiticos");
            String[] old = {"astral", "sonho", "criaturas", "pomar", "", "", "", "", "", "nevoa", "", "ruina"};
            CompoundTag list = tag.getCompound("caosSabidos");
            for (int i = 0; i < old.length; i++) {
                if ((mask & (1 << i)) != 0 && !old[i].isEmpty()) list.putBoolean(old[i], true);
            }
            tag.put("caosSabidos", list);
            tag.remove("caosFeiticos");
            tag.remove("caosFeitico");
            store(p, tag);
        }
        return tag.getCompound("caosSabidos");
    }

    private static boolean knows(ServerPlayer p, int spell) {
        return spell >= 0 && spell < Spells.ALL.size() && known(p).getBoolean(Spells.ALL.get(spell).id());
    }

    private static void learn(ServerPlayer p, int... spells) {
        CompoundTag list = known(p);
        for (int spell : spells) list.putBoolean(Spells.ALL.get(spell).id(), true);
        CompoundTag tag = saved(p);
        tag.put("caosSabidos", list);
        store(p, tag);
    }

    private static int selected(ServerPlayer p) {
        return Spells.indexOf(saved(p).getString("caosEscolhido"));
    }

    private static int[] favorites(ServerPlayer p) {
        String text = saved(p).getString("caosFavoritos");
        return java.util.Arrays.stream(text.split(",")).mapToInt(Spells::indexOf).filter(i -> i >= 0).toArray();
    }

    static boolean traveling(ServerPlayer p) {
        Astral a = ASTRAL.get(p.getUUID());
        return a != null && !a.study;
    }

    // ---------- livro ----------
    static void read(ServerPlayer p) {
        CompoundTag tag = saved(p);
        boolean first = !tag.getBoolean("caosDarkhold");
        tag.putBoolean("caosDarkhold", true);
        store(p, tag);
        learn(p, Spells.ASTRAL, Spells.SONHO);
        ChaosData d = p.getData(CaosMod.DATA);
        if (d.level < ChaosData.MAX_LEVEL) d.setLevel(ChaosData.MAX_LEVEL);
        if (first) {
            d.corruption = Math.min(100, d.corruption + 15);
            p.sendSystemMessage(Component.translatable("caosmod.darkhold_lido"));
            sound(p.serverLevel(), p.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 0.6F, 0.6F);
            fx(p, Spells.ASTRAL, p, p.position());
            pose(p, FxState.RITUAL, 40);
        }
        Net.sync(p);
        open(p);
    }

    static void unlockAll(ServerPlayer p) {
        CompoundTag tag = saved(p);
        tag.putBoolean("caosDarkhold", true);
        store(p, tag);
        for (int i = 0; i < Spells.ALL.size(); i++) learn(p, i);
        ItemStackGiver.give(p);
        p.sendSystemMessage(Component.translatable("caosmod.tudo_liberado"));
    }

    static void reset(ServerPlayer p) {
        stop(p);
        CompoundTag tag = saved(p);
        for (String key : new String[] {"caosDarkhold", "caosFeiticos", "caosFeitico", "caosSabidos",
                "caosEscolhido", "caosFavoritos"}) {
            tag.remove(key);
        }
        store(p, tag);
    }

    private static void open(ServerPlayer p) {
        CompoundTag list = known(p);
        if (list.isEmpty()) {
            p.displayClientMessage(Component.translatable("caosmod.sem_darkhold"), true);
            return;
        }
        CompoundTag book = new CompoundTag();
        book.putIntArray("sabidos", java.util.stream.IntStream.range(0, Spells.ALL.size())
                .filter(i -> list.getBoolean(Spells.ALL.get(i).id())).toArray());
        book.putIntArray("favoritos", favorites(p));
        book.putInt("escolhido", selected(p));
        PacketDistributor.sendToPlayer(p, new Net.Book(book));
    }

    private static void select(ServerPlayer p, ChaosData d, int spell) {
        if (d.level < 5 || !knows(p, spell)) return;
        CompoundTag tag = saved(p);
        tag.putString("caosEscolhido", Spells.ALL.get(spell).id());
        store(p, tag);
        Powers.drop(p);
        Dark.stop(p);
        d.power = 14;
        Net.sync(p);
        showBook(p);
        p.displayClientMessage(Component.literal(Spells.ALL.get(spell).name()), true);
    }

    private static void favorite(ServerPlayer p, int spell) {
        if (!knows(p, spell)) return;
        List<String> list = new ArrayList<>();
        for (int i : favorites(p)) list.add(Spells.ALL.get(i).id());
        String id = Spells.ALL.get(spell).id();
        if (!list.remove(id)) {
            if (list.size() >= FAVORITES) {
                p.displayClientMessage(Component.literal("Você já tem 8 favoritos."), true);
            } else {
                list.add(id);
            }
        }
        CompoundTag tag = saved(p);
        tag.putString("caosFavoritos", String.join(",", list));
        store(p, tag);
        open(p);
    }

    /** Proximo favorito (shift + roda do mouse). */
    private static void cycle(ServerPlayer p, ChaosData d, int step) {
        int[] list = favorites(p);
        if (list.length == 0) {
            p.displayClientMessage(Component.literal("Marque favoritos no livro (botão direito)."), true);
            return;
        }
        int now = -1, current = selected(p);
        for (int i = 0; i < list.length; i++) {
            if (list[i] == current) now = i;
        }
        select(p, d, list[Math.floorMod(now + step, list.length)]);
    }

    /** O livro flutuando, para todos verem a pagina aberta. */
    private static void showBook(ServerPlayer p) {
        int spell = selected(p);
        if (spell < 0 || !saved(p).getBoolean("caosDarkhold")) return;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,
                new Net.Fx(26, p.getId(), new Vector3f(), new Vector3f(), spell));
    }

    static void action(ServerPlayer p, ChaosData d, int action) {
        if (action == Net.GRIMOIRE) {
            open(p);
        } else if (action == 3000 || action == 3001) {
            if (d.power == 14) cycle(p, d, action == 3000 ? 1 : -1);
        } else if (action >= 2000) {
            favorite(p, action - 2000);
        } else if (action >= 1000) {
            select(p, d, action - 1000);
        } else if (action >= 400) {
            if (d.level >= 5 && !ASTRAL.containsKey(p.getUUID())) astral(p, d, action == 401);
        }
    }

    // ---------- lancar (tecla R) ----------
    static void cast(ServerPlayer p, ChaosData d) {
        if (Dark.isWalking(p)) {
            Dark.stop(p);
            return;
        }
        if (ASTRAL.containsKey(p.getUUID())) {
            stop(p);
            return;
        }
        int spell = selected(p);
        if (!knows(p, spell)) {
            open(p);
            return;
        }
        if (spell == Spells.ASTRAL) {
            PacketDistributor.sendToPlayer(p, new Net.Fx(21, 0, new Vector3f(), new Vector3f(), 0F));
            return;
        }
        if (d.corruption > 60 && p.getRandom().nextFloat() < 0.15F) {
            p.displayClientMessage(Component.translatable("caosmod.falhou"), true);
            return;
        }
        ServerLevel level = p.serverLevel();
        switch (spell) {
            case Spells.SONHO -> Dark.use(p, d);
            case Spells.CRIATURAS -> creatures(p, d);
            case Spells.POMAR -> Orchard.cast(p, d, Spells.ALL.get(spell).cost());
            case Spells.NEVOA -> mist(p, d);
            case Spells.RUINA -> ruin(p, d);
            default -> generic(p, d, spell);
        }
    }

    /** Os demais feiticos: acha o alvo, cobra a energia e executa. */
    private static void generic(ServerPlayer p, ChaosData d, int index) {
        Spells.Spell spell = Spells.ALL.get(index);
        long now = p.level().getGameTime();
        if (now < COOLDOWN.getOrDefault(p.getUUID(), 0L)) return;
        Aim aim = spell.effect().aim();
        LivingEntity victim = null;
        Vec3 point = p.position();
        if (aim == Aim.ENTITY || aim == Aim.CONTROL) {
            victim = target(p);
            if (victim == null) return;
            if (aim == Aim.CONTROL && Powers.boss(victim)) {
                p.displayClientMessage(Component.translatable("caosmod.forte_demais"), true);
                return;
            }
            point = victim.position();
        } else if (aim == Aim.POINT) {
            HitResult hit = p.pick(48, 1F, false);
            if (hit.getType() == HitResult.Type.MISS) {
                p.displayClientMessage(Component.translatable("caosmod.sem_alvo"), true);
                return;
            }
            point = hit.getLocation();
        }
        if (!Powers.spend(p, d, spell.cost())) return;
        COOLDOWN.put(p.getUUID(), now + (spell.cost() >= 100 ? 200 : 20));
        ServerLevel level = p.serverLevel();
        fx(p, index, victim != null ? victim : p, point);
        sound(level, p.position(), SoundEvents.EVOKER_CAST_SPELL, 1F, 0.6F + p.getRandom().nextFloat() * 0.6F);
        pose(p, aim == Aim.SELF ? FxState.RITUAL : FxState.GRIP, 16);
        spell.effect().run().accept(new SpellKit.Cast(p, level, point, victim));
        cost(p, d, spell.corruption());
    }

    private static void cost(ServerPlayer p, ChaosData d, int corruption) {
        Dark.corrupt(p, d, corruption);
        Progression.addXp(p, 10);
    }

    private static LivingEntity target(ServerPlayer p) {
        EntityHitResult hit = Powers.aimEntity(p);
        if (hit != null && hit.getEntity() instanceof LivingEntity living && !Powers.protectedPlayer(p, living)) {
            return living;
        }
        p.displayClientMessage(Component.translatable("caosmod.sem_alvo"), true);
        return null;
    }

    private static void creatures(ServerPlayer p, ChaosData d) {
        LivingEntity victim = target(p);
        if (victim == null || !Powers.spend(p, d, Spells.ALL.get(Spells.CRIATURAS).cost())) return;
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 3; i++) {
            AbyssSpawn beast = CaosMod.ABYSS.get().create(level);
            if (beast == null) continue;
            double a = i * Math.PI * 2 / 3;
            Vec3 at = victim.position().add(Math.cos(a) * 3.5, 0, Math.sin(a) * 3.5);
            beast.moveTo(at.x, at.y, at.z, 0, 0);
            beast.owner = p.getUUID();
            beast.until = level.getGameTime() + 400;
            level.addFreshEntity(beast);
            beast.setTarget(victim);
            HUNTERS.add(beast);
            fx(p, 2, victim, at);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.5, at.z, 30, 0.5, 0.6, 0.5, 0.02);
        }
        sound(level, victim.position(), SoundEvents.EVOKER_PREPARE_SUMMON, 1.5F, 0.6F);
        pose(p, FxState.RITUAL, 30);
        cost(p, d, 8);
    }

    private static final int MIST_TIME = 600;

    private static void mist(ServerPlayer p, ChaosData d) {
        if (!Powers.spend(p, d, Spells.ALL.get(Spells.NEVOA).cost())) return;
        ServerLevel level = p.serverLevel();
        Vec3 dir = p.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 origin = p.position().add(dir.scale(8));
        MISTS.removeIf(m -> m.owner().equals(p.getUUID()));
        MISTS.add(new Mist(level, origin, dir, p.getUUID(), level.getGameTime()));
        var packet = new Net.Fx(25, p.getId(), origin.toVector3f(), dir.toVector3f(), 0F);
        for (ServerPlayer other : level.players()) {
            if (other.position().distanceTo(origin) < 160) PacketDistributor.sendToPlayer(other, packet);
        }
        fx(p, Spells.NEVOA, p, origin);
        sound(level, origin, SoundEvents.PHANTOM_AMBIENT, 3F, 0.5F);
        pose(p, FxState.RITUAL, 40);
        cost(p, d, 6);
    }

    private static void ruin(ServerPlayer p, ChaosData d) {
        if (!p.isShiftKeyDown()) {
            p.displayClientMessage(Component.translatable("caosmod.ruina_aviso"), false);
            return;
        }
        if (!saved(p).getBoolean("caosDarkhold")) {
            p.displayClientMessage(Component.translatable("caosmod.sem_darkhold"), true);
            return;
        }
        if (!Powers.spend(p, d, Spells.ALL.get(Spells.RUINA).cost())) return;
        ServerLevel level = p.serverLevel();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12),
                e -> e != p && e.isAlive() && !Powers.protectedPlayer(p, e))) {
            victim.hurt(level.damageSources().indirectMagic(p, p), Powers.boss(victim) ? 30F : 40F);
            Vec3 push = victim.position().subtract(p.position()).normalize().scale(1.4).add(0, 0.6, 0);
            victim.setDeltaMovement(push);
            victim.hurtMarked = true;
        }
        fx(p, Spells.RUINA, p, p.position());
        sound(level, p.position(), SoundEvents.WITHER_DEATH, 2F, 0.7F);
        pose(p, FxState.RITUAL, 60);

        CompoundTag tag = saved(p);
        tag.putBoolean("caosDarkhold", false);
        CompoundTag list = known(p);
        Spells.ALL.stream().filter(spell -> spell.category() == 9 || spell.id().equals("criaturas"))
                .forEach(spell -> list.remove(spell.id()));
        tag.put("caosSabidos", list);
        store(p, tag);
        var inventory = p.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(CaosMod.DARKHOLD.get())) inventory.removeItemNoUpdate(i);
        }
        d.corruption = 0;
        Net.sync(p);
        p.sendSystemMessage(Component.translatable("caosmod.ruina_feita"));
    }

    // ---------- projecao astral ----------
    private static void astral(ServerPlayer p, ChaosData d, boolean study) {
        if (study && !saved(p).getBoolean("caosDarkhold")) {
            p.displayClientMessage(Component.translatable("caosmod.sem_darkhold"), true);
            return;
        }
        ServerLevel level = p.serverLevel();
        AstralForm form = CaosMod.ASTRAL.get().create(level);
        if (form == null || !Powers.spend(p, d, Spells.ALL.get(Spells.ASTRAL).cost())) return;
        Powers.forget(p);
        Astral a = new Astral();
        a.study = study;
        a.form = form;
        a.level = level;
        a.origin = p.position();
        a.yaw = p.getYRot();
        a.pitch = p.getXRot();
        a.start = level.getGameTime();
        a.mode = p.gameMode.getGameModeForPlayer();
        Vec3 at = study ? p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.8)).add(0, 0.6, 0)
                : p.position().add(0, 0.5, 0);
        form.setup(p.getUUID(), study ? AstralForm.STUDY : AstralForm.BODY);
        form.moveTo(at.x, at.y, at.z, p.getYRot() + (study ? 180 : 0), 0);
        level.addFreshEntity(form);
        ASTRAL.put(p.getUUID(), a);
        if (!study) {
            CompoundTag tag = saved(p); // para voltar mesmo se o jogo fechar
            tag.putInt("caosAstralModo", a.mode.getId());
            tag.putDouble("caosAstralX", a.origin.x);
            tag.putDouble("caosAstralY", a.origin.y);
            tag.putDouble("caosAstralZ", a.origin.z);
            store(p, tag);
            p.setGameMode(GameType.SPECTATOR);
        }
        fx(p, 0, p, at);
        sound(level, at, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.5F, 0.7F);
        p.displayClientMessage(Component.translatable(study ? "caosmod.astral_estudo" : "caosmod.astral_viagem"),
                false);
    }

    /** Alguem bateu na forma astral ou no corpo. */
    static void disturbed(UUID owner) {
        Astral a = ASTRAL.get(owner);
        if (a == null) return;
        ServerPlayer p = a.level.getServer().getPlayerList().getPlayer(owner);
        if (p != null) stop(p);
    }

    static void stop(ServerPlayer p) {
        Astral a = ASTRAL.remove(p.getUUID());
        if (a == null) return;
        a.form.discard();
        if (!a.study) {
            p.teleportTo(a.level, a.origin.x, a.origin.y, a.origin.z, a.yaw, a.pitch);
            p.setGameMode(a.mode);
            p.fallDistance = 0;
            CompoundTag tag = saved(p);
            tag.remove("caosAstralModo");
            store(p, tag);
        }
        fx(p, 0, p, a.form.position());
        sound(a.level, a.origin, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1F, 1.2F);
    }

    static void login(ServerPlayer p) {
        CompoundTag tag = saved(p);
        if (!tag.contains("caosAstralModo")) return;
        p.teleportTo(tag.getDouble("caosAstralX"), tag.getDouble("caosAstralY"), tag.getDouble("caosAstralZ"));
        p.setGameMode(GameType.byId(tag.getInt("caosAstralModo")));
        tag.remove("caosAstralModo");
        store(p, tag);
    }

    private static void astralTick(ServerPlayer p, ChaosData d, long time) {
        Astral a = ASTRAL.get(p.getUUID());
        if (a == null) return;
        if (a.form.isRemoved() || p.level() != a.level || p.position().distanceTo(a.origin) > (a.study ? 96 : 64)
                || (!a.study && time - a.start > 1200)) {
            stop(p);
            return;
        }
        if (time % 10 == 0 && !a.level.getEntitiesOfClass(Mob.class, a.form.getBoundingBox().inflate(0.8),
                m -> m instanceof net.minecraft.world.entity.monster.Enemy && m.isAlive()).isEmpty()) {
            stop(p); // um monstro alcancou o corpo ou a forma astral
            return;
        }
        if (!a.study) return;
        long age = time - a.start;
        if (age % 100 == 50) sound(a.level, a.form.position(), SoundEvents.BOOK_PAGE_TURN, 1F, 0.8F);
        if (age % 340 == 200) { // vozes de criancas ao longe
            sound(a.level, p.position().add(6, 0, -5), SoundEvents.VILLAGER_AMBIENT, 0.5F, 1.9F);
        }
        if (age > 0 && age % STUDY_TIME == 0) {
            CompoundTag list = known(p);
            List<Integer> missing = new ArrayList<>();
            for (int i = 0; i < Spells.ALL.size(); i++) {
                if (!list.getBoolean(Spells.ALL.get(i).id())) missing.add(i);
            }
            if (missing.isEmpty()) {
                p.sendSystemMessage(Component.translatable("caosmod.tudo_estudado"));
                stop(p);
                return;
            }
            int spell = missing.get(p.getRandom().nextInt(missing.size()));
            learn(p, spell);
            p.sendSystemMessage(Component.translatable("caosmod.aprendeu",
                    Component.literal(Spells.ALL.get(spell).name())));
            sound(a.level, p.position(), SoundEvents.ENCHANTMENT_TABLE_USE, 1F, 0.7F);
            fx(p, Spells.ASTRAL, p, p.position());
            Dark.corrupt(p, d, 4);
        }
    }

    // ---------- tick ----------
    static void tick(ServerPlayer p) {
        ChaosData d = p.getData(CaosMod.DATA);
        long time = p.level().getGameTime();
        int[] pose = POSE.get(p.getUUID());
        if (pose != null && --pose[1] <= 0) POSE.remove(p.getUUID());
        astralTick(p, d, time);
        if (time % 10 == 0 && d.power == 14) showBook(p);
    }

    static void serverTick() {
        HUNTERS.removeIf(b -> {
            if (b.isRemoved() || !b.isAlive()) return true;
            if (b.level().getGameTime() < b.until) return false;
            b.discard();
            return true;
        });
        MISTS.removeIf(mist -> {
            long time = mist.level().getGameTime(), age = time - mist.start();
            if (age >= MIST_TIME) return true;
            if (age % 10 != 0) return false;
            Vec3 center = mist.origin().add(mist.dir().scale(Math.min(age * 0.05, 20)));
            double radius = 4 + 28 * Math.min(1, age / 100.0);
            AABB area = new AABB(center, center).inflate(radius, 10, radius);
            List<Mob> mobs = mist.level().getEntitiesOfClass(Mob.class, area,
                    m -> m.isAlive() && !(m instanceof AbyssSpawn) && !Powers.boss(m)
                            && Math.hypot(m.getX() - center.x, m.getZ() - center.z) < radius);
            for (Mob mob : mobs) { // confusos: atacam uns aos outros
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
                if (mobs.size() > 1) {
                    Mob other = mobs.get(mob.getRandom().nextInt(mobs.size()));
                    if (other != mob) mob.setTarget(other);
                } else {
                    mob.setTarget(null);
                }
            }
            for (ServerPlayer other : mist.level().players()) {
                if (other.getUUID().equals(mist.owner()) || other.isCreative() || other.isSpectator()) continue;
                if (Math.hypot(other.getX() - center.x, other.getZ() - center.z) > radius) continue;
                other.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40));
                other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
            }
            if (age % 60 == 0) sound(mist.level(), center, SoundEvents.PHANTOM_AMBIENT, 2F, 0.5F);
            return false;
        });
    }

    // ---------- efeitos ----------
    private static void fx(ServerPlayer p, int spell, Entity on, Vec3 at) {
        var packet = new Net.Fx(30 + spell, on.getId(), at.toVector3f(), p.position().toVector3f(), p.getId());
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, packet);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
