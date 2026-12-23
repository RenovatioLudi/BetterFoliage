package gtnhqol.betterfoliagelegacy.core;

import java.util.Random;

/** The wind that carries falling leaves: a new direction every six to ten seconds, turned to gradually. */
public final class Wind {

    private static final float CALM_RATE = 0.005f;
    private static final float STORM_RATE = 0.015f;
    private static final int MIN_TICKS = 120;
    private static final int MAX_TICKS = 200;

    private static final Random RANDOM = new Random();
    private static long nextChange;
    private static float targetX, targetZ;
    private static float x, z;

    public static float x() {
        return x;
    }

    public static float z() {
        return z;
    }

    public static void tick(long worldTime, boolean raining) {
        if (!BFConfig.ENABLED.on() || !BFConfig.FALLING_ENABLED.on()) {
            return;
        }
        if (worldTime >= nextChange) {
            change(worldTime, raining);
        }
        float rate = raining ? STORM_RATE : CALM_RATE;
        x += Math.max(-rate, Math.min(rate, targetX - x));
        z += Math.max(-rate, Math.min(rate, targetZ - z));
    }

    /** Picks a new direction. Also called when a world is joined. */
    public static void change(long worldTime, boolean raining) {
        nextChange = worldTime + MIN_TICKS + RANDOM.nextInt(MAX_TICKS - MIN_TICKS);
        float direction = BFMath.PI2 * RANDOM.nextFloat();
        float strength = BFConfig.FALLING_WIND.asFloat();
        float speed = Math.abs((float) (RANDOM.nextGaussian() * strength));
        if (raining) {
            // the original's stormStrength setting is never read; both gusts use windStrength
            speed += Math.abs((float) (RANDOM.nextGaussian() * strength));
        }
        targetX = (float) Math.cos(direction) * speed;
        targetZ = (float) Math.sin(direction) * speed;
    }

    private Wind() {
    }
}
