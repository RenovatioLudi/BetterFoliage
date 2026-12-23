package gtnhqol.betterfoliagelegacy.mixin;

import gtnhqol.betterfoliagelegacy.client.Ids;
import gtnhqol.betterfoliagelegacy.client.SpriteMaker;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif
//#if 1.20.1
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
//#else
import net.minecraft.client.renderer.texture.atlas.SpriteSourceList;
//#endif

/** Adds the generated pictures to the block atlas. */
//#if 1.20.1
@Mixin(SpriteResourceLoader.class)
//#else
@Mixin(SpriteSourceList.class)
//#endif
public abstract class AtlasSourcesMixin {

    @Inject(method = "load", at = @At("RETURN"))
    private static void betterfoliagelegacy$addSource(ResourceManager manager,
            //#if <=1.21.1
            ResourceLocation atlas,
            //#else
            Identifier atlas,
            //#endif
            //#if 1.20.1
            CallbackInfoReturnable<SpriteResourceLoader> info) {
            //#else
            CallbackInfoReturnable<SpriteSourceList> info) {
            //#endif
        if (atlas.equals(Ids.of("minecraft", "blocks"))) {
            AtlasSourcesAccessor accessor = (AtlasSourcesAccessor) (Object) info.getReturnValue();
            List<SpriteSource> sources = new ArrayList<>(accessor.betterfoliagelegacy$sources());
            sources.add(new SpriteMaker());
            accessor.betterfoliagelegacy$setSources(sources);
        }
    }
}
