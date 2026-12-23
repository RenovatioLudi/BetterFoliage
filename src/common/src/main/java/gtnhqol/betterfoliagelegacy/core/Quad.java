package gtnhqol.betterfoliagelegacy.core;

/**
 * One finished quad: positions relative to the block, texture coordinates from 0 to 1 inside the sprite, and a final
 * colour and light for each corner. The game must not shade it any further.
 */
public final class Quad {
    public final float[] pos = new float[12];
    public final float[] uv = new float[8];
    public final int[] color = new int[4];
    public final int[] light = new int[4];
    /** A sprite id (String) of this mod, or a handle that {@link WorldView} gave out. */
    public Object sprite;
}
