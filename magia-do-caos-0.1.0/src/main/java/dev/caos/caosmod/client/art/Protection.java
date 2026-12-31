package dev.caos.caosmod.client.art;

import static dev.caos.caosmod.client.art.Art.anim;
import static dev.caos.caosmod.client.art.Brush.*;
import static dev.caos.caosmod.client.art.Shapes.*;

import dev.caos.caosmod.client.art.Art.Where;
import net.minecraft.world.phys.Vec3;

/** Capitulo 2: protecao. */
final class Protection {
    static void add() {
        anim("pele_pedra", 600).body("cruzar")
                .snd("block.stone.place", 0, 2, 0.6).snd("block.deepslate.place", 6, 2, 0.7)
                .snd("block.anvil.land", 14, 0.4, 0.6).dust("ash", Where.MID, 0, 20, 12, 0.8, 0)
                .solid(s -> {
                    double k = ease(s.k(0, 16)), late = ease(s.k(30, 50));
                    for (int i = 0; i < 14; i++) {
                        double y = 0.2 + (i % 5) * 0.38, a = i * 2.39996 + s.time * 0.03 * late;
                        double r = 0.55 + 2 * (1 - k) + 0.35 * late;
                        cube(s.from.add(polar(a, r)).add(0, y * (late > 0 ? 1 : k), 0),
                                0.26 - 0.16 * late, a, i % 3 == 0 ? 0x6E625E : 0x8A7E78, s.a(255));
                    }
                })
                .glow(s -> {
                    halo(s.from.add(0, 0.07, 0), 1.3 * ease(s.k(0, 12)), 0.1, 0xC0A090, 200 * (1 - s.k(20, 40)));
                    cracks(s.from.add(0, 0.05, 0), 1.6, 8, 21, 0.1, 0xB07060, 220 * (1 - s.k(20, 40)));
                });

        anim("egide", 2400).body("cruzar")
                .snd("block.beacon.activate", 0, 1, 1.4).snd("item.armor.equip_netherite", 8, 2, 0.8)
                .glow(s -> {
                    double k = ease(s.k(0, 12)), late = ease(s.k(40, 60));
                    for (int i = 0; i < 6; i++) {
                        double a = i * Math.PI / 3 + s.time * 0.04;
                        Vec3 c = s.from.add(polar(a, 0.95)).add(0, 1.0 + 0.1 * Math.sin(s.time * 0.1 + i), 0);
                        Vec3 r = polar(a + Math.PI / 2, 1);
                        double size = (0.48 - 0.3 * late) * k;
                        ring(c, r, Y, size, 0.035, 6, Math.PI / 6, 0xFF2545, s.a(235 - 130 * late));
                        disc(c, r, Y, size, 6, 0xC01035, s.a(70 - 55 * late));
                        rune(i + 40, c, r, Y, size * 0.6, 0.014, 0xFFC0C8, s.a(220 - 120 * late));
                    }
                });

        anim("refletir", 300).body("escudo")
                .snd("block.amethyst_cluster.break", 0, 2, 0.6).snd("block.glass.place", 4, 2, 1.6)
                .dust("end_rod", Where.MID, 0, 12, 3, 1.2, 0.02)
                .glow(s -> {
                    double k = ease(s.k(0, 10));
                    for (int i = 0; i < 5; i++) {
                        double a = i * Math.PI * 2 / 5 + s.time * 0.09;
                        Vec3 c = s.from.add(polar(a, 1.7 * k)).add(0, 1.1 + Math.sin(s.time * 0.08 + i * 2) * 0.4, 0);
                        Vec3 r = polar(a + Math.PI / 2, 1);
                        Vec3 up = c.add(0, 0.55, 0), low = c.add(0, -0.55, 0);
                        Vec3 left = c.add(r.scale(0.3)), right = c.add(r.scale(-0.3));
                        quad(up, left, low, right, 0xFF90A8, s.a(75));
                        line(up, left, 0.022, 0xFFE0E8, s.a(240));
                        line(left, low, 0.022, 0xFF4060, s.a(240));
                        line(low, right, 0.022, 0xFFE0E8, s.a(240));
                        line(right, up, 0.022, 0xFF4060, s.a(240));
                        double g = (s.time * 0.08 + i * 0.3) % 1;
                        line(c.add(r.scale(-0.18)).add(0, -0.4 + g * 0.6, 0),
                                c.add(r.scale(0.18)).add(0, -0.15 + g * 0.6, 0), 0.012, 0xFFFFFF, s.a(200));
                    }
                });

        anim("gaiola", 300).body("abrir")
                .snd("block.amethyst_block.chime", 0, 2, 0.7).snd("block.beacon.activate", 2, 1, 1.8)
                .snd("block.glass.break", 298, 2, 0.8)
                .glow(s -> {
                    double k = ease(s.k(0, 14));
                    dome(s.origin, 3.1 * k, s.time * 0.01, 0.035, 0xFF3050, s.a(170));
                    halo(s.origin.add(0, 0.08, 0), 3.3 * k, 0.16, 0xFF2040, s.a(230));
                    for (int i = 0; i < 16; i++) {
                        double a = i * Math.PI / 8 + s.time * 0.03;
                        rune(i, s.origin.add(polar(a, 3.6 * k)).add(0, 0.4, 0), polar(a + Math.PI / 2, 1), Y, 0.3, 0.025,
                                0xFF8090, s.a(200));
                    }
                    Vec3 top = s.origin.add(0, 3.4 * k, 0);
                    icon(LOCK, top.add(0, 0.5, 0), s.face(top), Y, 0.4 * k, 0.03, 0xFFC0C8, s.a(220));
                });

        anim("repelir", 400).body("empurrar")
                .snd("entity.breeze.wind_burst", 0, 2, 0.8).snd("block.beacon.power_select", 0, 1, 0.6)
                .snd("block.beacon.deactivate", 396, 1, 1.2).dust("gust", Where.FROM, 0, 2, 4, 2, 0)
                .glow(s -> {
                    double k = ease(s.k(0, 10));
                    halo(s.from.add(0, 0.1, 0), 5 * k, 0.14, 0xFF2545, s.a(220));
                    for (int i = 0; i < 3; i++) {
                        double q = (s.time * 0.04 + i / 3.0) % 1;
                        halo(s.from.add(0, 0.15, 0), 5 * q * k, 0.1, 0xFF5070, s.a(190 * (1 - q)));
                    }
                    for (int i = 0; i < 10; i++) {
                        double a = i * Math.PI / 5 - s.time * 0.07;
                        Vec3 foot = s.from.add(polar(a, 5 * k));
                        wisp(foot, foot.add(polar(a, 0.5)).add(0, 1.6, 0), 0.25, 0.11, s.time * 0.5 + i, 0xE01038,
                                s.a(210));
                        icon(ARROW_UP, s.from.add(polar(a + 0.3, 4)).add(0, 0.12, 0), polar(a + 0.3 + Math.PI / 2, 1),
                                polar(a + 0.3, 1), 0.4 * k, 0.04, 0xFF8090, s.a(170));
                    }
                });

        anim("ignifugo", 3600).body("abrir")
                .snd("item.firecharge.use", 0, 1.5, 1.4).snd("block.fire.extinguish", 16, 1.5, 0.8)
                .dust("small_flame", Where.FROM, 0, 30, 8, 0.6, 0.06)
                .glow(s -> {
                    double k = ease(s.k(0, 20)), late = s.k(40, 70);
                    if (s.age < 70) {
                        for (int i = 0; i < 12; i++) {
                            double a = i * Math.PI / 6 + s.time * 0.15;
                            spiral(s.from, 2.4 * k, 1.1, 0.35, 0.6, a, 0.07 * (1 - late),
                                    i % 2 == 0 ? 0xFF5010 : 0xFFB020, 210 * (1 - late));
                        }
                    }
                    Vec3 back = s.from.add(0, 1.4, 0).subtract(s.flatLook().scale(0.3)), r = side(s.flatLook());
                    for (int i = -3; i <= 3; i++) {
                        Vec3 top = back.add(r.scale(i * 0.08));
                        Vec3 low = top.add(r.scale(i * 0.14)).add(0, -1.3, 0).subtract(s.flatLook().scale(0.45));
                        wisp(top, low, 0.07, 0.09, s.time * 0.3 + i, 0xFF6018, s.a((150 - 110 * late) * k));
                    }
                });

        anim("curar", 44).body("oferta")
                .snd("block.beacon.power_select", 0, 1, 1.6).snd("entity.player.levelup", 6, 0.6, 1.5)
                .dust("heart", Where.ABOVE, 6, 30, 1, 0.8, 0).dust("end_rod", Where.FROM, 0, 30, 3, 0.7, 0.05)
                .flash(0xFFE0D0, 60, 8, 16)
                .glow(s -> {
                    column(s.from, 0.9, 3.2 * ease(s.k(0, 10)), 0xFF8070, s.a(90));
                    spiral(s.from, 2.4 * ease(s.k(0, 24)), 0.85, 0.5, 2, s.time * 0.2, 0.04, 0xFFD090, s.a(240));
                    spiral(s.from, 2.4 * ease(s.k(3, 27)), 0.85, 0.5, 2, s.time * 0.2 + Math.PI, 0.04, 0xFF5060,
                            s.a(240));
                    for (int i = 0; i < 7; i++) {
                        double q = (s.age * 0.04 + noise(i)) % 1;
                        Vec3 p = s.from.add(polar(i * 2.4, 0.9)).add(0, q * 2.6, 0);
                        icon(PLUS, p, s.face(p), Y, 0.13, 0.022, 0xFFF0D0, s.a(240 * (1 - q)));
                    }
                });

        anim("purificar", 36).body("abrir")
                .snd("block.amethyst_block.resonate", 0, 2, 1.4).snd("block.brewing_stand.brew", 0, 1, 1.5)
                .dust("splash", Where.HEAD, 0, 12, 14, 0.6, 0.1).flash(0xFFFFFF, 80, 4, 10)
                .glow(s -> {
                    double k = ease(s.k(0, 24));
                    halo(s.from.add(0, 2.4 * (1 - k), 0), 0.9, 0.12, 0xFFFFFF, s.a(230));
                    halo(s.from.add(0, 2.4 * (1 - k) + 0.25, 0), 0.75, 0.05, 0xC0E8FF, s.a(200));
                    column(s.from.add(0, 2.4 * (1 - k), 0), 0.85, 0.8, 0xD0F0FF, s.a(110));
                    for (int i = 0; i < 16; i++) {
                        double q = ease(s.k(6 + i % 4, 30 + i % 4));
                        Vec3 p = s.from.add(0, 1, 0).add(dir(i, 16).scale(0.4 + q * 2));
                        crystal(p, dir(i, 16), 0.25, 0.06, 0x301020, s.a(200 * (1 - q)));
                        glow(p.add(0, q, 0), 0.07, 0xC0E8FF, s.a(220 * (1 - q)));
                    }
                });

        anim("guardiao", 60).body("erguer")
                .snd("entity.iron_golem.repair", 0, 2, 0.6).snd("block.anvil.use", 8, 0.8, 0.6)
                .snd("entity.iron_golem.hurt", 20, 1, 0.5).dust("wax_off", Where.FROM, 0, 30, 6, 2, 0.2)
                .shake(1.5, 14, 14)
                .glow(s -> {
                    Vec3 c = s.from.add(polar(0, 2));
                    halo(c.add(0, 0.08, 0), 1.6 * ease(s.k(0, 10)), 0.14, 0xFFA070, s.a(230));
                    ring(c.add(0, 0.09, 0), X, Z, 1.2 * ease(s.k(4, 14)), 0.09, 4, s.time * 0.05, 0xFF3040, s.a(220));
                    column(c, 1.2, 3.4 * ease(s.k(6, 20)), 0xFF5040, s.a(100 * (1 - s.k(30, 55))));
                    icon(HAMMER, c.add(0, 3.4, 0), s.face(c), Y, 0.55, 0.04, 0xFFC0A0, 240 * s.pulse(8, 55));
                })
                .solid(s -> {
                    Vec3 c = s.from.add(polar(0, 2));
                    for (int i = 0; i < 12; i++) {
                        double k = ease(s.k(i * 1.2, i * 1.2 + 10));
                        Vec3 to = c.add((i % 3 - 1) * 0.45, 0.3 + (i / 3) * 0.6, 0);
                        cube(c.add(polar(i * 2.4, 3)).lerp(to, k), 0.4, (1 - k) * 4, 0xB8B0A8,
                                s.a(255 * (1 - s.k(22, 34))));
                    }
                });

        anim("aliados_vivos", 300).body("oferta")
                .snd("block.bell.resonate", 0, 1, 1.3).snd("block.beacon.ambient", 8, 2, 1.6)
                .dust("happy_villager", Where.FROM, 0, 40, 6, 6, 0).dust("totem_of_undying", Where.FROM, 0, 8, 8, 1, 0.3)
                .glow(s -> {
                    double k = ease(s.k(0, 18));
                    halo(s.from.add(0, 0.09, 0), 10 * k, 0.16, 0xFFD070, s.a(180 * (1 - s.k(60, 100))));
                    for (int i = 0; i < 24; i++) {
                        double a = i * Math.PI / 12 + s.time * 0.02;
                        Vec3 p = s.from.add(polar(a, 8 * k)).add(0, 0.5 + 0.3 * Math.sin(s.time * 0.1 + i), 0);
                        if (i % 3 == 0) icon(HEART, p, s.face(p), Y, 0.25, 0.025, 0xFF6070, s.a(220 * (1 - s.k(60, 90))));
                        else glow(p, 0.07, 0xFFD070, s.a(200 * (1 - s.k(60, 90))));
                    }
                    for (Vec3 friend : s.near) {
                        wisp(s.chest(), friend, 0.3, 0.05, s.time * 0.3, 0xFFD070, s.a(200 * (1 - s.k(30, 60))));
                        halo(friend.add(0, 1.2, 0), 0.4, 0.06, 0xFFE0A0, s.a(200));
                    }
                });
    }
}
