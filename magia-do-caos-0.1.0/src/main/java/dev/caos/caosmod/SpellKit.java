package dev.caos.caosmod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** As pecas com que os feiticos sao montados. */
public final class SpellKit {
    /** Quem lanca e onde. */
    public record Cast(ServerPlayer p, ServerLevel level, Vec3 point, LivingEntity target) {}

    public enum Aim { SELF, POINT, ENTITY, CONTROL }

    public record Effect(Aim aim, Consumer<Cast> run) {}

    static Effect self(Consumer<Cast> run) {
        return new Effect(Aim.SELF, run);
    }

    static Effect point(BiConsumer<Cast, Vec3> run) {
        return new Effect(Aim.POINT, c -> run.accept(c, c.point()));
    }

    static Effect entity(BiConsumer<Cast, LivingEntity> run) {
        return new Effect(Aim.ENTITY, c -> run.accept(c, c.target()));
    }

    /** Como entity, mas nao funciona em chefes. */
    static Effect control(BiConsumer<Cast, LivingEntity> run) {
        return new Effect(Aim.CONTROL, c -> run.accept(c, c.target()));
    }

    // ---------- tempo ----------
    private static final class Task {
        ServerLevel level;
        long next, end;
        int interval;
        Runnable run;
        /** Se precisa rodar mesmo quando o servidor fecha (desfazer algo). */
        boolean undo;
    }

    private static final List<Task> TASKS = new ArrayList<>();

    private static void schedule(ServerLevel level, int delay, int interval, int length, boolean undo, Runnable run) {
        Task t = new Task();
        t.level = level;
        t.next = level.getGameTime() + delay;
        t.end = level.getGameTime() + delay + length;
        t.interval = interval;
        t.undo = undo;
        t.run = run;
        TASKS.add(t);
    }

    static void later(Cast c, int ticks, Runnable run) {
        schedule(c.level(), ticks, 0, 0, false, run);
    }

    static void repeat(Cast c, int length, int interval, Runnable run) {
        ServerPlayer p = c.p();
        schedule(c.level(), 0, interval, length, false, () -> {
            if (p.isAlive() && !p.hasDisconnected() && p.level() == c.level()) run.run();
        });
    }

    private static void undo(ServerLevel level, int ticks, Runnable run) {
        schedule(level, ticks, 0, 0, true, run);
    }

    static void tick() {
        List<Task> due = new ArrayList<>();
        for (Task t : TASKS) {
            if (t.level.getGameTime() >= t.next) due.add(t);
        }
        for (Task t : due) {
            t.run.run();
            if (t.interval > 0 && t.next + t.interval <= t.end) t.next += t.interval;
            else TASKS.remove(t);
        }
    }

    /** O servidor vai fechar: desfaz tudo que era temporario. */
    static void shutdown() {
        for (Task t : new ArrayList<>(TASKS)) {
            if (t.undo) t.run.run();
        }
        TASKS.clear();
    }

    // ---------- alvos ----------
    private static AABB box(Vec3 at, double r) {
        return new AABB(at, at).inflate(r, Math.max(4, r * 0.7), r);
    }

    private static boolean ally(ServerPlayer p, Entity e) {
        return e == p || p.getUUID().toString().equals(e.getPersistentData().getString("caosAliado"))
                || e instanceof AbyssSpawn || e instanceof AstralForm
                || e instanceof Wolf wolf && wolf.isOwnedBy(p);
    }

    static List<LivingEntity> foes(Cast c, Vec3 at, double r) {
        return c.level().getEntitiesOfClass(LivingEntity.class, box(at, r), e -> e.isAlive() && !e.isSpectator()
                && !ally(c.p(), e) && !Powers.protectedPlayer(c.p(), e)
                && (e instanceof Enemy || e instanceof Player || e instanceof Mob m && m.getTarget() == c.p()));
    }

    static List<Mob> mobs(Cast c, Vec3 at, double r) {
        return c.level().getEntitiesOfClass(Mob.class, box(at, r),
                m -> m.isAlive() && !ally(c.p(), m) && !Powers.boss(m));
    }

    static List<LivingEntity> friends(Cast c, double r) {
        return c.level().getEntitiesOfClass(LivingEntity.class, box(c.p().position(), r),
                e -> e.isAlive() && (e instanceof Player || ally(c.p(), e)));
    }

    static Vec3 away(Cast c, LivingEntity t) {
        return t.position().subtract(c.p().position()).multiply(1, 0, 1).normalize();
    }

    static Vec3 scatter(Cast c, Vec3 around, double r) {
        double a = c.p().getRandom().nextDouble() * Math.PI * 2, d = Math.sqrt(c.p().getRandom().nextDouble()) * r;
        int x = (int) Math.floor(around.x + Math.cos(a) * d), z = (int) Math.floor(around.z + Math.sin(a) * d);
        int y = c.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (Math.abs(y - around.y) > 16) y = (int) around.y;
        return new Vec3(x + 0.5, y, z + 0.5);
    }

    // ---------- ataques ----------
    static void hurt(Cast c, LivingEntity t, float amount) {
        if (!t.isAlive()) return;
        t.invulnerableTime = 0;
        t.hurt(c.level().damageSources().indirectMagic(c.p(), c.p()), Powers.boss(t) ? Math.min(amount, 30) : amount);
    }

    static void push(Entity t, Vec3 motion) {
        if (Powers.boss(t)) return;
        t.setDeltaMovement(t.getDeltaMovement().scale(0.4).add(motion));
        t.hurtMarked = true;
        t.fallDistance = 0;
    }

    static void explode(Cast c, Vec3 at, float power, float damage) {
        c.level().sendParticles(Powers.RED, at.x, at.y, at.z, 80, power * 0.4, power * 0.3, power * 0.4, 0);
        c.level().sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 3, 0.6, 0.4, 0.6, 0);
        c.level().playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F,
                1.2F);
        // o dano e nosso: nao quebra blocos
        for (LivingEntity t : foes(c, at, power + 1)) {
            if (t.position().distanceTo(at) <= power + 1.5) {
                hurt(c, t, damage);
                push(t, t.position().subtract(at).normalize().scale(0.8).add(0, 0.4, 0));
            }
        }
    }

    /** Avisa quem esta vendo para desenhar um golpe neste ponto. */
    static void impact(Cast c, String id, Vec3 at) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(c.p(), new Net.Fx(27,
                c.p().getId(), at.toVector3f(), at.toVector3f(), Spells.indexOf(id)));
    }

    static void strike(Cast c, Vec3 at, float damage) {
        impact(c, "chuva_lancas", at);
        c.level().playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1F, 0.6F);
        foes(c, at, 2.5).forEach(t -> hurt(c, t, damage));
    }

    static void lightning(Cast c, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(c.level());
        if (bolt == null) return;
        bolt.moveTo(at);
        bolt.setVisualOnly(true);
        c.level().addFreshEntity(bolt);
        foes(c, at, 3).forEach(t -> {
            hurt(c, t, 18);
            t.igniteForSeconds(4);
        });
    }

    static void dust(Cast c, LivingEntity t) {
        if (Powers.boss(t) || t instanceof Player) {
            hurt(c, t, 24);
            return;
        }
        hurt(c, t, 1000);
        if (t.isDeadOrDying()) Dust.start(t);
    }

    static void vanish(Cast c, Mob mob) {
        c.level().sendParticles(Powers.RED, mob.getX(), mob.getY() + 1, mob.getZ(), 30, 0.3, 0.6, 0.3, 0);
        mob.discard();
    }

    static void reflect(Cast c, double r) {
        for (Projectile shot : c.level().getEntitiesOfClass(Projectile.class, box(c.p().position(), r),
                s -> s.getOwner() != c.p() && s.getDeltaMovement().lengthSqr() > 0.04)) {
            shot.setDeltaMovement(shot.getDeltaMovement().scale(-1.1));
            shot.setOwner(c.p());
            shot.hurtMarked = true;
            c.level().sendParticles(Powers.RED, shot.getX(), shot.getY(), shot.getZ(), 10, 0.2, 0.2, 0.2, 0);
        }
    }

    // ---------- efeitos em seres ----------
    static void buff(LivingEntity t, Holder<MobEffect> effect, int seconds, int level) {
        t.addEffect(new MobEffectInstance(effect, seconds * 20, level));
    }

    static void cleanse(LivingEntity t) {
        for (var effect : new ArrayList<>(t.getActiveEffects())) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) t.removeEffect(effect.getEffect());
        }
        t.clearFire();
        t.setTicksFrozen(0);
    }

    static void freeze(Cast c, LivingEntity t, int ticks) {
        if (t instanceof Mob mob) {
            if (mob.getPersistentData().getBoolean("caosParado")) return;
            boolean before = mob.isNoAi();
            mob.getPersistentData().putBoolean("caosParado", true);
            mob.setTarget(null);
            mob.setNoAi(true);
            undo(c.level(), ticks, () -> {
                mob.getPersistentData().remove("caosParado");
                mob.setNoAi(before);
            });
        } else {
            t.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, ticks, 6));
        }
    }

    static void flee(Cast c, Mob mob) {
        Vec3 dir = mob.position().subtract(c.p().position()).multiply(1, 0, 1).normalize();
        Vec3 to = mob.position().add(dir.scale(10));
        mob.setTarget(null);
        mob.getNavigation().moveTo(to.x, to.y, to.z, 1.4);
    }

    static void brawl(List<Mob> mobs) {
        for (Mob mob : mobs) {
            Mob other = mobs.get(mob.getRandom().nextInt(mobs.size()));
            if (other != mob) mob.setTarget(other);
        }
    }

    /** Luta contra os inimigos do jogador por um tempo. */
    private static void command(Cast c, Mob mob, int ticks) {
        mob.getPersistentData().putString("caosAliado", c.p().getUUID().toString());
        schedule(c.level(), 0, 20, ticks, false, () -> {
            if (!mob.isAlive() || !mob.getPersistentData().contains("caosAliado")) return;
            LivingEntity now = mob.getTarget();
            if (now != null && now.isAlive() && now != c.p()) return;
            foes(c, mob.position(), 16).stream().filter(t -> t != mob && !(t instanceof Player)).findFirst()
                    .ifPresentOrElse(mob::setTarget, () -> {
                        mob.setTarget(null);
                        if (mob.distanceTo(c.p()) > 8) mob.getNavigation().moveTo(c.p(), 1.2);
                    });
        });
    }

    static void enthrall(Cast c, LivingEntity t, int ticks) {
        if (!(t instanceof Mob mob)) return;
        mob.setTarget(null);
        command(c, mob, ticks);
        undo(c.level(), ticks, () -> mob.getPersistentData().remove("caosAliado"));
    }

    static List<Mob> summon(Cast c, EntityType<? extends Mob> type, int count, int ticks) {
        return spawn(c, type, c.p().position(), count, ticks);
    }

    private static List<Mob> spawn(Cast c, EntityType<? extends Mob> type, Vec3 around, int count, int ticks) {
        List<Mob> made = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Mob mob = type.create(c.level());
            if (mob == null) continue;
            double a = i * Math.PI * 2 / count;
            Vec3 at = around.add(Math.cos(a) * 2, 0.2, Math.sin(a) * 2);
            mob.moveTo(at.x, at.y, at.z, c.p().getYRot(), 0);
            mob.finalizeSpawn(c.level(), c.level().getCurrentDifficultyAt(mob.blockPosition()),
                    MobSpawnType.MOB_SUMMONED, null);
            mob.getPersistentData().putBoolean("caosTemporario", true);
            if (mob instanceof Wolf wolf) wolf.tame(c.p());
            if (mob instanceof IronGolem golem) golem.setPlayerCreated(true);
            // nao queimam ao sol
            mob.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, ticks, 0));
            c.level().addFreshEntity(mob);
            command(c, mob, ticks);
            c.level().sendParticles(Powers.RED, at.x, at.y + 0.5, at.z, 40, 0.4, 0.6, 0.4, 0);
            undo(c.level(), ticks, () -> {
                c.level().sendParticles(Powers.RED, mob.getX(), mob.getY() + 0.5, mob.getZ(), 30, 0.3, 0.5, 0.3, 0);
                mob.discard();
            });
            made.add(mob);
        }
        return made;
    }

    static void named(List<Mob> mobs, String name) {
        mobs.forEach(m -> {
            m.setCustomName(Component.literal(name));
            m.setCustomNameVisible(true);
        });
    }

    static void swarm(Cast c, LivingEntity t, EntityType<? extends Mob> type, int count, int ticks) {
        spawn(c, type, t.position(), count, ticks).forEach(m -> m.setTarget(t));
    }

    /** O alvo vira outro bicho e depois volta a ser o que era. */
    static void polymorph(Cast c, LivingEntity t, EntityType<? extends Mob> type, int ticks) {
        if (!(t instanceof Mob mob) || mob.getPersistentData().getBoolean("caosMudado")) {
            c.p().displayClientMessage(Component.literal("Este alvo não pode ser transformado."), true);
            return;
        }
        mob.stopRiding();
        mob.ejectPassengers();
        CompoundTag stored = new CompoundTag();
        Mob animal = type.create(c.level());
        if (animal == null || !mob.saveAsPassenger(stored)) return;
        animal.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), 0);
        animal.getPersistentData().putBoolean("caosMudado", true);
        animal.setPersistenceRequired();
        mob.discard();
        c.level().addFreshEntity(animal);
        c.level().sendParticles(Powers.RED, animal.getX(), animal.getY() + 0.5, animal.getZ(), 60, 0.4, 0.6, 0.4, 0);
        revert(c.level(), animal, stored, ticks);
    }

    private static void revert(ServerLevel level, Mob animal, CompoundTag stored, int ticks) {
        undo(level, ticks, () -> {
            if (animal.isDeadOrDying()) return;
            Entity now = level.getEntity(animal.getUUID());
            if (now == null) { // esta longe, fora do mundo carregado: tenta depois
                revert(level, animal, stored, 100);
                return;
            }
            EntityType.create(stored, level).ifPresent(old -> {
                old.moveTo(now.getX(), now.getY(), now.getZ(), now.getYRot(), 0);
                now.discard();
                level.addFreshEntity(old);
                level.sendParticles(Powers.RED, old.getX(), old.getY() + 0.5, old.getZ(), 60, 0.4, 0.6, 0.4, 0);
            });
        });
    }

    private static int modifiers;

    static void attribute(Cast c, LivingEntity t, Holder<Attribute> attribute, double amount, int ticks) {
        AttributeInstance instance = t.getAttribute(attribute);
        if (instance == null) return;
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "feitico_" + modifiers++);
        boolean flat = amount > 1.4 && !attribute.equals(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
        instance.addTransientModifier(new AttributeModifier(id, amount, flat
                ? AttributeModifier.Operation.ADD_VALUE : AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        undo(c.level(), ticks, () -> instance.removeModifier(id));
    }

    // ---------- movimento ----------
    static void blink(Cast c, Vec3 at) {
        ServerPlayer p = c.p();
        BlockPos pos = BlockPos.containing(at);
        for (int up = 0; up < 6; up++) {
            Vec3 to = new Vec3(at.x, pos.getY() + up + 0.05, at.z);
            if (c.level().noCollision(p, p.getBoundingBox().move(to.subtract(p.position())))) {
                c.level().sendParticles(Powers.RED, p.getX(), p.getY() + 1, p.getZ(), 40, 0.3, 0.6, 0.3, 0);
                p.teleportTo(to.x, to.y, to.z);
                p.fallDistance = 0;
                c.level().playSound(null, to.x, to.y, to.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1F, 0.8F);
                return;
            }
        }
    }

    static void swap(Cast c, LivingEntity t) {
        Vec3 mine = c.p().position(), theirs = t.position();
        c.p().teleportTo(theirs.x, theirs.y, theirs.z);
        t.teleportTo(mine.x, mine.y, mine.z);
        c.level().playSound(null, theirs.x, theirs.y, theirs.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS,
                1F, 0.8F);
    }

    static void mark(Cast c) {
        ServerPlayer p = c.p();
        CompoundTag tag = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag mark = new CompoundTag();
        mark.putString("mundo", c.level().dimension().location().toString());
        mark.putDouble("x", p.getX());
        mark.putDouble("y", p.getY());
        mark.putDouble("z", p.getZ());
        tag.put("caosMarca", mark);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, tag);
        p.displayClientMessage(Component.literal("Lugar marcado."), true);
    }

    static void recall(Cast c) {
        ServerPlayer p = c.p();
        CompoundTag mark = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound("caosMarca");
        ServerLevel to = mark.isEmpty() ? null : p.server.getLevel(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION, ResourceLocation.parse(mark.getString("mundo"))));
        if (to == null) {
            p.displayClientMessage(Component.literal("Nenhum lugar marcado."), true);
            return;
        }
        p.teleportTo(to, mark.getDouble("x"), mark.getDouble("y"), mark.getDouble("z"), p.getYRot(), p.getXRot());
        p.fallDistance = 0;
    }

    static void home(Cast c) {
        ServerPlayer p = c.p();
        p.changeDimension(p.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING));
        p.fallDistance = 0;
    }

    // ---------- mundo ----------
    static void weather(Cast c, boolean storm) {
        ServerLevel overworld = c.p().server.overworld();
        if (storm) overworld.setWeatherParameters(0, 6000, true, true);
        else overworld.setWeatherParameters(12000, 0, false, false);
    }

    static void time(Cast c, long hour) {
        ServerLevel overworld = c.p().server.overworld();
        long day = overworld.getDayTime() / 24000;
        overworld.setDayTime((day + 1) * 24000 + hour);
    }

    private static boolean editable(Cast c, BlockPos pos) {
        return c.level().mayInteract(c.p(), pos) && !c.level().isOutsideBuildHeight(pos);
    }

    static void grow(Cast c, int r) {
        BlockPos center = c.p().blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -3, -r), center.offset(r, 3, r))) {
            BlockState state = c.level().getBlockState(pos);
            if (state.getBlock() instanceof BonemealableBlock plant && !state.is(Blocks.GRASS_BLOCK)) {
                for (int i = 0; i < 3 && state.getBlock() == plant
                        && plant.isValidBonemealTarget(c.level(), pos, state); i++) {
                    plant.performBonemeal(c.level(), c.level().random, pos.immutable(), state);
                    state = c.level().getBlockState(pos);
                }
                c.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6,
                        pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0);
            }
        }
    }

    static void flowers(Cast c, Vec3 at, int r) {
        Block[] kinds = {Blocks.POPPY, Blocks.DANDELION, Blocks.ALLIUM, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY,
                Blocks.RED_TULIP};
        for (int i = 0; i < 60; i++) {
            BlockPos pos = BlockPos.containing(scatter(c, at, r));
            BlockState flower = kinds[c.p().getRandom().nextInt(kinds.length)].defaultBlockState();
            if (editable(c, pos) && c.level().getBlockState(pos).isAir() && flower.canSurvive(c.level(), pos)) {
                c.level().setBlockAndUpdate(pos, flower);
            }
        }
    }

    static void extinguish(Cast c, int r) {
        BlockPos center = c.p().blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -5, -r), center.offset(r, 5, r))) {
            if (c.level().getBlockState(pos).is(net.minecraft.tags.BlockTags.FIRE)) c.level().removeBlock(pos, false);
        }
        friends(c, r).forEach(Entity::clearFire);
    }

    /** Bloco temporario: so ocupa o ar (ou agua rasa) e some depois. */
    static void place(Cast c, BlockPos at, Block block, int ticks) {
        BlockPos pos = at.immutable();
        BlockState before = c.level().getBlockState(pos);
        if (!editable(c, pos) || !(before.isAir() || before.canBeReplaced()) || before.hasBlockEntity()) return;
        c.level().setBlockAndUpdate(pos, block.defaultBlockState());
        ServerLevel level = c.level();
        undo(level, ticks, () -> {
            if (level.getBlockState(pos).is(block)) level.setBlockAndUpdate(pos, before);
        });
    }

    static void shellBlocks(Cast c, BlockPos center, int r, Block block, int ticks, boolean round) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, 0, -r), center.offset(r, r, r))) {
            int dx = pos.getX() - center.getX(), dy = pos.getY() - center.getY(), dz = pos.getZ() - center.getZ();
            boolean shell = round ? Math.abs(Math.sqrt(dx * dx + dy * dy + dz * dz) - r) < 0.55
                    : Math.abs(dx) == r || Math.abs(dz) == r || dy == r;
            if (shell) place(c, pos, block, ticks);
        }
    }

    static void bridge(Cast c, int length, int ticks) {
        Vec3 dir = c.p().getLookAngle().multiply(1, 0, 1).normalize(), side = new Vec3(-dir.z, 0, dir.x);
        for (double d = 0; d < length; d += 0.5) {
            for (int w = -1; w <= 1; w++) {
                place(c, BlockPos.containing(c.p().position().add(dir.scale(d)).add(side.scale(w)).add(0, -0.5, 0)),
                        Blocks.RED_STAINED_GLASS, ticks);
            }
        }
    }

    static void wall(Cast c, Vec3 at, int width, int height, int ticks) {
        Vec3 dir = c.p().getLookAngle().multiply(1, 0, 1).normalize(), side = new Vec3(-dir.z, 0, dir.x);
        for (double w = -width / 2.0; w <= width / 2.0; w += 0.5) {
            for (int y = 0; y < height; y++) {
                place(c, BlockPos.containing(at.add(side.scale(w)).add(0, y + 0.1, 0)), Blocks.CRIMSON_HYPHAE, ticks);
            }
        }
    }

    static void stairs(Cast c, int length, int ticks) {
        Vec3 dir = c.p().getLookAngle().multiply(1, 0, 1).normalize(), side = new Vec3(-dir.z, 0, dir.x);
        for (int i = 1; i <= length; i++) {
            for (int w = -1; w <= 1; w++) {
                place(c, BlockPos.containing(c.p().position().add(dir.scale(i)).add(side.scale(w)).add(0, i - 0.9, 0)),
                        Blocks.RED_STAINED_GLASS, ticks);
            }
        }
    }

    static void lights(Cast c, int r, int ticks) {
        BlockPos center = c.p().blockPosition().above(2);
        for (int x = -r; x <= r; x += 6) {
            for (int z = -r; z <= r; z += 6) {
                place(c, center.offset(x, 0, z), Blocks.LIGHT, ticks);
                c.level().sendParticles(Powers.RED, center.getX() + x + 0.5, center.getY() + 0.5,
                        center.getZ() + z + 0.5, 12, 0.2, 0.2, 0.2, 0);
            }
        }
    }

    static void dig(Cast c, Vec3 at, int r, boolean drops) {
        BlockPos center = BlockPos.containing(at);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            BlockState state = c.level().getBlockState(pos);
            float hardness = state.getDestroySpeed(c.level(), pos);
            // poupa rocha matriz, obsidiana, baus e outras coisas com conteudo
            if (pos.distSqr(center) > r * r + 1 || state.isAir() || state.hasBlockEntity() || hardness < 0
                    || hardness > 20 || !editable(c, pos)) continue;
            if (drops) c.level().destroyBlock(pos.immutable(), true, c.p());
            else c.level().removeBlock(pos.immutable(), false);
        }
        c.level().sendParticles(Powers.RED, at.x, at.y, at.z, 90, r * 0.6, r * 0.6, r * 0.6, 0);
    }

    static void smelt(Cast c) {
        var inventory = c.p().getInventory();
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack stack = inventory.items.get(i);
            if (!(stack.is(net.neoforged.neoforge.common.Tags.Items.ORES) || stack.is(Items.RAW_IRON)
                    || stack.is(Items.RAW_GOLD) || stack.is(Items.RAW_COPPER))) continue;
            SingleRecipeInput input = new SingleRecipeInput(stack);
            var recipe = c.level().getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, c.level());
            if (recipe.isEmpty()) continue;
            ItemStack result = recipe.get().value().assemble(input, c.level().registryAccess());
            result.setCount(result.getCount() * stack.getCount());
            inventory.items.set(i, ItemStack.EMPTY);
            while (!result.isEmpty()) {
                ItemStack part = result.split(result.getMaxStackSize());
                if (!inventory.add(part)) c.p().drop(part, false);
            }
        }
    }

    static void repair(Cast c) {
        ItemStack held = c.p().getItemBySlot(EquipmentSlot.MAINHAND);
        if (held.isDamageableItem()) held.setDamageValue(0);
        else c.p().displayClientMessage(Component.literal("Segure algo danificado."), true);
    }

    static void magnet(Cast c, int r) {
        c.level().getEntitiesOfClass(ItemEntity.class, box(c.p().position(), r)).forEach(item -> {
            item.setNoPickUpDelay();
            item.teleportTo(c.p().getX(), c.p().getY() + 0.3, c.p().getZ());
        });
    }

    static void stopTime(Cast c, int r, int ticks) {
        mobs(c, c.p().position(), r).forEach(m -> freeze(c, m, ticks));
        Map<Projectile, Vec3> held = new HashMap<>();
        repeat(c, ticks, 1, () -> c.level().getEntitiesOfClass(Projectile.class, box(c.p().position(), r))
                .forEach(shot -> {
                    held.putIfAbsent(shot, shot.getDeltaMovement());
                    shot.setNoGravity(true);
                    shot.setDeltaMovement(Vec3.ZERO);
                    shot.hurtMarked = true;
                }));
        undo(c.level(), ticks + 1, () -> {
            for (Iterator<Map.Entry<Projectile, Vec3>> it = held.entrySet().iterator(); it.hasNext(); ) {
                var entry = it.next();
                entry.getKey().setNoGravity(false);
                entry.getKey().setDeltaMovement(entry.getValue());
                entry.getKey().hurtMarked = true;
            }
        });
        c.level().playSound(null, c.p().blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 2F, 0.5F);
    }

    static void sacrifice(Cast c) {
        ServerPlayer p = c.p();
        if (p.getHealth() <= 8) {
            p.displayClientMessage(Component.literal("Você está fraca demais para o pacto."), true);
            return;
        }
        p.setHealth(p.getHealth() - 8);
        ChaosData d = p.getData(CaosMod.DATA);
        d.energy = d.maxEnergy();
        Net.sync(p);
        c.level().sendParticles(Powers.RED, p.getX(), p.getY() + 1, p.getZ(), 60, 0.4, 0.8, 0.4, 0);
    }
}
