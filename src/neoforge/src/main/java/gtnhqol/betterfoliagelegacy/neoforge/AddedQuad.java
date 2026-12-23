package gtnhqol.betterfoliagelegacy.neoforge;

//#if >1.21.1
/** A quad the mod added carries the final light of its four corners here. A mixin adds this to every quad. */
public interface AddedQuad {

    int[] betterfoliagelegacy$light();

    void betterfoliagelegacy$setLight(int[] light);
}
//#endif
