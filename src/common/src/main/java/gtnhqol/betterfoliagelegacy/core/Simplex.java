package gtnhqol.betterfoliagelegacy.core;

import java.util.Random;

/** 2D simplex noise exactly as 1.7.10's NoiseGeneratorSimplex computes it, seeded with seed + salt. */
public final class Simplex {

    private static final int[][] GRADIENTS = {
            {1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1},
            {1, 0, -1}, {-1, 0, -1}, {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}};
    private static final double SKEW = 0.5 * (Math.sqrt(3.0) - 1.0);
    private static final double UNSKEW = (3.0 - Math.sqrt(3.0)) / 6.0;

    private final int[] perm = new int[512];

    public Simplex(long seed) {
        Random random = new Random(seed);
        // the generator draws three offsets it never uses in 2D
        random.nextDouble();
        random.nextDouble();
        random.nextDouble();
        for (int i = 0; i < 256; i++) {
            perm[i] = i;
        }
        for (int i = 0; i < 256; i++) {
            int j = random.nextInt(256 - i) + i;
            int swap = perm[i];
            perm[i] = perm[j];
            perm[j] = swap;
            perm[i + 256] = perm[i];
        }
    }

    public double noise(double x, double y) {
        double s = (x + y) * SKEW;
        int i = floor(x + s);
        int j = floor(y + s);
        double t = (i + j) * UNSKEW;
        double x0 = x - (i - t);
        double y0 = y - (j - t);
        int i1 = x0 > y0 ? 1 : 0;
        int j1 = x0 > y0 ? 0 : 1;
        double x1 = x0 - i1 + UNSKEW;
        double y1 = y0 - j1 + UNSKEW;
        double x2 = x0 - 1.0 + 2.0 * UNSKEW;
        double y2 = y0 - 1.0 + 2.0 * UNSKEW;
        int ii = i & 255;
        int jj = j & 255;
        int g0 = perm[ii + perm[jj]] % 12;
        int g1 = perm[ii + i1 + perm[jj + j1]] % 12;
        int g2 = perm[ii + 1 + perm[jj + 1]] % 12;
        return 70.0 * (corner(g0, x0, y0) + corner(g1, x1, y1) + corner(g2, x2, y2));
    }

    private static double corner(int gradient, double x, double y) {
        double t = 0.5 - x * x - y * y;
        if (t < 0.0) {
            return 0.0;
        }
        t *= t;
        return t * t * (GRADIENTS[gradient][0] * x + GRADIENTS[gradient][1] * y);
    }

    private static int floor(double value) {
        return value > 0.0 ? (int) value : (int) value - 1;
    }
}
