package gtnhqol.betterfoliagelegacy.core;

/** The corners of a full cube face, in the order the game lists them: top left, then anticlockwise seen from outside. */
public final class CubeFace {

    private static final int[][] CORNERS = {
            // down, up, north, south, west, east; four corners of x, y, z
            {0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1},
            {0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0},
            {1, 1, 0, 1, 0, 0, 0, 0, 0, 0, 1, 0},
            {0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1, 1},
            {0, 1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1},
            {1, 1, 1, 1, 0, 1, 1, 0, 0, 1, 1, 0},
    };
    private static final float[] U = {0, 0, 1, 1};
    private static final float[] V = {0, 1, 1, 0};

    public static float position(Dir face, int corner, int axis) {
        return CORNERS[face.ordinal()][corner * 3 + axis];
    }

    public static float u(int corner) {
        return U[corner];
    }

    public static float v(int corner) {
        return V[corner];
    }

    private CubeFace() {
    }
}
