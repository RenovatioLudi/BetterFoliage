package gtnhqol.betterfoliagelegacy.core;

/** The hashing and interpolation the original uses to place things, so a block looks the same as on 1.7.10. */
public final class BFMath {

    public static final float PI2 = (float) (Math.PI * 2.0);
    public static final float ROOT2 = (float) Math.sqrt(2.0);

    private BFMath() {
    }

    public static int hash(int x) {
        x ^= x >>> 16;
        x *= 0x7FEB352D;
        x ^= x >>> 15;
        x *= 0x846CA68B;
        x ^= x >>> 16;
        return x;
    }

    public static int hashCoords(int x, int y, int z, int salt) {
        int h = hash(salt + BFConfig.seed());
        h = hash(x + h);
        h = hash(y + h);
        return hash(z + h);
    }

    public static int hashCoords(int x, int y, int z) {
        return hashCoords(x, y, z, 0);
    }

    /** A hash mapped onto [0, 1]. */
    public static double unit(int hash) {
        return (double) ((long) hash - Integer.MIN_VALUE) / (double) 0xFFFFFFFFL;
    }

    public static float range(int hash, float min, float max) {
        return lerp(min, max, (float) unit(hash));
    }

    public static float lerp(float min, float max, float t) {
        return (max - min) * t + min;
    }
}
