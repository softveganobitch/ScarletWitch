package dev.caos.caosmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.FxState;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Metamorfose e corpo deitado no voo rapido. */
@EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT)
public class Forms {
    private static final Map<Integer, LivingEntity> BODIES = new HashMap<>();
    private static final Map<Integer, CompoundTag> BODY_LOOKS = new HashMap<>();
    private static boolean rotated;
    private static final int SPIN_TICKS = 16;
    /** rolamento no voo: {anterior, atual} em graus, e ticks do giro de arrancada */
    private static final Map<Integer, float[]> ROLL = new HashMap<>();
    /** inclinacao do corpo no voo: {anterior, atual}, em graus */
    private static final Map<Integer, float[]> TILT = new HashMap<>();

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            BODIES.clear();
            BODY_LOOKS.clear();
            TILT.clear();
            ROLL.clear();
            FxState.SHAPES.clear();
            FxState.CHANGES.clear();
            return;
        }
        FxState.CASTERS.forEach((id, c) -> {
            if (mc.level.getEntity(id) instanceof Player p) {
                double speed = Math.hypot(Math.hypot(p.getX() - p.xo, p.getY() - p.yo), p.getZ() - p.zo);
                c.flying = c.pose == FxState.FLOAT && speed > (c.flying ? 0.35 : 0.45);
            }
        });
        mc.level.players().forEach(p -> {
            var c = FxState.CASTERS.get(p.getId());
            float target = c != null && c.flying ? Math.max(20, 90 + p.getXRot()) : 0;
            float[] t = TILT.computeIfAbsent(p.getId(), id -> new float[2]);
            t[0] = t[1];
            t[1] += (target - t[1]) * 0.18F;
            boolean flying = c != null && c.flying;
            float[] r = ROLL.computeIfAbsent(p.getId(), id -> new float[] {0, 0, 0, 0});
            if (flying && r[3] == 0) r[2] = SPIN_TICKS; // acabou de arrancar
            r[3] = flying ? 30 : Math.max(0, r[3] - 1); // nao repete o giro numa pausa curta
            if (r[2] > 0) r[2]--;
            float bank = flying ? Mth.clamp(Mth.wrapDegrees(p.getYRot() - p.yRotO) * 6F, -50, 50) : 0;
            r[0] = r[1];
            r[1] += (bank - r[1]) * 0.15F;
        });
        FxState.CHANGES.forEach((id, change) -> { // a forma troca no meio do redemoinho
            if (++change.age == 10) {
                if (change.look.isEmpty()) FxState.SHAPES.remove(id);
                else FxState.SHAPES.put(id, change.look);
            }
            if (change.age > 24) FxState.CHANGES.remove(id);
        });
        BODIES.keySet().removeIf(id -> !FxState.SHAPES.containsKey(id));
        FxState.SHAPES.forEach((id, look) -> {
            if (!look.contains("tipo") || !(mc.level.getEntity(id) instanceof Player p)) {
                BODIES.remove(id);
                return;
            }
            LivingEntity body = BODIES.get(id);
            if (body == null || !look.equals(BODY_LOOKS.get(id)) || body.level() != mc.level) {
                body = create(mc, look);
                if (body == null) return;
                BODIES.put(id, body);
                BODY_LOOKS.put(id, look);
            }
            body.tickCount++;
            float speed = (float) Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
            body.walkAnimation.update(Math.min(speed * 4F, 1F), 0.4F);
        });
    }

    private static LivingEntity create(Minecraft mc, CompoundTag look) {
        var type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(look.getString("tipo")));
        Entity made = type.create(mc.level);
        if (!(made instanceof LivingEntity living)) return null;
        try {
            living.load(look.getCompound("dados").copy());
        } catch (RuntimeException ignored) { // dados estranhos: fica a aparencia padrao
        }
        return living;
    }

    /** Disfarcado de outro jogador, o nome em cima da cabeca tambem muda. */
    @SubscribeEvent
    static void name(RenderNameTagEvent e) {
        CompoundTag look = FxState.SHAPES.get(e.getEntity().getId());
        if (look != null && look.contains("skin") && e.getEntity() instanceof Player) {
            e.setContent(Component.literal(look.getString("nome")));
        }
    }

    @SubscribeEvent
    static void before(RenderPlayerEvent.Pre e) {
        Player p = e.getEntity();
        PoseStack pose = e.getPoseStack();
        float pt = e.getPartialTick();
        rotated = false;
        LivingEntity body = BODIES.get(p.getId());
        if (body != null) {
            body.setPos(p.getX(), p.getY(), p.getZ());
            body.yRotO = body.yBodyRotO = p.yBodyRotO;
            body.setYRot(p.yBodyRot);
            body.yBodyRot = p.yBodyRot;
            body.yHeadRotO = p.yHeadRotO;
            body.yHeadRot = p.yHeadRot;
            body.xRotO = p.xRotO;
            body.setXRot(p.getXRot());
            Minecraft.getInstance().getEntityRenderDispatcher().render(body, 0, 0, 0, p.getViewYRot(pt), pt,
                    pose, e.getMultiBufferSource(), e.getPackedLight());
            e.setCanceled(true);
            return;
        }
        float[] t = TILT.get(p.getId());
        float tilt = t == null ? 0 : t[0] + (t[1] - t[0]) * pt;
        if (tilt > 0.5F) {
            float yaw = p.getViewYRot(pt);
            pose.pushPose();
            pose.translate(0, 0.9, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(tilt));
            float[] r = ROLL.get(p.getId());
            if (r != null) {
                float roll = r[0] + (r[1] - r[0]) * pt;
                if (r[2] > 0) { // parafuso: uma volta inteira, acelerando e freando
                    float k = Mth.clamp((SPIN_TICKS - r[2] - 1 + pt) / (SPIN_TICKS - 1F), 0, 1);
                    roll += 360F * k * k * (3 - 2 * k);
                }
                pose.mulPose(Axis.YP.rotationDegrees(roll));
            }
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.translate(0, -0.9, 0);
            rotated = true;
        }
    }

    @SubscribeEvent
    static void after(RenderPlayerEvent.Post e) {
        if (rotated) e.getPoseStack().popPose();
        rotated = false;
    }
}
