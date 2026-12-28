package gtnhqol.betterfoliagelegacy.neoforge;

//#if 1.21.1
import gtnhqol.betterfoliagelegacy.client.LegacyVertices;
import gtnhqol.betterfoliagelegacy.client.Meshes;
import gtnhqol.betterfoliagelegacy.client.Sprites;
import gtnhqol.betterfoliagelegacy.core.Dir;
import gtnhqol.betterfoliagelegacy.core.Mesh;
import gtnhqol.betterfoliagelegacy.core.Quad;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** A block's own model, changed where the mod's mesh for its position says so. */
final class FoliageModel extends BakedModelWrapper<BakedModel> {

    private static final ModelProperty<Prepared> PREPARED = new ModelProperty<>();

    /** What was worked out for one position: the mesh, the model borrowed from a neighbour and the added quads. */
    private record Prepared(Mesh mesh, BlockState other, BakedModel otherModel, ModelData otherData, BlockPos pos,
            BlockAndTintGetter level, List<BakedQuad> added) {
    }

    FoliageModel(BakedModel model) {
        super(model);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        ModelData own = originalModel.getModelData(level, pos, state, data);
        Mesh mesh = Meshes.at(level, pos, state);
        if (mesh == null) {
            return own;
        }
        BlockState other = null;
        BakedModel otherModel = null;
        ModelData otherData = ModelData.EMPTY;
        if (mesh.base == Mesh.Base.OTHER_BLOCK) {
            BlockPos from = pos.offset(mesh.dx, mesh.dy, mesh.dz);
            other = level.getBlockState(from);
            otherModel = Minecraft.getInstance().getBlockRenderer().getBlockModel(other);
            if (otherModel instanceof FoliageModel wrapped) {
                otherModel = wrapped.originalModel;
            }
            otherData = otherModel.getModelData(level, pos, other, ModelData.EMPTY);
        }
        List<BakedQuad> added = new ArrayList<>(mesh.quads.size());
        for (Quad quad : mesh.quads) {
            TextureAtlasSprite sprite = Sprites.resolve(quad.sprite);
            added.add(new FoliageQuad(LegacyVertices.of(quad, sprite), sprite));
        }
        return own.derive()
                .with(PREPARED, new Prepared(mesh, other, otherModel, otherData, pos.immutable(), level, added))
                .build();
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        Prepared prepared = data.get(PREPARED);
        if (prepared == null) {
            return originalModel.getRenderTypes(state, random, data);
        }
        ChunkRenderTypeSet base = switch (prepared.mesh.base) {
            case NONE -> ChunkRenderTypeSet.none();
            case OTHER_BLOCK -> prepared.otherModel.getRenderTypes(prepared.other, random, prepared.otherData);
            default -> originalModel.getRenderTypes(state, random, data);
        };
        return prepared.added.isEmpty() ? base : ChunkRenderTypeSet.union(base,
                ChunkRenderTypeSet.of(prepared.added.stream().map(FoliageModel::layer).distinct().toList()));
    }

    /** The plain cut out layer has no mipmaps. */
    private static RenderType layer(BakedQuad quad) {
        return Sprites.own(quad.getSprite()) ? RenderType.cutout() : RenderType.cutoutMipped();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data,
            RenderType type) {
        Prepared prepared = data.get(PREPARED);
        // no render type: the cracks of a block being broken, which the original drew on the plain block
        if (prepared == null || type == null) {
            return originalModel.getQuads(state, side, random, data, type);
        }
        List<BakedQuad> quads = new ArrayList<>();
        base(prepared, state, side, random, data, type, quads);
        if (side == null) {
            for (BakedQuad quad : prepared.added) {
                if (layer(quad) == type) {
                    quads.add(quad);
                }
            }
        }
        return quads;
    }

    private void base(Prepared prepared, BlockState state, Direction side, RandomSource random, ModelData data,
            RenderType type, List<BakedQuad> quads) {
        Mesh mesh = prepared.mesh;
        if (mesh.base == Mesh.Base.NONE) {
            return;
        }
        if (mesh.base == Mesh.Base.OTHER_BLOCK) {
            if (prepared.otherModel.getRenderTypes(prepared.other, random, prepared.otherData).contains(type)) {
                for (BakedQuad quad : prepared.otherModel.getQuads(prepared.other, side, random, prepared.otherData,
                        type)) {
                    quads.add(tinted(prepared, quad));
                }
            }
            return;
        }
        if (!originalModel.getRenderTypes(state, random, data).contains(type)) {
            return;
        }
        boolean snowed = mesh.base == Mesh.Base.SNOWED;
        boolean connected = mesh.base == Mesh.Base.CONNECTED_GRASS && side != null && side.getAxis().isHorizontal();
        if (side == null || !snowed && !connected) {
            quads.addAll(originalModel.getQuads(state, side, random, data, type));
            return;
        }
        // one full face in place of the model's own; drawn once even if the model has several render types
        if (type != originalModel.getRenderTypes(state, random, data).asList().get(0)) {
            return;
        }
        TextureAtlasSprite sprite;
        int tint = -1;
        if (snowed) {
            sprite = Sprites.resolve(mesh.snowSprite);
        } else {
            random.setSeed(42L);
            List<BakedQuad> top = originalModel.getQuads(state, Direction.UP, random, data, null);
            if (top.isEmpty()) {
                quads.addAll(originalModel.getQuads(state, side, random, data, type));
                return;
            }
            sprite = top.get(0).getSprite();
            tint = top.get(0).getTintIndex();
        }
        Dir face = Dir.values()[side.ordinal()];
        quads.add(new BakedQuad(LegacyVertices.face(face, sprite), tint, side, sprite, true, true));
    }

    /** A neighbour's quad keeps the neighbour's colour, which the game would take from this block instead. */
    private static BakedQuad tinted(Prepared prepared, BakedQuad quad) {
        if (!quad.isTinted()) {
            return quad;
        }
        int color = Minecraft.getInstance().getBlockColors().getColor(prepared.other, prepared.level, prepared.pos,
                quad.getTintIndex());
        return new BakedQuad(LegacyVertices.multiply(quad.getVertices(), color), -1, quad.getDirection(),
                quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
    }
}
//#endif
