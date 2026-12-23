package gtnhqol.betterfoliagelegacy.core;

/**
 * 1.7.10's crossed squares: both diagonals of a block, each drawn from both sides, with the original's extras (a
 * second texture on the second diagonal, a quarter turn, smooth lighting per corner).
 */
final class Cross {

    double halfWidth;
    double height;
    Object sprite;
    Object second;

    private Dir turn;
    private double turnX, turnY, turnZ;

    private WorldView aoWorld;
    private int aoX, aoY, aoZ;
    private int aoTint;
    private final Shade shade = new Shade();

    Cross(Object sprite, float scale) {
        this.sprite = sprite;
        this.halfWidth = 0.45 * scale;
        this.height = scale;
    }

    void turn(double x, double y, double z, Dir axis) {
        turnX = x;
        turnY = y;
        turnZ = z;
        turn = axis;
    }

    void noTurn() {
        turn = null;
    }

    /** Light each corner from the block at these coordinates. */
    void smooth(WorldView world, int x, int y, int z, int tint) {
        aoWorld = world;
        aoX = x;
        aoY = y;
        aoZ = z;
        aoTint = tint;
    }

    // corner: 0 low x / low z, 1 high x / high z, 2 low x / high z, 3 high x / low z
    private static final int[][] CORNERS = {{-1, -1}, {1, 1}, {-1, 1}, {1, -1}};
    // for each of the 16 vertices: corner, top?, u, v
    private static final int[][] VERTICES = {
            {0, 1, 0, 0}, {0, 0, 0, 1}, {1, 0, 1, 1}, {1, 1, 1, 0},
            {1, 1, 0, 0}, {1, 0, 0, 1}, {0, 0, 1, 1}, {0, 1, 1, 0},
            {2, 1, 0, 0}, {2, 0, 0, 1}, {3, 0, 1, 1}, {3, 1, 1, 0},
            {3, 1, 0, 0}, {3, 0, 0, 1}, {2, 0, 1, 1}, {2, 1, 1, 0}};

    private static final Dir D = Dir.DOWN, U = Dir.UP, N = Dir.NORTH, S = Dir.SOUTH, W = Dir.WEST, E = Dir.EAST;

    // the face and its two edges each vertex takes smooth light from
    private static final Dir[][] LIGHT = {
            {W, N, U}, {W, N, D}, {S, E, D}, {S, E, U}, {E, S, U}, {E, S, D}, {N, W, D}, {N, W, U},
            {S, W, U}, {S, W, D}, {E, N, D}, {E, N, U}, {N, E, U}, {N, E, D}, {W, S, D}, {W, S, U}};

    private static final Dir[][] LIGHT_TURNED_SOUTH = {
            {D, N, W}, {D, N, E}, {S, U, E}, {S, U, W}, {S, W, U}, {S, E, U}, {D, N, E}, {D, N, W},
            {D, S, W}, {D, S, E}, {N, E, U}, {N, W, U}, {N, U, W}, {N, U, E}, {D, S, E}, {D, S, W}};

    private static final Dir[][] LIGHT_TURNED_EAST = {
            {W, U, S}, {W, U, N}, {D, E, N}, {D, E, S}, {D, E, S}, {D, E, N}, {W, N, U}, {W, S, U},
            {D, S, W}, {D, N, W}, {E, U, N}, {E, U, S}, {E, S, U}, {E, N, U}, {D, W, N}, {D, W, S}};

    /** Draws with the foot centred on (x + 0.5, y, z + 0.5). */
    void draw(Mesh mesh, double x, double y, double z) {
        for (int i = 0; i < 16; i++) {
            int[] vertex = VERTICES[i];
            double px = x + 0.5 + CORNERS[vertex[0]][0] * halfWidth;
            double py = y + vertex[1] * height;
            double pz = z + 0.5 + CORNERS[vertex[0]][1] * halfWidth;
            if (turn != null) {
                // a quarter turn about one axis; DOWN, NORTH and WEST turn one way, the others the other
                double sign = (turn.ordinal() & 1) == 0 ? 1 : -1;
                double a, b;
                switch (turn) {
                    case DOWN, UP -> {
                        a = px - turnX;
                        b = pz - turnZ;
                        px = turnX + sign * b;
                        pz = turnZ - sign * a;
                    }
                    case NORTH, SOUTH -> {
                        a = px - turnX;
                        b = py - turnY;
                        px = turnX + sign * b;
                        py = turnY - sign * a;
                    }
                    default -> {
                        a = py - turnY;
                        b = pz - turnZ;
                        py = turnY + sign * b;
                        pz = turnZ - sign * a;
                    }
                }
            }
            if (aoWorld != null) {
                light(i);
                shade.apply(mesh);
            }
            mesh.sprite = second != null && i >= 8 ? second : sprite;
            mesh.vertex(px, py, pz, vertex[2], vertex[3]);
        }
    }

    private void light(int index) {
        Dir[] axes = turn == null ? LIGHT[index] : turn == Dir.SOUTH ? LIGHT_TURNED_SOUTH[index] : LIGHT_TURNED_EAST[index];
        Dir face = axes[0], hor = axes[1], vert = axes[2];
        WorldView world = aoWorld;
        int x = aoX, y = aoY, z = aoZ;
        Dir aoFace, aoHor, aoVert;
        // the first side that is open: above or below, then this face, then the neighbouring face
        if (exposed(world, x, y, z, x, y, z, vert)) {
            aoFace = vert;
            aoHor = hor;
            aoVert = face;
        } else if (exposed(world, x, y, z, x, y, z, face)) {
            aoFace = face;
            aoHor = hor;
            aoVert = vert;
        } else if (exposed(world, x, y, z, x, y, z, hor)) {
            aoFace = hor;
            aoHor = face;
            aoVert = vert;
        } else {
            x += hor.x;
            y += hor.y;
            z += hor.z;
            if (exposed(world, aoX, aoY, aoZ, x, y, z, face)) {
                aoFace = face;
                aoHor = hor.opposite();
                aoVert = vert;
            } else {
                x += face.x;
                y += face.y;
                z += face.z;
                aoFace = vert;
                aoHor = hor.opposite();
                aoVert = face.opposite();
            }
        }
        if (world.smoothLighting() && !world.emitsLight(aoX, aoY, aoZ)) {
            shade.corner(world, x, y, z, aoFace, aoHor, aoVert, aoTint, aoFace.shade());
        } else {
            shade.flat(world, x, y, z, aoFace, aoTint);
        }
    }

    /** Whether the side of (x, y, z) is open, judged for the block type at (bx, by, bz). */
    private static boolean exposed(WorldView world, int bx, int by, int bz, int x, int y, int z, Dir face) {
        int sx = x + face.x, sy = y + face.y, sz = z + face.z;
        int side = world.kinds(sx, sy, sz);
        if (BFConfig.LOGS_ENABLED.on() && (side & Kinds.LOG) != 0) {
            return false;
        }
        if (BFConfig.LEAVES_ENABLED.on() && (side & Kinds.EXTRA_LEAVES) != 0
                && (world.kinds(bx, by, bz) & Kinds.EXTRA_LEAVES) != 0) {
            return false;
        }
        return !world.opaque(sx, sy, sz);
    }
}
