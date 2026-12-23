package gtnhqol.betterfoliagelegacy.core;

/** Which way the two texture axes of a face point, and the four sides around an axis, as the original has them. */
enum UVPlane {
    DOWN(Dir.EAST, Dir.NORTH),
    UP(Dir.EAST, Dir.SOUTH),
    NORTH(Dir.WEST, Dir.DOWN),
    SOUTH(Dir.EAST, Dir.DOWN),
    WEST(Dir.SOUTH, Dir.DOWN),
    EAST(Dir.NORTH, Dir.DOWN);

    private static final Dir[][] SIDES = {
            {Dir.SOUTH, Dir.EAST, Dir.NORTH, Dir.WEST},
            {Dir.NORTH, Dir.EAST, Dir.SOUTH, Dir.WEST},
            {Dir.DOWN, Dir.EAST, Dir.UP, Dir.WEST},
            {Dir.UP, Dir.EAST, Dir.DOWN, Dir.WEST},
            {Dir.NORTH, Dir.UP, Dir.SOUTH, Dir.DOWN},
            {Dir.UP, Dir.NORTH, Dir.DOWN, Dir.SOUTH}};

    private final Dir u;
    private final Dir v;

    UVPlane(Dir u, Dir v) {
        this.u = u;
        this.v = v;
    }

    static UVPlane of(Dir face) {
        return values()[face.ordinal()];
    }

    static Dir[] sides(Dir axis) {
        return SIDES[axis.ordinal()];
    }

    int u(Dir dir) {
        return dir.x * u.x + dir.y * u.y + dir.z * u.z;
    }

    int v(Dir dir) {
        return dir.x * v.x + dir.y * v.y + dir.z * v.z;
    }
}
