package dev.caos.caosmod.client.art;

import static dev.caos.caosmod.client.art.Art.anim;
import static dev.caos.caosmod.client.art.Brush.*;
import static dev.caos.caosmod.client.art.Shapes.*;

import dev.caos.caosmod.client.art.Art.Where;
import net.minecraft.world.phys.Vec3;

/** Capitulo 10: os feiticos proibidos. */
final class Forbidden {
    static void add() {
        anim("parar_tempo", 170).body("sombrio")
                .snd("block.bell.resonate", 0, 3, 0.4).snd("block.conduit.deactivate", 2, 3, 0.5)
                .snd("block.note_block.hat", 20, 2, 0.6).snd("block.note_block.hat", 60, 2, 0.5)
                .snd("block.note_block.hat", 100, 2, 0.4).snd("block.conduit.activate", 160, 3, 1.4)
                .flash(0x8090B0, 70, 0, 162).shake(2, 0, 8)
                .glow(s -> {
                    Vec3 sky = s.origin.add(0, 7, 0);
                    double k = ease(s.k(0, 14)), tick = Math.floor(Math.min(s.age, 30) / 3) * 0.3;
                    icon(CLOCK, sky, X, Z, 9 * k, 0.09, 0xB0C8FF, s.a(210));
                    line(sky, sky.add(polar(tick, 6 * k)), 0.14, 0xE0ECFF, s.a(230));
                    line(sky, sky.add(polar(tick / 12 + 2, 4 * k)), 0.2, 0xE0ECFF, s.a(230));
                    for (int i = 0; i < 12; i++) {
                        rune(i + 120, sky.add(polar(i * Math.PI / 6, 7.2 * k)), polar(i * Math.PI / 6 + 1.57, 1),
                                polar(i * Math.PI / 6, 1), 0.6, 0.045, 0x90B0FF, s.a(200));
                    }
                    double wave = ease(s.k(0, 20));
                    dome(s.origin, 24 * wave, 0, 0.07, 0x90A8E0, 90 * (1 - s.k(14, 40)));
                    for (int i = 0; i < 70; i++) {
                        Vec3 p = s.origin.add((noise(i) - 0.5) * 30, 0.3 + noise(i + 1) * 5, (noise(i + 2) - 0.5) * 30);
                        crystal(p, Y, 0.16, 0.035, 0xD0E0FF, s.a(170 * k));
                    }
                });

        anim("aniquilar", 60).reach(12).body("abrir")
                .snd("entity.wither.death", 0, 0.7, 1.4).snd("entity.warden.sonic_boom", 2, 2, 0.7)
                .snd("block.sand.break", 14, 3, 0.5).dust("ash", Where.FROM, 8, 40, 60, 8, 0)
                .dust("white_ash", Where.FROM, 8, 40, 30, 8, 0).flash(0xFF1030, 160, 2, 14).shake(3.5, 2, 18)
                .glow(s -> {
                    double k = ease(s.k(0, 22));
                    ball(s.from.add(0, 1, 0), 13 * k, 0xC00020, 80 * (1 - k));
                    halo(s.from.add(0, 0.2, 0), 13 * k, 0.8, 0xFF2040, 230 * (1 - k));
                    for (Vec3 p : s.near) {
                        bolt(s.chest(), p, 1, 0.06, 0xFF2040, s.a(240 * (1 - s.k(8, 18))), 3);
                        for (int i = 0; i < 26; i++) {
                            double q = s.k(8 + noise(i) * 10, 38 + noise(i) * 10);
                            Vec3 at = p.add(dir(i, 26).scale(0.5)).add(q * 2.5, q * q * 2, q * 0.6);
                            cube(at, 0.13 * (1 - q), i + q * 4, i % 3 == 0 ? 0xFF4050 : 0x802028, 240 * s.pulse(6, 52));
                        }
                    }
                });

        anim("singularidade", 124).body("sombrio")
                .snd("block.end_portal.spawn", 0, 1, 0.7).snd("block.portal.ambient", 20, 3, 0.5)
                .snd("block.beacon.ambient", 50, 3, 0.5).snd("entity.generic.explode", 104, 3, 0.5)
                .dust("reverse_portal", Where.AT, 0, 100, 20, 1, 3).dust("sonic_boom", Where.AT, 104, 105, 1, 0, 0)
                .shake(1.5, 10, 90).flash(0xD080FF, 180, 104, 14)
                .glow(s -> {
                    Vec3 c = s.at.add(0, 1.5, 0);
                    double k = ease(s.k(0, 20));
                    if (s.age < 104) {
                        for (int i = 0; i < 5; i++) {
                            ring(c, new Vec3(1, 0.25, 0).normalize(), Z, 1.6 * k + i * 0.45, 0.14 - i * 0.02, 48,
                                    s.time * (0.3 - i * 0.04), i % 2 == 0 ? 0xC040FF : 0xFF3050, 220 - i * 30);
                        }
                        for (int i = 0; i < 36; i++) {
                            double q = (s.age * 0.025 + noise(i)) % 1, r = 12 * (1 - q) + 1.5;
                            double a = i * 2.4 + q * 7;
                            Vec3 p = c.add(polar(a, r)).add(0, (noise(i + 1) - 0.5) * 5 * (1 - q), 0);
                            Vec3 tail = c.add(polar(a - 0.35, r + 0.8)).add(0, (noise(i + 1) - 0.5) * 5 * (1 - q), 0);
                            taper(tail, p, 0.01, 0.09 * q + 0.02, 0xB060FF, 230 * Math.sin(q * Math.PI));
                        }
                        ball(c, 1.45 * k, 0x9020E0, 90);
                    } else {
                        double b = ease(s.k(104, 122));
                        ball(c, 8 * b, 0xD060FF, 190 * (1 - b));
                        for (int i = 0; i < 36; i++) {
                            taper(c.add(dir(i, 36).scale(9 * b)), c.add(dir(i, 36).scale(9 * b + 3 * (1 - b))), 0.18, 0.01,
                                    0xF0A0FF, 250 * (1 - b));
                        }
                    }
                })
                .solid(s -> {
                    if (s.age < 104) ball(s.at.add(0, 1.5, 0), 1.15 * ease(s.k(0, 20)), 0x000000, 252);
                });

        anim("ascensao", 900).body("sombrio")
                .snd("entity.wither.spawn", 0, 0.5, 1.6).snd("block.beacon.activate", 0, 3, 0.7)
                .snd("entity.ender_dragon.growl", 16, 0.6, 1.3).snd("block.beacon.deactivate", 896, 2, 0.8)
                .dust("totem_of_undying", Where.FROM, 8, 24, 20, 0.6, 0.5).flash(0xFF2040, 150, 6, 20).shake(3, 6, 22)
                .glow(s -> {
                    double k = ease(s.k(0, 20)), late = ease(s.k(50, 80));
                    column(s.from, 1.6, 24 * k, 0xFF1838, s.a(130 * (1 - late)));
                    for (int i = 0; i < 4; i++) {
                        spiral(s.from, 7 * k, 2, 0.4, 1.5, s.time * 0.35 + i * 1.57, 0.07, 0xFF4060, 220 * (1 - late));
                    }
                    Vec3 head = s.from.add(0, 2.25, 0), r = side(s.flatLook());
                    icon(CROWN, head, r, Y, 0.32 * k, 0.03, 0xFF2545, s.a(240));
                    Vec3 back = s.from.add(0, 1.35, 0).subtract(s.flatLook().scale(0.35));
                    for (int e = -1; e <= 1; e += 2) {
                        double flap = 1 + 0.08 * Math.sin(s.time * 0.15);
                        for (int f = 0; f < 6; f++) {
                            Vec3 tip = back.add(r.scale(e * (2.2 - f * 0.22) * flap * k)).add(0, 1.3 - f * 0.45, 0);
                            wisp(back, tip, 0.14, 0.09, s.time * 0.3 + f, f % 2 == 0 ? 0xE01030 : 0xFF5060,
                                    s.a(210 - 90 * late));
                        }
                    }
                    halo(s.from.add(0, 0.1, 0), 1.4, 0.08, 0xFF2040, s.a(170));
                });

        anim("sacrificio", 50).body("cruzar")
                .snd("entity.player.hurt", 0, 1, 0.7).snd("entity.warden.heartbeat", 2, 3, 0.8)
                .snd("entity.warden.heartbeat", 14, 3, 0.8).snd("block.respawn_anchor.charge", 24, 2, 0.8)
                .dust("damage_indicator", Where.FROM, 0, 10, 6, 0.5, 0.2).flash(0x700000, 150, 0, 16)
                .glow(s -> {
                    Vec3 heart = s.from.add(s.flatLook().scale(0.8)).add(0, 1.5, 0), r = s.face(heart);
                    double beat = s.age % 12 < 3 ? 1.3 : 1;
                    icon(HEART, heart, r, Y, 0.4 * beat, 0.035, 0xE0001C, 250 * (1 - s.k(26, 34)));
                    for (int i = 0; i < 14; i++) {
                        double q = ease(s.k(i, 20 + i));
                        Vec3 from = s.from.add(polar(i * 2.4, 2)).add(0, 0.1, 0);
                        wisp(from, from.lerp(heart, q), 0.2, 0.05, s.age * 0.4 + i, 0xB00018, s.a(220));
                    }
                    double boom = ease(s.k(30, 46));
                    ball(heart, 2.5 * boom, 0xFF1830, 180 * (1 - boom));
                    halo(s.from.add(0, 0.09, 0), 1.6, 0.2, 0x900010, s.a(220 * (1 - s.k(30, 50))));
                    ring(s.from.add(0, 0.1, 0), X, Z, 1.2, 0.06, 5, s.time * 0.03, 0xE0001C, s.a(230));
                });

        anim("apocalipse", 130).body("ceu")
                .snd("entity.ender_dragon.growl", 0, 3, 0.5).snd("entity.wither.spawn", 4, 1, 0.7)
                .snd("item.trident.thunder", 30, 3, 0.5).snd("item.trident.thunder", 70, 3, 0.6)
                .flash(0x600000, 100, 0, 124).shake(2, 0, 124).dust("ash", Where.FROM, 0, 120, 20, 18, 0)
                .dust("crimson_spore", Where.FROM, 0, 120, 12, 16, 0)
                .solid(s -> {
                    for (int i = 0; i < 26; i++) {
                        Vec3 c = s.origin.add(polar(i * 2.4 + s.time * 0.03, 3 + noise(i) * 17)).add(0, 17 + noise(i + 1) * 2, 0);
                        ball(c, 2.5 + noise(i + 2) * 2, i % 2 == 0 ? 0x1A0406 : 0x2C070A, s.a(170 * s.k(0, 20)));
                    }
                })
                .glow(s -> {
                    Vec3 sky = s.origin.add(0, 14, 0);
                    double k = ease(s.k(0, 24));
                    ring(sky, X, Z, 16 * k, 0.4, 56, s.time * 0.02, 0xFF2010, s.a(220));
                    ring(sky, X, Z, 11 * k, 0.2, 7, -s.time * 0.03, 0xFF5020, s.a(220));
                    ring(sky, X, Z, 6 * k, 0.3, 3, s.time * 0.05, 0xFF2010, s.a(220));
                    cracks(sky, 18 * k, 12, Math.floor(s.age / 6), 0.3, 0xFF4020, s.a(190));
                    cracks(s.origin.add(0, 0.08, 0), 16 * ease(s.k(10, 60)), 14, 4, 0.25, 0xFF3010, s.a(200));
                });

        anim("apocalipse#hit", 24)
                .snd("entity.generic.explode", 6, 1.5, 0.7).dust("lava", Where.AT, 6, 9, 8, 1.5, 0.1).shake(2.5, 6, 8)
                .glow(s -> {
                    Vec3 sky = s.at.add(-3, 14, 2);
                    if (s.age < 7) {
                        Vec3 rock = sky.lerp(s.at, s.k(0, 6));
                        glow(rock, 0.8, 0xFF4010, 255);
                        wisp(rock, rock.lerp(sky, 0.5), 0.3, 0.35, s.age, 0xE02010, 210);
                    } else {
                        double b = ease(s.k(6, 24));
                        ball(s.at.add(0, 0.5, 0), 3.5 * b, 0xFF5018, 180 * (1 - b));
                        halo(s.at.add(0, 0.15, 0), 5 * b, 0.35, 0xFF2010, 230 * (1 - b));
                        column(s.at, 1.2 * (1 - b), 8, 0xFF4020, 200 * (1 - b));
                    }
                });

        anim("ceifar", 56).reach(16).body("sombrio")
                .snd("item.trident.riptide_2", 4, 2, 0.6).snd("particle.soul_escape", 14, 3, 0.6)
                .snd("particle.soul_escape", 24, 3, 0.8).snd("entity.wither.ambient", 2, 1, 1.4)
                .flash(0x10002A, 130, 0, 20).shake(1.5, 6, 10)
                .glow(s -> {
                    double sweep = ease(s.k(2, 18)) * Math.PI * 2;
                    for (int i = 0; i < 32; i++) {
                        double a = sweep - i * 0.09, b = sweep - (i + 1) * 0.09;
                        if (b < 0) break;
                        line(s.from.add(polar(a, 7)).add(0, 1, 0), s.from.add(polar(b, 7)).add(0, 1, 0),
                                0.45 * (1 - i / 32.0), 0xD0F0E0, 240 * (1 - i / 32.0) * (1 - s.k(16, 26)));
                    }
                    line(s.chest(), s.from.add(polar(sweep, 7)).add(0, 1, 0), 0.06, 0x50E0A0, 220 * (1 - s.k(16, 24)));
                    for (Vec3 p : s.near) {
                        double q = ease(s.k(14, 48));
                        Vec3 soul = p.lerp(s.chest(), q).add(0, Math.sin(q * Math.PI) * 2.5, 0);
                        glow(soul, 0.25, 0x60F0B0, s.a(230 * s.pulse(10, 54)));
                        wisp(soul, soul.lerp(p, 0.4), 0.2, 0.09, s.age * 0.5, 0x40C090, s.a(200 * s.pulse(12, 52)));
                        icon(SKULL, soul, s.face(soul), Y, 0.2, 0.018, 0xD0FFE8, s.a(230 * s.pulse(14, 48)));
                    }
                });

        anim("exercito", 90).body("erguer")
                .snd("item.goat_horn.sound.1", 0, 4, 0.7).snd("entity.ravager.celebrate", 14, 2, 0.6)
                .snd("entity.zombie.ambient", 22, 2, 0.5).dust("sculk_soul", Where.FROM, 0, 50, 8, 6, 0.04)
                .dust("large_smoke", Where.FROM, 8, 40, 8, 6, 0.01).flash(0x200010, 100, 0, 30).shake(2, 0, 30)
                .glow(s -> {
                    double k = ease(s.k(0, 24)), gone = 1 - s.k(60, 90);
                    Vec3 g = s.origin.add(0, 0.09, 0);
                    halo(g, 7 * k, 0.3, 0xD01040, 230 * gone);
                    halo(g, 5.6 * k, 0.1, 0xFF4060, 220 * gone);
                    ring(g, X, Z, 5.6 * k, 0.12, 5, s.time * 0.02, 0xD01040, 220 * gone);
                    for (int i = 0; i < 24; i++) {
                        double a = i * Math.PI / 12 - s.time * 0.02;
                        rune(i + 140, g.add(polar(a, 6.3 * k)), polar(a + 1.57, 1), polar(a, 1), 0.4, 0.035, 0xFF5070,
                                220 * gone);
                    }
                    for (int i = 0; i < 12; i++) {
                        Vec3 foot = s.origin.add(polar(i * 0.524, 4 + i % 2 * 2));
                        wisp(foot, foot.add(0, 3 * s.pulse(8 + i * 2, 45 + i * 2), 0), 0.35, 0.25, s.time * 0.4 + i,
                                0x700030, 220 * gone);
                    }
                    Vec3 banner = s.origin.add(0, 5, 0);
                    icon(CROWN, banner, s.face(banner), Y, 1.3 * k, 0.08, 0xFF2545, 240 * gone);
                });

        anim("sem_mais_mutantes", 80).reach(32).body("sombrio")
                .snd("block.bell.resonate", 0, 3, 0.7).snd("block.beacon.power_select", 14, 3, 0.4)
                .snd("block.end_portal.spawn", 20, 1, 1.6).flash(0xFFF0F4, 190, 18, 36).shake(2.5, 16, 20)
                .dust("end_rod", Where.FROM, 20, 50, 30, 10, 0.2)
                .glow(s -> {
                    Vec3 c = s.from.add(0, 1.2, 0);
                    double gather = ease(s.k(0, 18)), burst = ease(s.k(18, 44));
                    glow(c, 0.2 + 1.2 * gather * (1 - burst), 0xFF2040, 250 * (1 - s.k(30, 50)));
                    for (int i = 0; i < 40; i++) {
                        taper(c.add(dir(i, 40).scale(6 * (1 - gather) + 0.5)), c, 0.01, 0.05, 0xFF5060,
                                230 * (1 - s.k(16, 20)));
                    }
                    ball(c, 40 * burst, 0xFFE8EC, 120 * (1 - burst));
                    halo(s.from.add(0, 0.3, 0), 40 * burst, 2, 0xFF2040, 230 * (1 - burst));
                    for (Vec3 p : s.near) {
                        column(p.add(0, -1, 0), 0.5 * (1 - s.k(30, 60)), 7, 0xFFFFFF, 220 * s.pulse(20, 64));
                        icon(PLUS, p.add(0, s.k(22, 70) * 3, 0), s.face(p), Y, 0.3, 0.03, 0xFFD0D8, 240 * s.pulse(22, 70));
                    }
                });
    }
}
