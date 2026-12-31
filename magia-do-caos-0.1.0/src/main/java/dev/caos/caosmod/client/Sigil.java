package dev.caos.caosmod.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** O selo desenhado de cada feitico: o mesmo aparece na pagina do livro e no alvo. */
final class Sigil {
    /** Segmentos {x1, y1, x2, y2} dentro de um circulo de raio 1. */
    static List<double[]> lines(int spell) {
        Random random = new Random(spell * 7919L + 13);
        List<double[]> lines = new ArrayList<>();
        circle(lines, 0, 0, 1, 24);
        circle(lines, 0, 0, 0.82, 24);
        int points = 3 + random.nextInt(6), jump = 1 + random.nextInt(Math.max(1, points / 2));
        double turn = random.nextDouble() * Math.PI;
        for (int i = 0; i < points; i++) {
            double a = turn + i * Math.PI * 2 / points, b = turn + (i + jump) * Math.PI * 2 / points;
            lines.add(new double[] {Math.cos(a) * 0.82, Math.sin(a) * 0.82, Math.cos(b) * 0.82, Math.sin(b) * 0.82});
            if (random.nextBoolean()) circle(lines, Math.cos(a) * 0.82, Math.sin(a) * 0.82, 0.11, 8);
        }
        double x = 0, y = 0.34; // runa no meio
        for (int i = 0; i < 5; i++) {
            double nx = (random.nextInt(3) - 1) * 0.22, ny = (random.nextInt(5) - 2) * 0.17;
            lines.add(new double[] {x, y, nx, ny});
            x = nx;
            y = ny;
        }
        return lines;
    }

    private static void circle(List<double[]> lines, double x, double y, double r, int sides) {
        for (int i = 0; i < sides; i++) {
            double a = i * Math.PI * 2 / sides, b = (i + 1) * Math.PI * 2 / sides;
            lines.add(new double[] {x + Math.cos(a) * r, y + Math.sin(a) * r,
                    x + Math.cos(b) * r, y + Math.sin(b) * r});
        }
    }
}
