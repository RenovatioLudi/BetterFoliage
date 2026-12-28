package gtnhqol.betterfoliagelegacy.mixin;

import gtnhqol.betterfoliagelegacy.client.OddSprites;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
//#if >=26.1.2
import com.mojang.blaze3d.platform.NativeImage;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#endif

/** Gives the 24 pixel pictures 1.7.10's mipmaps on 26.x. Before that the game's own are already the same. */
@Mixin(SpriteContents.class)
public abstract class SpriteContentsMixin {

    //#if >=26.1.2
    @Shadow
    private NativeImage[] byMipLevel;

    @Inject(method = "increaseMipLevel", at = @At("RETURN"))
    private void betterfoliagelegacy$oldMipmaps(int level, CallbackInfo info) {
        OddSprites.oldMipmaps((SpriteContents) (Object) this, byMipLevel);
    }
    //#endif
}
