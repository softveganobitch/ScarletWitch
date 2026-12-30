package dev.caos.caosmod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Nivel 4: 7 desintegracao, 8 runas, 9 Hex. */
public class Zones {
    private static final Map<UUID, Long> DISINTEGRATE = new HashMap<>();

    static void use(ServerPlayer p, ChaosData d) {
        if (d.power == 7) {
            disintegrate(p, d, p.serverLevel().getGameTime());
        } else if (d.power == 8) {
            if (p.isShiftKeyDown()) {
                Reality.clearRunes(p);
            } else if (p.pick(48, 1F, false) instanceof BlockHitResult hit
                    && hit.getType() == HitResult.Type.BLOCK && Powers.spend(p, d, 15)) {
                Reality.addRune(p, hit.getLocation());
            }
        } else {
            boolean has = Reality.get(p.server).hexes.containsKey(p.getUUID());
            if (p.isShiftKeyDown()) {
                Reality.endHex(p);
            } else if (has) {
                p.displayClientMessage(Component.translatable("caosmod.hex_ativo"), true);
            } else if (d.energy < 120) {
                Powers.spend(p, d, 120); // so avisa que falta energia
            } else if (Reality.createHex(p)) {
                Powers.spend(p, d, 120);
                p.displayClientMessage(Component.translatable("caosmod.hex_criado"), false);
                Powers.birth(p);
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayersInDimension(p.serverLevel(),
                        new Net.Fx(5, p.getId(), p.position().toVector3f(), new org.joml.Vector3f(), 0F));
            } else {
                p.displayClientMessage(Component.translatable("caosmod.hex_falhou"), false);
            }
        }
    }

    private static void disintegrate(ServerPlayer p, ChaosData d, long now) {
        if (now < DISINTEGRATE.getOrDefault(p.getUUID(), 0L)) return;
        ServerLevel level = p.serverLevel();
        EntityHitResult hit = Powers.aimEntity(p);
        Vec3 at;
        if (hit != null && hit.getEntity() instanceof LivingEntity target) {
            if (Powers.protectedPlayer(p, target) || !Powers.spend(p, d, 60)) return;
            at = target.getBoundingBox().getCenter();
            if (target.hurt(level.damageSources().indirectMagic(p, p),
                    target.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES) ? 16F : 1000F)) {
                Progression.addXp(p, 15);
                if (target.isDeadOrDying()) Dust.start(target);
            }
        } else if (p.pick(24, 1F, false) instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = block.getBlockPos();
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness < 0 || hardness > 50 || state.hasBlockEntity() || !p.mayBuild()
                    || !level.mayInteract(p, pos) || !Powers.spend(p, d, 30)) return;
            at = Vec3.atCenterOf(pos);
            level.destroyBlock(pos, false, p);
        } else {
            return;
        }
        DISINTEGRATE.put(p.getUUID(), now + 60);
        level.sendParticles(Powers.RED, at.x, at.y, at.z, 15, 0.3, 0.4, 0.3, 0);
    }
}
