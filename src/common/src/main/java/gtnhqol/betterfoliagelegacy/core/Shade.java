package gtnhqol.betterfoliagelegacy.core;

/** The lighting of one corner, as the original's ShadingInfo keeps it, and the 1.7.10 smooth lighting maths. */
final class Shade {

    private static final float DIAGONAL_MIN_AO = 0.25f;

    int color = 0xFFFFFF;
    int light = 0xFF;
    float ao = 1f;

    void set(int light, int color, float ao) {
        this.light = light;
        this.color = color;
        this.ao = ao;
    }

    private static int scale(int color, float ao) {
        return channel(color >> 16, ao) << 16 | channel(color >> 8, ao) << 8 | channel(color, ao);
    }

    private static int channel(int value, float ao) {
        return Math.max(0, Math.min(255, (int) (ao * (value & 0xFF))));
    }

    static int gray(float brightness) {
        return scale(0xFFFFFF, brightness);
    }

    static int multiply(int color, float factor) {
        return scale(color, factor);
    }

    void apply(Mesh mesh) {
        mesh.shade(scale(color, ao), light);
    }

    void applyMix(Mesh mesh, Shade other, float ratio) {
        int mixed = color == other.color ? color : mix(color, other.color, ratio);
        mesh.shade(scale(mixed, BFMath.lerp(ao, other.ao, ratio)), (light + other.light) >> 1 & 0xFF00FF);
    }

    void average(Shade other) {
        setMix(this, other, 0.5f);
    }

    void setMix(Shade a, Shade b, float ratio) {
        float newAo = BFMath.lerp(a.ao, b.ao, ratio);
        light = (a.light + b.light) >> 1 & 0xFF00FF;
        if (a.color != b.color) {
            color = mix(a.color, b.color, ratio);
        }
        ao = newAo;
    }

    static int mix(int a, int b, float ratio) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= (Math.round(BFMath.lerp(a >> shift & 0xFF, b >> shift & 0xFF, ratio)) & 0xFF) << shift;
        }
        return out;
    }

    /** The diagonal faces of a round log: they share sky light and never get darker than a quarter. */
    static void diagonal(Shade topClock, Shade bottomClock, Shade bottomCounter, Shade topCounter) {
        int top = Math.max(topClock.light, topCounter.light) & 0xFF0000;
        int bottom = Math.max(bottomClock.light, bottomCounter.light) & 0xFF0000;
        topClock.light = top | (topClock.light & 0xFF);
        bottomClock.light = bottom | (bottomClock.light & 0xFF);
        topCounter.light = top | (topCounter.light & 0xFF);
        bottomCounter.light = bottom | (bottomCounter.light & 0xFF);
        for (Shade s : new Shade[] {topClock, bottomClock, bottomCounter, topCounter}) {
            s.ao = Math.max(s.ao, DIAGONAL_MIN_AO);
        }
    }

    /** Smooth lighting of the corner of {@code face} towards {@code hor} and {@code vert}. */
    void corner(WorldView world, int x, int y, int z, Dir face, Dir hor, Dir vert, int tint, float faceShade) {
        if (hor.y != 0 || vert.x != 0) {
            Dir swap = hor;
            hor = vert;
            vert = swap;
        }
        int fx = x + face.x, fy = y + face.y, fz = z + face.z;
        int hx = fx + hor.x, hy = fy + hor.y, hz = fz + hor.z;
        int vx = fx + vert.x, vy = fy + vert.y, vz = fz + vert.z;
        int faceLight = Features.light(world, fx, fy, fz);
        int horLight = Features.light(world, hx, hy, hz);
        int vertLight = Features.light(world, vx, vy, vz);
        float faceAo = world.aoValue(fx, fy, fz);
        float horAo = world.aoValue(hx, hy, hz);
        float vertAo = world.aoValue(vx, vy, vz);
        float cornerAo;
        int cornerLight;
        // the diagonal is only hidden when both blocks beyond the two edges are solid
        if (world.solid(hx + face.x, hy + face.y, hz + face.z) && world.solid(vx + face.x, vy + face.y, vz + face.z)) {
            cornerAo = horAo;
            cornerLight = horLight;
        } else {
            int dx = hx + vert.x, dy = hy + vert.y, dz = hz + vert.z;
            cornerAo = world.aoValue(dx, dy, dz);
            cornerLight = Features.light(world, dx, dy, dz);
        }
        set(blend(horLight, cornerLight, vertLight, faceLight), tint, faceShade * (faceAo + horAo + vertAo + cornerAo) / 4f);
    }

    private static int blend(int a, int b, int c, int d) {
        if (a == 0) {
            a = d;
        }
        if (b == 0) {
            b = d;
        }
        if (c == 0) {
            c = d;
        }
        return a + b + c + d >> 2 & 0xFF00FF;
    }

    /** Flat lighting of one face. */
    void flat(WorldView world, int x, int y, int z, Dir face, int tint) {
        set(Features.light(world, x + face.x, y + face.y, z + face.z), tint, face.shade());
    }
}
