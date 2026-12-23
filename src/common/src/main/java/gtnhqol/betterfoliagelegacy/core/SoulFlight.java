package gtnhqol.betterfoliagelegacy.core;

import java.util.Random;

/** A soul rising in a corkscrew, and the puffs of its trail. */
public final class SoulFlight {

    private static final float CORKSCREW_STEP = BFMath.PI2 / 64f;
    private static final float PUFF_ROTATION = BFMath.PI2 / 32f;
    private static final int FADEOUT_TICKS = 20;
    public static final int PUFF_LIFETIME = 40;
    private static final int PUFF_APPEAR_TICKS = PUFF_LIFETIME / 4;

    private final float start;
    public final int lifetime;
    public final float size;
    public float alpha;
    public double xd, yd, zd;

    public SoulFlight(Random random) {
        this.start = BFMath.PI2 * random.nextFloat();
        double longest = BFConfig.SOULS_LIFETIME.asDouble() * 20;
        int max = (int) Math.round(longest);
        int min = (int) Math.round(longest * 0.6);
        this.lifetime = min + random.nextInt(Math.max(1, max - min));
        this.size = BFConfig.SOULS_HEAD_SIZE.asFloat() * 0.25f;
        this.alpha = BFConfig.SOULS_OPACITY.asFloat();
        this.yd = BFConfig.SOULS_SPEED.asFloat();
    }

    /** Called after the game has moved the particle. True when a puff is due. */
    public boolean tick(int age) {
        yd = BFConfig.SOULS_SPEED.asFloat();
        float angle = start + age * CORKSCREW_STEP;
        float perturb = BFConfig.SOULS_PERTURB.asFloat();
        xd = (float) Math.cos(angle) * perturb;
        zd = (float) Math.sin(angle) * perturb;
        int fadeoutAge = lifetime - FADEOUT_TICKS;
        if (age >= fadeoutAge) {
            float opacity = BFConfig.SOULS_OPACITY.asFloat();
            alpha = opacity - opacity * (age - fadeoutAge) / (float) FADEOUT_TICKS;
        }
        return age % BFConfig.SOULS_TRAIL_DENSITY.asInt() == 0;
    }

    /** One puff of the trail: it appears, shrinks, spins and fades. */
    public static final class Puff {
        private final float turnRate;
        private final float peak;
        public float size = BFConfig.SOULS_TRAIL_SIZE.asFloat() * 0.25f;
        public float rotation;
        public float alpha;

        public Puff(Random random, float headAlpha) {
            this.turnRate = (0.2f + 0.8f * random.nextFloat()) * PUFF_ROTATION;
            this.rotation = BFMath.PI2 * random.nextFloat();
            this.peak = headAlpha;
            this.alpha = headAlpha;
        }

        public void tick(int age) {
            alpha = age <= PUFF_APPEAR_TICKS ? peak * age / PUFF_APPEAR_TICKS
                    : peak - peak * (age - PUFF_APPEAR_TICKS) / (float) (PUFF_LIFETIME - PUFF_APPEAR_TICKS);
            size *= BFConfig.SOULS_SIZE_DECAY.asFloat();
            rotation += turnRate;
        }
    }
}
