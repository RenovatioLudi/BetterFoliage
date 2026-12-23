package gtnhqol.betterfoliagelegacy.neoforge;

//#if 1.21.1
//#elif <=26.2
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;

/** What a quad is made of, for the two shapes this has had. */
final class Materials {

    /** A copy with another texture, layer and tint. */
    static BakedQuad.MaterialInfo changed(BakedQuad.MaterialInfo like, TextureAtlasSprite sprite,
            ChunkSectionLayer layer, int tint) {
        return new BakedQuad.MaterialInfo(sprite, layer, like.itemRenderType(), tint, like.shade(),
                like.lightEmission(), like.ambientOcclusion());
    }

    /** For an added quad: cut out, untinted, unshaded. */
    static BakedQuad.MaterialInfo added(TextureAtlasSprite sprite) {
        return new BakedQuad.MaterialInfo(sprite, ChunkSectionLayer.CUTOUT, Sheets.cutoutBlockItemSheet(), -1, false,
                0, false);
    }

    private Materials() {
    }
}
//#else
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;

/** What a quad is made of, for the two shapes this has had. */
final class Materials {

    /** A copy with another texture, layer and tint. */
    static BakedQuad.MaterialInfo changed(BakedQuad.MaterialInfo like, TextureAtlasSprite sprite,
            ChunkSectionLayer layer, int tint) {
        return new BakedQuad.MaterialInfo(sprite, layer, like.itemRenderType(), like.itemGlintRenderType(),
                like.itemGlintSpecialRenderType(), tint, like.shadeDirectionOverride(), like.lightEmission(),
                like.ambientOcclusion());
    }

    /** For an added quad: cut out and untinted. */
    static BakedQuad.MaterialInfo added(TextureAtlasSprite sprite) {
        return new BakedQuad.MaterialInfo(sprite, ChunkSectionLayer.CUTOUT, Sheets.cutoutBlockItemSheet(),
                Sheets.cutoutBlockItemGlintSheet(), Sheets.cutoutBlockItemGlintSpecialSheet(), -1, null, 0, false);
    }

    private Materials() {
    }
}
//#endif
