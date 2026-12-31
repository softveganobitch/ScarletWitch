package dev.caos.caosmod.client;

import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractModifier;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.FxState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Animacoes de voo, rajada, telecinese e Hex (Player Animation Library). */
public class Anims {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(CaosMod.ID, "poderes");

    /** Estado de um jogador: mistura suave com a pose normal e mira dos bracos. */
    private static class Blend extends AbstractModifier {
        String playing, wanted;
        int lock;
        float weight, lastWeight, target, partial;
        float aimRight, aimLeft, wantRight, wantLeft, pitch, yaw;

        @Override
        public void setupAnim(AnimationData state) {
            super.setupAnim(state);
            partial = state.getPartialTick();
        }

        @Override
        public PlayerAnimBone get3DTransform(PlayerAnimBone bone) {
            PlayerAnimBone before = new PlayerAnimBone(bone.getName());
            before.copyOtherBone(bone);
            PlayerAnimBone after = super.get3DTransform(bone);
            float aim = bone.getName().equals("right_arm") ? aimRight : bone.getName().equals("left_arm") ? aimLeft : 0;
            if (aim > 0) {
                after.rotX += pitch * aim;
                after.rotY += yaw * aim;
            }
            float w = Mth.lerp(partial, lastWeight, weight);
            return before.scale(1 - w).add(after.scale(w));
        }
    }

    @EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static class Setup {
        @SubscribeEvent
        static void setup(FMLClientSetupEvent e) {
            e.enqueueWork(() -> PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1500, player -> {
                var controller = new PlayerAnimationController(player, (c, state, setter) -> PlayState.STOP);
                controller.addModifierLast(new Blend());
                return controller;
            }));
        }
    }

    @EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT)
    public static class Tick {
        @SubscribeEvent
        static void tick(ClientTickEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.isPaused()) return;
            for (AbstractClientPlayer p : mc.level.players()) {
                if (PlayerAnimationAccess.getPlayerAnimationLayer(p, LAYER) instanceof PlayerAnimationController controller
                        && controller.getModifier(0) instanceof Blend blend) {
                    update(p, controller, blend);
                }
            }
        }
    }

    private static String wanted(AbstractClientPlayer p) {
        FxState.Caster c = FxState.CASTERS.get(p.getId());
        String gesture = SpellFx.gesture(p.getId());
        if (c == null) return gesture;
        if (c.pose == FxState.BIRTH) return "hex";
        if (c.pose == FxState.CHARGE) return "rajada_carga";
        if (c.flying) return "voo";
        if (gesture != null) return gesture;
        if (c.pose == FxState.HOLD) return "telecinese";
        if (c.pose == FxState.CAST) return "lancar";
        if (c.pose == FxState.FLOAT && !p.onGround()) return "pairar";
        return null;
    }

    private static void update(AbstractClientPlayer p, PlayerAnimationController controller, Blend b) {
        String want = wanted(p);
        boolean soft = want == null || want.equals("pairar") || want.equals("lancar");
        boolean flew = "voo".equals(b.wanted) || "decolagem".equals(b.wanted);
        if ("voo".equals(want)) {
            if (!flew) { // arrancada antes do voo
                want = "decolagem";
                b.lock = 12;
            } else if (b.lock > 0) {
                b.lock--;
                want = "decolagem";
            }
        } else if ("rajada_carga".equals(b.wanted) && soft) { // soltou a carga
            want = "rajada_disparo";
            b.lock = 13;
        } else if ((flew || "pairar".equals(b.wanted)) && p.onGround()
                && (want == null || want.equals("pairar"))) {
            want = "pouso";
            b.lock = 11;
        } else if ("lancar".equals(want) && !"lancar".equals(b.wanted) && b.lock == 0) {
            b.lock = 10;
        } else if (b.lock > 0) {
            b.lock--;
            if (soft) want = b.wanted;
            else b.lock = 0;
        }
        b.wanted = want;

        if (want == null) {
            b.target = 0;
        } else {
            b.target = 1;
            if (!want.equals(b.playing)) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CaosMod.ID, want);
                boolean ok;
                if (b.playing == null) {
                    ok = controller.triggerAnimation(id);
                } else {
                    int fade = want.equals("rajada_disparo") ? 2 : 8;
                    ok = controller.replaceAnimationWithFade(
                            AbstractFadeModifier.standardFadeIn(fade, EasingType.EASE_IN_OUT_SINE), id);
                }
                if (ok) b.playing = want;
            }
        }

        b.lastWeight = b.weight;
        b.weight = Mth.approach(b.weight, b.target, b.target > 0 ? 0.2F : 0.12F);
        if (b.weight == 0 && b.lastWeight == 0 && b.playing != null && b.target == 0) {
            controller.stopTriggeredAnimation();
            controller.stop();
            b.playing = null;
        }

        String now = b.wanted == null ? "" : b.wanted;
        b.wantRight = now.equals("telecinese") || now.equals("rajada_disparo") || now.equals("lancar") ? 1 : 0;
        b.wantLeft = now.equals("telecinese") ? 0.45F : 0;
        // na telecinese os bracos seguem o olhar devagar, como se o alvo pesasse
        float follow = now.equals("telecinese") ? 0.2F : 0.6F;
        b.aimRight += (b.wantRight - b.aimRight) * 0.35F;
        b.aimLeft += (b.wantLeft - b.aimLeft) * 0.35F;
        b.pitch += (p.getXRot() * Mth.DEG_TO_RAD - b.pitch) * follow;
        float headYaw = Mth.clamp(Mth.wrapDegrees(p.yHeadRot - p.yBodyRot), -60, 60);
        b.yaw += (headYaw * Mth.DEG_TO_RAD - b.yaw) * follow;
    }
}
