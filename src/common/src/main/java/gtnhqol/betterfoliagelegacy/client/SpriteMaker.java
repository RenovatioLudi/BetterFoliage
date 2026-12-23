package gtnhqol.betterfoliagelegacy.client;

import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.server.packs.resources.ResourceManager;
//#if <=1.21.1
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
//#else
import com.mojang.serialization.MapCodec;
//#endif

/** Hands the generated pictures to the game as one more source of the block atlas. It is never written to a file. */
public final class SpriteMaker implements SpriteSource {

    @Override
    public void run(ResourceManager manager, Output output) {
        RoundLeaves.generate(manager, (id, maker) -> {
            //#if 1.20.1
            output.add(Ids.parse(id), (SpriteSource.SpriteSupplier) maker::make);
            //#elif 1.21.1
            output.add(Ids.parse(id), (SpriteSource.SpriteSupplier) loader -> maker.make());
            //#else
            output.add(Ids.parse(id), (SpriteSource.DiscardableLoader) loader -> maker.make());
            //#endif
        });
    }

    //#if <=1.21.1
    @Override
    public SpriteSourceType type() {
        return null;
    }
    //#else
    @Override
    public MapCodec<? extends SpriteSource> codec() {
        return null;
    }
    //#endif
}
