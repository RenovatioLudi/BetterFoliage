package gtnhqol.betterfoliagelegacy.loadermixin;

//#if 1.21.1
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Sodium on 1.21.1 reads the added quads' light from their vertices. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class SodiumBufferMixin {
}
//#else
import gtnhqol.betterfoliagelegacy.neoforge.AddedQuad;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sodium draws blocks without the game's renderer, so it would light the added quads from inside the block they stand
 * on, which is black. This gives them their own light and no shading, as they get without Sodium.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class SodiumBufferMixin {

    @Unique
    private static Method betterfoliagelegacy$setLight;

    @Inject(method = "bufferQuad", at = @At("HEAD"), require = 0)
    private void betterfoliagelegacy$light(@Coerce Object quad, float[] brightness, @Coerce Object material,
            CallbackInfo info) {
        if (!(quad instanceof AddedQuad added) || added.betterfoliagelegacy$light() == null) {
            return;
        }
        int[] light = added.betterfoliagelegacy$light();
        try {
            if (betterfoliagelegacy$setLight == null) {
                betterfoliagelegacy$setLight = quad.getClass().getMethod("setLight", int.class, int.class);
            }
            for (int i = 0; i < 4; i++) {
                betterfoliagelegacy$setLight.invoke(quad, i, light[i]);
            }
        } catch (ReflectiveOperationException e) {
            // a Sodium that changed this draws the quad with its own light
            return;
        }
        Arrays.fill(brightness, 1);
    }
}
//#endif
