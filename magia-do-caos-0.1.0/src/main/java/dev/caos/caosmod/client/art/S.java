package dev.caos.caosmod.client.art;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** Onde e quando um feitico esta sendo desenhado. */
public final class S {
    /** Pes do alvo (ou o ponto escolhido, ou quem lanca). */
    public Vec3 at;
    /** Onde quem lancou esta agora, e onde estava ao lancar. */
    public Vec3 from, origin;
    public Vec3 look, camera;
    /** Altura e largura do alvo. */
    public double h = 1.8, w = 0.8;
    /** Ticks desde o inicio, duracao e relogio do mundo. */
    public double age, life, time;
    /** Some suavemente no fim. */
    public double fade = 1;
    /** Outros seres por perto do alvo (posicao no meio do corpo). */
    public List<Vec3> near = new ArrayList<>();

    /** Progresso de 0 a 1 entre dois instantes, em ticks. */
    public double k(double a, double b) {
        return Brush.span(age, a, b);
    }

    public double a(double base) {
        return base * fade;
    }

    /** Aparece e some entre os instantes a e b. */
    public double pulse(double a, double b) {
        double k = k(a, b);
        return k <= 0 || k >= 1 ? 0 : Math.sin(k * Math.PI);
    }

    public Vec3 mid() {
        return at.add(0, h * 0.5, 0);
    }

    public Vec3 head() {
        return at.add(0, h * 0.86, 0);
    }

    public Vec3 top() {
        return at.add(0, h + 0.6, 0);
    }

    public Vec3 chest() {
        return from.add(0, 1.25, 0);
    }

    public Vec3 hand() {
        return from.add(0, 1.25, 0).add(look.scale(0.6)).add(Brush.side(look).scale(0.3));
    }

    /** Direcao "direita" de um desenho que deve olhar para a camera. */
    public Vec3 face(Vec3 c) {
        Vec3 d = c.subtract(camera).multiply(1, 0, 1);
        return d.lengthSqr() < 0.01 ? Brush.X : Brush.side(d.normalize());
    }

    public Vec3 flatLook() {
        Vec3 d = look.multiply(1, 0, 1);
        return d.lengthSqr() < 0.01 ? Brush.Z : d.normalize();
    }
}
