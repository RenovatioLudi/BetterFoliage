package gtnhqol.betterfoliagelegacy.fabric;

//#if <=1.21.1
import gtnhqol.betterfoliagelegacy.client.Meshes;
import gtnhqol.betterfoliagelegacy.client.Sprites;
import gtnhqol.betterfoliagelegacy.core.CubeFace;
import gtnhqol.betterfoliagelegacy.core.Dir;
import gtnhqol.betterfoliagelegacy.core.Mesh;
import gtnhqol.betterfoliagelegacy.core.Quad;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.MaterialFinder;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/** A block's own model, changed where the mod's mesh for its position says so. */
final class FoliageModel extends ForwardingBakedModel {

    /** How far a sprite's own coordinates run: 16 on 1.20.1, 1 after. */
    private static final float TEXTURE_UNITS = TextureUnits.SPRITE;

    FoliageModel(BakedModel model) {
        wrapped = model;
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter level, BlockState state, BlockPos pos,
            Supplier<RandomSource> random, RenderContext context) {
        Mesh mesh = Meshes.at(level, pos, state);
        if (mesh == null) {
            super.emitBlockQuads(level, state, pos, random, context);
            return;
        }
        switch (mesh.base) {
            case KEEP -> super.emitBlockQuads(level, state, pos, random, context);
            case CONNECTED_GRASS, SNOWED -> covered(mesh, level, state, pos, random, context);
            case OTHER_BLOCK -> borrowed(mesh, level, pos, random, context);
            case NONE -> {
            }
        }
        if (mesh.quads.isEmpty()) {
            return;
        }
        // cut out, and drawn with its own colours: no face shading and no smooth lighting
        MaterialFinder finder = RendererAccess.INSTANCE.getRenderer().materialFinder()
                .disableDiffuse(true).ambientOcclusion(TriState.FALSE);
        RenderMaterial mipped = finder.blendMode(BlendMode.CUTOUT_MIPPED).find();
        // the plain cut out layer has no mipmaps
        RenderMaterial unmipped = finder.blendMode(BlendMode.CUTOUT).find();
        QuadEmitter emitter = context.getEmitter();
        for (Quad quad : mesh.quads) {
            TextureAtlasSprite sprite = Sprites.resolve(quad.sprite);
            for (int i = 0; i < 4; i++) {
                emitter.pos(i, quad.pos[i * 3], quad.pos[i * 3 + 1], quad.pos[i * 3 + 2]);
                uv(emitter, i, sprite, quad.uv[i * 2], quad.uv[i * 2 + 1]);
                emitter.color(i, quad.color[i]);
                emitter.lightmap(i, quad.light[i]);
            }
            emitter.nominalFace(Direction.UP);
            emitter.material(Sprites.own(sprite) ? unmipped : mipped);
            emitter.emit();
        }
    }

    /** The block's own quads, with a full face of the top or snow texture where the sides were. */
    private void covered(Mesh mesh, BlockAndTintGetter level, BlockState state, BlockPos pos,
            Supplier<RandomSource> random, RenderContext context) {
        boolean snowed = mesh.base == Mesh.Base.SNOWED;
        TextureAtlasSprite sprite = null;
        int tint = -1;
        if (snowed) {
            sprite = Sprites.resolve(mesh.snowSprite);
        } else {
            List<BakedQuad> top = wrapped.getQuads(state, Direction.UP, RandomSource.create(42));
            if (!top.isEmpty()) {
                sprite = top.get(0).getSprite();
                tint = top.get(0).getTintIndex();
            }
        }
        if (sprite == null) {
            super.emitBlockQuads(level, state, pos, random, context);
            return;
        }
        EnumSet<Direction> replaced = EnumSet.noneOf(Direction.class);
        context.pushTransform(quad -> {
            Direction side = quad.cullFace();
            if (side == null || !snowed && !side.getAxis().isHorizontal()) {
                return true;
            }
            replaced.add(side);
            return false;
        });
        super.emitBlockQuads(level, state, pos, random, context);
        context.popTransform();
        QuadEmitter emitter = context.getEmitter();
        for (Direction side : replaced) {
            Dir face = Dir.values()[side.ordinal()];
            for (int i = 0; i < 4; i++) {
                emitter.pos(i, CubeFace.position(face, i, 0), CubeFace.position(face, i, 1),
                        CubeFace.position(face, i, 2));
                uv(emitter, i, sprite, CubeFace.u(i), CubeFace.v(i));
                emitter.color(i, -1);
            }
            emitter.cullFace(side);
            emitter.colorIndex(tint);
            emitter.emit();
        }
    }

    /** The model of the block the mesh points at, in that block's colours. */
    private static void borrowed(Mesh mesh, BlockAndTintGetter level, BlockPos pos, Supplier<RandomSource> random,
            RenderContext context) {
        BlockState other = level.getBlockState(pos.offset(mesh.dx, mesh.dy, mesh.dz));
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(other);
        if (model instanceof FoliageModel changed) {
            model = changed.wrapped;
        }
        // Fabric takes the layer from the block at this position, and solid dirt would turn the see-through parts
        // of the grass side black
        BlendMode layer = BlendMode.fromRenderLayer(ItemBlockRenderTypes.getChunkRenderType(other));
        MaterialFinder materials = RendererAccess.INSTANCE.getRenderer().materialFinder();
        context.pushTransform(quad -> {
            quad.material(materials.clear().copyFrom(quad.material()).blendMode(layer).find());
            int tint = quad.colorIndex();
            if (tint != -1) {
                int color = Minecraft.getInstance().getBlockColors().getColor(other, level, pos, tint);
                for (int i = 0; i < 4; i++) {
                    quad.color(i, multiply(quad.color(i), color));
                }
                quad.colorIndex(-1);
            }
            return true;
        });
        ((FabricBakedModel) model).emitBlockQuads(level, other, pos, random, context);
        context.popTransform();
    }

    private static int multiply(int argb, int rgb) {
        int r = (argb >> 16 & 0xFF) * (rgb >> 16 & 0xFF) / 255;
        int g = (argb >> 8 & 0xFF) * (rgb >> 8 & 0xFF) / 255;
        int b = (argb & 0xFF) * (rgb & 0xFF) / 255;
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void uv(QuadEmitter emitter, int corner, TextureAtlasSprite sprite, float u, float v) {
        float scale = TEXTURE_UNITS;
        emitter.uv(corner, sprite.getU(u * scale), sprite.getV(v * scale));
    }
}
//#endif
