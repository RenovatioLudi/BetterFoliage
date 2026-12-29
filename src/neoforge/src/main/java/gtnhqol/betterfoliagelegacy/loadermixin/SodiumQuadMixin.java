package gtnhqol.betterfoliagelegacy.loadermixin;

//#if 1.21.1
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Sodium on 1.21.1 reads the added quads' light from their vertices. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.MutableQuadViewImpl", remap = false)
public abstract class SodiumQuadMixin {
}
//#else
import gtnhqol.betterfoliagelegacy.neoforge.AddedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sodium copies each quad into its own buffer. This keeps an added quad's light with the copy. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.MutableQuadViewImpl", remap = false)
public abstract class SodiumQuadMixin implements AddedQuad {

    @Unique
    private int[] betterfoliagelegacy$light;

    @Inject(method = "fromBakedQuad", at = @At("RETURN"), require = 0)
    private void betterfoliagelegacy$keep(BakedQuad quad, CallbackInfoReturnable<?> info) {
        betterfoliagelegacy$light = ((AddedQuad) (Object) quad).betterfoliagelegacy$light();
    }

    @Inject(method = "clear", at = @At("HEAD"), require = 0)
    private void betterfoliagelegacy$forget(CallbackInfo info) {
        betterfoliagelegacy$light = null;
    }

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
