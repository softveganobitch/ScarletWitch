package dev.caos.caosmod.client.art;

import static dev.caos.caosmod.client.art.Art.anim;
import static dev.caos.caosmod.client.art.Brush.*;
import static dev.caos.caosmod.client.art.Shapes.*;

import dev.caos.caosmod.client.art.Art.Where;
import net.minecraft.world.phys.Vec3;

/** Capitulo 4: maldicoes. */
final class Curses {
    static void add() {
        anim("apodrecer", 300).body("apontar")
                .snd("entity.wither.shoot", 0, 0.7, 0.6).snd("entity.zombie.infect", 6, 1.5, 0.6)
                .dust("ash", Where.MID, 0, 300, 4, 0.7, 0).dust("large_smoke", Where.MID, 4, 14, 3, 0.4, 0.01)
                .solid(s -> {
                    wisp(s.hand(), s.mid(), 0.5, 0.14, s.age * 0.7, 0x0A0806, 230 * (1 - s.k(10, 20)));
                    for (int i = 0; i < 16; i++) {
                        double q = (s.age * 0.02 + noise(i)) % 1;
                        Vec3 p = s.at.add(polar(i * 2.4, s.w * (0.5 + noise(i + 2) * 0.3))).add(0, s.h * (1 - q), 0);
                        cube(p, 0.09 * (1 - q * 0.5), i, i % 3 == 0 ? 0x2A2018 : 0x14100C, s.a(240 * (1 - q)));
                    }
                    for (int i = 0; i < 5; i++) {
                        Vec3 foot = s.at.add(polar(i * 1.26, s.w));
                        Vec3 up = s.at.add(polar(i * 1.26 + 1, s.w * 0.55)).add(0, s.h * 0.7 * ease(s.k(4, 24)), 0);
                        wisp(foot, up, 0.2, 0.07, i, 0x1C140C, s.a(235));
                    }
                })
                .glow(s -> icon(SKULL, s.top().add(0, 0.2, 0), s.face(s.top()), Y, 0.3, 0.022, 0x808060,
                        220 * s.pulse(6, 60)));

        anim("veneno", 400).body("apontar")
                .snd("entity.spider.ambient", 0, 1, 1.6).snd("block.brewing_stand.brew", 4, 1.5, 0.7)
                .snd("block.bubble_column.bubble_pop", 40, 2, 0.6)
                .dust("item_slime", Where.MID, 0, 20, 4, 0.5, 0.1).dust("sneeze", Where.HEAD, 0, 400, 1, 0.3, 0)
                .glow(s -> {
                    Vec3 d = s.mid().subtract(s.hand()), r = s.face(s.mid());
                    double k = ease(s.k(0, 8));
                    Vec3 head = s.hand().add(d.scale(k));
                    wisp(s.hand(), head, 0.55, 0.09, s.age, 0x40E030, 240 * (1 - s.k(10, 18)));
                    for (int e = -1; e <= 1; e += 2) {
                        Vec3 fang = s.mid().add(r.scale(e * 0.35)).add(0, 0.5, 0);
                        spike(fang, fang.add(r.scale(-e * 0.2)).add(0, -0.55, 0), 0.09, 0xD0FFB0, 250 * s.pulse(7, 24));
                    }
                    for (int i = 0; i < 12; i++) {
                        double q = (s.age * 0.025 + noise(i)) % 1;
                        Vec3 p = s.at.add(polar(i * 2.4, s.w * 0.7)).add(0, q * (s.h + 0.3), 0);
                        ring(p, s.face(p), Y, 0.03 + q * 0.07, 0.015, 10, 0, 0x70FF40, s.a(200 * (1 - q)));
                    }
                    Vec3 up = s.top().add(0, 0.2, 0);
                    icon(DROP, up, s.face(up), Y, 0.22, 0.022, 0x60F030, s.a(200));
                });

        anim("azar", 160).body("apontar")
                .snd("entity.witch.celebrate", 0, 1.5, 0.7).snd("entity.cat.hiss", 6, 1.5, 0.6)
                .snd("block.note_block.bass", 14, 2, 0.6).snd("block.note_block.bass", 20, 2, 0.5)
                .dust("witch", Where.MID, 0, 40, 4, 0.6, 0)
                .glow(s -> {
                    Vec3 up = s.top().add(0, 0.55, 0), r = s.face(up);
                    double fall = s.k(20, 44);
                    icon(CLOVER, up.add(r.scale(-0.3 * fall)).add(0, -fall * 0.8, 0), r, Y, 0.35, 0.028, 0x509030,
                            s.a(240 * (1 - fall)));
                    line(up.add(r.scale(0.45)).add(0, 0.45, 0), up.subtract(r.scale(0.45)).add(0, -0.45, 0), 0.045,
                            0xFF1020, 250 * s.pulse(16, 46));
                    line(up.add(r.scale(-0.45)).add(0, 0.45, 0), up.subtract(r.scale(-0.45)).add(0, -0.45, 0), 0.045,
                            0xFF1020, 250 * s.pulse(16, 46));
                    for (int i = 0; i < 7; i++) {
                        double a = i * 0.9 + s.time * 0.11;
                        Vec3 p = s.mid().add(polar(a, s.w + 0.25)).add(0, Math.sin(a * 1.7) * 0.6, 0);
                        rune(i + 70, p, s.face(p), Y, 0.13, 0.014, 0x8040A0, s.a(200));
                    }
                });

        anim("fraqueza", 900).body("puxar")
                .snd("entity.elder_guardian.curse", 0, 0.5, 1.6).snd("block.beacon.deactivate", 2, 1.5, 0.6)
                .dust("falling_obsidian_tear", Where.MID, 0, 40, 3, 0.5, 0)
                .glow(s -> {
                    for (int i = 0; i < 8; i++) {
                        wisp(s.mid().add(dir(i, 8).scale(s.w * 0.6)), s.hand(), 0.3, 0.05, -s.time * 0.7 + i, 0x6070C0,
                                230 * s.pulse(i, 30 + i));
                    }
                    for (int i = 0; i < 3; i++) {
                        double q = (s.age * 0.025 + i / 3.0) % 1;
                        Vec3 p = s.mid().add(polar(i * 2.1, s.w + 0.15)).add(0, s.h * 0.5 - q * s.h, 0);
                        icon(ARROW_UP, p, s.face(p), Y.scale(-1), 0.2, 0.028, 0x7080E0, s.a(220 * Math.sin(q * Math.PI)));
                    }
                });

        anim("chumbo", 600).body("chao")
                .snd("block.anvil.land", 8, 1.5, 0.5).snd("block.chain.place", 0, 2, 0.5)
                .dust("poof", Where.AT, 8, 10, 14, 0.8, 0.04).shake(1.6, 8, 8)
                .solid(s -> {
                    double k = Math.pow(s.k(0, 8), 2);
                    for (int i = 0; i < 2; i++) {
                        Vec3 weight = s.at.add(polar(i * Math.PI + 0.6, s.w * 1.1)).add(0, 0.22 + 4 * (1 - k), 0);
                        ball(weight, 0.25, 0x383C46, s.a(255));
                        chain(weight, s.at.add(0, 0.25, 0), 0.07, 0x6A7080, s.a(255));
                    }
                })
                .glow(s -> {
                    ring(s.at.add(0, 0.25, 0), X, Z, s.w * 0.5, 0.06, 14, 0, 0x8090B0, s.a(220));
                    cracks(s.at.add(0, 0.05, 0), 1.5, 7, 5, 0.07, 0x6070A0, 220 * (1 - s.k(30, 60)) * s.k(8, 9));
                });

        anim("cegueira", 100).body("abrir")
                .snd("entity.squid.squirt", 0, 2, 0.6).snd("entity.warden.nearby_closer", 4, 1.5, 0.8)
                .dust("squid_ink", Where.AT, 0, 30, 14, 3, 0.05).dust("large_smoke", Where.AT, 0, 20, 6, 3, 0.02)
                .solid(s -> {
                    double k = ease(s.k(0, 14));
                    ball(s.at.add(0, 1.3, 0), 3.5 * k, 0x040006, s.a(90 * (1 - s.k(50, 100))));
                    for (int i = 0; i < 18; i++) {
                        Vec3 c = s.at.add(0, 1.3, 0).add(dir(i, 18).scale(2.6 * k));
                        wisp(c, c.add(dir((i + 5) % 18, 18).scale(1.6)), 0.5, 0.35, s.time * 0.12 + i, 0x08000C,
                                s.a(200 * (1 - s.k(60, 100))));
                    }
                })
                .glow(s -> {
                    for (Vec3 p : s.near) {
                        Vec3 eyes = p.add(0, 0.55, 0), r = s.face(p);
                        taper(eyes.subtract(r.scale(0.45)), eyes.add(r.scale(0.45)), 0.09, 0.09, 0x700010, s.a(230));
                        icon(PLUS, eyes, r, Y, 0.09, 0.015, 0xFF2040, s.a(230));
                    }
                    ring(s.at.add(0, 0.08, 0), X, Z, 6 * ease(s.k(0, 14)), 0.1, 40, 0, 0x60001C, s.a(220));
                });

        anim("marca", 120).body("apontar")
                .snd("entity.evoker.prepare_attack", 0, 1.5, 0.7).snd("block.note_block.bit", 40, 2, 0.6)
                .snd("block.note_block.bit", 60, 2, 0.8).snd("block.note_block.bit", 74, 2, 1.0)
                .snd("block.note_block.bit", 85, 2, 1.3).snd("block.note_block.bit", 93, 2, 1.6)
                .snd("entity.generic.explode", 100, 1.5, 1.1).shake(3, 100, 10).flash(0xFF1010, 110, 100, 8)
                .dust("lava", Where.MID, 100, 103, 10, 1, 0.1)
                .glow(s -> {
                    if (s.age < 100) {
                        Vec3 c = s.mid(), r = s.face(c);
                        double beat = 0.5 + 0.5 * Math.sin(s.age * s.age * 0.006);
                        double k = ease(s.k(0, 8));
                        ring(c, r, Y, (0.55 + 0.5 * (1 - k)) * (s.w + 0.4), 0.06, 32, 0, 0xFF1020, 255);
                        icon(STAR, c, r, Y, (s.w + 0.3) * 0.55, 0.025, 0xFF3040, 160 + 95 * beat);
                        ring(s.at.add(0, 0.08, 0), X, Z, 2 * (1 - s.k(0, 100)) + 0.3, 0.09, 32, 0, 0xFF1020, 230);
                        glow(s.top().add(0, 0.2, 0), 0.1 + 0.1 * beat, 0xFF0018, 255);
                    } else {
                        double b = ease(s.k(100, 118));
                        ball(s.mid(), 4 * b, 0xFF1818, 170 * (1 - b));
                        for (int w = 0; w < 2; w++) {
                            ring(s.mid(), w == 0 ? X : Z, Y, 5 * b, 0.2, 40, 0, 0xFF3020, 230 * (1 - b));
                        }
                        icon(STAR, s.mid(), s.face(s.mid()), Y, 1 + 3 * b, 0.08 * (1 - b), 0xFFB0A0, 255 * (1 - b));
                    }
                });

        anim("ligacao", 200).body("abrir")
                .snd("block.chain.place", 0, 2, 0.6).snd("entity.warden.heartbeat", 0, 2, 1)
                .snd("entity.warden.heartbeat", 40, 2, 1).snd("entity.warden.heartbeat", 80, 2, 1)
                .snd("entity.warden.heartbeat", 120, 2, 1).snd("entity.warden.heartbeat", 160, 2, 1)
                .glow(s -> {
                    Vec3 heart = s.top().add(0, 0.2, 0);
                    double beat = s.age % 20 < 4 ? 1.35 : 1;
                    icon(HEART, heart, s.face(heart), Y, 0.3 * beat, 0.03, 0xE00050, s.a(240));
                    for (Vec3 p : s.near) {
                        chain(s.mid(), s.mid().lerp(p, ease(s.k(0, 14))), 0.08, 0xC00048, s.a(210));
                        double q = (s.age % 20) / 20.0;
                        glow(s.mid().lerp(p, q), 0.14, 0xFF2070, s.a(240));
                        ring(p, X, Z, 0.45, 0.06, 12, -s.time * 0.2, 0xE00050, s.a(210));
                    }
                });

        anim("dreno", 110).body("puxar")
                .snd("entity.evoker.prepare_wololo", 0, 1, 1.4).snd("entity.generic.drink", 20, 1, 0.5)
                .snd("entity.generic.drink", 50, 1, 0.6).snd("entity.generic.drink", 80, 1, 0.7)
                .dust("damage_indicator", Where.MID, 0, 100, 1, 0.3, 0.1).dust("heart", Where.HAND, 80, 100, 1, 0.3, 0)
                .glow(s -> {
                    Vec3 end = s.hand();
                    for (int i = 0; i < 3; i++) {
                        wisp(s.mid(), end, 0.4 + 0.1 * i, 0.05, -s.time * 0.8 + i * 2, 0xB00020, s.a(220));
                    }
                    for (int i = 0; i < 9; i++) {
                        double q = (s.age * 0.05 + i / 9.0) % 1;
                        Vec3 p = s.mid().lerp(end, q).add(0, Math.sin(q * Math.PI) * 0.7, 0)
                                .add(polar(i * 2.4, 0.3 * Math.sin(q * Math.PI)));
                        glow(p, 0.09 + 0.04 * (i % 2), 0xFF1838, s.a(240));
                    }
                    ring(s.mid(), s.face(s.mid()), Y, s.w * 0.8 * (1 - 0.5 * ((s.age / 10) % 1)), 0.05, 24, 0, 0x900018,
                            s.a(220));
                    glow(end, 0.25, 0xFF2040, s.a(220));
                });

        anim("levitar_alvo", 100).body("erguer")
                .snd("entity.shulker.shoot", 0, 1.5, 0.7).snd("entity.breeze.whirl", 8, 1.5, 0.8)
                .dust("end_rod", Where.AT, 0, 90, 1, 0.5, 0.04)
                .glow(s -> {
                    for (int i = 0; i < 3; i++) {
                        spiral(s.at.add(0, -1.6, 0), 1.6, 0.1, s.w * 0.9, 1.5, -s.time * 0.35 + i * 2.1, 0.035,
                                0xFFA0D0, s.a(200));
                        double q = (s.age * 0.035 + i / 3.0) % 1;
                        halo(s.at.add(0, q * s.h - 0.2, 0), s.w * (0.9 - q * 0.3), 0.07, 0xFF60B0,
                                s.a(220 * Math.sin(q * Math.PI)));
                    }
                    for (int e = -1; e <= 1; e += 2) {
                        icon(WING, s.mid(), s.face(s.mid()).scale(e), Y, 0.6 + 0.1 * Math.sin(s.time * 0.5), 0.022,
                                0xFFD0E8, s.a(200));
                    }
                });
    }
}
