package gtnhqol.betterfoliagelegacy.client;

import com.mojang.blaze3d.platform.NativeImage;
import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import gtnhqol.betterfoliagelegacy.core.Textures;
import net.minecraft.client.renderer.texture.SpriteContents;

/**
 * The original's pictures that are 24 pixels wide. The game today lowers the mipmap level of the whole block atlas
 * for a size like that, which 1.7.10 didn't do, so the stitcher is told a multiple of 16 while it picks the level.
 * The pictures stay as they are: their last mipmap level is empty for the grass tufts, so they thin out far away as
 * in 1.7.10.
 */
public final class OddSprites {

    private static boolean odd(int size) {
        return size > 16 && size % 16 != 0;
    }

    static boolean is(SpriteContents sprite) {
        return sprite.name().getNamespace().equals(BetterFoliageLegacy.MODID)
                && (odd(sprite.width()) || odd(sprite.height()));
    }

    /** What the stitcher should take a width or height to be when it picks the atlas's mipmap level. */
    public static int forStitching(SpriteContents sprite, int size) {
        return odd(size) && is(sprite) ? (size + 15) / 16 * 16 : size;
    }

    /**
     * Draws the smaller levels of one of these pictures again the way 1.7.10 did: a plain gamma-corrected average of
     * the pixels that aren't fully transparent, over four. From 26.1 the game instead keeps the share of solid pixels,
     * which leaves the tufts dense in the distance.
     */
    public static void oldMipmaps(SpriteContents sprite, NativeImage[] levels) {
        //#if >=26.1.2
        // the padded reeds are a multiple of 16 but thin out in the distance too
        if (!is(sprite) && !(sprite.name().getNamespace().equals(BetterFoliageLegacy.MODID)
                && sprite.name().getPath().startsWith(Textures.PADDED_REEDS))) {
            return;
        }
        for (int level = 1; level < levels.length; level++) {
            NativeImage from = levels[level - 1];
            NativeImage to = levels[level];
            for (int x = 0; x < to.getWidth(); x++) {
                for (int y = 0; y < to.getHeight(); y++) {
                    to.setPixel(x, y, blend(from.getPixel(x * 2, y * 2), from.getPixel(x * 2 + 1, y * 2),
                            from.getPixel(x * 2, y * 2 + 1), from.getPixel(x * 2 + 1, y * 2 + 1)));
                }
            }
        }
        //#endif
    }

    //#if >=26.1.2
    private static int blend(int... pixels) {
        double[] sum = new double[4];
        for (int pixel : pixels) {
            if (pixel >>> 24 != 0) {
                for (int i = 0; i < 4; i++) {
                    sum[i] += Math.pow((pixel >>> (8 * i) & 255) / 255.0, 2.2);
                }
            }
        }
        int result = 0;
        for (int i = 0; i < 4; i++) {
            int value = (int) (Math.pow(sum[i] / 4, 1 / 2.2) * 255);
            // the top channel is the alpha, which 1.7.10 drops altogether below 96
            result |= (i == 3 && value < 96 ? 0 : value) << (8 * i);
        }
        return result;
    }
    //#endif

    private OddSprites() {
    }
}
