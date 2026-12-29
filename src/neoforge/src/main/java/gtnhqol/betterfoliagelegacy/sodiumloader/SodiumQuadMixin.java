package gtnhqol.betterfoliagelegacy.sodiumloader;

import gtnhqol.betterfoliagelegacy.SodiumPlugin;
import gtnhqol.betterfoliagelegacy.neoforge.AddedQuad;
import java.lang.reflect.Method;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sodium copies each quad into its own buffer. This keeps an added quad's light with the copy, and tags it. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.MutableQuadViewImpl", remap = false)
public abstract class SodiumQuadMixin implements AddedQuad {

    @Unique
    private int[] betterfoliagelegacy$light;

    @Unique
    private static Method betterfoliagelegacy$setTag;

    @Inject(method = "fromBakedQuad", at = @At("RETURN"))
    private void betterfoliagelegacy$keep(BakedQuad quad, CallbackInfoReturnable<?> info) {
        betterfoliagelegacy$light = ((AddedQuad) (Object) quad).betterfoliagelegacy$light();
        if (betterfoliagelegacy$light == null) {
            return;
        }
        try {
            if (betterfoliagelegacy$setTag == null) {
                betterfoliagelegacy$setTag = ((Object) this).getClass().getMethod("setTag", int.class);
            }
            betterfoliagelegacy$setTag.invoke(this, SodiumPlugin.TAG);
        } catch (ReflectiveOperationException e) {
            // without the tag only fast graphics leaves look different
        }
    }

    @Inject(method = "clear", at = @At("HEAD"))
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
