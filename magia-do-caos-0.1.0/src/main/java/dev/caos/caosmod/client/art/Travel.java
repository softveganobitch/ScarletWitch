package dev.caos.caosmod.client.art;

import static dev.caos.caosmod.client.art.Art.anim;
import static dev.caos.caosmod.client.art.Brush.*;
import static dev.caos.caosmod.client.art.Shapes.*;

import dev.caos.caosmod.client.art.Art.Where;
import net.minecraft.world.phys.Vec3;

/** Capitulo 7: movimento. */
final class Travel {
    /** Corpo se desfazendo em tiras que sobem. */
    private static void shred(S s, Vec3 base, double k, int color, double alpha) {
        for (int i = 0; i < 16; i++) {
            Vec3 p = base.add(polar(i * 2.4, 0.3 + k * noise(i))).add(0, i * 0.12 + k * 2 * noise(i + 1), 0);
            line(p, p.add(0, 0.2 + k * 0.7, 0), 0.05 * (1 - k), color, alpha * (1 - k));
        }
    }

    static void add() {
        anim("teleporte", 26).body("cruzar")
                .snd("entity.enderman.teleport", 0, 1.5, 0.7).snd("block.respawn_anchor.deplete", 2, 1, 1.6)
                .dust("reverse_portal", Where.ORIGIN, 0, 4, 30, 0.6, 0.3).flash(0xFF2040, 90, 0, 7)
                .glow(s -> {
                    double k = s.k(0, 20);
                    shred(s, s.origin, k, 0xFF2040, 240);
                    bolt(s.origin.add(0, 1, 0), s.at.add(0, 1, 0), 0.8, 0.07, 0xFF4060, 230 * (1 - s.k(3, 12)), 4);
                    for (int i = 0; i < 2; i++) {
                        Vec3 c = i == 0 ? s.origin : s.at;
                        ring(c.add(0, 1, 0), s.face(c), Y.scale(1.8), 0.6 * s.pulse(0, 22), 0.07, 32, 0, 0xFF3050, 240);
                    }
                    halo(s.at.add(0, 0.09, 0), 2 * ease(k), 0.14, 0xFF2040, 230 * (1 - k));
                    column(s.at, 0.6, 2.6, 0xFF2040, 160 * (1 - k));
                });

        anim("trocar", 30).fixed().body("puxar")
                .snd("entity.enderman.teleport", 0, 1.5, 1.1).snd("entity.illusioner.mirror_move", 2, 2, 0.8)
                .dust("portal", Where.ORIGIN, 0, 8, 20, 0.6, 0.6).dust("portal", Where.MID, 0, 8, 20, 0.6, 0.6)
                .flash(0x8030FF, 90, 0, 8)
                .glow(s -> {
                    double k = ease(s.k(0, 16));
                    Vec3 a = s.origin.add(0, 1, 0), b = s.at.add(0, 1, 0), m = a.lerp(b, 0.5);
                    Vec3 axis = b.subtract(a), r = side(axis.normalize());
                    for (int e = -1; e <= 1; e += 2) {
                        Vec3 last = null;
                        for (int i = 0; i <= 24; i++) {
                            double u = i / 24.0;
                            Vec3 p = (e > 0 ? a.lerp(b, u) : b.lerp(a, u)).add(r.scale(e * Math.sin(u * Math.PI) * 2))
                                    .add(0, Math.sin(u * Math.PI) * e * 0.6, 0);
                            if (last != null && u <= k) line(last, p, 0.09, e > 0 ? 0xC040FF : 0xFF2050, s.a(220));
                            if (Math.abs(u - k) < 0.022) glow(p, 0.35, e > 0 ? 0xC040FF : 0xFF2050, s.a(240));
                            last = p;
                        }
                    }
                    ring(m, r, Y, 0.3 + k, 0.06, 24, s.age * 0.4, 0xD080FF, s.a(220 * (1 - k)));
                });

        anim("puxar", 26).body("puxar")
                .snd("entity.fishing_bobber.retrieve", 0, 2, 0.5).snd("block.chain.hit", 2, 2, 0.6)
                .dust("crit", Where.MID, 0, 14, 4, 0.3, 0.1)
                .glow(s -> {
                    Vec3 end = s.mid();
                    for (int i = 0; i < 3; i++) {
                        wisp(s.hand(), end, 0.3, 0.07, -s.age * 1.6 + i * 2, 0xFF2545, s.a(240));
                    }
                    ring(end, s.face(end), Y, s.w * 0.7, 0.09, 20, 0, 0xFF5070, s.a(240));
                    ring(end.add(0, 0.25, 0), X, Z, s.w * 0.65, 0.07, 20, 0, 0xFF2040, s.a(230));
                    icon(HAND, s.hand(), s.face(s.hand()), Y, 0.35, 0.028, 0xFF4060, s.a(240));
                });

        anim("salto", 36).body("chao")
                .snd("entity.breeze.jump", 0, 2, 0.8).snd("entity.firework_rocket.launch", 0, 1.5, 0.6)
                .dust("gust", Where.ORIGIN, 0, 1, 2, 0.3, 0).dust("end_rod", Where.FROM, 0, 24, 3, 0.4, 0.02)
                .glow(s -> {
                    double k = ease(s.k(0, 14));
                    halo(s.origin.add(0, 0.1, 0), 4 * k, 0.3, 0xFF5060, 230 * (1 - k));
                    cracks(s.origin.add(0, 0.06, 0), 2.6, 9, 8, 0.13, 0xD01030, 220 * (1 - s.k(14, 36)));
                    wisp(s.origin.add(0, 0.3, 0), s.from.add(0, 0.8, 0), 0.5, 0.2, s.age, 0xE01838, s.a(200));
                    for (int i = 0; i < 8; i++) {
                        Vec3 p = s.from.add(polar(i * 0.785, 0.7)).add(0, 0.6, 0);
                        line(p, p.subtract(s.look.scale(1.6)), 0.03, 0xFFB0B8, s.a(220));
                    }
                });

        anim("celeridade", 1200).body("cruzar")
                .snd("entity.breeze.slide", 0, 2, 1.4).snd("block.beacon.power_select", 0, 1, 1.9)
                .dust("electric_spark", Where.FROM, 0, 30, 4, 0.6, 0.3)
                .glow(s -> {
                    double gone = 1 - s.k(30, 50);
                    for (int i = 0; i < 3; i++) {
                        spiral(s.from, 1.9, 0.75, 0.75, 1, -s.time * 0.9 + i * 2.1, 0.035, 0xFFE030, s.a(220 * gone));
                        bolt(s.from.add(polar(i * 2.1, 0.9)), s.from.add(polar(i * 2.1 + 1, 0.4)).add(0, 1.8, 0), 0.5, 0.03,
                                0xFFF0A0, s.a(230 * gone), Math.floor(s.age / 2) + i);
                    }
                    Vec3 back = s.from.subtract(s.flatLook().scale(0.5));
                    Vec3 r = side(s.flatLook());
                    for (int e = -1; e <= 1; e += 2) {
                        Vec3 foot = back.add(r.scale(e * 0.25)).add(0, 0.2, 0);
                        icon(WING, foot, r.scale(e), Y, 0.3, 0.018, 0xFFE040, s.a(210));
                    }
                });

        anim("pluma", 3600).body("abrir")
                .snd("entity.phantom.flap", 0, 2, 1.4).snd("block.amethyst_block.chime", 4, 1.5, 2)
                .dust("white_ash", Where.FROM, 0, 30, 8, 1, 0)
                .glow(s -> {
                    double gone = 1 - s.k(40, 60);
                    for (int i = 0; i < 14; i++) {
                        double q = (s.age * 0.015 + noise(i)) % 1;
                        Vec3 p = s.from.add(polar(i * 2.4 + Math.sin(s.age * 0.08 + i) * 0.4, 0.7 + noise(i + 3) * 0.8))
                                .add(0, 3 * (1 - q), 0);
                        leaf(p, polar(i + Math.sin(s.age * 0.1 + i), 1), 0.38, Math.sin(s.age * 0.12 + i), 0xF8F4FF,
                                230 * gone);
                        line(p.subtract(polar(i + Math.sin(s.age * 0.1 + i), 0.19)),
                                p.add(polar(i + Math.sin(s.age * 0.1 + i), 0.19)), 0.006, 0xC0B8E0, 240 * gone);
                    }
                    Vec3 back = s.from.add(0, 1.3, 0).subtract(s.flatLook().scale(0.3));
                    for (int e = -1; e <= 1; e += 2) {
                        icon(WING, back, side(s.flatLook()).scale(e), Y, 1.1 * ease(s.k(0, 14)), 0.025, 0xE8E0FF,
                                230 * gone);
                    }
                });

        anim("marcar", 60).body("chao")
                .snd("block.enchantment_table.use", 0, 2, 0.7).snd("item.lodestone_compass.lock", 8, 2, 1)
                .dust("enchant", Where.ORIGIN, 0, 30, 10, 1.5, 1)
                .glow(s -> {
                    Vec3 c = s.origin.add(0, 0.09, 0);
                    double k = ease(s.k(0, 14));
                    halo(c, 1.5 * k, 0.09, 0xFFC040, s.a(240));
                    halo(c, 1.15 * k, 0.04, 0xFFE090, s.a(220));
                    for (int i = 0; i < 4; i++) {
                        Vec3 d = polar(i * Math.PI / 2, 1);
                        spike(c.add(d.scale(1.2 * k)), c.add(d.scale(2.1 * k)), 0.12, 0xFFB030, s.a(230));
                    }
                    for (int i = 0; i < 8; i++) {
                        double a = i * 0.785;
                        rune(i + 90, c.add(polar(a, 1.32 * k)), polar(a + 1.57, 1), polar(a, 1), 0.13, 0.014, 0xFFD870,
                                s.a(230));
                    }
                    double drop = Math.pow(s.k(10, 20), 2);
                    Vec3 tip = s.origin.add(0, 4 - 4 * drop, 0);
                    spike(tip.add(0, 1, 0), tip, 0.22, 0xFFC850, 250 * s.pulse(8, 58));
                    ball(tip.add(0, 1.1, 0), 0.2, 0xFFE8B0, 200 * s.pulse(8, 58));
                });

        anim("voltar", 34).body("puxar")
                .snd("item.chorus_fruit.teleport", 0, 2, 0.6).snd("block.bell.resonate", 0, 1, 1.6)
                .dust("reverse_portal", Where.FROM, 0, 10, 30, 0.6, 0.4).flash(0xFFC040, 90, 0, 10)
                .glow(s -> {
                    Vec3 c = s.from.add(0, 1.2, 0), r = s.face(c);
                    double gone = 1 - s.k(18, 34), turn = -s.age * 0.5;
                    icon(CLOCK, c, r, Y, 1.1 * ease(s.k(0, 8)), 0.025, 0xFFC850, 220 * gone);
                    line(c, c.add(r.scale(Math.sin(turn) * 0.8)).add(0, Math.cos(turn) * 0.8, 0), 0.03, 0xFFE8B0,
                            240 * gone);
                    line(c, c.add(r.scale(Math.sin(turn / 12) * 0.5)).add(0, Math.cos(turn / 12) * 0.5, 0), 0.045,
                            0xFFE8B0, 240 * gone);
                    shred(s, s.from, 1 - s.k(0, 16), 0xFFC850, 230);
                });

        anim("lar", 50).body("abrir")
                .snd("block.portal.travel", 0, 0.3, 1.8).snd("block.wooden_door.open", 4, 2, 0.8)
                .snd("block.wooden_door.close", 30, 2, 0.8).dust("cherry_leaves", Where.FROM, 0, 30, 4, 1.5, 0)
                .flash(0xFFE0B0, 130, 0, 18)
                .glow(s -> {
                    Vec3 c = s.from.add(s.flatLook().scale(1.6)).add(0, 1.2, 0), r = s.face(c);
                    double k = ease(s.k(0, 12)), gone = 1 - s.k(34, 50);
                    Vec3 w = r.scale(0.7 * k), h = Y.scale(1.3);
                    quad(c.subtract(w).subtract(h), c.add(w).subtract(h), c.add(w).add(h), c.subtract(w).add(h), 0xFFA850,
                            110 * gone);
                    line(c.subtract(w).subtract(h), c.subtract(w).add(h), 0.05, 0xFFE0A0, 240 * gone);
                    line(c.add(w).subtract(h), c.add(w).add(h), 0.05, 0xFFE0A0, 240 * gone);
                    line(c.subtract(w).add(h), c.add(w).add(h), 0.05, 0xFFE0A0, 240 * gone);
                    icon(HOUSE, c, r, Y, 0.45, 0.035, 0xFFF4D0, 250 * gone);
                    for (int i = 0; i < 10; i++) {
                        wisp(c, c.add(dir(i, 10).scale(1.8)), 0.2, 0.04, s.age * 0.4 + i, 0xFFC060, 170 * gone * k);
                    }
                });
    }
}
