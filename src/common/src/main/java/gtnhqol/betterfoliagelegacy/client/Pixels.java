package gtnhqol.betterfoliagelegacy.client;

import com.mojang.blaze3d.platform.NativeImage;

/** Reads and writes image pixels as 0xAARRGGBB; the game swapped red and blue here before 1.21.2. */
final class Pixels {

    static int get(NativeImage image, int x, int y) {
        //#if <=1.21.1
        return swap(image.getPixelRGBA(x, y));
        //#else
        return image.getPixel(x, y);
        //#endif
    }

    static void set(NativeImage image, int x, int y, int argb) {
        //#if <=1.21.1
        image.setPixelRGBA(x, y, swap(argb));
        //#else
        image.setPixel(x, y, argb);
        //#endif
    }

    //#if <=1.21.1
    private static int swap(int color) {
        return color & 0xFF00FF00 | (color & 0xFF) << 16 | color >> 16 & 0xFF;
    }
    //#endif

    private Pixels() {
    }
}
