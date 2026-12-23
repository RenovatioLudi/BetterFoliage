package gtnhqol.betterfoliagelegacy.neoforge;

//#if 1.21.1
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/** A quad the mod added: its colours and light are final. */
public final class FoliageQuad extends BakedQuad {

    FoliageQuad(int[] vertices, TextureAtlasSprite sprite) {
        super(vertices, -1, Direction.UP, sprite, false, false);
    }
}
//#endif
