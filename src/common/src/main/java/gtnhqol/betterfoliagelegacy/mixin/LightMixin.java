package gtnhqol.betterfoliagelegacy.mixin;

import gtnhqol.betterfoliagelegacy.client.RenderHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//#if <=1.21.1
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.BlockAndTintGetter;
//#elif <=26.1.2
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.BlockAndLightGetter;
//#else
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.BlockAndLightGetter;
//#endif

/** Lights the neighbours of round logs and see-through leaves as the original did. */
//#if <=26.1.2
@Mixin(LevelRenderer.class)
//#else
@Mixin(LightCoordsUtil.class)
//#endif
public abstract class LightMixin {

    //#if <=1.21.1
    @Inject(method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;"
            + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("RETURN"), cancellable = true)
    private static void betterfoliagelegacy$light(BlockAndTintGetter level, BlockState state, BlockPos pos,
            CallbackInfoReturnable<Integer> info) {
        int light = RenderHooks.seeThroughLight(level, state, pos);
        if (light != -1) {
            info.setReturnValue(light);
        }
    }
    //#elif <=26.1.2
    @Inject(method = "getLightCoords(Lnet/minecraft/client/renderer/LevelRenderer$BrightnessGetter;"
            + "Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/core/BlockPos;)I", at = @At("RETURN"), cancellable = true)
    private static void betterfoliagelegacy$light(LevelRenderer.BrightnessGetter brightness,
            BlockAndLightGetter level, BlockState state, BlockPos pos, CallbackInfoReturnable<Integer> info) {
        int light = RenderHooks.seeThroughLight(level, state, pos);
        if (light != -1) {
            info.setReturnValue(light);
        }
    }
    //#else
    @Inject(method = "getLightCoords(Lnet/minecraft/util/LightCoordsUtil$BrightnessGetter;"
            + "Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/core/BlockPos;)I", at = @At("RETURN"), cancellable = true)
    private static void betterfoliagelegacy$light(LightCoordsUtil.BrightnessGetter brightness,
            BlockAndLightGetter level, BlockState state, BlockPos pos, CallbackInfoReturnable<Integer> info) {
        int light = RenderHooks.seeThroughLight(level, state, pos);
        if (light != -1) {
            info.setReturnValue(light);
        }
    }
    //#endif
}
