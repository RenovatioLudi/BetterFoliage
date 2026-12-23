package gtnhqol.betterfoliagelegacy.loadermixin;

//#if 1.21.1
import net.minecraft.client.renderer.chunk.SectionCompiler;
import org.spongepowered.asm.mixin.Mixin;

/** Only newer versions draw leaves solid through a path the added quads have to step around. */
@Mixin(SectionCompiler.class)
public abstract class SectionCompilerMixin {
}
//#else
import com.llamalad7.mixinextras.sugar.Local;
import gtnhqol.betterfoliagelegacy.neoforge.AddedQuad;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * With fast graphics every quad of a leaf block is drawn solid, which would fill the holes in the added leaves with
 * black. The added quads keep their own layer.
 */
@Mixin(SectionCompiler.class)
public abstract class SectionCompilerMixin {

    @ModifyArg(method = "compile*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;tesselateBlock(Lnet/minecraft/client/renderer/block/BlockQuadOutput;FFFLnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;J)V"),
            index = 0)
    private BlockQuadOutput betterfoliagelegacy$ownLayer(BlockQuadOutput output,
            @Local(ordinal = 0) BlockQuadOutput layered) {
        if (output == layered) {
            return output;
        }
        return (x, y, z, quad, instance) -> (((AddedQuad) (Object) quad).betterfoliagelegacy$light() != null ? layered
                : output).put(x, y, z, quad, instance);
    }
}
//#endif
