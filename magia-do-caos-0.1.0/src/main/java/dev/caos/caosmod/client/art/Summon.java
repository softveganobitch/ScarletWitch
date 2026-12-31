package dev.caos.caosmod.client.art;

import static dev.caos.caosmod.client.art.Art.anim;
import static dev.caos.caosmod.client.art.Brush.*;
import static dev.caos.caosmod.client.art.Shapes.*;

import dev.caos.caosmod.client.art.Art.Where;
import net.minecraft.world.phys.Vec3;

/** Capitulo 6: invocacao. */
final class Summon {
    /** Portal de invocacao no chao, ao redor de quem chama. */
    private static void gates(S s, int count, double r, int color, double[][] mark) {
        for (int i = 0; i < count; i++) {
            Vec3 c = s.origin.add(polar(i * Math.PI * 2 / count, 2));
            double k = ease(s.k(i * 2, 12 + i * 2)), gone = 1 - s.k(34, 55);
            halo(c.add(0, 0.09, 0), r * k, 0.09, color, 240 * gone);
            ring(c.add(0, 0.1, 0), X, Z, r * 0.7 * k, 0.05, 5, s.time * 0.1, color, 220 * gone);
            column(c, r * k * 0.8, 1.8 * s.pulse(i * 2, 40), color, 90 * gone);
            Vec3 up = c.add(0, 2.2 + 0.3 * s.k(0, 40), 0);
            icon(mark, up, s.face(up), Y, 0.3, 0.028, color, 240 * s.pulse(6 + i * 2, 50));
        }
    }

    static void add() {
        anim("mortos", 60).body("erguer")
                .snd("entity.zombie_villager.cure", 0, 0.6, 0.6).snd("entity.zombie.ambient", 10, 1.5, 0.7)
                .snd("block.soul_soil.break", 6, 2, 0.6).dust("soul", Where.FROM, 0, 30, 4, 2.5, 0.03)
                .shake(1.5, 0, 20)
                .glow(s -> gates(s, 4, 0.9, 0x40D060, SKULL))
                .solid(s -> {
                    for (int i = 0; i < 4; i++) {
                        Vec3 c = s.origin.add(polar(i * Math.PI / 2, 2));
                        double up = ease(s.k(4 + i * 2, 18 + i * 2)) * (1 - s.k(30, 45));
                        for (int h = -1; h <= 1; h += 2) {
                            Vec3 base = c.add(h * 0.35, 0, h * 0.1);
                            line(base, base.add(0, 0.6 * up, 0), 0.08, 0x3A5A30, 255 * up);
                            icon(HAND, base.add(0, 0.85 * up, 0), s.face(c).scale(h), Y, 0.28 * up, 0.035, 0x5C8048, 255);
                        }
                        for (int j = 0; j < 5; j++) {
                            cube(c.add(polar(j * 1.3, 0.8)).add(0, 0.6 * s.pulse(4 + j, 30 + j), 0), 0.16, j, 0x3A2A1C,
                                    s.a(255 * (1 - s.k(30, 45))));
                        }
                    }
                });

        anim("arqueiros", 60).body("erguer")
                .snd("entity.skeleton.ambient", 0, 1.5, 0.7).snd("item.crossbow.loading_end", 12, 2, 0.6)
                .snd("block.bone_block.place", 6, 2, 0.6).dust("soul_fire_flame", Where.FROM, 4, 20, 5, 2, 0.02)
                .glow(s -> {
                    gates(s, 3, 1, 0xD8D8E8, BOW);
                    for (int i = 0; i < 8; i++) {
                        Vec3 d = polar(i * Math.PI / 4, 1);
                        double k = ease(s.k(12, 30));
                        Vec3 tip = s.from.add(d.scale(1 + k * 5)).add(0, 1.6, 0);
                        line(tip.subtract(d.scale(0.8)), tip, 0.025, 0xF0F0FF, 230 * s.pulse(12, 32));
                        spike(tip, tip.add(d.scale(0.25)), 0.07, 0xFFFFFF, 240 * s.pulse(12, 32));
                    }
                });

        anim("matilha", 60).body("ceu")
                .snd("entity.wolf.howl", 0, 2, 1).snd("entity.wolf.ambient", 16, 1.5, 1.2)
                .snd("entity.wolf.ambient", 24, 1.5, 0.9).dust("cloud", Where.FROM, 8, 14, 8, 2, 0.02)
                .glow(s -> {
                    gates(s, 4, 0.7, 0xA0C0FF, PAW);
                    Vec3 moon = s.from.add(0, 4.5, 0);
                    icon(MOON, moon, s.face(moon), Y, 0.9 * ease(s.k(0, 12)), 0.05, 0xE0ECFF, s.a(240));
                    glow(moon, 0.4, 0x80A0FF, s.a(110));
                    for (int i = 0; i < 10; i++) {
                        double q = s.k(i * 3, i * 3 + 18);
                        Vec3 p = s.from.add(polar(i * 0.7, 1 + i * 0.25)).add(0, 0.1, 0);
                        icon(PAW, p, side(polar(i * 0.7, 1)), polar(i * 0.7, 1), 0.2, 0.025, 0xB0C8FF,
                                230 * Math.sin(q * Math.PI));
                    }
                });

        anim("espiritos", 70).body("abrir")
                .snd("entity.vex.charge", 0, 2, 0.8).snd("entity.allay.death", 4, 1, 0.5)
                .snd("entity.vex.ambient", 20, 1.5, 1.2).dust("soul", Where.FROM, 0, 30, 3, 2, 0.08)
                .glow(s -> {
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4 + s.age * 0.18, r = 0.5 + 2.8 * ease(s.k(0, 30));
                        double y = 1.4 + Math.sin(s.age * 0.15 + i) * 1.1 + s.k(30, 70) * 3;
                        Vec3 head = s.from.add(polar(a, r)).add(0, y, 0);
                        Vec3 tail = s.from.add(polar(a - 0.9, r * 0.8)).add(0, y - 0.5, 0);
                        wisp(head, tail, 0.25, 0.14, s.time * 0.8 + i, 0x80E0FF, s.a(200));
                        glow(head, 0.2, 0x60C0FF, s.a(220));
                        Vec3 r2 = s.face(head);
                        line(head.add(r2.scale(0.07)), head.add(r2.scale(0.03)), 0.022, 0x102040, s.a(255));
                        line(head.add(r2.scale(-0.07)), head.add(r2.scale(-0.03)), 0.022, 0x102040, s.a(255));
                    }
                });

        anim("enxame", 70).body("apontar")
                .snd("entity.bee.loop_aggressive", 0, 2, 1).snd("block.beehive.exit", 0, 2, 0.8)
                .snd("entity.bee.loop_aggressive", 30, 2, 1.3).dust("wax_on", Where.MID, 0, 30, 4, 1.2, 0.2)
                .glow(s -> {
                    Vec3 r = s.face(s.mid());
                    for (int i = 0; i < 7; i++) {
                        Vec3 c = s.mid().add(r.scale(((i % 3) - 1) * 0.62 + (i / 3 == 1 ? 0.31 : 0)))
                                .add(0, (i / 3 - 1) * 0.55, 0);
                        ring(c, r, Y, 0.3 * ease(s.k(i * 2, i * 2 + 8)), 0.045, 6, 0, 0xFFC010, s.a(230 * (1 - s.k(30, 55))));
                    }
                    for (int i = 0; i < 26; i++) {
                        double a = s.age * (0.3 + noise(i) * 0.3) * (i % 2 == 0 ? 1 : -1) + i;
                        Vec3 p = s.mid().add(polar(a, 0.5 + noise(i + 1) * 1.3)).add(0, Math.sin(a * 1.4 + i), 0);
                        line(p, p.add(polar(a + 1.57, 0.12)), 0.05, 0xFFD020, s.a(240));
                        line(p.add(0, 0.07, 0), p.add(polar(a, 0.09)).add(0, 0.14, 0), 0.02, 0xFFFFFF, s.a(190));
                    }
                });

        anim("aranhas", 60).body("apontar")
                .snd("entity.spider.ambient", 0, 2, 0.7).snd("entity.spider.step", 10, 2, 0.8)
                .snd("block.cobweb.place", 4, 2, 0.6).dust("item_cobweb", Where.MID, 4, 14, 8, 0.8, 0.05)
                .glow(s -> {
                    Vec3 c = s.at.add(0, s.h + 1.6, 0), r = s.face(c);
                    double k = ease(s.k(0, 14)), gone = 1 - s.k(36, 58);
                    for (int i = 0; i < 10; i++) {
                        double a = i * Math.PI / 5;
                        line(c, c.add(r.scale(Math.cos(a) * 1.6 * k)).add(0, Math.sin(a) * 1.6 * k, 0), 0.012, 0xF0F0F0,
                                220 * gone);
                    }
                    for (int w = 1; w <= 4; w++) ring(c, r, Y, w * 0.38 * k, 0.018, 10, 0, 0xE8E8E8, 200 * gone);
                    Vec3 hang = c.add(0, -1.3 * ease(s.k(8, 28)), 0);
                    line(c, hang, 0.008, 0xFFFFFF, 220 * gone);
                    icon(SPIDER, hang, r, Y, 0.4, 0.035, 0xD02020, 250 * gone);
                });

        anim("neve", 60).body("oferta")
                .snd("entity.snow_golem.ambient", 0, 2, 1).snd("block.powder_snow.place", 2, 2, 0.8)
                .snd("block.amethyst_block.chime", 8, 2, 1.4).dust("snowflake", Where.ABOVE, 0, 44, 10, 3, 0.02)
                .glow(s -> {
                    gates(s, 3, 1, 0xC0F0FF, STAR);
                    for (int i = 0; i < 3; i++) {
                        Vec3 c = s.origin.add(polar(i * Math.PI * 2 / 3, 2));
                        for (int j = 0; j < 3; j++) {
                            double k = ease(s.k(6 + j * 5 + i * 2, 14 + j * 5 + i * 2));
                            ball(c.add(0, 0.3 + j * 0.5 - (1 - k) * 0.3, 0), (0.42 - j * 0.09) * k, 0xC8E8FF,
                                    120 * (1 - s.k(30, 45)));
                        }
                    }
                });

        anim("companhia", 70).body("oferta")
                .snd("entity.allay.ambient_with_item", 4, 2, 1.2).snd("block.amethyst_block.chime", 0, 2, 1.6)
                .snd("entity.allay.item_given", 24, 2, 1).dust("end_rod", Where.FROM, 0, 30, 2, 1.5, 0.03)
                .glow(s -> {
                    Vec3 p = s.origin.add(polar(s.age * 0.14, 2.2 - 1.2 * s.k(0, 50)))
                            .add(0, 1.6 + 0.3 * Math.sin(s.age * 0.3), 0);
                    glow(p, 0.3, 0x40C8FF, s.a(230));
                    for (int e = -1; e <= 1; e += 2) {
                        icon(WING, p, s.face(p).scale(e), Y, 0.4 + 0.1 * Math.sin(s.age * 1.4), 0.018, 0xA0F0FF, s.a(230));
                    }
                    for (int i = 1; i < 10; i++) {
                        Vec3 old = s.origin.add(polar((s.age - i * 2) * 0.14, 2.2 - 1.2 * s.k(0, 50)))
                                .add(0, 1.6 + 0.3 * Math.sin((s.age - i * 2) * 0.3), 0);
                        icon(STAR, old, s.face(old), Y, 0.11 * (1 - i / 10.0), 0.012, 0xC0F8FF, s.a(220 * (1 - i / 10.0)));
                    }
                });

        anim("familiar", 90).body("oferta")
                .snd("entity.witch.ambient", 0, 1.5, 1.2).snd("entity.rabbit.ambient", 14, 2, 1)
                .snd("block.note_block.chime", 14, 2, 0.8).snd("block.note_block.chime", 18, 2, 1)
                .snd("block.note_block.chime", 22, 2, 1.2).snd("block.note_block.chime", 26, 2, 1.6)
                .dust("witch", Where.FROM, 0, 30, 6, 1.5, 0).dust("cherry_leaves", Where.ABOVE, 10, 40, 3, 2, 0)
                .glow(s -> {
                    Vec3 c = s.origin.add(polar(0, 2));
                    halo(c.add(0, 0.09, 0), 1.3 * ease(s.k(0, 10)), 0.09, 0xB060FF, s.a(240));
                    ring(c.add(0, 0.1, 0), X, Z, 1.0, 0.05, 3, s.time * 0.07, 0xD090FF, s.a(230));
                    Vec3 up = c.add(0, 1.9, 0);
                    icon(RABBIT, up, s.face(up), Y, 0.75 * ease(s.k(8, 22)), 0.045, 0xD8A0FF, s.a(250));
                    for (int i = 0; i < 10; i++) {
                        Vec3 p = up.add(polar(i * 0.628 + s.time * 0.05, 1.3)).add(0, Math.sin(i * 2 + s.time * 0.1) * 0.4, 0);
                        icon(STAR, p, s.face(p), Y, 0.09, 0.014, 0xFFE0A0, s.a(230 * s.pulse(10, 90)));
                    }
                });
    }
}
