package gtnhqol.betterfoliagelegacy.core;

/**
 * Round logs, ported from the original's LogRenderer. A log is drawn as a whole cylinder, a half or a quarter,
 * depending on which logs of the same direction stand next to it, so thick trunks look like one round trunk.
 */
final class Logs {

    private record Point(double x, double y, double z) {
        Point add(Dir dir, double amount) {
            return new Point(x + dir.x * amount, y + dir.y * amount, z + dir.z * amount);
        }
    }

    private final WorldView world;
    private final Mesh mesh;
    // the log being drawn; a connector into a perpendicular log uses its textures and colour
    private final int baseX, baseY, baseZ;
    private final Dir baseAxis;
    private final int tint;
    private final boolean smooth;
    private final Shade[] c = new Shade[8];
    // the block the current piece is drawn in
    private int x, y, z;

    private Logs(Mesh mesh, WorldView world, int x, int y, int z) {
        this.mesh = mesh;
        this.world = world;
        this.baseX = x;
        this.baseY = y;
        this.baseZ = z;
        this.baseAxis = axis(world, x, y, z);
        this.tint = world.tint(x, y, z);
        this.smooth = world.smoothLighting() && !world.emitsLight(x, y, z);
        for (int i = 0; i < c.length; i++) {
            c[i] = new Shade();
        }
    }

    static Dir axis(WorldView world, int x, int y, int z) {
        return switch (world.logAxis(x, y, z)) {
            case 1 -> Dir.EAST;
            case 2 -> Dir.SOUTH;
            default -> Dir.UP;
        };
    }

    static void build(Mesh mesh, WorldView world, int x, int y, int z) {
        Logs logs = new Logs(mesh, world, x, y, z);
        Dir axis = logs.baseAxis;
        Dir[] sides = UVPlane.sides(axis);
        boolean c1 = connects(world, sides[0], x, y, z, axis);
        boolean c2 = connects(world, sides[1], x, y, z, axis);
        boolean c3 = connects(world, sides[2], x, y, z, axis);
        boolean c4 = connects(world, sides[3], x, y, z, axis);
        if (c1 && c3 || c2 && c4) {
            return;
        }
        mesh.base = Mesh.Base.NONE;
        if (c1) {
            if (c2) {
                logs.quarter(x, y, z, axis, sides[3], false);
            } else if (c4) {
                logs.quarter(x, y, z, axis, sides[2], false);
            } else {
                logs.half(x, y, z, axis, sides[2], false);
            }
        } else if (c2) {
            if (c3) {
                logs.quarter(x, y, z, axis, sides[0], false);
            } else {
                logs.half(x, y, z, axis, sides[3], false);
            }
        } else if (c3) {
            if (c4) {
                logs.quarter(x, y, z, axis, sides[1], false);
            } else {
                logs.half(x, y, z, axis, sides[0], false);
            }
        } else if (c4) {
            logs.half(x, y, z, axis, sides[1], false);
        } else {
            logs.full(x, y, z, axis, false);
        }
    }

    private static boolean isLog(WorldView world, int x, int y, int z) {
        return (world.kinds(x, y, z) & Kinds.LOG) != 0;
    }

    private static boolean isLogAlong(WorldView world, int x, int y, int z, Dir axis) {
        return isLog(world, x, y, z) && axis(world, x, y, z) == axis;
    }

    private static boolean connects(WorldView world, Dir side, int x, int y, int z, Dir axis) {
        int sx = x + side.x, sy = y + side.y, sz = z + side.z;
        if (!isLog(world, sx, sy, sz)) {
            return BFConfig.LOGS_CONNECT_SOLIDS.on() && world.opaque(sx, sy, sz);
        }
        if (axis(world, sx, sy, sz) != axis) {
            return false;
        }
        boolean lenient = BFConfig.LOGS_CONNECT_LENIENT.on();
        Dir lateral = axis.rotate(side);
        for (int pass = 0; pass < 2; pass++) {
            int lx = x + lateral.x, ly = y + lateral.y, lz = z + lateral.z;
            boolean beside = isLogAlong(world, lx, ly, lz, axis);
            boolean diagonal = isLogAlong(world, lx + side.x, ly + side.y, lz + side.z, axis);
            if (lenient ? beside || diagonal : beside && diagonal) {
                return true;
            }
            lateral = lateral.opposite();
        }
        return false;
    }

    private boolean showsFace(Dir side) {
        int sx = x + side.x, sy = y + side.y, sz = z + side.z;
        return !world.opaque(sx, sy, sz) || isLog(world, sx, sy, sz);
    }

    private boolean showsFullFace(Dir side) {
        int sx = x + side.x, sy = y + side.y, sz = z + side.z;
        if (!world.opaque(sx, sy, sz)) {
            return true;
        }
        if (!isLog(world, sx, sy, sz)) {
            return false;
        }
        return !connects(world, side.opposite(), sx, sy, sz, axis(world, sx, sy, sz));
    }

    private boolean showsCornerFace(Dir side) {
        int sx = x + side.x, sy = y + side.y, sz = z + side.z;
        if (!world.opaque(sx, sy, sz)) {
            return true;
        }
        if (!isLog(world, sx, sy, sz)) {
            return false;
        }
        Dir axis = axis(world, sx, sy, sz);
        return axis != side && axis != side.opposite();
    }

    private boolean largeRadiusNextTo(Dir side, Dir clock, Dir counter) {
        int sx = x + side.x, sy = y + side.y, sz = z + side.z;
        if (!isLog(world, sx, sy, sz)) {
            return true;
        }
        Dir axis = axis(world, sx, sy, sz);
        if (side.opposite() == axis) {
            side = axis;
        }
        if (side != axis) {
            return true;
        }
        if (connects(world, clock, sx, sy, sz, side) || connects(world, counter, sx, sy, sz, side)) {
            return true;
        }
        return connects(world, clock.opposite(), sx, sy, sz, side)
                && connects(world, counter.opposite(), sx, sy, sz, side);
    }

    private boolean isPerpendicular(Dir towards, Dir axis) {
        int sx = x + towards.x, sy = y + towards.y, sz = z + towards.z;
        return isLog(world, sx, sy, sz) && axis(world, sx, sy, sz) != axis;
    }

    private Object sprite(Dir side) {
        return world.faceSprite(baseX, baseY, baseZ, side);
    }

    private void moveTo(int nx, int ny, int nz) {
        x = nx;
        y = ny;
        z = nz;
    }

    // --- lighting

    /** Lights a shade from one corner of a face of the current block. */
    private void ao(Shade shade, Dir face, Dir hor, Dir vert) {
        shade.corner(world, x, y, z, face, hor, vert, tint, face.shade());
    }

    private void flat(Shade shade, Dir face) {
        shade.flat(world, x, y, z, face, tint);
    }

    private void vertex(Point p, double u, double v) {
        mesh.vertex(p.x, p.y, p.z, u, v);
    }

    private void vertex(Shade shade, Point p, double u, double v) {
        shade.apply(mesh);
        vertex(p, u, v);
    }

    private void vertex(Shade a, Shade b, float ratio, Point p, double u, double v) {
        a.applyMix(mesh, b, ratio);
        vertex(p, u, v);
    }

    // --- the three shapes

    private void full(int bx, int by, int bz, Dir axis, boolean connector) {
        moveTo(bx, by, bz);
        boolean front = !connector;
        boolean back = front;
        if (BFConfig.LOGS_CONNECT_PERPENDICULAR.on() && !connector) {
            front = !isPerpendicular(axis, axis);
            if (!front) {
                full(bx + axis.x, by + axis.y, bz + axis.z, axis.opposite(), true);
                moveTo(bx, by, bz);
            }
            back = !isPerpendicular(axis.opposite(), axis);
            if (!back) {
                full(bx - axis.x, by - axis.y, bz - axis.z, axis, true);
                moveTo(bx, by, bz);
            }
        }
        for (Dir clock : UVPlane.sides(axis)) {
            corner(axis, clock, axis.rotate(clock), connector, front, back);
        }
    }

    private void half(int bx, int by, int bz, Dir axis, Dir side, boolean connector) {
        moveTo(bx, by, bz);
        Dir counter = axis.rotate(side);
        Dir clock = counter.opposite();
        Dir back = side.opposite();
        Dir opposite = axis.opposite();
        boolean drawn = false;

        Point mid = new Point(bx + 0.5, by + 0.5, bz + 0.5);
        Point front = mid.add(axis, 0.5);
        Point frontCenterCounter = front.add(counter, 0.5);
        Point frontCenterClock = front.add(clock, 0.5);
        Point frontCornerCounter = frontCenterCounter.add(back, 0.5);
        Point frontCornerClock = frontCenterClock.add(back, 0.5);
        // a connector stops in the middle of the other log, pulled in a little so the two don't z-fight
        double reach = connector ? 0.5 * BFConfig.LOGS_Z_PROTECTION.asDouble() : 0.5;
        Point rear = connector ? mid : mid.add(opposite, 0.5);
        Point backCenterCounter = rear.add(counter, reach);
        Point backCenterClock = rear.add(clock, reach);
        Point backCornerCounter = backCenterCounter.add(back, reach);
        Point backCornerClock = backCenterClock.add(back, reach);

        double h = (axis.x + axis.y + axis.z) / 2.0;
        double frontV = 0.5 - h;
        double backV = 0.5 + (connector ? 0 : h);
        Object spriteCounter = sprite(counter);
        Object spriteClock = sprite(clock);
        Object spriteBack = sprite(connector ? baseAxis.rotate(axis).rotate(side) : back);

        if (showsFace(counter)) {
            counterFace(spriteCounter, counter, side, axis, frontCenterCounter, backCenterCounter, backCornerCounter,
                    frontCornerCounter, 0.5 + h, frontV, backV);
            drawn = true;
        }
        if (showsFace(clock)) {
            mesh.sprite = spriteClock;
            double cornerU = 0.5 - h;
            if (smooth) {
                ao(c[0], clock, back, axis);
                ao(c[1], clock, back, opposite);
                ao(c[2], clock, side, opposite);
                ao(c[3], clock, side, axis);
                vertex(c[0], frontCornerClock, cornerU, frontV);
                vertex(c[1], backCornerClock, cornerU, backV);
                vertex(c[1], c[2], 0.5f, backCenterClock, 0.5, backV);
                vertex(c[0], c[3], 0.5f, frontCenterClock, 0.5, frontV);
            } else {
                flat(c[0], clock);
                c[0].apply(mesh);
                vertex(frontCornerClock, cornerU, frontV);
                vertex(backCornerClock, cornerU, backV);
                vertex(backCenterClock, 0.5, backV);
                vertex(frontCenterClock, 0.5, frontV);
            }
            drawn = true;
        }
        if (showsFullFace(back)) {
            backFace(spriteBack, back, counter, clock, axis, frontCornerCounter, backCornerCounter, backCornerClock,
                    frontCornerClock, 0.5 - h, 0.5 + h, frontV, backV);
            drawn = true;
        }

        boolean drawFront = !connector;
        boolean drawBack = drawFront;
        if (BFConfig.LOGS_CONNECT_PERPENDICULAR.on() && drawn && !connector) {
            drawFront = !isPerpendicular(axis, axis);
            if (!drawFront) {
                half(bx + axis.x, by + axis.y, bz + axis.z, opposite, side, true);
                moveTo(bx, by, bz);
            }
            drawBack = !isPerpendicular(opposite, axis);
            if (!drawBack) {
                half(bx - axis.x, by - axis.y, bz - axis.z, axis, side, true);
                moveTo(bx, by, bz);
            }
        }

        if (drawFront && showsFace(axis)) {
            mesh.sprite = sprite(axis);
            UVPlane plane = UVPlane.of(axis);
            double sideU = plane.u(side) * 0.5, sideV = plane.v(side) * 0.5;
            double counterU = 0.5 + plane.u(counter) * 0.5, counterV = 0.5 + plane.v(counter) * 0.5;
            double clockU = 0.5 - plane.u(counter) * 0.5, clockV = 0.5 - plane.v(counter) * 0.5;
            if (smooth) {
                ao(c[0], axis, counter, side);
                ao(c[1], axis, counter, back);
                ao(c[2], axis, clock, back);
                ao(c[3], axis, clock, side);
                vertex(c[0], c[1], 0.5f, frontCenterCounter, counterU, counterV);
                vertex(c[1], frontCornerCounter, counterU - sideU, counterV - sideV);
                vertex(c[2], frontCornerClock, clockU - sideU, clockV - sideV);
                vertex(c[2], c[3], 0.5f, frontCenterClock, clockU, clockV);
            } else {
                flat(c[0], axis);
                c[0].apply(mesh);
                vertex(frontCenterCounter, counterU, counterV);
                vertex(frontCornerCounter, counterU - sideU, counterV - sideV);
                vertex(frontCornerClock, clockU - sideU, clockV - sideV);
                vertex(frontCenterClock, clockU, clockV);
            }
        }
        if (drawBack && showsFace(opposite)) {
            mesh.sprite = sprite(opposite);
            UVPlane plane = UVPlane.of(opposite);
            double sideU = plane.u(side) * 0.5, sideV = plane.v(side) * 0.5;
            double counterU = 0.5 + plane.u(counter) * 0.5, counterV = 0.5 + plane.v(counter) * 0.5;
            double clockU = 0.5 - plane.u(counter) * 0.5, clockV = 0.5 - plane.v(counter) * 0.5;
            if (smooth) {
                ao(c[0], opposite, clock, side);
                ao(c[1], opposite, clock, back);
                ao(c[2], opposite, counter, back);
                ao(c[3], opposite, counter, side);
                vertex(c[0], c[1], 0.5f, backCenterClock, clockU, clockV);
                vertex(c[1], backCornerClock, clockU - sideU, clockV - sideV);
                vertex(c[2], backCornerCounter, counterU - sideU, counterV - sideV);
                vertex(c[2], c[3], 0.5f, backCenterCounter, counterU, counterV);
            } else {
                flat(c[0], opposite);
                c[0].apply(mesh);
                vertex(backCenterClock, clockU, clockV);
                vertex(backCornerClock, clockU - sideU, clockV - sideV);
                vertex(backCornerCounter, counterU - sideU, counterV - sideV);
                vertex(backCenterCounter, counterU, counterV);
            }
        }
        corner(axis, side, counter, connector, drawFront, drawBack);
        corner(axis, clock, side, connector, drawFront, drawBack);
    }

    /** The flat cut face of a half or quarter log that looks counterclockwise. */
    private void counterFace(Object sprite, Dir counter, Dir side, Dir axis, Point frontCenter, Point backCenter,
            Point backCorner, Point frontCorner, double cornerU, double frontV, double backV) {
        Dir back = side.opposite();
        mesh.sprite = sprite;
        if (smooth) {
            ao(c[0], counter, side, axis);
            ao(c[1], counter, side, axis.opposite());
            ao(c[2], counter, back, axis.opposite());
            ao(c[3], counter, back, axis);
            vertex(c[0], c[3], 0.5f, frontCenter, 0.5, frontV);
            vertex(c[1], c[2], 0.5f, backCenter, 0.5, backV);
            vertex(c[2], backCorner, cornerU, backV);
            vertex(c[3], frontCorner, cornerU, frontV);
        } else {
            flat(c[0], counter);
            c[0].apply(mesh);
            vertex(frontCenter, 0.5, frontV);
            vertex(backCenter, 0.5, backV);
            vertex(backCorner, cornerU, backV);
            vertex(frontCorner, cornerU, frontV);
        }
    }

    /** The face opposite the rounded side. */
    private void backFace(Object sprite, Dir back, Dir counter, Dir clock, Dir axis, Point frontCornerCounter,
            Point backCornerCounter, Point backCornerClock, Point frontCornerClock, double counterU, double clockU,
            double frontV, double backV) {
        mesh.sprite = sprite;
        if (smooth) {
            ao(c[0], back, counter, axis);
            ao(c[1], back, counter, axis.opposite());
            ao(c[2], back, clock, axis.opposite());
            ao(c[3], back, clock, axis);
            vertex(c[0], frontCornerCounter, counterU, frontV);
            vertex(c[1], backCornerCounter, counterU, backV);
            vertex(c[2], backCornerClock, clockU, backV);
            vertex(c[3], frontCornerClock, clockU, frontV);
        } else {
            flat(c[0], back);
            c[0].apply(mesh);
            vertex(frontCornerCounter, counterU, frontV);
            vertex(backCornerCounter, counterU, backV);
            vertex(backCornerClock, clockU, backV);
            vertex(frontCornerClock, clockU, frontV);
        }
    }

    private void quarter(int bx, int by, int bz, Dir axis, Dir side, boolean connector) {
        moveTo(bx, by, bz);
        Dir counter = axis.rotate(side);
        Dir clock = counter.opposite();
        Dir back = side.opposite();
        Dir opposite = axis.opposite();
        boolean drawn = false;

        Point mid = new Point(bx + 0.5, by + 0.5, bz + 0.5);
        Point front = mid.add(axis, 0.5);
        Point frontCenterCounter = front.add(counter, 0.5);
        Point frontCenterClock = front.add(clock, 0.5);
        Point frontCornerCounter = frontCenterCounter.add(back, 0.5);
        Point frontCornerClock = frontCenterClock.add(back, 0.5);
        Point frontCenterSide = front.add(side, 0.5);
        Point frontCornerSide = frontCenterClock.add(side, 0.5);
        double reach = connector ? 0.5 * BFConfig.LOGS_Z_PROTECTION.asDouble() : 0.5;
        Point rear = connector ? mid : mid.add(opposite, 0.5);
        Point backCenterCounter = rear.add(counter, reach);
        Point backCenterClock = rear.add(clock, reach);
        Point backCornerCounter = backCenterCounter.add(back, reach);
        Point backCornerClock = backCenterClock.add(back, reach);
        Point backCenterSide = rear.add(side, reach);
        Point backCornerSide = backCenterClock.add(side, reach);

        double h = (axis.x + axis.y + axis.z) / 2.0;
        double frontV = 0.5 - h;
        double backV = 0.5 + (connector ? 0 : h);
        Dir transpose = connector ? baseAxis.rotate(axis) : null;
        Object spriteMain = sprite(connector ? side.rotate(transpose) : side);
        Object spriteCounter = sprite(counter);
        Object spriteClock = sprite(clock);
        Object spriteBack = sprite(connector ? transpose.rotate(side) : back);

        if (showsFace(side)) {
            mesh.sprite = spriteMain;
            double cornerU = 0.5 - h;
            if (smooth) {
                ao(c[0], side, clock, axis);
                ao(c[1], side, clock, opposite);
                ao(c[2], side, counter, opposite);
                ao(c[3], side, counter, axis);
                vertex(c[0], frontCornerSide, cornerU, frontV);
                vertex(c[1], backCornerSide, cornerU, backV);
                vertex(c[1], c[2], 0.5f, backCenterSide, 0.5, backV);
                vertex(c[0], c[3], 0.5f, frontCenterSide, 0.5, frontV);
            } else {
                flat(c[0], side);
                c[0].apply(mesh);
                vertex(frontCornerSide, cornerU, frontV);
                vertex(backCornerSide, cornerU, backV);
                vertex(backCenterSide, 0.5, backV);
                vertex(frontCenterSide, 0.5, frontV);
            }
            drawn = true;
        }
        if (showsFace(counter)) {
            counterFace(spriteCounter, counter, side, axis, frontCenterCounter, backCenterCounter, backCornerCounter,
                    frontCornerCounter, 0.5 + h, frontV, backV);
            drawn = true;
        }
        if (showsFullFace(clock)) {
            mesh.sprite = spriteClock;
            double cornerU = 0.5 - h, farU = 0.5 + h;
            if (smooth) {
                ao(c[0], clock, back, axis);
                ao(c[1], clock, back, opposite);
                ao(c[2], clock, side, opposite);
                ao(c[3], clock, side, axis);
                vertex(c[0], frontCornerClock, cornerU, frontV);
                vertex(c[1], backCornerClock, cornerU, backV);
                vertex(c[1], c[2], 0.5f, backCornerSide, farU, backV);
                vertex(c[0], c[3], 0.5f, frontCornerSide, farU, frontV);
            } else {
                flat(c[0], clock);
                c[0].apply(mesh);
                vertex(frontCornerClock, cornerU, frontV);
                vertex(backCornerClock, cornerU, backV);
                vertex(backCornerSide, farU, backV);
                vertex(frontCornerSide, farU, frontV);
            }
            drawn = true;
        }
        if (showsFullFace(back)) {
            backFace(spriteBack, back, counter, clock, axis, frontCornerCounter, backCornerCounter, backCornerClock,
                    frontCornerClock, 0.5 - h, 0.5 + h, frontV, backV);
            drawn = true;
        }

        boolean drawFront = !connector;
        boolean drawBack = drawFront;
        if (BFConfig.LOGS_CONNECT_PERPENDICULAR.on() && drawn && !connector) {
            drawFront = !isPerpendicular(axis, axis);
            if (!drawFront) {
                quarter(bx + axis.x, by + axis.y, bz + axis.z, opposite, counter, true);
                moveTo(bx, by, bz);
            }
            drawBack = !isPerpendicular(opposite, axis);
            if (!drawBack) {
                quarter(bx - axis.x, by - axis.y, bz - axis.z, axis, side, true);
                moveTo(bx, by, bz);
            }
        }

        if (drawFront && showsFace(axis)) {
            mesh.sprite = sprite(axis);
            UVPlane plane = UVPlane.of(axis);
            double sideU = plane.u(side) * 0.5, sideV = plane.v(side) * 0.5;
            double counterHalfU = plane.u(counter) * 0.5, counterHalfV = plane.v(counter) * 0.5;
            double counterU = 0.5 + counterHalfU, counterV = 0.5 + counterHalfV;
            double clockU = 0.5 - counterHalfU, clockV = 0.5 - counterHalfV;
            double midSideU = 0.5 + sideU, midSideV = 0.5 + sideV;
            if (smooth) {
                ao(c[0], axis, counter, side);
                ao(c[1], axis, counter, back);
                ao(c[2], axis, clock, back);
                ao(c[3], axis, clock, side);
                vertex(c[0], c[1], 0.5f, frontCenterCounter, counterU, counterV);
                vertex(c[1], frontCornerCounter, counterU - sideU, counterV - sideV);
                vertex(c[2], frontCornerClock, clockU - sideU, clockV - sideV);
                vertex(c[2], c[3], 0.5f, frontCenterClock, clockU, clockV);
                vertex(c[0], c[3], 0.5f, frontCenterSide, midSideU, midSideV);
                c[1].average(c[0]);
                c[2].average(c[3]);
                vertex(c[1], c[2], 0.5f, front, 0.5, 0.5);
                vertex(c[2], frontCenterClock, clockU, clockV);
                vertex(c[3], frontCornerSide, midSideU - counterHalfU, midSideV - counterHalfV);
            } else {
                flat(c[0], axis);
                c[0].apply(mesh);
                vertex(frontCenterCounter, counterU, counterV);
                vertex(frontCornerCounter, counterU - sideU, counterV - sideV);
                vertex(frontCornerClock, clockU - sideU, clockV - sideV);
                vertex(frontCenterClock, clockU, clockV);
                vertex(frontCenterSide, midSideU, midSideV);
                vertex(front, 0.5, 0.5);
                vertex(frontCenterClock, clockU, clockV);
                vertex(frontCornerSide, midSideU - counterHalfU, midSideV - counterHalfV);
            }
        }
        if (drawBack && showsFace(opposite)) {
            mesh.sprite = sprite(opposite);
            UVPlane plane = UVPlane.of(opposite);
            double sideU = plane.u(side) * 0.5, sideV = plane.v(side) * 0.5;
            double counterHalfU = plane.u(counter) * 0.5, counterHalfV = plane.v(counter) * 0.5;
            double counterU = 0.5 + counterHalfU, counterV = 0.5 + counterHalfV;
            double clockU = 0.5 - counterHalfU, clockV = 0.5 - counterHalfV;
            double midSideU = 0.5 + sideU, midSideV = 0.5 + sideV;
            if (smooth) {
                ao(c[0], opposite, clock, side);
                ao(c[1], opposite, clock, back);
                ao(c[2], opposite, counter, back);
                ao(c[3], opposite, counter, side);
                vertex(c[0], c[1], 0.5f, backCenterClock, clockU, clockV);
                vertex(c[1], backCornerClock, clockU - sideU, clockV - sideV);
                vertex(c[2], backCornerCounter, counterU - sideU, counterV - sideV);
                vertex(c[2], c[3], 0.5f, backCenterCounter, counterU, counterV);
                vertex(c[0], backCornerSide, midSideU - counterHalfU, midSideV - counterHalfV);
                c[1].average(c[0]);
                vertex(c[1], backCenterClock, clockU, clockV);
                c[2].average(c[3]);
                vertex(c[2], c[1], 0.5f, rear, 0.5, 0.5);
                vertex(c[0], c[3], 0.5f, backCenterSide, midSideU, midSideV);
            } else {
                flat(c[0], opposite);
                c[0].apply(mesh);
                vertex(backCenterClock, clockU, clockV);
                vertex(backCornerClock, clockU - sideU, clockV - sideV);
                vertex(backCornerCounter, counterU - sideU, counterV - sideV);
                vertex(backCenterCounter, counterU, counterV);
                vertex(backCornerSide, midSideU - counterHalfU, midSideV - counterHalfV);
                vertex(backCenterClock, clockU, clockV);
                vertex(rear, 0.5, 0.5);
                vertex(backCenterSide, midSideU, midSideV);
            }
        }
        corner(axis, side, counter, connector, drawFront, drawBack);
    }

    /** The rounded quarter between the {@code clock} and {@code counter} sides of the current block. */
    private void corner(Dir axis, Dir clock, Dir counter, boolean connector, boolean drawFront, boolean drawBack) {
        Dir opposite = axis.opposite();
        Dir counterOpp = counter.opposite();
        Dir clockOpp = clock.opposite();

        boolean large = connects(world, clockOpp, baseX, baseY, baseZ, baseAxis)
                && connects(world, counterOpp, baseX, baseY, baseZ, baseAxis);
        boolean largeFront = large && (connector || largeRadiusNextTo(axis, clock, counter));
        boolean largeBack = large && (connector || largeRadiusNextTo(opposite, clock, counter));
        double radiusSmall = BFConfig.LOGS_RADIUS_SMALL.asFloat();
        double radiusLarge = BFConfig.LOGS_RADIUS_LARGE.asFloat();
        double frontRadius = largeFront ? radiusLarge : radiusSmall;
        double backRadius = largeBack ? radiusLarge : radiusSmall;

        double frontEdge = 0.5 - frontRadius;
        double frontDiagReach = frontRadius / 2.0 + frontEdge;
        float frontEdgeRatio = (float) frontEdge * 2f;
        float frontDiagRatio = (float) frontDiagReach * 2f * BFMath.ROOT2;
        double backEdge = 0.5 - backRadius;
        float backEdgeRatio = (float) backEdge * 2f;

        Point mid = new Point(x + 0.5, y + 0.5, z + 0.5);
        Point front = mid.add(axis, 0.5);
        Point frontClockCenter = front.add(clock, 0.5);
        Point frontCounterCenter = front.add(counter, 0.5);
        Point frontClockEdge = frontClockCenter.add(counter, frontEdge);
        Point frontCounterEdge = frontCounterCenter.add(clock, frontEdge);
        Point frontDiag = front.add(clock, frontDiagReach).add(counter, frontDiagReach);

        double protection = BFConfig.LOGS_Z_PROTECTION.asDouble();
        double reach = connector ? 0.5 * protection : 0.5;
        double backDiagReach = (connector ? backRadius * protection / 2.0 : backRadius / 2.0) + backEdge;
        float backDiagRatio = (float) backDiagReach * 2f * BFMath.ROOT2;
        Point rear = connector ? mid : mid.add(opposite, 0.5);
        Point backClockCenter = rear.add(clock, reach);
        Point backCounterCenter = rear.add(counter, reach);
        Point backDiag = rear.add(clock, backDiagReach).add(counter, backDiagReach);
        Point backClockEdge = backClockCenter.add(counter, backEdge);
        Point backCounterEdge = backCounterCenter.add(clock, backEdge);

        if (!smooth) {
            flat(c[0], axis);
            flat(c[1], opposite);
            flat(c[2], clock);
            flat(c[3], counter);
        }

        drawFront = drawFront && showsCornerFace(axis);
        if (drawFront) {
            mesh.sprite = sprite(axis);
            UVPlane plane = UVPlane.of(axis);
            int clockU = plane.u(clock), clockV = plane.v(clock);
            int counterU = plane.u(counter), counterV = plane.v(counter);
            double cornerU = 0.5 + (clockU + counterU) * 0.5, cornerV = 0.5 + (clockV + counterV) * 0.5;
            double clockEdgeU = cornerU - counterU * frontRadius, clockEdgeV = cornerV - counterV * frontRadius;
            double counterEdgeU = cornerU - clockU * frontRadius, counterEdgeV = cornerV - clockV * frontRadius;
            double clockMidU = 0.5 + clockU * 0.5, clockMidV = 0.5 + clockV * 0.5;
            double counterMidU = 0.5 + counterU * 0.5, counterMidV = 0.5 + counterV * 0.5;
            if (smooth) {
                ao(c[0], axis, counter, clock);
                ao(c[1], axis, counter, clockOpp);
                ao(c[2], axis, counterOpp, clockOpp);
                ao(c[3], axis, counterOpp, clock);
                c[1].average(c[0]);
                c[2].average(c[3]);
                c[2].average(c[1]);
                c[3].average(c[0]);
                vertex(c[2], front, 0.5, 0.5);
                vertex(c[3], frontClockCenter, clockMidU, clockMidV);
                vertex(c[3], c[0], frontEdgeRatio, frontClockEdge, clockEdgeU, clockEdgeV);
                vertex(c[2], c[0], frontDiagRatio, frontDiag, cornerU, cornerV);
                vertex(c[2], front, 0.5, 0.5);
                vertex(c[2], c[0], frontDiagRatio, frontDiag, cornerU, cornerV);
                vertex(c[1], c[0], frontEdgeRatio, frontCounterEdge, counterEdgeU, counterEdgeV);
                vertex(c[1], frontCounterCenter, counterMidU, counterMidV);
            } else {
                c[0].apply(mesh);
                vertex(front, 0.5, 0.5);
                vertex(frontClockCenter, clockMidU, clockMidV);
                vertex(frontClockEdge, clockEdgeU, clockEdgeV);
                vertex(frontDiag, cornerU, cornerV);
                vertex(front, 0.5, 0.5);
                vertex(frontDiag, cornerU, cornerV);
                vertex(frontCounterEdge, counterEdgeU, counterEdgeV);
                vertex(frontCounterCenter, counterMidU, counterMidV);
            }
        }
        drawBack = drawBack && showsCornerFace(opposite);
        if (drawBack) {
            mesh.sprite = sprite(opposite);
            UVPlane plane = UVPlane.of(opposite);
            int clockU = plane.u(clock), clockV = plane.v(clock);
            int counterU = plane.u(counter), counterV = plane.v(counter);
            double cornerU = 0.5 + (clockU + counterU) * 0.5, cornerV = 0.5 + (clockV + counterV) * 0.5;
            double clockEdgeU = cornerU - counterU * backRadius, clockEdgeV = cornerV - counterV * backRadius;
            double counterEdgeU = cornerU - clockU * backRadius, counterEdgeV = cornerV - clockV * backRadius;
            double clockMidU = 0.5 + clockU * 0.5, clockMidV = 0.5 + clockV * 0.5;
            double counterMidU = 0.5 + counterU * 0.5, counterMidV = 0.5 + counterV * 0.5;
            if (smooth) {
                ao(c[0], opposite, counter, clock);
                ao(c[1], opposite, counter, clockOpp);
                ao(c[2], opposite, counterOpp, clockOpp);
                ao(c[3], opposite, counterOpp, clock);
                c[1].average(c[0]);
                c[2].average(c[3]);
                c[2].average(c[1]);
                c[3].average(c[0]);
                vertex(c[2], rear, 0.5, 0.5);
                vertex(c[1], backCounterCenter, counterMidU, counterMidV);
                vertex(c[1], c[0], backEdgeRatio, backCounterEdge, counterEdgeU, counterEdgeV);
                vertex(c[2], c[0], backDiagRatio, backDiag, cornerU, cornerV);
                vertex(c[2], rear, 0.5, 0.5);
                vertex(c[2], c[0], backDiagRatio, backDiag, cornerU, cornerV);
                vertex(c[3], c[0], backEdgeRatio, backClockEdge, clockEdgeU, clockEdgeV);
                vertex(c[3], backClockCenter, clockMidU, clockMidV);
            } else {
                c[1].apply(mesh);
                vertex(rear, 0.5, 0.5);
                vertex(backCounterCenter, counterMidU, counterMidV);
                vertex(backCounterEdge, counterEdgeU, counterEdgeV);
                vertex(backDiag, cornerU, cornerV);
                vertex(rear, 0.5, 0.5);
                vertex(backDiag, cornerU, cornerV);
                vertex(backClockEdge, clockEdgeU, clockEdgeV);
                vertex(backClockCenter, clockMidU, clockMidV);
            }
        }

        // the bark: a flat strip along each of the two sides and two facets across the corner
        int sign = axis.x + axis.y + axis.z;
        double h = sign / 2.0;
        Object spriteClock = sprite(clock);
        Object spriteCounter = sprite(counter);
        double frontV = 0.5 - h;
        double backV = 0.5 + (connector ? 0 : h);
        double clockCornerU = 0.5 + h;
        double clockFrontEdgeU = 0.5 + frontEdge * sign;
        double clockBackEdgeU = 0.5 + backEdge * sign;
        double counterCornerU = 0.5 - h;
        double counterFrontEdgeU = 0.5 - frontEdge * sign;
        double counterBackEdgeU = 0.5 - backEdge * sign;

        if (smooth) {
            ao(c[0], clock, counterOpp, axis);
            ao(c[1], clock, counterOpp, opposite);
            ao(c[2], clock, counter, opposite);
            ao(c[3], clock, counter, axis);
            c[0].average(c[3]);
            c[1].average(c[2]);
            c[2].setMix(c[1], c[2], backEdgeRatio);
            c[3].setMix(c[0], c[3], frontEdgeRatio);
            ao(c[4], counter, clock, axis);
            ao(c[5], counter, clock, opposite);
            ao(c[6], counter, clockOpp, opposite);
            ao(c[7], counter, clockOpp, axis);
            c[7].average(c[4]);
            c[6].average(c[5]);
            c[5].setMix(c[6], c[5], backEdgeRatio);
            c[4].setMix(c[7], c[4], frontEdgeRatio);
        }

        boolean drawClock = showsFace(clock);
        if (drawClock) {
            mesh.sprite = spriteClock;
            if (smooth) {
                vertex(c[0], frontClockCenter, 0.5, frontV);
                vertex(c[1], backClockCenter, 0.5, backV);
                vertex(c[2], backClockEdge, clockBackEdgeU, backV);
                vertex(c[3], frontClockEdge, clockFrontEdgeU, frontV);
            } else {
                c[2].apply(mesh);
                vertex(frontClockCenter, 0.5, frontV);
                vertex(backClockCenter, 0.5, backV);
                vertex(backClockEdge, clockBackEdgeU, backV);
                vertex(frontClockEdge, clockFrontEdgeU, frontV);
            }
        }
        boolean drawCounter = showsFace(counter);
        if (drawCounter) {
            mesh.sprite = spriteCounter;
            if (smooth) {
                vertex(c[4], frontCounterEdge, counterFrontEdgeU, frontV);
                vertex(c[5], backCounterEdge, counterBackEdgeU, backV);
                vertex(c[6], backCounterCenter, 0.5, backV);
                vertex(c[7], frontCounterCenter, 0.5, frontV);
            } else {
                c[3].apply(mesh);
                vertex(frontCounterEdge, counterFrontEdgeU, frontV);
                vertex(backCounterEdge, counterBackEdgeU, backV);
                vertex(backCounterCenter, 0.5, backV);
                vertex(frontCounterCenter, 0.5, frontV);
            }
        }

        if (!(drawFront || drawBack || drawClock || drawCounter || showsFace(axis) || showsFace(opposite))) {
            return;
        }
        if (smooth) {
            Shade.diagonal(c[3], c[2], c[5], c[4]);
            c[0].setMix(c[2], c[5], 0.5f);
            mesh.sprite = spriteClock;
            vertex(c[3], frontClockEdge, clockFrontEdgeU, frontV);
            vertex(c[2], backClockEdge, clockBackEdgeU, backV);
            vertex(c[0], backDiag, clockCornerU, backV);
            vertex(c[3], c[4], 0.5f, frontDiag, clockCornerU, frontV);
            mesh.sprite = spriteCounter;
            c[3].applyMix(mesh, c[4], 0.5f);
            vertex(frontDiag, counterCornerU, frontV);
            vertex(c[0], backDiag, counterCornerU, backV);
            vertex(c[5], backCounterEdge, counterBackEdgeU, backV);
            vertex(c[4], frontCounterEdge, counterFrontEdgeU, frontV);
        } else {
            // one colour for both facets, between the two sides and as bright as the brightest face
            int light = Math.max(Math.max(c[2].light, c[3].light), Math.max(c[0].light, c[1].light));
            int color = c[2].color == c[3].color ? c[2].color : Shade.mix(c[2].color, c[3].color, 0.5f);
            Shade diagonal = new Shade();
            diagonal.set(light, color, BFMath.lerp(c[2].ao, c[3].ao, 0.5f));
            diagonal.apply(mesh);
            mesh.sprite = spriteClock;
            vertex(frontClockEdge, clockFrontEdgeU, frontV);
            vertex(backClockEdge, clockBackEdgeU, backV);
            vertex(backDiag, clockCornerU, backV);
            vertex(frontDiag, clockCornerU, frontV);
            mesh.sprite = spriteCounter;
            vertex(frontDiag, counterCornerU, frontV);
            vertex(backDiag, counterCornerU, backV);
            vertex(backCounterEdge, counterBackEdgeU, backV);
            vertex(frontCounterEdge, counterFrontEdgeU, frontV);
        }
    }
}
