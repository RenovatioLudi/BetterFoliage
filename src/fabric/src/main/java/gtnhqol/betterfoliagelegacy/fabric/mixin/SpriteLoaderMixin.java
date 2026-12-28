package gtnhqol.betterfoliagelegacy.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gtnhqol.betterfoliagelegacy.client.OddSprites;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps the block atlas's mipmap levels with the 24 pixel pictures in it. */
@Mixin(SpriteLoader.class)
public abstract class SpriteLoaderMixin {

    @WrapOperation(method = "stitch", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/SpriteContents;width()I"))
    private int betterfoliagelegacy$width(SpriteContents sprite, Operation<Integer> original) {
        return OddSprites.forStitching(sprite, original.call(sprite));
    }

    @WrapOperation(method = "stitch", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/SpriteContents;height()I"))
    private int betterfoliagelegacy$height(SpriteContents sprite, Operation<Integer> original) {
        return OddSprites.forStitching(sprite, original.call(sprite));
    }
}
