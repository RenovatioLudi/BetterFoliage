package gtnhqol.betterfoliagelegacy.loadermixin;

import gtnhqol.betterfoliagelegacy.client.OddSprites;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Keeps the block atlas's mipmap levels with the 24 pixel pictures in it. */
@Mixin(SpriteLoader.class)
public abstract class SpriteLoaderMixin {

    @Redirect(method = "stitch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/SpriteContents;width()I"))
    private int betterfoliagelegacy$width(SpriteContents sprite) {
        return OddSprites.forStitching(sprite, sprite.width());
    }

    @Redirect(method = "stitch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/SpriteContents;height()I"))
    private int betterfoliagelegacy$height(SpriteContents sprite) {
        return OddSprites.forStitching(sprite, sprite.height());
    }
}
