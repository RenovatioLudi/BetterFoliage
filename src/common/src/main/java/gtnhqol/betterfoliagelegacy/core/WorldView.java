package gtnhqol.betterfoliagelegacy.core;

/** What the renderers ask about the world around the block being meshed. Coordinates are world coordinates. */
public interface WorldView {

    /** The {@link Kinds} bits of the block here. */
    int kinds(int x, int y, int z);

    /** The block type here, for "is that the same leaf block" checks. */
    Object block(int x, int y, int z);

    /** An opaque full cube. */
    boolean opaque(int x, int y, int z);

    boolean air(int x, int y, int z);

    /** Stops things or is a liquid: what 1.7.10's smooth lighting would not look past. */
    boolean solid(int x, int y, int z);

    boolean water(int x, int y, int z);

    boolean snow(int x, int y, int z);

    /** 0.2 for a full cube, 1 otherwise: what a neighbour contributes to smooth lighting. */
    float aoValue(int x, int y, int z);

    /** Packed light as the game stores it: sky &lt;&lt; 20 | block &lt;&lt; 4. */
    int light(int x, int y, int z);

    /** Whether the block here gives off light (those are lit flat). */
    boolean emitsLight(int x, int y, int z);

    boolean smoothLighting();

    boolean fancyGraphics();

    /** The biome tint of the block here as RGB, or white. */
    int tint(int x, int y, int z);

    /** The colour of a grass block's top: its biome tint, or the average of its texture. */
    int grassColor(int x, int y, int z);

    /** 0 upright, 1 along x, 2 along z. */
    int logAxis(int x, int y, int z);

    /** Whether the biome at this column is on the list of this feature. */
    boolean biome(Feature feature, int x, int y, int z);

    /** The rounded leaf texture made for the leaf block here, or null. */
    Object leafSprite(int x, int y, int z);

    /** The texture on one side of the block here, or null. */
    Object faceSprite(int x, int y, int z, Dir side);

    /** The features that look at the biome. */
    enum Feature { REEDS, ALGAE, CORAL }
}
