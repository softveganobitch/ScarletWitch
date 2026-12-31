package dev.caos.caosmod.client.art;

import static dev.caos.caosmod.client.art.Art.anim;
import static dev.caos.caosmod.client.art.Brush.*;
import static dev.caos.caosmod.client.art.Shapes.*;

import dev.caos.caosmod.client.art.Art.Where;
import net.minecraft.world.phys.Vec3;

/** Capitulo 9: materia. */
final class Matter {
    static void add() {
        anim("ponte", 600).body("empurrar")
                .snd("block.amethyst_block.place", 0, 2, 0.8).snd("block.amethyst_block.place", 4, 2, 1)
                .snd("block.amethyst_block.place", 8, 2, 1.2).snd("block.amethyst_block.place", 12, 2, 1.5)
                .snd("block.glass.break", 598, 1.5, 0.8)
                .glow(s -> {
                    Vec3 d = s.flatLook(), r = side(d);
                    for (int i = 0; i < 24; i++) {
                        double k = s.k(i * 0.6, i * 0.6 + 6);
                        if (k <= 0) continue;
                        Vec3 c = s.origin.add(d.scale(i)).add(0, -0.3, 0);
                        double flashNew = 1 - s.k(i * 0.6 + 6, i * 0.6 + 16);
                        for (int e = -1; e <= 1; e += 2) {
                            Vec3 p = c.add(r.scale(e * 1.6));
                            line(p, p.add(d.scale(0.9)), 0.05, 0xFF3050, s.a(220));
                            if (i % 4 == 0) rune(i, p.add(0, 0.7, 0), d, Y, 0.3, 0.025, 0xFF8090, s.a(200));
                        }
                        frame(c, 1 + (1 - k) * 1.5, Math.atan2(d.z, d.x), 0.02, 0xFFA0B0, s.a(230 * flashNew));
                    }
                });

        anim("muralha", 600).body("erguer")
                .snd("block.stone.place", 0, 2, 0.5).snd("entity.ravager.step", 4, 2, 0.6)
                .snd("block.nether_wood.place", 8, 2, 0.6).dust("crimson_spore", Where.AT, 0, 30, 20, 4, 0)
                .shake(1.5, 0, 14)
                .glow(s -> {
                    Vec3 d = s.flatLook(), r = side(d), c = s.at.subtract(d.scale(0.8));
                    double up = ease(s.k(0, 16));
                    line(c.subtract(r.scale(4.8)).add(0, 5.2 * up, 0), c.add(r.scale(4.8)).add(0, 5.2 * up, 0), 0.08,
                            0xFF2040, s.a(230));
                    line(c.subtract(r.scale(4.8)).add(0, 0.08, 0), c.add(r.scale(4.8)).add(0, 0.08, 0), 0.1, 0xFF2040,
                            s.a(230));
                    for (int i = -4; i <= 4; i++) {
                        Vec3 foot = c.add(r.scale(i));
                        double pulse = 0.5 + 0.5 * Math.sin(s.time * 0.1 + i);
                        rune(i + 20, foot.add(0, 2.5 * up, 0), r, Y, 0.38, 0.03, 0xFF5060, s.a((110 + 130 * pulse) * up));
                        wisp(foot, foot.add(0, 6 * up, 0), 0.2, 0.08, s.time * 0.5 + i, 0xD01030,
                                s.a(220 * (1 - s.k(14, 34))));
                    }
                });

        anim("escada", 600).body("erguer")
                .snd("block.note_block.chime", 0, 2, 0.6).snd("block.note_block.chime", 3, 2, 0.75)
                .snd("block.note_block.chime", 6, 2, 0.9).snd("block.note_block.chime", 9, 2, 1.1)
                .snd("block.note_block.chime", 12, 2, 1.35).snd("block.note_block.chime", 15, 2, 1.6)
                .dust("end_rod", Where.FROM, 0, 20, 2, 1, 0.03)
                .glow(s -> {
                    Vec3 d = s.flatLook(), r = side(d);
                    for (int i = 1; i <= 16; i++) {
                        double k = ease(s.k(i, i + 8));
                        if (k <= 0) continue;
                        Vec3 c = s.origin.add(d.scale(i)).add(0, i - 0.9 - (1 - k) * 2, 0);
                        line(c.add(r.scale(1.5)), c.subtract(r.scale(1.5)), 0.04, 0xFF5070, s.a(230));
                        for (int e = -1; e <= 1; e += 2) glow(c.add(r.scale(e * 1.6)), 0.14, 0xFF2040, s.a(220));
                        icon(STAR, c.add(0, 0.05, 0), r, d, 0.3, 0.015, 0xFFB0C0, s.a(230 * (1 - s.k(i + 10, i + 24))));
                    }
                });

        anim("prisao", 400).body("chao")
                .snd("block.anvil.place", 0, 1.5, 0.5).snd("block.respawn_anchor.charge", 2, 2, 0.6)
                .snd("block.chain.place", 8, 2, 0.5).snd("block.respawn_anchor.deplete", 398, 2, 0.8)
                .dust("falling_obsidian_tear", Where.ABOVE, 0, 400, 2, 2, 0).dust("portal", Where.MID, 0, 40, 10, 2, 1)
                .shake(2, 0, 10)
                .glow(s -> {
                    double k = ease(s.k(0, 10));
                    frame(s.at.add(0, 1.6, 0), 5.3, 0, 0.07, 0x9030FF, s.a(230 * k));
                    for (int i = 0; i < 4; i++) {
                        Vec3 corner = s.at.add(polar(i * Math.PI / 2 + 0.785, 3.7));
                        chain(corner.add(0, 6 * (1 - k), 0), s.at.add(0, 3.6, 0), 0.14, 0xA050FF, s.a(220));
                        rune(i + 5, corner.add(0, 1.4, 0), s.face(corner), Y, 0.5, 0.04, 0xC080FF, s.a(220));
                    }
                    Vec3 top = s.at.add(0, 5, 0);
                    icon(LOCK, top, s.face(top), Y, 0.8 * k, 0.06, 0xD0A0FF, s.a(245));
                });

        anim("demolir", 40).body("sombrio")
                .snd("entity.wither.break_block", 2, 2, 0.6).snd("entity.generic.explode", 2, 1, 1.5)
                .dust("large_smoke", Where.AT, 4, 10, 16, 2, 0.02).shake(3, 2, 12)
                .glow(s -> {
                    double k = ease(s.k(0, 6)), b = ease(s.k(6, 24));
                    frame(s.at, 6.4 * k, 0, 0.09, 0xFF2040, s.a(250 * (1 - s.k(14, 28))));
                    halo(s.at.add(0, 0.1, 0), 5 * b, 0.25, 0xFF3050, s.a(220 * (1 - b)));
                    ball(s.at, 3.5 * (1 - b) * s.k(4, 6), 0x900020, s.a(120));
                })
                .solid(s -> {
                    double b = s.k(3, 34);
                    for (int i = 0; i < 40; i++) {
                        Vec3 p = s.at.add(dir(i, 40).scale(1 + 4 * ease(b)));
                        cube(p.add(0, b * 1.5, 0), 0.5 * (1 - b), i + s.age * 0.2,
                                i % 4 == 0 ? 0x801020 : 0x4A4448, s.a(255 * (1 - b * b)));
                    }
                });

        anim("colher", 46).body("puxar")
                .snd("block.amethyst_cluster.break", 2, 2, 1).snd("entity.item.pickup", 14, 2, 0.6)
                .snd("entity.item.pickup", 18, 2, 0.9).snd("entity.item.pickup", 22, 2, 1.3)
                .dust("wax_on", Where.AT, 0, 20, 12, 2.5, 0.5)
                .glow(s -> {
                    frame(s.at, 4.4 * ease(s.k(0, 8)), s.age * 0.05, 0.05, 0xFFC040, s.a(240 * (1 - s.k(16, 30))));
                    for (int i = 0; i < 20; i++) {
                        double q = ease(s.k(6 + i % 8, 30 + i % 8));
                        Vec3 from = s.at.add(dir(i, 20).scale(2));
                        Vec3 p = from.lerp(s.chest(), q).add(0, Math.sin(q * Math.PI) * 2, 0);
                        crystal(p, dir((i + 7) % 20, 20), 0.35, 0.09, i % 2 == 0 ? 0xFFD050 : 0x50E0D0,
                                s.a(235 * s.pulse(5, 40)));
                        wisp(p, p.lerp(from, 0.25), 0.1, 0.025, i, 0xFFE090, s.a(160 * (1 - q)));
                    }
                });

        anim("fundir", 60).body("oferta")
                .snd("block.blastfurnace.fire_crackle", 0, 2, 1).snd("block.anvil.use", 14, 1, 1.2)
                .snd("block.anvil.use", 28, 1, 1.4).snd("block.lava.extinguish", 42, 1.5, 1.2)
                .dust("lava", Where.HAND, 4, 40, 1, 0.2, 0).dust("small_flame", Where.HAND, 0, 44, 4, 0.3, 0.02)
                .glow(s -> {
                    Vec3 c = s.hand(), r = s.face(c);
                    double k = ease(s.k(0, 10)) * (1 - s.k(46, 60));
                    glow(c, 0.3 * k, 0xFF7010, 255);
                    for (int i = 0; i < 3; i++) {
                        ring(c, polar(i * 1.05 + s.age * 0.2, 1), Y, 0.55 * k, 0.04, 24, 0, 0xFFA020, 240);
                    }
                    Vec3 up = c.add(0, 0.9 + (s.age % 14 < 7 ? 0.25 : 0), 0);
                    icon(HAMMER, up, r, Y, 0.3 * k, 0.03, 0xFFC060, 240);
                    for (int i = 0; i < 10; i++) {
                        double q = (s.age % 14) / 14.0;
                        line(c.add(dir(i, 10).scale(q * 0.8)), c.add(dir(i, 10).scale(q * 0.8 + 0.2)), 0.016, 0xFFE080,
                                230 * k * (1 - q));
                    }
                });

        anim("reparar", 50).body("oferta")
                .snd("block.smithing_table.use", 0, 2, 1).snd("block.anvil.use", 16, 0.8, 1.7)
                .snd("block.amethyst_block.chime", 30, 2, 1.8).dust("scrape", Where.HAND, 0, 34, 5, 0.3, 0.5)
                .glow(s -> {
                    Vec3 c = s.hand(), r = s.face(c);
                    double k = ease(s.k(0, 30));
                    for (int i = 0; i < 12; i++) {
                        Vec3 p = c.add(dir(i, 12).scale(1.4 * (1 - k) + 0.12));
                        crystal(p, dir((i + 3) % 12, 12), 0.22, 0.05, 0x60F0D8, s.a(240));
                        line(p, p.lerp(c, 0.5), 0.01, 0xC0FFF0, s.a(180 * (1 - k)));
                    }
                    ring(c, r, Y, 0.4, 0.035, 8, s.age * 0.3, 0x50E0C0, s.a(230 * k));
                    icon(STAR, c, r, Y, 0.2 + 0.7 * s.k(30, 44), 0.02, 0xFFFFFF, 250 * s.pulse(30, 48));
                });

        anim("luz", 80).body("ceu")
                .snd("block.amethyst_block.resonate", 0, 2, 1.6).snd("entity.firework_rocket.blast", 14, 1.5, 1.4)
                .dust("glow", Where.ABOVE, 14, 60, 8, 8, 0.02).flash(0xFFF4D0, 80, 14, 16)
                .glow(s -> {
                    Vec3 up = s.origin.add(0, 2.5 + 2 * ease(s.k(0, 14)), 0);
                    glow(up, 0.5 * (1 - s.k(14, 24)), 0xFFE080, 250);
                    double k = ease(s.k(14, 36));
                    for (int x = -12; x <= 12; x += 6) {
                        for (int z = -12; z <= 12; z += 6) {
                            Vec3 end = s.origin.add(x + 0.5, 2.5, z + 0.5);
                            Vec3 p = up.lerp(end, k).add(0, Math.sin(k * Math.PI) * 2 + Math.sin(s.time * 0.1 + x + z) * 0.1,
                                    0);
                            if (s.age > 14) glow(p, 0.22, 0xFFD870, s.a(230));
                        }
                    }
                });

        anim("atrair_itens", 30).body("puxar")
                .snd("block.beacon.power_select", 0, 1, 1.8).snd("entity.experience_orb.pickup", 8, 2, 0.8)
                .snd("entity.experience_orb.pickup", 12, 2, 1.2).dust("portal", Where.FROM, 0, 16, 30, 4, 1.5)
                .glow(s -> {
                    Vec3 c = s.chest();
                    for (int w = 0; w < 4; w++) {
                        double q = (s.age * 0.07 + w / 4.0) % 1;
                        halo(s.from.add(0, 0.2 + q, 0), 9 * (1 - q), 0.1, 0x6080FF, s.a(220 * q));
                    }
                    for (int i = 0; i < 24; i++) {
                        double q = ease(s.k(i % 6, 18 + i % 6));
                        Vec3 from = c.add(dir(i, 24).scale(8));
                        Vec3 p = from.lerp(c, q);
                        taper(p.lerp(from, 0.2), p, 0.005, 0.05, 0x90B0FF, s.a(230 * (1 - q * 0.7)));
                    }
                });
    }
}
