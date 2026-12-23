package gtnhqol.betterfoliagelegacy.core;

/** The block lists of the config, as bits. A block can be on several. */
public final class Kinds {
    public static final int DIRT = 1;
    public static final int GRASS = 1 << 1;
    public static final int EXTRA_LEAVES = 1 << 2;
    public static final int FALLING_LEAVES = 1 << 3;
    public static final int LOG = 1 << 4;
    public static final int SAND = 1 << 5;
    public static final int LILYPAD = 1 << 6;
    public static final int CACTUS = 1 << 7;
    public static final int SOUL_SAND = 1 << 8;
    public static final int OBSTRUCTS_GRASS = 1 << 9;
    public static final int NETHERRACK = 1 << 10;
    public static final int MYCELIUM = 1 << 11;

    /** Blocks whose own model is changed or added to, so it has to be wrapped. */
    public static final int RENDERED = DIRT | GRASS | EXTRA_LEAVES | LOG | SAND | LILYPAD | CACTUS | NETHERRACK | MYCELIUM;

    private Kinds() {
    }
}
