package gtnhqol.betterfoliagelegacy.fabric;

/** How far a sprite's own coordinates run. */
final class TextureUnits {

    //#if 1.20.1
    static final float SPRITE = 16;
    //#else
    static final float SPRITE = 1;
    //#endif

    private TextureUnits() {
    }
}
