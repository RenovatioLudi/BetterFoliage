package gtnhqol.betterfoliagelegacy.fabric;

//#if >1.21.1
import gtnhqol.betterfoliagelegacy.SodiumPlugin;
import gtnhqol.betterfoliagelegacy.client.Meshes;
import gtnhqol.betterfoliagelegacy.client.Sprites;
import gtnhqol.betterfoliagelegacy.core.CubeFace;
import gtnhqol.betterfoliagelegacy.core.Dir;
import gtnhqol.betterfoliagelegacy.core.Mesh;
import gtnhqol.betterfoliagelegacy.core.Quad;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** A block's own model, changed where the mod's mesh for its position says so. */
final class FoliageStateModel implements BlockStateModel {

    private final BlockStateModel original;

    FoliageStateModel(BlockStateModel original) {
        this.original = original;
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
        original.collectParts(random, parts);
    }

    @Override
    public Material.Baked particleMaterial() {
        return original.particleMaterial();
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return original.particleMaterial(level, pos, state);
    }

    @Override
    public int materialFlags() {
        return original.materialFlags();
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state,
            RandomSource random, Predicate<Direction> cullTest) {
        Mesh mesh = Meshes.at(level, pos, state);
        if (mesh == null) {
            original.emitQuads(emitter, level, pos, state, random, cullTest);
            return;
        }
        switch (mesh.base) {
            case KEEP -> original.emitQuads(emitter, level, pos, state, random, cullTest);
            case CONNECTED_GRASS, SNOWED -> covered(mesh, emitter, level, pos, state, random, cullTest);
            case OTHER_BLOCK -> borrowed(mesh, emitter, level, pos, random, cullTest);
            case NONE -> {
            }
        }
        for (Quad quad : mesh.quads) {
            TextureAtlasSprite sprite = Sprites.resolve(quad.sprite);
            for (int i = 0; i < 4; i++) {
                emitter.pos(i, quad.pos[i * 3], quad.pos[i * 3 + 1], quad.pos[i * 3 + 2]);
                emitter.uv(i, sprite.getU(quad.uv[i * 2]), sprite.getV(quad.uv[i * 2 + 1]));
                emitter.color(i, quad.color[i]);
                emitter.lightmap(i, quad.light[i]);
            }
            // cut out, and drawn with its own colours: no face shading and no smooth lighting
            emitter.nominalFace(Direction.UP);
            emitter.chunkLayer(ChunkSectionLayer.CUTOUT);
            emitter.ambientOcclusion(TriState.FALSE);
            Shading.none(emitter);
            // so that Sodium, too, keeps it cut out on fast graphics
            emitter.tag(SodiumPlugin.TAG);
            emitter.emit();
        }
    }

    /** The block's own quads, with a full face of the top or snow texture where the sides were. */
    private void covered(Mesh mesh, QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state,
            RandomSource random, Predicate<Direction> cullTest) {
        boolean snowed = mesh.base == Mesh.Base.SNOWED;
        TextureAtlasSprite sprite = null;
        int tint = -1;
        ChunkSectionLayer layer = ChunkSectionLayer.SOLID;
        if (snowed) {
            sprite = Sprites.resolve(mesh.snowSprite);
        } else {
            List<BlockStateModelPart> parts = new ArrayList<>();
            original.collectParts(RandomSource.create(42), parts);
            for (BlockStateModelPart part : parts) {
                List<BakedQuad> top = part.getQuads(Direction.UP);
                if (!top.isEmpty()) {
                    sprite = top.get(0).materialInfo().sprite();
                    tint = top.get(0).materialInfo().tintIndex();
                    layer = top.get(0).materialInfo().layer();
                    break;
                }
            }
        }
        if (sprite == null) {
            original.emitQuads(emitter, level, pos, state, random, cullTest);
            return;
        }
        EnumSet<Direction> replaced = EnumSet.noneOf(Direction.class);
        emitter.pushTransform(quad -> {
            Direction side = quad.cullFace();
            if (side == null || !snowed && !side.getAxis().isHorizontal()) {
                return true;
            }
            replaced.add(side);
            return false;
        });
        original.emitQuads(emitter, level, pos, state, random, cullTest);
        emitter.popTransform();
        for (Direction side : replaced) {
            if (cullTest.test(side)) {
                continue;
            }
            Dir face = Dir.values()[side.ordinal()];
            for (int i = 0; i < 4; i++) {
                emitter.pos(i, CubeFace.position(face, i, 0), CubeFace.position(face, i, 1),
                        CubeFace.position(face, i, 2));
                emitter.uv(i, sprite.getU(CubeFace.u(i)), sprite.getV(CubeFace.v(i)));
                emitter.color(i, -1);
            }
            emitter.cullFace(side);
            emitter.chunkLayer(layer);
            emitter.tintIndex(tint);
            emitter.emit();
        }
    }

    /** The model of the block the mesh points at, in that block's colours. */
    private static void borrowed(Mesh mesh, QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos,
            RandomSource random, Predicate<Direction> cullTest) {
        BlockState other = level.getBlockState(pos.offset(mesh.dx, mesh.dy, mesh.dz));
        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(other);
        if (model instanceof FoliageStateModel changed) {
            model = changed.original;
        }
        emitter.pushTransform(quad -> {
            int tint = quad.tintIndex();
            if (tint != -1) {
                List<BlockTintSource> sources = Minecraft.getInstance().getBlockColors().getTintSources(other);
                int color = tint < sources.size() ? sources.get(tint).colorInWorld(other, level, pos) | 0xFF000000 : -1;
                for (int i = 0; i < 4; i++) {
                    quad.color(i, ARGB.multiply(quad.color(i), color));
                }
                quad.tintIndex(-1);
            }
            return true;
        });
        model.emitQuads(emitter, level, pos, other, random, cullTest);
        emitter.popTransform();
    }
}
//#endif
