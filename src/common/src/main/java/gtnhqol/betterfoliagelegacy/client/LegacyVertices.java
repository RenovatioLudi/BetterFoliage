package gtnhqol.betterfoliagelegacy.client;

import gtnhqol.betterfoliagelegacy.core.CubeFace;
import gtnhqol.betterfoliagelegacy.core.Dir;
import gtnhqol.betterfoliagelegacy.core.Quad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** The vertex arrays of the game's quads up to 1.21.1: eight ints a corner. */
public final class LegacyVertices {

    private static final int STRIDE = 8;

    public static int[] of(Quad quad, TextureAtlasSprite sprite) {
        int[] data = new int[STRIDE * 4];
        for (int i = 0; i < 4; i++) {
            put(data, i, quad.pos[i * 3], quad.pos[i * 3 + 1], quad.pos[i * 3 + 2], quad.color[i], sprite,
                    quad.uv[i * 2], quad.uv[i * 2 + 1], quad.light[i]);
        }
        return data;
    }

    /** A full face of a cube showing a sprite, white and unlit, for the game to tint and light. */
    public static int[] face(Dir face, TextureAtlasSprite sprite) {
        int[] data = new int[STRIDE * 4];
        for (int i = 0; i < 4; i++) {
            put(data, i, CubeFace.position(face, i, 0), CubeFace.position(face, i, 1), CubeFace.position(face, i, 2),
                    -1, sprite, CubeFace.u(i), CubeFace.v(i), 0);
        }
        return data;
    }

    private static void put(int[] data, int corner, float x, float y, float z, int argb, TextureAtlasSprite sprite,
            float u, float v, int light) {
        int at = corner * STRIDE;
        data[at] = Float.floatToRawIntBits(x);
        data[at + 1] = Float.floatToRawIntBits(y);
        data[at + 2] = Float.floatToRawIntBits(z);
        data[at + 3] = argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF;
        //#if 1.20.1
        data[at + 4] = Float.floatToRawIntBits(sprite.getU(u * 16));
        data[at + 5] = Float.floatToRawIntBits(sprite.getV(v * 16));
        //#else
        data[at + 4] = Float.floatToRawIntBits(sprite.getU(u));
        data[at + 5] = Float.floatToRawIntBits(sprite.getV(v));
        //#endif
        data[at + 6] = light;
        data[at + 7] = 0;
    }

    /** A copy with every corner's colour multiplied by an RGB colour. */
    public static int[] multiply(int[] vertices, int rgb) {
        int[] data = vertices.clone();
        for (int at = 3; at < data.length; at += STRIDE) {
            int abgr = data[at];
            int r = (abgr & 0xFF) * (rgb >> 16 & 0xFF) / 255;
            int g = (abgr >> 8 & 0xFF) * (rgb >> 8 & 0xFF) / 255;
            int b = (abgr >> 16 & 0xFF) * (rgb & 0xFF) / 255;
            data[at] = abgr & 0xFF000000 | b << 16 | g << 8 | r;
        }
        return data;
    }

    private LegacyVertices() {
    }
}
