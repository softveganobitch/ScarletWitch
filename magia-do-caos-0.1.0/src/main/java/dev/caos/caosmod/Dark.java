package dev.caos.caosmod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/** Nivel 5: 10 companheiro, 11 dreamwalking, e a corrupcao. */
public class Dark {
    private static class Walk {
        AstralForm body;
        ServerLevel level;
        Vec3 origin, last;
        float yaw, pitch, health, attack;
        long end;
    }

    private static final Map<UUID, Walk> WALKS = new HashMap<>();

    static void corrupt(ServerPlayer p, ChaosData d, int amount) {
        d.corruption = Math.min(100, d.corruption + amount);
        Net.sync(p);
    }

    static void use(ServerPlayer p, ChaosData d) {
        if (d.power == 10) companion(p, d);
        else if (WALKS.containsKey(p.getUUID())) stop(p);
        else dreamwalk(p, d);
    }

    private static void companion(ServerPlayer p, ChaosData d) {
        ServerLevel level = p.serverLevel();
        List<? extends AbyssSpawn> mine = level.getEntities(CaosMod.ABYSS.get(),
                a -> p.getUUID().equals(a.owner) && a.until == 0);
        if (p.isShiftKeyDown()) {
            mine.forEach(AbyssSpawn::discard);
            return;
        }
        if (mine.size() >= 2) {
            p.displayClientMessage(Component.translatable("caosmod.limite"), true);
            return;
        }
        AbyssSpawn beast = CaosMod.ABYSS.get().create(level);
        if (beast == null || !Powers.spend(p, d, 80)) return;
        var spot = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
        beast.moveTo(spot.x, p.getY(), spot.z, p.getYRot(), 0);
        beast.owner = p.getUUID();
        level.addFreshEntity(beast);
        level.sendParticles(Powers.RED, spot.x, p.getY() + 0.2, spot.z, 150, 0.9, 0.2, 0.9, 0);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, spot.x, p.getY() + 0.5,
                spot.z, 60, 0.6, 0.8, 0.6, 0.02);
        corrupt(p, d, 10);
    }

    /** A criatura some e o jogador assume o lugar e a aparencia dela; o corpo fica flutuando para tras. */
    private static void dreamwalk(ServerPlayer p, ChaosData d) {
        EntityHitResult hit = Powers.aimEntity(p);
        if (hit == null || !(hit.getEntity() instanceof Mob mob) || Powers.boss(mob)) {
            p.displayClientMessage(Component.translatable("caosmod.sem_alvo"), true);
            return;
        }
        mob.stopRiding();
        mob.ejectPassengers();
        mob.dropLeash(true, true);
        CompoundTag stored = new CompoundTag();
        ServerLevel level = p.serverLevel();
        AstralForm body = CaosMod.ASTRAL.get().create(level);
        if (body == null || !mob.saveAsPassenger(stored) || !Powers.spend(p, d, 60)) return;
        Powers.forget(p);

        Walk w = new Walk();
        w.level = level;
        w.origin = p.position();
        w.yaw = p.getYRot();
        w.pitch = p.getXRot();
        w.health = mob.getHealth();
        w.attack = mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)
                ? (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE) : 1F;
        w.end = level.getGameTime() + 2400;
        w.last = mob.position();
        w.body = body;
        body.setup(p.getUUID(), AstralForm.BODY);
        body.moveTo(w.origin.x, w.origin.y + 1.2, w.origin.z, w.yaw, 0);
        level.addFreshEntity(body);

        CompoundTag save = new CompoundTag(); // para nada se perder se o jogo fechar
        save.put("mob", stored);
        save.putDouble("x", w.origin.x);
        save.putDouble("y", w.origin.y);
        save.putDouble("z", w.origin.z);
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put("caosSonho", save);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        WALKS.put(p.getUUID(), w);

        CompoundTag look = Morph.look(mob);
        Vec3 at = mob.position();
        float yaw = mob.getYRot();
        mob.discard();
        p.teleportTo(level, at.x, at.y, at.z, yaw, 0F);
        Morph.become(p, look);
        p.displayClientMessage(Component.translatable("caosmod.sonho_inicio"), false);
    }

    static boolean isWalking(ServerPlayer p) {
        return WALKS.containsKey(p.getUUID());
    }

    /** O dano vai para a criatura possuida; os golpes dela tem a forca dela. */
    static void hurt(LivingIncomingDamageEvent e) {
        if (e.getSource().getDirectEntity() instanceof ServerPlayer attacker) {
            Walk w = WALKS.get(attacker.getUUID());
            if (w != null && e.getAmount() > 0.5F) e.setAmount(Math.max(e.getAmount(), w.attack));
        }
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Walk w = WALKS.get(p.getUUID());
        if (w == null) return;
        if (e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            stop(p);
            return;
        }
        e.setCanceled(true);
        if (p.invulnerableTime > 10) return;
        p.invulnerableTime = 20;
        w.health -= e.getAmount();
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.PLAYER_HURT,
                net.minecraft.sounds.SoundSource.PLAYERS, 1F, 0.8F);
        if (w.health <= 0) stop(p);
    }

    static void tick(ServerPlayer p) {
        ChaosData d = p.getData(CaosMod.DATA);
        long now = p.level().getGameTime();
        if (now % 100 == 0 && d.corruption > 0 && !isWalking(p)) d.corruption--;

        Walk w = WALKS.get(p.getUUID());
        if (w == null) return;
        if (p.level() != w.level || now > w.end || w.body.isRemoved() || p.position().distanceTo(w.origin) > 96) {
            stop(p);
            return;
        }
        w.last = p.position();
        if (now % 40 == 0) corrupt(p, d, 1);
    }

    /** Bateram no corpo que ficou para tras: acorda. */
    static void disturbed(UUID owner) {
        Walk w = WALKS.get(owner);
        if (w == null) return;
        ServerPlayer p = w.level.getServer().getPlayerList().getPlayer(owner);
        if (p != null) stop(p);
    }

    static void stop(ServerPlayer p) {
        Walk w = WALKS.remove(p.getUUID());
        if (w == null) return;
        w.body.discard();
        Morph.clear(p);
        restore(p, w.level, w.last, w.health);
        p.teleportTo(w.level, w.origin.x, w.origin.y, w.origin.z, w.yaw, w.pitch);
        p.fallDistance = 0;
    }

    /** Devolve a criatura guardada ao mundo (ou nada, se ela morreu). */
    private static void restore(ServerPlayer p, ServerLevel level, Vec3 at, float health) {
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains("caosSonho")) return;
        CompoundTag stored = persisted.getCompound("caosSonho").getCompound("mob");
        persisted.remove("caosSonho");
        EntityType.create(stored, level).ifPresent(entity -> {
            entity.moveTo(at.x, at.y, at.z, entity.getYRot(), 0);
            if (!level.addFreshEntity(entity)) return;
            if (entity instanceof LivingEntity living) {
                if (health <= 0) living.kill();
                else if (health < living.getHealth()) living.setHealth(health);
            }
        });
    }

    /** O jogo fechou no meio do sonho: volta o corpo e a criatura. */
    static void login(ServerPlayer p) {
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains("caosSonho") || WALKS.containsKey(p.getUUID())) return;
        CompoundTag save = persisted.getCompound("caosSonho");
        Vec3 here = p.position();
        restore(p, p.serverLevel(), here, Float.MAX_VALUE);
        p.teleportTo(save.getDouble("x"), save.getDouble("y"), save.getDouble("z"));
    }
}
