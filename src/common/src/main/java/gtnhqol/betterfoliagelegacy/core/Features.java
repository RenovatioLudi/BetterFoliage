package gtnhqol.betterfoliagelegacy.core;

/** What each block should look like: the first effect of the original that wants a block draws it. */
public final class Features {

    private static final int LEAF_SALT = 39845;
    private static final int CORAL_SALT = 6739;
    private static final int ALGAE_SALT = 562;
    private static final int REED_SALT = 1754;
    private static final int NETHER_SALT = 29;
    private static final int LILY_SALT = 375;

    private static final int WHITE = 0xFFFFFF;
    private static final float SNOW_LIFT = 0.0625f;
    private static final float LILYPAD_HEIGHT = 0.015625f;
    private static final double CACTUS_ARM_PUSHBACK = 1.0 / 16.0;
    private static final double CACTUS_Z_FIGHT = 0.002;
    private static final float CACTUS_STEM_SCALE = 1.4f;
    private static final Dir[] SIDEWAYS = {Dir.NORTH, Dir.SOUTH, Dir.WEST, Dir.EAST};
    private static final Dir[] SIDEWAYS_TURNS = {Dir.WEST, Dir.EAST, Dir.SOUTH, Dir.NORTH};
    private static final Dir[] CORAL_SIDES = {Dir.UP, Dir.NORTH, Dir.SOUTH, Dir.WEST, Dir.EAST};
    private static final Dir[] CORAL_TURNS = {null, Dir.WEST, Dir.EAST, Dir.SOUTH, Dir.NORTH};
    private static final Dir[] GRASS_NEIGHBOURS = {Dir.EAST, Dir.WEST, Dir.NORTH, Dir.SOUTH};

    private static volatile Noise noise;

    private record Noise(long seed, Simplex coral, Simplex algae, Simplex reeds) {
    }

    private static Noise noise() {
        Noise current = noise;
        if (current == null || current.seed != BFConfig.seed()) {
            long seed = BFConfig.seed();
            noise = current = new Noise(seed, new Simplex(seed + CORAL_SALT), new Simplex(seed + ALGAE_SALT),
                    new Simplex(seed + REED_SALT));
        }
        return current;
    }

    private static boolean belowThreshold(Simplex simplex, int x, int z, BFConfig.Option threshold) {
        return simplex.noise(x, z) < 2f * threshold.asFloat() - 1f;
    }

    /** The mesh for the block at (x, y, z). An {@link Mesh#unchanged()} one means: draw it as the game would. */
    public static Mesh build(WorldView world, int x, int y, int z) {
        Mesh mesh = new Mesh(x, y, z);
        if (!BFConfig.ENABLED.on()) {
            return mesh;
        }
        int kinds = world.kinds(x, y, z);
        boolean renewed = BFConfig.leftToRenewed();

        if (!renewed && dirtBelowGrass(world, x, y, z, kinds)) {
            mesh.base = Mesh.Base.OTHER_BLOCK;
            mesh.dy = 1;
        } else if (dirtBelowLog(world, x, y, z, kinds)) {
            for (Dir side : GRASS_NEIGHBOURS) {
                if ((world.kinds(x + side.x, y, z + side.z) & Kinds.GRASS) != 0) {
                    mesh.base = Mesh.Base.OTHER_BLOCK;
                    mesh.dx = side.x;
                    mesh.dz = side.z;
                    break;
                }
            }
        } else if (!renewed && world.fancyGraphics() && (kinds & Kinds.GRASS) != 0
                && (BFConfig.CONNECTED_GRASS.on() || BFConfig.GRASS_ENABLED.on())) {
            grass(mesh, world, x, y, z);
        } else if (coralEligible(world, x, y, z, kinds)) {
            coral(mesh, world, x, y, z);
        } else if (algaeEligible(world, x, y, z, kinds)) {
            algae(mesh, world, x, y, z);
        } else if (!renewed && extraLeavesEligible(world, x, y, z, kinds)) {
            leaves(mesh, world, x, y, z);
        } else if (roundLog(world, x, y, z)) {
            Logs.build(mesh, world, x, y, z);
        } else if (reedsEligible(world, x, y, z, kinds)) {
            reeds(mesh, world, x, y, z);
        } else if (BFConfig.NETHER_ENABLED.on() && (kinds & Kinds.NETHERRACK) != 0 && world.air(x, y - 1, z)) {
            netherrack(mesh, world, x, y, z);
        } else if (!renewed && BFConfig.MYCELIUM_ENABLED.on() && (kinds & Kinds.MYCELIUM) != 0) {
            mycelium(mesh, world, x, y, z);
        } else if (!renewed && (BFConfig.CACTUS_STEM.on() || BFConfig.CACTUS_ARMS.on())
                && (kinds & Kinds.CACTUS) != 0) {
            cactus(mesh, world, x, y, z);
        } else if (!renewed && BFConfig.LILY_ENABLED.on() && (kinds & Kinds.LILYPAD) != 0) {
            lilypad(mesh, world, x, y, z);
        }
        return mesh;
    }

    public static boolean roundLog(WorldView world, int x, int y, int z) {
        return BFConfig.LOGS_ENABLED.on() && (world.kinds(x, y, z) & Kinds.LOG) != 0;
    }

    /**
     * Whether a neighbour has to draw its face towards this block although the block counts as a full one: round logs
     * and leaves without their block leave gaps.
     */
    public static boolean seeThrough(WorldView world, int x, int y, int z) {
        if (!BFConfig.ENABLED.on()) {
            return false;
        }
        if (roundLog(world, x, y, z)) {
            return true;
        }
        if (!BFConfig.LEAVES_ENABLED.on() || BFConfig.leavesKeepBase() || BFConfig.leftToRenewed()
                || (world.kinds(x, y, z) & Kinds.EXTRA_LEAVES) == 0 || world.leafSprite(x, y, z) == null) {
            return false;
        }
        return !BFConfig.LEAVES_SURFACE_ONLY.on() || leafExposed(world, x, y, z);
    }

    private static final Dir[] NEIGHBOUR_LIGHT = {Dir.UP, Dir.EAST, Dir.WEST, Dir.SOUTH, Dir.NORTH};

    /**
     * The light of a position. A see-through block takes the brightest of the blocks above and beside it, as the
     * original had the game do, or everything next to a round log would be black.
     */
    public static int light(WorldView world, int x, int y, int z) {
        if (!seeThrough(world, x, y, z)) {
            return world.light(x, y, z);
        }
        int sky = 0, block = 0;
        for (Dir side : NEIGHBOUR_LIGHT) {
            int light = world.light(x + side.x, y + side.y, z + side.z);
            sky = Math.max(sky, light & 0xFF0000);
            block = Math.max(block, light & 0xFF);
        }
        return sky | block;
    }

    private static boolean dirtBelowGrass(WorldView world, int x, int y, int z, int kinds) {
        if ((kinds & Kinds.DIRT) == 0 || !world.fancyGraphics() || !BFConfig.CONNECTED_GRASS.on()
                || (world.kinds(x, y + 1, z) & Kinds.GRASS) == 0) {
            return false;
        }
        return BFConfig.CONNECTED_SNOW.on() || !world.snow(x, y + 2, z);
    }

    private static boolean dirtBelowLog(WorldView world, int x, int y, int z, int kinds) {
        return (kinds & Kinds.DIRT) != 0 && BFConfig.LOGS_CONNECT_GRASS.on() && roundLog(world, x, y + 1, z);
    }

    private static boolean grassCovered(WorldView world, int x, int y, int z) {
        return world.opaque(x, y, z) || (world.kinds(x, y, z) & Kinds.OBSTRUCTS_GRASS) != 0;
    }

    private static void grass(Mesh mesh, WorldView world, int x, int y, int z) {
        boolean snowed = world.snow(x, y + 1, z);
        if (BFConfig.CONNECTED_GRASS.on() && (!snowed || BFConfig.CONNECTED_SNOW.on())
                && (world.kinds(x, y - 1, z) & (Kinds.DIRT | Kinds.GRASS)) != 0) {
            if (snowed) {
                mesh.base = Mesh.Base.SNOWED;
                mesh.snowSprite = world.faceSprite(x, y + 1, z, Dir.UP);
            } else {
                mesh.base = Mesh.Base.CONNECTED_GRASS;
            }
        }

        if (!BFConfig.GRASS_ENABLED.on() || snowed && !BFConfig.GRASS_SNOW.on() || grassCovered(world, x, y + 1, z)) {
            return;
        }
        int hash = BFMath.hashCoords(x, y + 1, z);
        boolean generated = BFConfig.GRASS_GENERATED.on();
        Object sprite;
        Object second = null;
        if (generated) {
            sprite = snowed ? Textures.GENERATED_GRASS_SNOW : Textures.GENERATED_GRASS;
        } else {
            Textures.Set2 set = snowed ? Textures.SHORT_GRASS_SNOW : Textures.SHORT_GRASS;
            sprite = set.pick(x, y, z, 0);
            if (BFConfig.GRASS_MIX.on()) {
                second = set.pick(x, y, z, 6);
            }
        }
        Cross cross = new Cross(sprite, BFConfig.GRASS_SIZE.asFloat());
        cross.second = second;
        cross.height = BFMath.range(hash, BFConfig.GRASS_HEIGHT_MIN.asFloat(), BFConfig.GRASS_HEIGHT_MAX.asFloat());
        mesh.shade(snowed ? WHITE : world.grassColor(x, y, z), world.light(x, y + 1, z));
        float offset = BFConfig.GRASS_H_OFFSET.asFloat();
        cross.draw(mesh, jitter(x, hash + 1, offset), y + 1 + (snowed ? SNOW_LIFT : 0), jitter(z, hash + 2, offset));
    }

    private static double jitter(int coordinate, int hash, float offset) {
        return coordinate + (double) BFMath.range(BFMath.hash(hash), -offset, offset);
    }

    private static boolean coralEligible(WorldView world, int x, int y, int z, int kinds) {
        if ((kinds & Kinds.SAND) == 0 || !BFConfig.CORAL_BRANCHES.on() && !BFConfig.CORAL_CRUST.on()
                || !world.water(x, y + 1, z) || !BFConfig.CORAL_SHALLOW.on() && !world.water(x, y + 2, z)
                || !world.biome(WorldView.Feature.CORAL, x, y, z)) {
            return false;
        }
        return belowThreshold(noise().coral, x, z, BFConfig.CORAL_THRESHOLD);
    }

    private static boolean coralSkips(int x, int y, int z, Dir side) {
        return BFMath.unit(BFMath.hashCoords(x, y, z, side.ordinal())) > BFConfig.CORAL_CHANCE.asDouble();
    }

    private static void coral(Mesh mesh, WorldView world, int x, int y, int z) {
        int hash = BFMath.hashCoords(x, y, z, CORAL_SALT);
        if (BFConfig.CORAL_CRUST.on()) {
            float push = BFMath.range(hash, 0.01f, BFConfig.CORAL_V_OFFSET.asFloat());
            double grow = (BFConfig.CORAL_CRUST_SIZE.asFloat() - 1f) / 2.0;
            for (Dir face : Dir.values()) {
                if (coralSkips(x, y, z, face) || world.opaque(x + face.x, y + face.y, z + face.z)) {
                    continue;
                }
                Object sprite = Textures.CRUST.pick(x, y, z, BFConfig.CORAL_MIX_CRUST.on() ? face.ordinal() : 1);
                face(mesh, world, x, y, z, face, push, grow, sprite, world.tint(x, y, z));
            }
        }
        if (!BFConfig.CORAL_BRANCHES.on()) {
            return;
        }
        float offset = BFConfig.CORAL_H_OFFSET.asFloat();
        for (int i = 0; i < CORAL_SIDES.length; i++) {
            Dir side = CORAL_SIDES[i];
            int sx = x + side.x, sy = y + side.y, sz = z + side.z;
            if (coralSkips(x, y, z, side) || world.opaque(sx, sy, sz)) {
                continue;
            }
            Cross cross = new Cross(Textures.CORAL.pick(x, y, z, side.ordinal()), BFConfig.CORAL_SIZE.asFloat());
            if (BFConfig.CORAL_MIX.on()) {
                cross.second = Textures.CORAL.pick(x, y, z, side.ordinal() + 6);
            }
            if (CORAL_TURNS[i] != null) {
                cross.turn(sx + 0.5, sy + 0.5, sz + 0.5, CORAL_TURNS[i]);
            }
            mesh.shade(Shade.gray(side.shade()), world.light(sx, sy, sz));
            cross.draw(mesh, jitter(sx, hash + 1, offset), sy, jitter(sz, hash + 2, offset));
        }
    }

    // corners of each face in 1.7.10's order, as x/y/z steps of 0 or 1
    private static final int[][][] FACE_CORNERS = {
            {{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}},
            {{1, 1, 1}, {1, 1, 0}, {0, 1, 0}, {0, 1, 1}},
            {{0, 1, 0}, {1, 1, 0}, {1, 0, 0}, {0, 0, 0}},
            {{0, 1, 1}, {0, 0, 1}, {1, 0, 1}, {1, 1, 1}},
            {{0, 1, 1}, {0, 1, 0}, {0, 0, 0}, {0, 0, 1}},
            {{1, 0, 1}, {1, 0, 0}, {1, 1, 0}, {1, 1, 1}}};

    /** One side of a full block, pushed {@code push} outwards and widened by {@code grow} on every edge. */
    private static void face(Mesh mesh, WorldView world, int x, int y, int z, Dir face, double push, double grow,
            Object sprite, int tint) {
        Shade shade = new Shade();
        boolean smooth = world.smoothLighting() && !world.emitsLight(x, y, z);
        mesh.sprite = sprite;
        for (int[] c : FACE_CORNERS[face.ordinal()]) {
            double u, v;
            switch (face) {
                case DOWN -> {
                    u = c[0];
                    v = 1 - c[2];
                }
                case UP -> {
                    u = c[0];
                    v = c[2];
                }
                case NORTH -> {
                    u = 1 - c[0];
                    v = 1 - c[1];
                }
                case SOUTH -> {
                    u = c[0];
                    v = 1 - c[1];
                }
                case WEST -> {
                    u = c[2];
                    v = 1 - c[1];
                }
                default -> {
                    u = 1 - c[2];
                    v = 1 - c[1];
                }
            }
            if (smooth) {
                Dir a, b;
                if (face.y != 0) {
                    a = c[0] == 0 ? Dir.WEST : Dir.EAST;
                    b = c[2] == 0 ? Dir.NORTH : Dir.SOUTH;
                } else if (face.z != 0) {
                    a = c[0] == 0 ? Dir.WEST : Dir.EAST;
                    b = c[1] == 0 ? Dir.DOWN : Dir.UP;
                } else {
                    a = c[2] == 0 ? Dir.NORTH : Dir.SOUTH;
                    b = c[1] == 0 ? Dir.DOWN : Dir.UP;
                }
                shade.corner(world, x, y, z, face, a, b, tint, face.shade());
            } else {
                shade.flat(world, x, y, z, face, tint);
            }
            shade.apply(mesh);
            double px = c[0] + grow * (2 * c[0] - 1) * (1 - Math.abs(face.x)) + push * face.x;
            double py = c[1] + grow * (2 * c[1] - 1) * (1 - Math.abs(face.y)) + push * face.y;
            double pz = c[2] + grow * (2 * c[2] - 1) * (1 - Math.abs(face.z)) + push * face.z;
            mesh.vertex(x + px, y + py, z + pz, u, v);
        }
    }

    private static boolean algaeEligible(WorldView world, int x, int y, int z, int kinds) {
        if ((kinds & Kinds.DIRT) == 0 || !BFConfig.ALGAE_ENABLED.on() || !world.water(x, y + 1, z)
                || !world.water(x, y + 2, z) || !world.biome(WorldView.Feature.ALGAE, x, y, z)) {
            return false;
        }
        return belowThreshold(noise().algae, x, z, BFConfig.ALGAE_THRESHOLD);
    }

    private static void algae(Mesh mesh, WorldView world, int x, int y, int z) {
        int hash = BFMath.hashCoords(x, y + 1, z, ALGAE_SALT);
        Cross cross = new Cross(Textures.ALGAE.pick(x, y + 1, z, 0), BFConfig.ALGAE_SIZE.asFloat());
        if (BFConfig.ALGAE_MIX.on()) {
            cross.second = Textures.ALGAE.pick(x, y + 1, z, 6);
        }
        mesh.shade(WHITE, world.light(x, y + 1, z));
        float offset = BFConfig.ALGAE_H_OFFSET.asFloat();
        cross.draw(mesh, jitter(x, hash + 1, offset), y + 1, jitter(z, hash + 2, offset));
    }

    private static boolean reedsEligible(WorldView world, int x, int y, int z, int kinds) {
        if ((kinds & Kinds.DIRT) == 0 || !BFConfig.REEDS_ENABLED.on() || !world.water(x, y + 1, z)
                || !world.air(x, y + 2, z) || !world.biome(WorldView.Feature.REEDS, x, y, z)) {
            return false;
        }
        return belowThreshold(noise().reeds, x, z, BFConfig.REEDS_THRESHOLD);
    }

    private static void reeds(Mesh mesh, WorldView world, int x, int y, int z) {
        int hash = BFMath.hashCoords(x, y + 1, z, REED_SALT);
        // The original pads the 16x32 reed picture to a square and draws it twice as wide, which comes to the same.
        Cross cross = new Cross(Textures.REEDS.pick(x, y + 1, z, 0), BFConfig.REEDS_SIZE.asFloat());
        if (BFConfig.REEDS_MIX.on()) {
            cross.second = Textures.REEDS.pick(x, y + 1, z, 6);
        }
        cross.height = BFMath.range(hash, BFConfig.REEDS_HEIGHT_MIN.asFloat(), BFConfig.REEDS_HEIGHT_MAX.asFloat());
        mesh.shade(WHITE, world.light(x, y + 2, z));
        float offset = BFConfig.REEDS_H_OFFSET.asFloat();
        cross.draw(mesh, jitter(x, hash + 1, offset), y + 1, jitter(z, hash + 2, offset));
    }

    public static boolean leafExposed(WorldView world, int x, int y, int z) {
        Object leaf = world.block(x, y, z);
        for (Dir side : Dir.values()) {
            int sx = x + side.x, sy = y + side.y, sz = z + side.z;
            if (world.block(sx, sy, sz) != leaf && (!world.opaque(sx, sy, sz) || roundLog(world, sx, sy, sz))) {
                return true;
            }
        }
        return false;
    }

    private static boolean extraLeavesEligible(WorldView world, int x, int y, int z, int kinds) {
        return (kinds & Kinds.EXTRA_LEAVES) != 0 && BFConfig.LEAVES_ENABLED.on()
                && (!BFConfig.LEAVES_SURFACE_ONLY.on() || leafExposed(world, x, y, z));
    }

    private static void leaves(Mesh mesh, WorldView world, int x, int y, int z) {
        Object sprite = world.leafSprite(x, y, z);
        if (sprite == null) {
            return;
        }
        if (!BFConfig.leavesKeepBase()) {
            mesh.base = Mesh.Base.NONE;
        }
        float size = BFConfig.LEAVES_SIZE.asFloat();
        float height = size * BFMath.ROOT2;
        int hash = BFMath.hashCoords(x, y, z, LEAF_SALT);
        float vertical = BFConfig.LEAVES_V_OFFSET.asFloat();
        float offset = BFConfig.LEAVES_H_OFFSET.asFloat();
        double cy = y + (double) (BFMath.range(hash, -vertical, vertical) + (1f - height) / 2f);
        double cx = jitter(x, hash + 1, offset);
        double cz = jitter(z, hash + 2, offset);

        float horizontal = size * (0.5f / 0.45f);
        Cross cross = new Cross(sprite, horizontal);
        cross.height = height;
        cross.smooth(world, x, y, z, world.tint(x, y, z));
        cross.draw(mesh, cx, cy, cz);
        if (BFConfig.LEAVES_DENSE.on()) {
            cross.turn(x + 0.5, y + 0.5, z + 0.5, Dir.SOUTH);
            cross.draw(mesh, cx, cy, cz);
            cross.turn(x + 0.5, y + 0.5, z + 0.5, Dir.EAST);
            cross.draw(mesh, cx, cy, cz);
            cross.noTurn();
        }
        if (BFConfig.LEAVES_SNOW.on() && world.snow(x, y + 1, z)) {
            cross.sprite = Textures.LEAVES_SNOW.pick(x, y, z, Dir.UP.ordinal());
            cross.smooth(world, x, y, z, WHITE);
            cross.draw(mesh, cx, cy, cz);
        }
    }

    private static void netherrack(Mesh mesh, WorldView world, int x, int y, int z) {
        if (world.opaque(x, y - 1, z)) {
            return;
        }
        int hash = BFMath.hashCoords(x, y - 1, z, NETHER_SALT);
        Cross cross = new Cross(Textures.NETHERRACK.pick(x, y - 1, z, 0), BFConfig.NETHER_SIZE.asFloat());
        if (BFConfig.NETHER_MIX.on()) {
            cross.second = Textures.NETHERRACK.pick(x, y - 1, z, 6);
        }
        float height = BFMath.range(hash, BFConfig.NETHER_HEIGHT_MIN.asFloat(), BFConfig.NETHER_HEIGHT_MAX.asFloat());
        cross.height = height;
        mesh.shade(WHITE, world.light(x, y - 1, z));
        float offset = BFConfig.NETHER_H_OFFSET.asFloat();
        float cx = x + BFMath.range(BFMath.hash(hash + 1), -offset, offset);
        float cz = z + BFMath.range(BFMath.hash(hash + 2), -offset, offset);
        cross.draw(mesh, cx, y - height, cz);
    }

    private static void mycelium(Mesh mesh, WorldView world, int x, int y, int z) {
        boolean snowed = world.snow(x, y + 1, z);
        if (snowed && !BFConfig.CONNECTED_SNOW.on() || grassCovered(world, x, y + 1, z)) {
            return;
        }
        int hash = BFMath.hashCoords(x, y + 1, z);
        Cross cross = new Cross(Textures.MYCELIUM.pick(x, y + 1, z, 0), BFConfig.GRASS_SIZE.asFloat());
        if (BFConfig.GRASS_MIX.on()) {
            cross.second = Textures.MYCELIUM.pick(x, y + 1, z, 6);
        }
        cross.height = BFMath.range(hash, BFConfig.GRASS_HEIGHT_MIN.asFloat(), BFConfig.GRASS_HEIGHT_MAX.asFloat());
        mesh.shade(WHITE, world.light(x, y + 1, z));
        float offset = BFConfig.GRASS_H_OFFSET.asFloat();
        cross.draw(mesh, jitter(x, hash + 1, offset), y + 1 + (snowed ? SNOW_LIFT : 0), jitter(z, hash + 2, offset));
    }

    private static void cactus(Mesh mesh, WorldView world, int x, int y, int z) {
        if (BFConfig.CACTUS_STEM.on()) {
            float scale = CACTUS_STEM_SCALE
                    + BFMath.range(BFMath.hashCoords(x, y, z, 0), 0, BFConfig.CACTUS_STEM_VARIATION.asFloat());
            double cx = x, cz = z;
            // nudged by the parity of each coordinate so neighbouring stems don't z-fight
            if ((y & 1) == 0) {
                cx += CACTUS_Z_FIGHT;
                cz += CACTUS_Z_FIGHT / 2.0;
            }
            if ((x & 1) == 0) {
                cx += CACTUS_Z_FIGHT / 8.0;
                cz += CACTUS_Z_FIGHT / 4.0;
            }
            if ((z & 1) == 0) {
                cx += CACTUS_Z_FIGHT / 16.0;
                cz += CACTUS_Z_FIGHT / 32.0;
            }
            float height = CACTUS_STEM_SCALE * BFMath.ROOT2;
            Cross cross = new Cross(Textures.single("better_cactus"), scale);
            cross.height = height;
            cross.smooth(world, x, y, z, WHITE);
            cross.draw(mesh, cx, y - height / 4.0, cz);
        }
        if (!BFConfig.CACTUS_ARMS.on()) {
            return;
        }
        float offset = BFConfig.CACTUS_ARM_OFFSET.asFloat();
        for (int i = 0; i < SIDEWAYS.length; i++) {
            Dir side = SIDEWAYS[i];
            int hash = BFMath.hashCoords(x, y, z, side.ordinal());
            if (BFMath.unit(hash) > BFConfig.CACTUS_ARM_CHANCE.asFloat()) {
                continue;
            }
            int sx = x + side.x, sz = z + side.z;
            Cross cross = new Cross(Textures.CACTUS_ARM.pick(x, y, z, side.ordinal()),
                    BFConfig.CACTUS_ARM_SIZE.asFloat());
            cross.turn(sx + 0.5, y + 0.5, sz + 0.5, SIDEWAYS_TURNS[i]);
            mesh.shade(Shade.gray(side.shade()), world.light(sx, y, sz));
            cross.draw(mesh, jitter(sx, hash + 1, offset), y - CACTUS_ARM_PUSHBACK, jitter(sz, hash + 2, offset));
        }
    }

    private static void lilypad(Mesh mesh, WorldView world, int x, int y, int z) {
        float offset = BFConfig.LILY_H_OFFSET.asFloat();
        int roots = BFMath.hashCoords(x, y - 1, z, LILY_SALT);
        mesh.shade(WHITE, world.light(x, y - 1, z));
        new Cross(Textures.LILY_ROOTS.pick(x, y - 1, z, 0), 1f)
                .draw(mesh, jitter(x, roots + 1, offset), y + LILYPAD_HEIGHT - 1, jitter(z, roots + 2, offset));

        int flower = BFMath.hashCoords(x, y, z, LILY_SALT);
        if (BFMath.unit(flower) > BFConfig.LILY_FLOWER_CHANCE.asFloat()) {
            return;
        }
        mesh.shade(WHITE, world.light(x, y, z));
        new Cross(Textures.LILY_FLOWER.pick(x, y, z, 0), BFConfig.LILY_FLOWER_SIZE.asFloat())
                .draw(mesh, jitter(x, flower + 1, offset), y + LILYPAD_HEIGHT, jitter(z, flower + 2, offset));
    }

    private Features() {
    }
}
