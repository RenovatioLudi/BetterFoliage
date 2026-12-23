package gtnhqol.betterfoliagelegacy.mixin;

import java.util.List;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
//#if 1.20.1
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
//#else
import net.minecraft.client.renderer.texture.atlas.SpriteSourceList;
//#endif

//#if 1.20.1
@Mixin(SpriteResourceLoader.class)
//#else
@Mixin(SpriteSourceList.class)
//#endif
public interface AtlasSourcesAccessor {

    @Accessor("sources")
    List<SpriteSource> betterfoliagelegacy$sources();

    @Mutable
    @Accessor("sources")
    void betterfoliagelegacy$setSources(List<SpriteSource> sources);
}
