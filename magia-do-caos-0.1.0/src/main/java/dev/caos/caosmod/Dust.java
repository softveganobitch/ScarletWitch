package dev.caos.caosmod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/** A vitima vira po, de cima para baixo. */
public class Dust {
    private static final DustParticleOptions GREY = new DustParticleOptions(new Vector3f(0.35F, 0.31F, 0.29F), 1F);
    private static final int TICKS = 30;

    private static class Cloud {
        ServerLevel level;
        AABB box;
        int age;
    }

    private static final List<Cloud> CLOUDS = new ArrayList<>();

    static void start(LivingEntity victim) {
        Cloud c = new Cloud();
        c.level = (ServerLevel) victim.level();
        c.box = victim.getBoundingBox();
        CLOUDS.add(c);
        if (!(victim instanceof Player)) victim.setInvisible(true);
    }

    static void tick() {
        CLOUDS.removeIf(c -> {
            var random = c.level.random;
            double slice = c.box.getYsize() / TICKS;
            double top = c.box.maxY - slice * c.age;
            for (int i = 0; i < 14; i++) {
                double x = c.box.minX + random.nextDouble() * c.box.getXsize();
                double z = c.box.minZ + random.nextDouble() * c.box.getZsize();
                double y = top - random.nextDouble() * slice * 3;
                c.level.sendParticles(GREY, x, y, z, 1, 0.1, 0.05, 0.1, 0);
                c.level.sendParticles(i % 2 == 0 ? ParticleTypes.WHITE_ASH : ParticleTypes.SMOKE,
                        x, y, z, 0, 0.6, 0.35, 0.3, 0.12); // voando com o vento
            }
            return ++c.age >= TICKS;
        });
    }
}
