package gtnhqol.betterfoliagelegacy.core;

import java.awt.Color;
import java.util.Random;

/** How one falling leaf moves, turns and fades. */
public final class LeafFlight {

    private static final float ROTATION_STEP = BFMath.PI2 / 64f;
    private static final float KEEP_DIRECTION_CHANCE = 0.95f;

    private final Random random;
    public final int lifetime;
    public final float size;
    public final boolean mirrored;
    public float rotation;
    public float alpha = 1f;
    public double xd, yd, zd;
    private float spin;
    private boolean fadingFromGround;

    public LeafFlight(Random random) {
        this.random = random;
        double longest = BFConfig.FALLING_LIFETIME.asDouble() * 20;
        int max = (int) Math.round(longest);
        int min = (int) Math.round(longest * 0.6);
        this.lifetime = min + random.nextInt(Math.max(1, max - min));
        this.size = BFConfig.FALLING_SIZE.asFloat();
        this.mirrored = random.nextBoolean();
        this.spin = BFConfig.FALLING_ROTATION.asFloat() * ROTATION_STEP;
        this.yd = -BFConfig.FALLING_SPEED.asFloat();
        changeDirectionSometimes();
    }

    /** Called after the game has moved the particle. Returns the age to carry on with. */
    public int tick(int age, boolean onGround, double movedX, double movedZ) {
        int fadeoutAge = lifetime - Math.min((int) Math.round(BFConfig.FALLING_FADEOUT.asDouble() * 20), lifetime);
        if (age > fadeoutAge) {
            // eases out: stays nearly solid and then goes quickly
            float fade = 1 - (age - lifetime) / (float) (fadeoutAge - lifetime);
            alpha = 1 - fade * fade * fade;
        }
        float speed = BFConfig.FALLING_SPEED.asFloat();
        yd = -speed;
        xd = movedX;
        zd = movedZ;
        if (onGround) {
            // slowed rather than stopped, so a landed leaf settles
            xd *= BFConfig.FALLING_DAMPENING.asFloat();
            zd *= BFConfig.FALLING_DAMPENING.asFloat();
            if (BFConfig.FALLING_FADE_ON_GROUND.on() && !fadingFromGround) {
                fadingFromGround = true;
                return Math.max(age, fadeoutAge);
            }
            return age;
        }
        changeDirectionSometimes();
        rotation += spin;
        float perturb = BFConfig.FALLING_PERTURB.asFloat();
        xd = ((float) Math.cos(rotation) * perturb + Wind.x()) * speed;
        zd = ((float) Math.sin(rotation) * perturb + Wind.z()) * speed;
        return age;
    }

    private void changeDirectionSometimes() {
        if (random.nextFloat() >= KEEP_DIRECTION_CHANCE) {
            spin = -spin;
        }
    }

    /** The colour of a leaf: a blend of its texture's average and the leaf block's tint, both RGB. */
    public static int color(int textureColor, int blockColor) {
        float[] sprite = Color.RGBtoHSB(textureColor >> 16 & 0xFF, textureColor >> 8 & 0xFF, textureColor & 0xFF, null);
        float[] block = Color.RGBtoHSB(blockColor >> 16 & 0xFF, blockColor >> 8 & 0xFF, blockColor & 0xFF, null);
        float sum = sprite[1] + block[1];
        float spriteRatio = sum > 0 ? sprite[1] / sum : 1f;
        float blockRatio = 1f - spriteRatio;
        float hue = sprite[0] * spriteRatio + block[0] * blockRatio;
        float saturation = sprite[1] * spriteRatio + block[1] * blockRatio;
        float brightness = sprite[2] * spriteRatio + block[2] * blockRatio * 0.5f;
        return Color.HSBtoRGB(hue, saturation, brightness) & 0xFFFFFF;
    }
}
