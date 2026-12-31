package dev.caos.caosmod.client.art;

import static dev.caos.caosmod.client.art.Art.anim;
import static dev.caos.caosmod.client.art.Brush.*;
import static dev.caos.caosmod.client.art.Shapes.*;

import dev.caos.caosmod.client.art.Art.Where;
import net.minecraft.world.phys.Vec3;

/** Capitulo 3: mente. */
final class Mind {
    static void add() {
        anim("medo", 160).body("sombrio")
                .snd("entity.warden.roar", 0, 0.8, 1.4).snd("ambient.cave", 6, 2, 0.6)
                .dust("squid_ink", Where.FROM, 0, 14, 10, 1, 0.15).flash(0x100008, 120, 0, 24)
                .solid(s -> {
                    double k = ease(s.k(0, 16)), gone = 1 - s.k(45, 70);
                    Vec3 c = s.from.add(0, 4, 0).subtract(s.flatLook().scale(1.5)), r = s.face(c);
                    disc(c, r, Y, 1.7 * k, 16, 0x0C0006, s.a(170 * gone));
                    for (int i = -4; i <= 4; i++) {
                        Vec3 top = c.add(r.scale(i * 0.36)).add(0, -0.5, 0);
                        wisp(top, top.add(r.scale(i * 0.4)).add(0, -3, 0), 0.4, 0.3, s.time * 0.2 + i, 0x140008,
                                s.a(190 * gone * k));
                    }
                })
                .glow(s -> {
                    double k = ease(s.k(4, 18)), gone = 1 - s.k(45, 70);
                    Vec3 c = s.from.add(0, 4.2, 0).subtract(s.flatLook().scale(1.4)), r = s.face(c);
                    for (int e = -1; e <= 1; e += 2) {
                        Vec3 eye = c.add(r.scale(e * 0.55));
                        line(eye.add(r.scale(e * 0.35)).add(0, 0.2 * k, 0), eye.subtract(r.scale(e * 0.25)), 0.1 * k,
                                0xFF1028, s.a(255 * gone));
                        glow(eye, 0.22, 0xFF0020, s.a(200 * gone));
                    }
                    for (int i = 0; i < 10; i++) {
                        Vec3 last = c.add(r.scale((i - 4.5) * 0.19)).add(0, -0.7, 0);
                        line(last, last.add(0, i % 2 == 0 ? -0.35 : -0.2, 0), 0.04, 0xFF4050, s.a(230 * gone * k));
                    }
                    for (Vec3 foe : s.near) {
                        icon(EXCLAIM, foe.add(0, 1.3, 0), s.face(foe), Y, 0.3, 0.04, 0xFF3040, s.a(220));
                    }
                });

        anim("sono", 400).body("mente")
                .snd("block.amethyst_block.chime", 0, 2, 0.5).snd("entity.fox.sleep", 12, 1.5, 0.8)
                .snd("entity.fox.sleep", 150, 1.2, 0.8).snd("entity.fox.sleep", 290, 1.2, 0.8)
                .dust("white_ash", Where.HEAD, 0, 30, 6, 0.6, 0)
                .glow(s -> {
                    Vec3 r = s.face(s.top());
                    for (int i = 0; i < 4; i++) {
                        double q = (s.age * 0.018 + i / 4.0) % 1;
                        Vec3 p = s.top().add(r.scale(0.2 + q * 0.9 + 0.1 * Math.sin(q * 9))).add(0, q * 1.4 - 0.3, 0);
                        icon(ZED, p, r, Y, 0.1 + q * 0.22, 0.028, 0xC0A0FF, s.a(250 * Math.sin(q * Math.PI)));
                    }
                    Vec3 moon = s.top().add(0, 0.9, 0);
                    icon(MOON, moon, r, Y, 0.45 * ease(s.k(0, 14)), 0.03, 0xD8C8FF, s.a(200));
                    for (int i = 0; i < 6; i++) {
                        Vec3 p = moon.add(polar(i * 1.05 + s.time * 0.03, 0.9)).add(0, noise(i) - 0.5, 0);
                        icon(STAR, p, s.face(p), Y, 0.07 + 0.03 * Math.sin(s.time * 0.2 + i), 0.012, 0xFFF0C0, s.a(210));
                    }
                    for (int i = 0; i < 3; i++) {
                        halo(s.at.add(0, 0.1 + i * 0.12, 0), s.w * 0.7 + i * 0.2 + 0.1 * Math.sin(s.time * 0.08 + i),
                                0.05, 0x8060D0, s.a(120));
                    }
                });

        anim("esquecimento", 44).body("mente")
                .snd("entity.illusioner.mirror_move", 0, 2, 0.8).snd("block.amethyst_block.resonate", 4, 1.5, 0.6)
                .dust("white_smoke", Where.FROM, 0, 14, 10, 6, 0.02).flash(0xF0E8FF, 90, 6, 18)
                .glow(s -> {
                    for (int w = 0; w < 3; w++) {
                        double k = ease(s.k(w * 6, 26 + w * 6));
                        halo(s.from.add(0, 1.6, 0), 14 * k, 0.3, 0xD0C0FF, 170 * (1 - k));
                    }
                    for (Vec3 foe : s.near) {
                        double q = ease(s.k(6, 40));
                        Vec3 p = foe.add(0, 1.1, 0);
                        icon(QUESTION, p.add(0, q * 0.6, 0), s.face(p), Y, 0.32, 0.035, 0xE0D0FF, s.a(250 * (1 - q * 0.6)));
                        for (int i = 0; i < 8; i++) {
                            cube(p.add(dir(i, 8).scale(q)).add(0, q * q, 0), 0.09 * (1 - q), i + q * 3, 0xC0B0F0,
                                    s.a(220 * (1 - q)));
                        }
                        wisp(p, s.chest(), 0.4, 0.025, s.time * 0.5, 0xD0C0FF, s.a(190 * s.pulse(4, 30)));
                    }
                });

        anim("furia", 300).body("abrir")
                .snd("entity.vindicator.celebrate", 0, 1.5, 0.6).snd("entity.ravager.roar", 4, 0.8, 1.3)
                .dust("angry_villager", Where.AT, 0, 300, 1, 6, 0).dust("damage_indicator", Where.AT, 0, 20, 4, 5, 0.1)
                .glow(s -> {
                    Vec3 c = s.at.add(0, 3, 0), r = s.face(c);
                    double beat = 1 + 0.18 * Math.sin(s.time * 0.5), k = ease(s.k(0, 10));
                    double fadeBig = 1 - s.k(50, 80);
                    for (int i = 0; i < 4; i++) {
                        double a = Math.PI / 4 + i * Math.PI / 2;
                        Vec3 out = r.scale(Math.cos(a)).add(0, Math.sin(a), 0);
                        Vec3 cross = r.scale(-Math.sin(a)).add(0, Math.cos(a), 0);
                        Vec3 p = c.add(out.scale(0.45 * beat * k));
                        line(p.add(cross.scale(0.35)), c.add(out.scale(0.2)), 0.1, 0xFF1810, s.a(255 * fadeBig));
                        line(p.subtract(cross.scale(0.35)), c.add(out.scale(0.2)), 0.1, 0xFF1810, s.a(255 * fadeBig));
                    }
                    halo(s.at.add(0, 0.1, 0), 10 * k, 0.12, 0xFF2010, s.a(150));
                    for (int i = 0; i < s.near.size(); i++) {
                        Vec3 a = s.near.get(i), b = s.near.get((i + 1) % s.near.size());
                        if (s.near.size() > 1) {
                            bolt(a, b, 0.7, 0.025, 0xFF3010, s.a(120 * (1 - s.k(40, 80))), Math.floor(s.age / 3) + i);
                        }
                        Vec3 up = a.add(0, 1.1, 0);
                        icon(EXCLAIM, up, s.face(up), Y, 0.2, 0.035, 0xFF2010, s.a(200));
                    }
                });

        anim("pesadelo", 400).body("mente")
                .snd("entity.phantom.ambient", 0, 1.5, 0.5).snd("entity.warden.heartbeat", 10, 2, 0.8)
                .snd("entity.warden.heartbeat", 40, 2, 0.8).snd("entity.warden.heartbeat", 70, 2, 0.8)
                .dust("sculk_soul", Where.MID, 0, 60, 1, 0.6, 0.02).dust("smoke", Where.HEAD, 0, 400, 1, 0.4, 0)
                .solid(s -> {
                    for (int i = 0; i < 9; i++) {
                        double a = i * Math.PI * 2 / 9 + s.time * 0.05;
                        Vec3 low = s.at.add(polar(a, s.w * 0.9));
                        wisp(low, s.top().add(polar(a + 1.5, 0.15)), 0.35, 0.14, s.time * 0.25 + i, 0x10001A,
                                s.a(200 * ease(s.k(0, 14)) * (1 - 0.6 * s.k(80, 120))));
                    }
                })
                .glow(s -> {
                    double gone = 1 - 0.7 * s.k(80, 120);
                    for (int i = 0; i < 4; i++) {
                        double a = i * Math.PI / 2 - s.time * 0.09;
                        Vec3 p = s.head().add(polar(a, s.w * 0.9 + 0.35)).add(0, 0.3 * Math.sin(s.time * 0.13 + i), 0);
                        Vec3 r = s.face(p);
                        if (i % 2 == 0) icon(MASK, p, r, Y, 0.28, 0.02, 0x9050D0, s.a(230 * gone));
                        else {
                            icon(EYE, p, r, Y, 0.3, 0.018, 0xC080FF, s.a(230 * gone));
                            glow(p, 0.06, 0xFF2060, s.a(230 * gone));
                        }
                    }
                    halo(s.at.add(0, 0.08, 0), s.w, 0.3, 0x500080, s.a(150 * gone));
                });

        anim("ler_mente", 100).reach(32).body("mente")
                .snd("block.beacon.power_select", 0, 1, 2).snd("block.sculk_sensor.clicking", 4, 2, 1.4)
                .dust("enchant", Where.HEAD, 0, 60, 6, 2.5, 0.8)
                .glow(s -> {
                    Vec3 third = s.from.add(0, 2.3, 0), r = s.face(third);
                    double open = ease(s.k(0, 10)) * (1 - s.k(80, 100));
                    icon(EYE, third, r, Y.scale(open), 0.5, 0.025, 0xFF60A0, s.a(255 * open));
                    glow(third, 0.1, 0xFF2070, s.a(240 * open));
                    for (int w = 0; w < 5; w++) {
                        double k = s.k(w * 9, w * 9 + 45);
                        if (k > 0 && k < 1) dome(s.from, 24 * k, 0, 0.05, 0xFF5090, 90 * (1 - k));
                    }
                    for (Vec3 p : s.near) {
                        wisp(third, p, 0.25, 0.018, s.time * 0.6, 0xFF80B0, s.a(150 * (1 - s.k(60, 100))));
                        ring(p, s.face(p), Y, 0.45 + 0.08 * Math.sin(s.time * 0.3), 0.04, 4, Math.PI / 4, 0xFF60A0, s.a(220));
                        icon(EYE, p.add(0, 1.1, 0), s.face(p), Y, 0.18, 0.015, 0xFF90C0, s.a(200));
                    }
                });

        anim("paralisia", 160).reach(6).body("apontar")
                .snd("block.chain.place", 0, 2, 0.5).snd("block.chain.place", 3, 2, 0.7)
                .snd("block.anvil.place", 6, 0.5, 1.6).snd("block.chain.break", 158, 2, 0.6)
                .dust("crit", Where.AT, 6, 12, 10, 4, 0.05)
                .glow(s -> {
                    halo(s.at.add(0, 0.1, 0), 6 * ease(s.k(0, 8)), 0.14, 0xA040FF, s.a(230));
                    for (int i = 0; i < s.near.size(); i++) {
                        Vec3 p = s.near.get(i), foot = p.add(0, -0.8, 0);
                        double k = ease(s.k(2 + i, 12 + i));
                        for (int c = 0; c < 4; c++) {
                            Vec3 ground = foot.add(polar(c * Math.PI / 2 + 0.8, 1.3));
                            chain(ground, ground.lerp(p, k), 0.09, 0xC070FF, s.a(230));
                        }
                        ring(p, X, Z, 0.5, 0.07, 16, 0, 0xD090FF, s.a(230 * k));
                        ring(p.add(0, 0.3, 0), X, Z, 0.42, 0.05, 16, 0, 0xA040FF, s.a(200 * k));
                        icon(LOCK, p.add(0, 1.2, 0), s.face(p), Y, 0.22, 0.022, 0xE0C0FF, s.a(230 * k));
                    }
                });

        anim("devocao", 1200).body("oferta")
                .snd("block.amethyst_block.chime", 0, 2, 0.9).snd("entity.allay.item_given", 8, 2, 0.6)
                .dust("heart", Where.ABOVE, 0, 40, 1, 0.5, 0)
                .glow(s -> {
                    double intro = 1 - s.k(30, 50);
                    wisp(s.hand(), s.head(), 0.4, 0.07, s.time * 0.6, 0xFF50A0, s.a(240 * intro));
                    wisp(s.hand(), s.head(), 0.4, 0.05, s.time * 0.6 + 3, 0xFFB0D0, s.a(240 * intro));
                    Vec3 big = s.mid(), r = s.face(big);
                    icon(HEART, big, r, Y, 0.3 + 1.2 * s.k(10, 34), 0.03, 0xFF60A0, 230 * s.pulse(10, 34));
                    Vec3 crown = s.top().add(0, 0.05 * Math.sin(s.time * 0.1), 0);
                    ring(crown, X, Z, 0.3, 0.05, 20, 0, 0xFF60A0, s.a(200));
                    for (int i = 0; i < 6; i++) {
                        Vec3 p = crown.add(polar(i * 1.047 + s.time * 0.05, 0.32));
                        spike(p, p.add(0, 0.2, 0), 0.05, 0xFF90C0, s.a(220));
                    }
                });

        anim("vozes", 100).body("apontar")
                .snd("entity.vex.ambient", 0, 1.5, 0.6).snd("entity.allay.ambient_without_item", 10, 1.5, 0.5)
                .snd("entity.vex.ambient", 30, 1.5, 0.8).snd("entity.allay.ambient_without_item", 55, 1.5, 0.6)
                .dust("note", Where.AT, 0, 100, 1, 1.5, 1)
                .glow(s -> {
                    Vec3 c = s.at.add(0, 1.4, 0);
                    glow(c, 0.35 + 0.1 * Math.sin(s.time * 0.6), 0x40E0C0, s.a(210));
                    for (int w = 0; w < 4; w++) {
                        double q = (s.age * 0.03 + w / 4.0) % 1;
                        ring(c, s.face(c), Y, 0.3 + q * 3, 0.05, 32, 0, 0x60F0D0, s.a(200 * (1 - q)));
                    }
                    for (int i = 0; i < 8; i++) {
                        double a = i * 0.785 + s.time * 0.08;
                        Vec3 p = c.add(polar(a, 1.6 + 0.5 * Math.sin(s.time * 0.1 + i))).add(0, Math.sin(a * 2 + i) * 0.8, 0);
                        icon(NOTE, p, s.face(p), Y, 0.2, 0.022, 0xA0FFE8, s.a(220));
                        wisp(p, c, 0.3, 0.02, s.time * 0.5 + i, 0x30C0A0, s.a(150));
                    }
                });
    }
}
