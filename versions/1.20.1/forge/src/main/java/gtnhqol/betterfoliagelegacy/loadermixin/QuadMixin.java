package gtnhqol.betterfoliagelegacy.loadermixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import gtnhqol.betterfoliagelegacy.forge.FoliageQuad;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the added quads as they are, without the game's shading or smooth lighting over them. */
@Mixin(ModelBlockRenderer.class)
public abstract class QuadMixin {

    @Inject(method = "putQuadData", at = @At("HEAD"), cancellable = true)
    private void betterfoliagelegacy$asIs(BlockAndTintGetter level, BlockState state, BlockPos pos,
            VertexConsumer consumer, PoseStack.Pose pose, BakedQuad quad, float shade0, float shade1, float shade2,
            float shade3, int light0, int light1, int light2, int light3, int overlay, CallbackInfo info) {
        if (quad instanceof FoliageQuad) {
            consumer.putBulkData(pose, quad, new float[] {1, 1, 1, 1}, 1, 1, 1, new int[4], overlay, true);
            info.cancel();
        }
    }
}
