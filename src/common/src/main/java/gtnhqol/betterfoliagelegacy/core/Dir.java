package gtnhqol.betterfoliagelegacy.core;

/** The six block sides, in the order (and with the rotation table) of 1.7.10 Forge's ForgeDirection. */
public enum Dir {
    DOWN(0, -1, 0), UP(0, 1, 0), NORTH(0, 0, -1), SOUTH(0, 0, 1), WEST(-1, 0, 0), EAST(1, 0, 0);

    public final int x, y, z;

    Dir(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    private static final Dir[] VALUES = values();
    private static final int[][] ROTATION = {
            {0, 1, 4, 5, 3, 2}, {0, 1, 5, 4, 2, 3}, {5, 4, 2, 3, 0, 1},
            {4, 5, 2, 3, 1, 0}, {2, 3, 1, 0, 4, 5}, {3, 2, 0, 1, 4, 5}};

    public Dir opposite() {
        return VALUES[ordinal() ^ 1];
    }

    /** This direction turned a quarter turn about {@code axis}. */
    public Dir rotate(Dir axis) {
        return VALUES[ROTATION[axis.ordinal()][ordinal()]];
    }

    /** How much of each face a 1.7.10 block face is shaded. */
    public float shade() {
        return switch (this) {
            case DOWN -> 0.5f;
            case UP -> 1f;
            case NORTH, SOUTH -> 0.8f;
            case WEST, EAST -> 0.6f;
        };
    }
}
