package dev.caos.caosmod.client.art;

import static dev.caos.caosmod.client.art.Art.anim;
import static dev.caos.caosmod.client.art.Brush.*;
import static dev.caos.caosmod.client.art.Shapes.*;

import dev.caos.caosmod.client.art.Art.Where;
import net.minecraft.world.phys.Vec3;

/** Capitulo 5: transformacao. */
final class Change {
    /** Base da transformacao em bicho: casulo que fecha, desenho do bicho e estouro. */
    private static Art.Anim beast(String id, double[][] art, int color, String sound, String particle) {
        return anim(id, 46).body("apontar")
                .snd("entity.illusioner.cast_spell", 0, 1.5, 1.2).snd("entity.generic.explode", 8, 0.4, 1.9)
                .snd(sound, 10, 1.5, 1).snd(sound, 24, 1.2, 1.2)
                .dust("poof", Where.MID, 7, 9, 18, 0.5, 0.08).dust(particle, Where.MID, 8, 30, 4, 0.8, 0.05)
                .glow(s -> {
                    double k = ease(s.k(0, 8)), b = ease(s.k(8, 22));
                    wisp(s.hand(), s.mid(), 0.35, 0.08, s.age * 1.1, color, 240 * (1 - s.k(6, 12)));
                    if (s.age < 9) {
                        for (int i = 0; i < 6; i++) {
                            ring(s.mid(), polar(i * Math.PI / 6 + s.age * 0.3, 1), Y, 1.3 - 0.9 * k, 0.07, 24, 0, color,
                                    230);
                        }
                    }
                    ball(s.mid(), 1.8 * b, color, 140 * (1 - b));
                    Vec3 up = s.top().add(0, 0.5 + 0.2 * s.k(8, 46), 0);
                    icon(art, up, s.face(up), Y, 0.55 * ease(s.k(6, 16)), 0.04, color, s.a(250));
                    halo(s.at.add(0, 0.07, 0), 0.4 + 1.6 * b, 0.1, color, s.a(230 * (1 - b)));
                });
    }

    static void add() {
        beast("virar_sapo", FROG, 0x50E040, "entity.frog.ambient", "item_slime")
                .dust("splash", Where.AT, 8, 16, 20, 0.6, 0.1);
        beast("virar_ovelha", SHEEP, 0xF8F0F0, "entity.sheep.ambient", "cloud");
        beast("virar_galinha", CHICKEN, 0xFFD040, "entity.chicken.ambient", "crit")
                .dust("white_ash", Where.MID, 8, 30, 20, 0.6, 0.05);
        beast("virar_coelho", RABBIT, 0xFF90C8, "entity.rabbit.ambient", "cherry_leaves");

        anim("encolher", 60).body("puxar")
                .snd("block.beacon.deactivate", 0, 1, 2).snd("entity.puffer_fish.blow_out", 8, 2, 1.6)
                .dust("witch", Where.MID, 0, 20, 4, 0.5, 0)
                .glow(s -> {
                    for (int i = 0; i < 5; i++) {
                        double q = (s.age * 0.05 + i / 5.0) % 1;
                        double size = 2.2 * (1 - q) + 0.25;
                        frame(s.mid(), size, s.time * 0.08 + i, 0.025, 0x50D0FF, s.a(230 * Math.sin(q * Math.PI)));
                    }
                    for (int i = 0; i < 4; i++) {
                        Vec3 d = polar(i * Math.PI / 2, 1);
                        Vec3 p = s.mid().add(d.scale(1.6 - s.k(0, 16)));
                        icon(ARROW_UP, p, Y, d.scale(-1), 0.35, 0.035, 0xA0E8FF, s.a(240 * (1 - s.k(24, 44))));
                    }
                });

        anim("agigantar", 60).body("erguer")
                .snd("entity.puffer_fish.blow_up", 0, 2, 0.5).snd("entity.ravager.step", 12, 2, 0.6)
                .dust("witch", Where.MID, 0, 20, 4, 1, 0).shake(1.5, 12, 14)
                .glow(s -> {
                    for (int i = 0; i < 5; i++) {
                        double q = (s.age * 0.04 + i / 5.0) % 1;
                        frame(s.mid(), 0.3 + 4 * q, -s.time * 0.05 + i, 0.03, 0xFF9020, s.a(230 * (1 - q)));
                    }
                    for (int i = 0; i < 4; i++) {
                        Vec3 d = polar(i * Math.PI / 2 + 0.78, 1);
                        Vec3 p = s.mid().add(d.scale(0.5 + 1.8 * ease(s.k(0, 20))));
                        icon(ARROW_UP, p, Y, d, 0.45, 0.045, 0xFFC060, s.a(240 * (1 - s.k(30, 55))));
                    }
                });

        anim("ser_gigante", 600).body("abrir")
                .snd("entity.warden.emerge", 0, 0.8, 0.8).snd("entity.ender_dragon.growl", 6, 0.5, 0.7)
                .snd("entity.ravager.step", 20, 2, 0.5).snd("entity.ravager.step", 34, 2, 0.5)
                .dust("campfire_cosy_smoke", Where.FROM, 0, 30, 3, 1.5, 0.02).shake(3, 0, 40).flash(0xFF3020, 80, 8, 16)
                .glow(s -> {
                    double k = ease(s.k(0, 30)), gone = 1 - s.k(40, 70);
                    column(s.from, 2.2, 8 * k, 0xFF2030, s.a(80 * gone));
                    for (int i = 0; i < 4; i++) {
                        spiral(s.from, 6 * k, 2.4, 1.2, 1.2, s.time * 0.2 + i * 1.57, 0.12, 0xFF4020, s.a(220 * gone));
                    }
                    halo(s.from.add(0, 0.1, 0), 4 * k, 0.4, 0xFF5030, s.a(220 * gone));
                    cracks(s.from.add(0, 0.06, 0), 5, 10, 11, 0.2, 0xC02010, 220 * (1 - s.k(30, 80)));
                    ring(s.from.add(0, 0.12, 0), X, Z, 1.6, 0.06, 40, 0, 0xFF2030, s.a(120 * s.k(40, 70)));
                });

        anim("ser_pequeno", 600).body("puxar")
                .snd("block.beacon.deactivate", 0, 1.5, 2).snd("entity.allay.ambient_without_item", 10, 2, 1.8)
                .dust("end_rod", Where.FROM, 0, 16, 6, 1.2, -0.05).dust("poof", Where.FROM, 14, 16, 10, 0.3, 0.05)
                .glow(s -> {
                    double k = ease(s.k(0, 18)), gone = 1 - s.k(30, 50);
                    for (int i = 0; i < 8; i++) {
                        spiral(s.from, 2.4 * (1 - k) + 0.5, 1.6 * (1 - k) + 0.25, 0.15, 1.5, s.time * 0.5 + i * 0.785,
                                0.025, i % 2 == 0 ? 0x60E0FF : 0xFFFFFF, s.a(220 * gone));
                    }
                    for (int i = 0; i < 10; i++) {
                        Vec3 p = s.from.add(polar(i * 0.63 + s.time * 0.2, 0.55)).add(0, 0.2 + noise(i) * 0.5, 0);
                        icon(STAR, p, s.face(p), Y, 0.07, 0.012, 0xC0F4FF, s.a(220 * s.pulse(14, 60)));
                    }
                });

        anim("alcance", 1200).body("apontar")
                .snd("block.respawn_anchor.charge", 0, 1.5, 1.4).snd("entity.evoker.cast_spell", 6, 1, 1.6)
                .dust("enchant", Where.HAND, 0, 30, 8, 1, 0.6)
                .glow(s -> {
                    double k = ease(s.k(0, 14)), gone = 1 - s.k(26, 50);
                    Vec3 r = side(s.look);
                    for (int e = -1; e <= 1; e += 2) {
                        Vec3 start = s.chest().add(r.scale(e * 0.35));
                        Vec3 end = start.add(s.look.scale(6 * k)).add(r.scale(e * 0.5));
                        wisp(start, end, 0.18, 0.11, s.age * 0.6 + e, 0xD00030, s.a(230 * gone));
                        icon(HAND, end, s.face(end).scale(e), Y, 0.55, 0.035, 0xFF3050, s.a(255 * gone));
                        ring(start.add(s.look.scale(0.4)), r, Y, 0.16, 0.025, 14, s.time * 0.3, 0xFF5070,
                                s.a(90 + 150 * gone));
                    }
                });

        anim("invisivel", 900).body("cruzar")
                .snd("entity.illusioner.mirror_move", 0, 2, 1.2).snd("block.amethyst_block.chime", 4, 2, 1.8)
                .dust("white_smoke", Where.FROM, 0, 10, 10, 0.6, 0.02)
                .glow(s -> {
                    if (s.age > 50) return;
                    double k = s.k(0, 30);
                    Vec3 r = s.face(s.origin);
                    for (int i = 0; i < 18; i++) {
                        double y = i * 0.11, gone = Brush.span(k, i / 24.0, i / 24.0 + 0.25);
                        double shift = gone * (i % 2 == 0 ? 1.4 : -1.4);
                        Vec3 c = s.origin.add(r.scale(shift)).add(0, y, 0);
                        line(c.subtract(r.scale(0.35)), c.add(r.scale(0.35)), 0.04, 0xD0E8FF,
                                230 * Math.sin(Math.PI * Math.min(1, gone * 0.9 + 0.1)));
                    }
                    halo(s.origin.add(0, 2.2 * ease(k), 0), 0.6, 0.07, 0xE0F0FF, 220 * (1 - s.k(30, 50)));
                });
    }
}
