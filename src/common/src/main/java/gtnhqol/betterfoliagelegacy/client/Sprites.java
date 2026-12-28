package gtnhqol.betterfoliagelegacy.client;

import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
//#if <=1.21.1
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.world.inventory.InventoryMenu;
//#else
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.data.AtlasIds;
import java.util.ArrayList;
//#endif

/** Sprites of the block and particle atlases. */
public final class Sprites {

    /** Takes a sprite or the id of a block atlas sprite. */
    public static TextureAtlasSprite resolve(Object sprite) {
        return sprite instanceof TextureAtlasSprite known ? known : block((String) sprite);
    }

    public static TextureAtlasSprite block(String id) {
        //#if <=1.21.1
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(Ids.parse(id));
        //#else
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(Ids.parse(id));
        //#endif
    }

    /**
     * Whether a sprite is one of the mod's own pictures. 1.7.10 drew them without mipmaps, because a 1 pixel picture
     * in the original left its whole block atlas with none; here only the mod's own go without.
     */
    public static boolean own(TextureAtlasSprite sprite) {
        return sprite.contents().name().getNamespace().equals(BetterFoliageLegacy.MODID);
    }

    public static TextureAtlasSprite particle(String id) {
        //#if <=1.21.1
        // the particle atlas isn't one of the model manager's, which is all getTextureAtlas looks in
        return ((TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES))
                .getSprite(Ids.parse(id));
        //#else
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(Ids.parse(id));
        //#endif
    }

    /** Something that is a new object whenever the block models have been baked again. */
    static Object models() {
        //#if <=1.21.1
        return Minecraft.getInstance().getModelManager().getMissingModel();
        //#else
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        //#endif
    }

    /** The texture on one side of a block's own model, or null. */
    public static TextureAtlasSprite face(BlockState state, Direction side) {
        RandomSource random = RandomSource.create(42L);
        //#if <=1.21.1
        var model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        List<BakedQuad> quads = model.getQuads(state, side, random);
        if (!quads.isEmpty()) {
            return quads.get(0).getSprite();
        }
        random.setSeed(42L);
        for (BakedQuad quad : model.getQuads(state, null, random)) {
            if (quad.getDirection() == side) {
                return quad.getSprite();
            }
        }
        return null;
        //#else
        List<BlockStateModelPart> parts = new ArrayList<>();
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state).collectParts(random, parts);
        for (BlockStateModelPart part : parts) {
            List<BakedQuad> quads = part.getQuads(side);
            if (!quads.isEmpty()) {
                return quads.get(0).materialInfo().sprite();
            }
            for (BakedQuad quad : part.getQuads(null)) {
                if (quad.direction() == side) {
                    return quad.materialInfo().sprite();
                }
            }
        }
        return null;
        //#endif
    }

    private Sprites() {
    }
}
