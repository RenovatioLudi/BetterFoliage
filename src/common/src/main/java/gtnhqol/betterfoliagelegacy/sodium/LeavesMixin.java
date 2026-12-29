package gtnhqol.betterfoliagelegacy.sodium;

import gtnhqol.betterfoliagelegacy.SodiumPlugin;
import java.lang.reflect.Method;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With fast graphics Sodium draws every quad of a leaf block solid, which would fill the holes in the added leaves
 * with black. The added quads stay cut out, as they do without Sodium.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext", remap = false)
public abstract class LeavesMixin {

    @Shadow(remap = false)
    protected boolean forceOpaque;

    @Unique
    private boolean betterfoliagelegacy$wasOpaque;

    @Unique
    private static Method betterfoliagelegacy$getTag;

    @Inject(method = "renderQuad", at = @At("HEAD"))
    private void betterfoliagelegacy$cutOut(@Coerce Object quad, CallbackInfo info) {
        betterfoliagelegacy$wasOpaque = forceOpaque;
        if (!forceOpaque) {
            return;
        }
        try {
            if (betterfoliagelegacy$getTag == null) {
                betterfoliagelegacy$getTag = quad.getClass().getMethod("getTag");
            }
            if ((int) betterfoliagelegacy$getTag.invoke(quad) == SodiumPlugin.TAG) {
                forceOpaque = false;
            }
        } catch (ReflectiveOperationException e) {
            // a Sodium that changed this draws the quad as it draws the block's own
        }
    }

    @Inject(method = "renderQuad", at = @At("RETURN"))
    private void betterfoliagelegacy$restore(@Coerce Object quad, CallbackInfo info) {
        forceOpaque = betterfoliagelegacy$wasOpaque;
    }
}
