package dev.caos.caosmod.client.art;

import static dev.caos.caosmod.client.art.Art.anim;
import static dev.caos.caosmod.client.art.Brush.*;
import static dev.caos.caosmod.client.art.Shapes.*;

import dev.caos.caosmod.client.art.Art.Where;
import net.minecraft.world.phys.Vec3;

/** Capitulo 8: natureza. */
final class Nature {
    static void add() {
        anim("tempestade", 120).body("ceu")
                .snd("entity.lightning_bolt.thunder", 6, 3, 0.7).snd("entity.breeze.wind_burst", 0, 2, 0.5)
                .snd("weather.rain.above", 20, 3, 0.8).snd("entity.lightning_bolt.thunder", 50, 3, 0.9)
                .dust("splash", Where.FROM, 20, 120, 20, 6, 0).flash(0xC0D0FF, 90, 8, 5).shake(1.5, 8, 12)
                .solid(s -> {
                    double k = ease(s.k(0, 24));
                    for (int i = 0; i < 18; i++) {
                        Vec3 c = s.from.add(polar(i * 2.4 + s.time * 0.02, (1 + noise(i) * 7) * k))
                                .add(0, 9 + noise(i + 2), 0);
                        ball(c, (1.1 + noise(i + 5)) * k, i % 2 == 0 ? 0x30343E : 0x23262E, s.a(150));
                    }
                })
                .glow(s -> {
                    spiral(s.from, 9 * ease(s.k(0, 20)), 0.4, 3.5, 2.5, s.time * 0.4, 0.05, 0x90B0FF,
                            s.a(180 * (1 - s.k(40, 70))));
                    if (((int) s.age / 7) % 3 == 1) {
                        double seed = Math.floor(s.age / 7);
                        Vec3 a = s.from.add(polar(seed * 2, 3 + noise(seed) * 4)).add(0, 9, 0);
                        bolt(a, a.add(noise(seed + 1) * 3 - 1.5, -7, noise(seed + 2) * 3 - 1.5), 1.6, 0.07, 0xC8D8FF,
                                s.a(240), seed);
                    }
                });

        anim("ceu_limpo", 70).body("abrir")
                .snd("block.beacon.activate", 0, 2, 1.6).snd("entity.breeze.wind_burst", 4, 1.5, 1.4)
                .dust("end_rod", Where.ABOVE, 4, 40, 6, 5, 0.1).flash(0xE0F4FF, 100, 6, 20)
                .glow(s -> {
                    Vec3 c = s.from.add(0, 8, 0);
                    double k = ease(s.k(0, 30));
                    halo(c, 14 * k, 1.2, 0xC0E8FF, s.a(200 * (1 - k)));
                    halo(c, 10 * ease(s.k(6, 36)), 0.5, 0xFFFFFF, s.a(200 * (1 - s.k(6, 36))));
                    icon(SUN, c, s.face(c), Y, 1.6 * ease(s.k(6, 24)), 0.07, 0xFFF0A0, s.a(240));
                    for (int e = -1; e <= 1; e += 2) {
                        for (int i = 0; i < 9; i++) {
                            double q = s.k(i, i + 30);
                            Vec3 p = c.add(s.face(c).scale(e * (1.5 + q * 8))).add(0, -i * 0.35, 0);
                            wisp(p, p.add(s.face(c).scale(e * 2)), 0.25, 0.1, s.age * 0.3 + i, 0xD0ECFF,
                                    180 * Math.sin(q * Math.PI));
                        }
                    }
                });

        anim("noite", 90).body("sombrio")
                .snd("block.bell.use", 0, 2, 0.5).snd("entity.wolf.howl", 16, 1.5, 0.6).snd("ambient.cave", 30, 2, 0.8)
                .flash(0x04001C, 200, 6, 40).dust("portal", Where.FROM, 0, 60, 12, 6, 1)
                .glow(s -> {
                    Vec3 sky = s.from.add(0, 4, 0).add(s.flatLook().scale(5));
                    double rise = ease(s.k(0, 40));
                    Vec3 moon = sky.add(0, -3 + 5 * rise, 0);
                    icon(MOON, moon, s.face(moon), Y, 1.6, 0.08, 0xD0D8FF, s.a(240));
                    glow(moon, 0.8, 0x4040C0, s.a(130));
                    for (int i = 0; i < 40; i++) {
                        Vec3 d = dir(i, 80);
                        Vec3 p = s.from.add(d.x * 10, Math.abs(d.y) * 8 + 2, d.z * 10);
                        icon(STAR, p, s.face(p), Y, 0.1 + 0.07 * Math.sin(s.time * 0.3 + i), 0.014, 0xE0E0FF,
                                s.a(230 * s.k(i * 0.5, i * 0.5 + 8)));
                    }
                });

        anim("alvorada", 90).body("erguer")
                .snd("block.beacon.activate", 0, 2, 1).snd("block.note_block.chime", 8, 2, 0.8)
                .snd("block.note_block.chime", 14, 2, 1).snd("block.note_block.chime", 20, 2, 1.2)
                .snd("block.note_block.chime", 26, 2, 1.6).flash(0xFFC070, 150, 12, 36)
                .dust("wax_on", Where.FROM, 0, 60, 8, 5, 0.3)
                .glow(s -> {
                    Vec3 sky = s.from.add(s.flatLook().scale(6));
                    double rise = ease(s.k(0, 45));
                    Vec3 sun = sky.add(0, -1 + 6 * rise, 0);
                    icon(SUN, sun, s.face(sun), Y, 1.8, 0.09, 0xFFC040, s.a(245));
                    glow(sun, 1.1, 0xFF9020, s.a(170));
                    Vec3 r = s.face(sun);
                    for (int i = 0; i < 16; i++) {
                        double a = i * Math.PI / 8 + s.time * 0.02;
                        Vec3 d = r.scale(Math.cos(a)).add(0, Math.sin(a), 0);
                        taper(sun.add(d.scale(2)), sun.add(d.scale(2 + 5 * rise)), 0.14, 0.01, 0xFFD080, s.a(150));
                    }
                    halo(s.from.add(0, 0.1, 0), 9 * ease(s.k(10, 50)), 0.3, 0xFFB050, s.a(180 * (1 - s.k(10, 50))));
                });

        anim("florescer", 60).body("chao")
                .snd("item.bone_meal.use", 0, 2, 0.8).snd("block.azalea_leaves.place", 6, 2, 1)
                .snd("block.amethyst_block.chime", 10, 2, 1.2).dust("happy_villager", Where.FROM, 0, 30, 14, 8, 0)
                .dust("composter", Where.FROM, 4, 34, 10, 7, 0)
                .glow(s -> {
                    double k = ease(s.k(0, 26));
                    halo(s.from.add(0, 0.1, 0), 8 * k, 0.45, 0x60FF60, s.a(200 * (1 - k * 0.7)));
                    for (int i = 0; i < 30; i++) {
                        double r = 1 + noise(i) * 7, grow = ease(s.k(r * 2, r * 2 + 14));
                        Vec3 foot = s.from.add(polar(i * 2.39996, r));
                        Vec3 top = foot.add(0, 1.1 * grow, 0);
                        wisp(foot, top, 0.12, 0.04, i, 0x40C040, s.a(230));
                        leaf(foot.add(0, 0.5 * grow, 0), polar(i, 1), 0.3 * grow, 1.57, 0x60D050, s.a(230));
                    }
                });

        anim("jardim", 80).body("oferta")
                .snd("item.bone_meal.use", 0, 2, 1.3).snd("block.flowering_azalea.place", 4, 2, 1)
                .snd("entity.bee.pollinate", 14, 2, 1).dust("spore_blossom_air", Where.AT, 0, 60, 8, 5, 0)
                .dust("cherry_leaves", Where.ABOVE, 0, 50, 3, 5, 0)
                .glow(s -> {
                    int[] colors = {0xFF4060, 0xFFD030, 0xC060FF, 0x60A0FF, 0xFFFFFF, 0xFF80C0};
                    for (int i = 0; i < 18; i++) {
                        double r = noise(i) * 6, open = ease(s.k(r * 2, r * 2 + 16));
                        Vec3 c = s.at.add(polar(i * 2.39996, r)).add(0, 0.4 + open * (0.4 + noise(i + 1)), 0);
                        for (int p = 0; p < 5; p++) {
                            Vec3 d = polar(p * 1.2566 + s.time * 0.03 + i, 1);
                            leaf(c.add(d.scale(0.2 * open)), d.add(0, 0.5 * (1 - open), 0), 0.38 * open, 0, colors[i % 6],
                                    s.a(230));
                        }
                        glow(c, 0.08 * open, 0xFFE060, s.a(230));
                    }
                });

        anim("vinhas", 200).body("erguer")
                .snd("block.cave_vines.place", 0, 2, 0.6).snd("block.root_system.break", 4, 2, 0.7)
                .snd("block.vine.place", 10, 2, 0.6).dust("mycelium", Where.AT, 0, 30, 14, 4, 0)
                .solid(s -> {
                    double k = ease(s.k(0, 16));
                    for (int i = 0; i < 16; i++) {
                        Vec3 foot = s.at.add(polar(i * 2.39996, 1 + noise(i) * 4));
                        Vec3 last = foot;
                        for (int j = 1; j <= 8; j++) {
                            if (j / 8.0 > k) break;
                            Vec3 next = foot.add(polar(j * 0.9 + i, 0.45 * (j / 8.0))).add(0, j * 0.24, 0);
                            taper(last, next, 0.14 * (1 - (j - 1) / 9.0), 0.14 * (1 - j / 9.0), 0x2E4A1C, s.a(255));
                            if (j % 2 == 0) leaf(next, polar(i + j, 1), 0.3, 1, 0x4C8A2C, s.a(255));
                            if (j % 3 == 0) spike(next, next.add(polar(i * j, 0.22)), 0.04, 0x8A2A20, s.a(255));
                            last = next;
                        }
                    }
                })
                .glow(s -> cracks(s.at.add(0, 0.06, 0), 5, 10, 2, 0.1, 0x60C030, 220 * (1 - s.k(20, 60))));

        anim("nevasca", 130).body("empurrar")
                .snd("entity.breeze.wind_burst", 0, 2, 0.6).snd("block.powder_snow.break", 4, 2, 0.6)
                .snd("block.glass.break", 20, 1, 1.8).snd("entity.player.hurt_freeze", 50, 1, 0.8)
                .dust("snowflake", Where.AT, 0, 120, 30, 6, 0.1).dust("white_smoke", Where.AT, 0, 110, 4, 5, 0.01)
                .flash(0xC0E8FF, 70, 0, 20)
                .glow(s -> {
                    double k = ease(s.k(0, 14));
                    for (int i = 0; i < 6; i++) {
                        spiral(s.at, 1 + i * 0.7, 7 * k - i * 0.6, 6 * k - i * 0.6, 0.45, s.time * (0.25 + i * 0.03) + i,
                                0.06, 0xC0E8FF, s.a(180));
                    }
                    for (int i = 0; i < 10; i++) {
                        double a = i * 0.63 + s.time * 0.12;
                        Vec3 p = s.at.add(polar(a, 2 + noise(i) * 4)).add(0, 0.8 + noise(i + 2) * 2.5, 0);
                        for (int arm = 0; arm < 3; arm++) {
                            double b = arm * Math.PI / 3 + s.age * 0.1;
                            Vec3 d = s.face(p).scale(Math.cos(b) * 0.28).add(0, Math.sin(b) * 0.28, 0);
                            line(p.subtract(d), p.add(d), 0.016, 0xF0FAFF, s.a(230));
                        }
                    }
                })
                .solid(s -> {
                    for (int i = 0; i < 20; i++) {
                        Vec3 foot = s.at.add(polar(i * 2.39996, 1 + noise(i) * 5));
                        double up = ease(s.k(6 + i, 18 + i));
                        spike(foot, foot.add(noise(i + 4) * 0.5 - 0.25, (0.6 + noise(i + 1) * 1.2) * up, 0), 0.22 * up,
                                0x9CD4F0, s.a(190));
                    }
                });

        anim("apagar", 36).body("empurrar")
                .snd("block.fire.extinguish", 0, 2, 0.7).snd("block.fire.extinguish", 6, 2, 1.2)
                .dust("cloud", Where.FROM, 0, 10, 26, 5, 0.04).dust("splash", Where.FROM, 0, 12, 30, 6, 0)
                .glow(s -> {
                    for (int w = 0; w < 3; w++) {
                        double k = ease(s.k(w * 4, 24 + w * 4));
                        if (k <= 0 || k >= 1) continue;
                        double r = 12 * k;
                        for (int i = 0; i < 48; i++) {
                            double a = i * Math.PI / 24, b = (i + 1) * Math.PI / 24;
                            line(s.from.add(polar(a, r)).add(0, 0.5 + 0.35 * Math.sin(a * 8 + s.age), 0),
                                    s.from.add(polar(b, r)).add(0, 0.5 + 0.35 * Math.sin(b * 8 + s.age), 0), 0.12,
                                    0x40A0FF, 220 * (1 - k));
                        }
                    }
                });

        anim("respirar", 6000).body("abrir")
                .snd("item.bucket.fill", 0, 2, 0.8).snd("ambient.underwater.enter", 4, 2, 1)
                .snd("entity.dolphin.play", 14, 1.5, 1.2).dust("bubble_pop", Where.FROM, 0, 40, 10, 1, 0.05)
                .dust("splash", Where.FROM, 0, 10, 20, 0.8, 0)
                .glow(s -> {
                    double gone = 1 - s.k(40, 60);
                    for (int i = 0; i < 3; i++) {
                        spiral(s.from, 2.3 * ease(s.k(0, 20)), 0.9, 0.5, 1.4, s.time * 0.25 + i * 2.1, 0.06, 0x20C8D0,
                                s.a(220 * gone));
                    }
                    for (int i = 0; i < 16; i++) {
                        double q = (s.age * 0.02 + noise(i)) % 1;
                        Vec3 p = s.from.add(polar(i * 2.4, 0.5 + noise(i + 1))).add(0, q * 2.6, 0);
                        ring(p, s.face(p), Y, 0.04 + noise(i + 2) * 0.09, 0.014, 12, 0, 0xA0F0FF, 220 * gone);
                    }
                    halo(s.from.add(0, 0.08, 0), 1.2, 0.06, 0x30B0C0, s.a(90 * s.k(40, 60)));
                });
    }
}
