package gtnhqol.betterfoliagelegacy.mixin;

import gtnhqol.betterfoliagelegacy.client.RenderHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps the faces next to round logs, which would otherwise be culled. */
@Mixin(Block.class)
public abstract class BlockMixin {

    //#if <=1.21.1
    @Inject(method = "shouldRenderFace", at = @At("RETURN"), cancellable = true)
    private static void betterfoliagelegacy$face(BlockState state, BlockGetter level, BlockPos pos, Direction side,
            BlockPos neighbor, CallbackInfoReturnable<Boolean> info) {
        if (!info.getReturnValueZ() && RenderHooks.showsFacesTowards(level.getBlockState(neighbor))) {
            info.setReturnValue(true);
        }
    }
    //#else
    // Fabric has the three argument form; NeoForge's renderer calls the one with the position.
    @Inject(method = "shouldRenderFace(Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z",
            at = @At("RETURN"), cancellable = true, require = 0, expect = 0)
    private static void betterfoliagelegacy$face(BlockState state, BlockState neighbor, Direction side,
            CallbackInfoReturnable<Boolean> info) {
        if (!info.getReturnValueZ() && RenderHooks.showsFacesTowards(neighbor)) {
            info.setReturnValue(true);
        }
    }

    @Inject(method = "shouldRenderFace(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/core/Direction;)Z", at = @At("RETURN"), cancellable = true, require = 0, expect = 0)
    private static void betterfoliagelegacy$faceAt(BlockGetter level, BlockPos pos, BlockState state,
            BlockState neighbor, Direction side, CallbackInfoReturnable<Boolean> info) {
        if (!info.getReturnValueZ() && RenderHooks.showsFacesTowards(neighbor)) {
            info.setReturnValue(true);
        }
    }
    //#endif
}
