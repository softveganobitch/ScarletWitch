package dev.caos.caosmod.client;

import dev.caos.caosmod.CaosMod;
import dev.caos.caosmod.Net;
import dev.caos.caosmod.Reality;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/** Hora e clima que valem so para quem esta dentro do Hex. So mudam o visual do cliente. */
@EventBusSubscriber(modid = CaosMod.ID, value = Dist.CLIENT)
public class HexSky {
    private static boolean rainChanged;
    private static float rainBefore;

    static boolean inside(Minecraft mc) {
        Net.HexInfo h = Net.hex;
        if (!h.on() || mc.player == null) return false;
        return Math.hypot(mc.player.getX() - h.x(), mc.player.getZ() - h.z()) <= Reality.HALF;
    }

    @SubscribeEvent
    static void frame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            rainChanged = false;
            return;
        }
        boolean in = inside(mc);
        // o servidor reenvia a hora real a cada segundo, por isso repetimos a cada quadro
        if (in && Net.hex.time() >= 0) mc.level.setDayTime(-Math.max(1, Net.hex.time())); // negativo = hora parada
        if (in && Net.hex.weather() > 0) {
            if (!rainChanged) {
                rainBefore = mc.level.getRainLevel(1F);
                rainChanged = true;
            }
            mc.level.setRainLevel(Net.hex.weather() == 2 ? 1F : 0F);
        } else if (rainChanged) {
            mc.level.setRainLevel(rainBefore);
            rainChanged = false;
        }
    }
}
