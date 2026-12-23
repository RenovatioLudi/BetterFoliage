package gtnhqol.betterfoliagelegacy.loadermixin;

//#if 1.21.1
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;

/** Only newer versions need somewhere to keep the added quads' light. */
@Mixin(BakedQuad.class)
public abstract class BakedQuadMixin {
}
//#else
import gtnhqol.betterfoliagelegacy.neoforge.AddedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Gives the added quads somewhere to keep their light. */
@Mixin(BakedQuad.class)
public abstract class BakedQuadMixin implements AddedQuad {

    @Unique
    private int[] betterfoliagelegacy$light;

    @Override
    public int[] betterfoliagelegacy$light() {
        return betterfoliagelegacy$light;
    }

    @Override
    public void betterfoliagelegacy$setLight(int[] light) {
        betterfoliagelegacy$light = light;
    }
}
//#endif
