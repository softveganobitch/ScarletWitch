package dev.caos.caosmod.client.art;

import static dev.caos.caosmod.client.art.Art.anim;
import static dev.caos.caosmod.client.art.Brush.*;
import static dev.caos.caosmod.client.art.Shapes.*;

import dev.caos.caosmod.client.art.Art.Where;
import net.minecraft.world.phys.Vec3;

/** Capitulo 1: destruicao. */
final class Destruction {
    static void add() {
        anim("lanca", 30).body("apontar")
                .snd("item.trident.throw", 0, 1, 0.6).snd("item.trident.hit", 6, 1.2, 0.7)
                .dust("crit", Where.MID, 6, 9, 14, 0.3, 0.5).shake(1.2, 6, 6)
                .glow(s -> {
                    double k = ease(s.k(0, 6));
                    Vec3 end = s.mid(), d = end.subtract(s.hand()).normalize();
                    Vec3 tip = s.hand().lerp(end.add(d.scale(1.1)), k), tail = tip.subtract(d.scale(2.6));
                    spike(tip.subtract(d.scale(0.7)), tip.add(d.scale(0.3)), 0.2, 0xFF2040, s.a(255));
                    taper(tail, tip.subtract(d.scale(0.6)), 0.01, 0.06, 0xFF6070, s.a(255));
                    Vec3 u = side(d), v = u.cross(d);
                    for (int i = 0; i < 2; i++) {
                        wisp(tail, tip, 0.22, 0.03, s.age * 1.4 + i * 3, 0xC00020, s.a(200));
                        ring(tail.add(d.scale(0.4 + i * 0.7)), u, v, 0.18, 0.04, 14, s.age, 0xFF3050, s.a(170));
                    }
                    double hit = s.pulse(6, 20);
                    ring(end, u, v, 2.2 * s.k(6, 20), 0.12, 32, 0, 0xFF2040, 220 * hit);
                    for (int i = 0; i < 9; i++) {
                        line(end, end.add(dir(i, 9).scale(1.4 * s.k(6, 16))), 0.02, 0xFF8090, 230 * hit);
                    }
                });

        anim("meteoro", 60).body("ceu")
                .snd("entity.blaze.shoot", 0, 1.5, 0.5).snd("entity.generic.explode", 25, 2, 0.6)
                .dust("large_smoke", Where.AT, 25, 29, 30, 2, 0.08).dust("lava", Where.AT, 25, 30, 14, 2, 0.1)
                .shake(4, 25, 16).flash(0xFF5020, 120, 25, 10)
                .glow(s -> {
                    Vec3 sky = s.at.add(-9, 20, -6);
                    if (s.age < 26) {
                        Vec3 rock = sky.lerp(s.at, Math.pow(s.k(0, 25), 1.6));
                        Vec3 back = sky.subtract(s.at).normalize();
                        glow(rock, 1.2, 0xFF4010, 255);
                        for (int i = 0; i < 10; i++) {
                            wisp(rock.add(dir(i, 10).scale(0.6)), rock.add(back.scale(5 + i % 3)), 0.6, 0.28,
                                    s.age * 0.8 + i, i % 2 == 0 ? 0xE02010 : 0xFF7020, 190);
                        }
                        halo(s.at.add(0, 0.1, 0), 4.5 * (1 - s.k(0, 25)) + 0.5, 0.2, 0xFF3020, 200);
                    } else {
                        double b = s.k(25, 45);
                        ball(s.at.add(0, 0.5, 0), 5.5 * ease(b), 0xFF6020, 120 * (1 - b));
                        ball(s.at.add(0, 0.5, 0), 2.8 * ease(b * 1.6), 0xFFD0A0, 150 * (1 - b));
                        halo(s.at.add(0, 0.2, 0), 9 * ease(b), 0.5, 0xFF3010, 220 * (1 - b));
                        cracks(s.at.add(0, 0.06, 0), 5, 11, 7, 0.22, 0xFF5010, s.a(230));
                    }
                })
                .solid(s -> {
                    if (s.age < 26) {
                        Vec3 sky = s.at.add(-9, 20, -6);
                        Vec3 rock = sky.lerp(s.at, Math.pow(s.k(0, 25), 1.6));
                        for (int i = 0; i < 6; i++) {
                            cube(rock.add(dir(i, 6).scale(0.35)), 0.55, s.age * 0.3 + i, 0x3A1812, 255);
                        }
                    } else {
                        for (int i = 0; i < 14; i++) {
                            double b = s.age - 25, a = i * 2.39996;
                            Vec3 p = s.at.add(polar(a, 0.22 * b * (1 + noise(i))))
                                    .add(0, Math.max(0.15, (0.5 + noise(i + 3) * 0.3) * b - 0.028 * b * b), 0);
                            cube(p, 0.2 + noise(i + 9) * 0.25, a + b * 0.3, 0x46201A, s.a(255));
                        }
                    }
                });

        anim("chuva_lancas", 66).body("ceu")
                .snd("item.trident.thunder", 0, 0.6, 1.4)
                .glow(s -> {
                    Vec3 sky = s.at.add(0, 9, 0);
                    double open = ease(s.k(0, 10)) * s.fade;
                    ring(sky, X, Z, 6 * open, 0.18, 48, s.time * 0.05, 0xFF2040, 220);
                    ring(sky, X, Z, 4.4 * open, 0.08, 6, -s.time * 0.08, 0xFF6070, 220);
                    for (int i = 0; i < 12; i++) {
                        Vec3 p = sky.add(polar(i * Math.PI / 6 + s.time * 0.05, 5.2 * open));
                        rune(i, p, polar(i * Math.PI / 6 + s.time * 0.05 + Math.PI / 2, 1), Y, 0.35, 0.03, 0xFF8090,
                                200 * open);
                        double drop = (s.age * 0.05 + noise(i)) % 1;
                        Vec3 q = sky.add(polar(i * 2.4, 1 + 4.5 * noise(i + 4))).add(0, -drop * 2, 0);
                        spike(q, q.add(0, -0.9, 0), 0.07, 0xFF3050, 200 * open);
                    }
                });

        anim("chuva_lancas#hit", 14)
                .snd("item.trident.hit_ground", 0, 1, 0.5).dust("crit", Where.AT, 0, 2, 10, 0.3, 0.3).shake(0.8, 0, 4)
                .glow(s -> {
                    Vec3 tip = s.at.add(0, Math.max(0, 6 - s.age * 3), 0);
                    spike(tip.add(0, 1.6, 0), tip, 0.22, 0xFF2040, s.a(255));
                    line(tip.add(0, 1.6, 0), tip.add(0, 4, 0), 0.04, 0xFF7080, s.a(200));
                    halo(s.at.add(0, 0.08, 0), 1.8 * s.k(2, 14), 0.12, 0xFF3050, s.a(220));
                    cracks(s.at.add(0, 0.05, 0), 1.2, 6, s.at.x + s.at.z, 0.09, 0xFF2040, s.a(230));
                });

        anim("onda", 28).body("abrir")
                .snd("entity.warden.sonic_boom", 0, 1, 1.3).dust("cloud", Where.FROM, 0, 4, 20, 0.5, 0.5)
                .shake(3, 0, 12).flash(0xFF2040, 70, 0, 8)
                .glow(s -> {
                    for (int w = 0; w < 4; w++) {
                        double k = ease(s.k(w * 2.5, 18 + w * 2.5));
                        if (k <= 0 || k >= 1) continue;
                        halo(s.from.add(0, 0.15 + w * 0.45, 0), 9.5 * k, 0.7 - w * 0.12, 0xFF2545, 220 * (1 - k));
                    }
                    double k = ease(s.k(0, 14));
                    ball(s.from.add(0, 1, 0), 8 * k, 0xE01040, 55 * (1 - k));
                    for (int i = 0; i < 30; i++) {
                        Vec3 d = polar(i * Math.PI / 15, 1);
                        line(s.from.add(d.scale(9 * k)).add(0, 0.2, 0),
                                s.from.add(d.scale(9 * k + 1.2)).add(0, 0.9 * noise(i), 0), 0.04, 0xFF90A0,
                                230 * (1 - k));
                    }
                });

        anim("raio", 26).body("ceu")
                .snd("entity.lightning_bolt.thunder", 0, 2, 1.1).snd("block.respawn_anchor.deplete", 0, 1, 0.6)
                .dust("electric_spark", Where.AT, 0, 6, 16, 1.2, 0.4).flash(0xFFD0D8, 140, 0, 6).shake(3, 0, 10)
                .glow(s -> {
                    Vec3 sky = s.at.add(1.5, 18, -1);
                    double seed = Math.floor(s.age / 2) * 17;
                    double on = s.age < 14 ? 1 : 1 - s.k(14, 26);
                    bolt(sky, s.at, 2.2, 0.28, 0xC00028, 200 * on, seed);
                    bolt(sky, s.at, 2.2, 0.09, 0xFFF0F4, 255 * on, seed);
                    for (int i = 0; i < 6; i++) {
                        Vec3 end = s.at.add(polar(i * 1.05 + seed, 2.5 + noise(seed + i))).add(0, 0.1, 0);
                        bolt(s.at.add(0, 0.6, 0), end, 0.8, 0.05, 0xFF4060, 230 * on, seed + i * 5);
                        bolt(sky.lerp(s.at, 0.25 + i * 0.1), end.add(0, 4 + i, 0), 1.2, 0.04, 0xFF2040, 180 * on,
                                seed + i);
                    }
                    glow(s.at.add(0, 0.3, 0), 1.2 * on, 0xFF2040, 220 * on);
                });

        anim("cadeia", 34).body("apontar")
                .snd("block.beacon.power_select", 0, 1, 1.8).snd("entity.firework_rocket.twinkle", 4, 1, 0.7)
                .dust("electric_spark", Where.MID, 0, 16, 4, 0.5, 0.3)
                .glow(s -> {
                    double seed = Math.floor(s.age / 2) * 13;
                    bolt(s.hand(), s.mid(), 0.9, 0.09, 0xFF2040, s.a(255), seed);
                    bolt(s.hand(), s.mid(), 0.9, 0.03, 0xFFE0E8, s.a(255), seed);
                    glow(s.hand(), 0.3, 0xFF2040, s.a(230));
                    glow(s.mid(), 0.5, 0xFF2040, s.a(200));
                    Vec3 last = s.mid();
                    for (int i = 0; i < Math.min(s.near.size(), 6); i++) {
                        if (s.age < 3 + i * 2) break;
                        Vec3 next = s.near.get(i);
                        bolt(last, next, 1.1, 0.07, 0xFF2040, s.a(240), seed + i * 9);
                        bolt(last, next, 1.1, 0.025, 0xFFE0E8, s.a(240), seed + i * 9);
                        ring(next, X, Z, 0.5, 0.07, 10, s.time * 0.4, 0xFF5070, s.a(230));
                        last = next;
                    }
                });

        anim("implosao", 46).body("puxar")
                .snd("block.portal.trigger", 0, 0.5, 1.8).snd("entity.generic.explode", 24, 1.5, 1.3)
                .dust("reverse_portal", Where.AT, 0, 22, 14, 1, 1.5).shake(3, 24, 10).flash(0xFF2040, 90, 24, 8)
                .glow(s -> {
                    Vec3 c = s.at.add(0, 1.2, 0);
                    double in = 1 - ease(s.k(0, 23));
                    if (s.age < 24) {
                        for (int i = 0; i < 3; i++) {
                            double r = 7 * ((in + i / 3.0) % 1);
                            ring(c, X, Z, r, 0.1, 36, 0, 0xFF2040, 220 * (1 - r / 7));
                            ring(c, X, Y, r, 0.1, 36, 0, 0x900018, 180 * (1 - r / 7));
                        }
                        for (int i = 0; i < 40; i++) {
                            Vec3 d = dir(i, 40);
                            double r = 6 * ((in * 2 + noise(i)) % 1);
                            taper(c.add(d.scale(r)), c.add(d.scale(r + 1.1)), 0.05, 0.005, 0xFF5060, 230);
                        }
                        glow(c, 0.3 + 0.7 * s.k(0, 23), 0xD00030, 255);
                    } else {
                        double b = ease(s.k(24, 40));
                        ball(c, 4.5 * b, 0xFF2045, 150 * (1 - b));
                        for (int i = 0; i < 26; i++) {
                            Vec3 d = dir(i, 26);
                            taper(c.add(d.scale(5 * b)), c.add(d.scale(5 * b + 2 * (1 - b))), 0.14, 0.01, 0xFF4060,
                                    240 * (1 - b));
                        }
                    }
                })
                .solid(s -> {
                    if (s.age < 24) ball(s.at.add(0, 1.2, 0), 0.25 + 0.4 * s.k(0, 23), 0x08000A, 245);
                });

        anim("terremoto", 64).body("chao")
                .snd("entity.ravager.roar", 0, 1, 0.5).snd("entity.generic.explode", 2, 1, 0.5)
                .snd("block.stone.break", 12, 2, 0.5).snd("block.stone.break", 24, 2, 0.6)
                .snd("block.stone.break", 40, 2, 0.5).dust("campfire_cosy_smoke", Where.FROM, 0, 40, 3, 6, 0.01)
                .shake(3.5, 0, 55)
                .glow(s -> {
                    cracks(s.from.add(0, 0.07, 0), 10 * ease(s.k(0, 16)), 12, 3, 0.2, 0x901020, s.a(150));
                    cracks(s.from.add(0, 0.09, 0), 10 * ease(s.k(0, 16)), 12, 3, 0.05, 0xFF5030, s.a(150));
                    for (int w = 0; w < 5; w++) {
                        double k = s.k(w * 10, w * 10 + 20);
                        if (k > 0 && k < 1) halo(s.from.add(0, 0.2, 0), 10 * k, 0.35, 0xFF4020, 180 * (1 - k));
                    }
                })
                .solid(s -> {
                    for (int i = 0; i < 26; i++) {
                        double r = 2 + noise(i) * 8, up = s.pulse(r * 1.6 + i % 3 * 8, r * 1.6 + i % 3 * 8 + 22);
                        if (up <= 0) continue;
                        Vec3 foot = s.from.add(polar(i * 2.39996, r));
                        spike(foot, foot.add(noise(i + 1) - 0.5, (1 + noise(i + 2) * 1.6) * up, noise(i + 3) - 0.5),
                                0.45, 0x5A4038, 255);
                    }
                });

        anim("fogo_caos", 80).body("empurrar")
                .snd("entity.blaze.shoot", 0, 1.2, 0.6).snd("item.firecharge.use", 4, 1.5, 0.5)
                .dust("flame", Where.AT, 0, 40, 6, 4, 0.03).dust("lava", Where.AT, 4, 10, 6, 3, 0.1)
                .glow(s -> {
                    wisp(s.hand(), s.at, 0.5, 0.2, s.age * 1.2, 0xFF3010, 230 * (1 - s.k(6, 14)));
                    double r = 5 * ease(s.k(3, 16));
                    halo(s.at.add(0, 0.1, 0), r, 0.25, 0xFF2030, s.a(230));
                    for (int i = 0; i < 48; i++) {
                        double reach = i % 3 == 0 ? r : r * noise(i);
                        Vec3 foot = s.at.add(polar(i * 2.39996, reach));
                        double high = (0.7 + noise(i + 5) * 1.6) * (0.8 + 0.2 * Math.sin(s.time * 0.7 + i)) * s.fade;
                        wisp(foot, foot.add(0, high, 0), 0.22, 0.22, s.time * 0.6 + i, 0xD00828, s.a(170));
                        wisp(foot, foot.add(0, high * 0.6, 0), 0.12, 0.1, s.time * 0.8 + i, 0xFF9030, s.a(200));
                    }
                });

        anim("decapitar", 40).body("sombrio")
                .snd("item.trident.riptide_1", 8, 1, 0.5).snd("entity.wither.break_block", 12, 1, 1.2)
                .snd("block.bell.resonate", 0, 1.5, 0.6).flash(0x300000, 130, 12, 12).shake(2, 12, 8)
                .glow(s -> {
                    Vec3 r = s.face(s.head()), neck = s.at.add(0, s.h * 0.72, 0);
                    double cut = ease(s.k(9, 13)), big = 1.4 + s.w;
                    ring(neck, X, Z, s.w * 0.6, 0.05, 24, 0, 0xFF2040, 200 * (1 - cut) * s.k(0, 8));
                    for (int i = 0; i < 24; i++) {
                        double u = i / 24.0, v = (i + 1) / 24.0;
                        if (u > cut) break;
                        Vec3 a = neck.add(r.scale(big * (1 - 2 * u))).add(0, Math.sin(u * Math.PI) * 0.9 - 0.3, 0);
                        Vec3 b = neck.add(r.scale(big * (1 - 2 * v))).add(0, Math.sin(v * Math.PI) * 0.9 - 0.3, 0);
                        taper(a, b, 0.22 * Math.sin(u * Math.PI), 0.22 * Math.sin(v * Math.PI), 0xFFE8EC,
                                255 * (1 - s.k(16, 30)));
                        taper(a.add(0, 0.14, 0), b.add(0, 0.14, 0), 0.14, 0.14, 0xD00020, 220 * (1 - s.k(18, 34)));
                    }
                    icon(SKULL, s.top().add(0, 0.3 + s.k(12, 40), 0), s.face(s.top()), Y, 0.55, 0.035, 0xFF3048,
                            255 * s.pulse(12, 40));
                });
    }
}
