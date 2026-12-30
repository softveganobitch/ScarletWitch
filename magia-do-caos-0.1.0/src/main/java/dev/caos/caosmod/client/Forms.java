package dev.caos.caosmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.FxState;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Metamorfose e corpo deitado no voo rapido. */
@EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT)
public class Forms {
    private static final Map<Integer, LivingEntity> BODIES = new HashMap<>();
    private static boolean rotated;

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            BODIES.clear();
            FxState.FORMS.clear();
            return;
        }
        FxState.CASTERS.forEach((id, c) -> {
            if (mc.level.getEntity(id) instanceof Player p) {
                double speed = Math.hypot(Math.hypot(p.getX() - p.xo, p.getY() - p.yo), p.getZ() - p.zo);
                c.flying = c.pose == FxState.FLOAT && speed > 0.45;
            }
        });
        FxState.FORMS.forEach((id, type) -> {
            if (type < 0 || !(mc.level.getEntity(id) instanceof Player p)) {
                BODIES.remove(id);
                return;
            }
            var wanted = BuiltInRegistries.ENTITY_TYPE.byId(type);
            LivingEntity body = BODIES.get(id);
            if (body == null || body.getType() != wanted || body.level() != mc.level) {
                Entity made = wanted.create(mc.level);
                if (!(made instanceof LivingEntity living)) return;
                body = living;
                BODIES.put(id, body);
            }
            body.tickCount++;
            float speed = (float) Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
            body.walkAnimation.update(Math.min(speed * 4F, 1F), 0.4F);
        });
    }

    @SubscribeEvent
    static void before(RenderPlayerEvent.Pre e) {
        Player p = e.getEntity();
        PoseStack pose = e.getPoseStack();
        float pt = e.getPartialTick();
        rotated = false;
        LivingEntity body = BODIES.get(p.getId());
        if (body != null && FxState.FORMS.getOrDefault(p.getId(), -1) >= 0) {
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
        var c = FxState.CASTERS.get(p.getId());
        if (c != null && c.flying) {
            float yaw = p.getViewYRot(pt);
            pose.pushPose();
            pose.translate(0, 0.9, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(Math.max(20, 90 + p.getViewXRot(pt))));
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
