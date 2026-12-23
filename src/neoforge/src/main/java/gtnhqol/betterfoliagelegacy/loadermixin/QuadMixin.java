package gtnhqol.betterfoliagelegacy.loadermixin;

//#if 1.21.1
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import gtnhqol.betterfoliagelegacy.neoforge.FoliageQuad;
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
            consumer.putBulkData(pose, quad, new float[] {1, 1, 1, 1}, 1, 1, 1, 1, new int[4], overlay, true);
            info.cancel();
        }
    }
}
//#elif <26.4
import com.mojang.blaze3d.vertex.QuadInstance;
import gtnhqol.betterfoliagelegacy.neoforge.AddedQuad;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the added quads with their own colours and light, without the game's shading or smooth lighting. */
@Mixin(ModelBlockRenderer.class)
public abstract class QuadMixin {

    @Shadow
    @Final
    private QuadInstance quadInstance;

    @Inject(method = "putQuadWithTint", at = @At("HEAD"), cancellable = true)
    private void betterfoliagelegacy$asIs(BlockQuadOutput output, float x, float y, float z,
            BlockAndTintGetter level, BlockState state, BlockPos pos, BakedQuad quad, CallbackInfo info) {
        int[] light = ((AddedQuad) (Object) quad).betterfoliagelegacy$light();
        if (light != null) {
            // the colours are in the quad itself
            quadInstance.setColor(-1);
            for (int i = 0; i < 4; i++) {
                quadInstance.setLightCoords(i, light[i]);
            }
            output.put(x, y, z, quad, quadInstance);
            info.cancel();
        }
    }
}
//#else
import com.mojang.blaze3d.vertex.QuadInstance;
import gtnhqol.betterfoliagelegacy.neoforge.AddedQuad;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the added quads with their own colours and light, without the game's shading or smooth lighting. */
@Mixin(ModelBlockRenderer.class)
public abstract class QuadMixin {

    @Shadow
    @Final
    private QuadInstance quadInstance;

    @Inject(method = "putQuadWithTint", at = @At("HEAD"), cancellable = true)
    private void betterfoliagelegacy$asIs(BlockQuadOutput output, float x, float y, float z,
            BlockAndTintGetter level, BlockState state, BlockPos pos, BakedQuad quad, CallbackInfo info) {
        int[] light = ((AddedQuad) (Object) quad).betterfoliagelegacy$light();
        if (light != null) {
            // the colours are in the quad itself
            quadInstance.setColor(-1);
            quadInstance.setBrightness((short) 255);
            for (int i = 0; i < 4; i++) {
                quadInstance.setLightCoords(i, light[i]);
            }
            output.put(x, y, z, quad, quadInstance);
            info.cancel();
        }
    }
}
//#endif
