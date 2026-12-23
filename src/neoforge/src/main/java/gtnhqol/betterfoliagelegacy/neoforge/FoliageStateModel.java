package gtnhqol.betterfoliagelegacy.neoforge;

//#if >1.21.1
import gtnhqol.betterfoliagelegacy.client.Meshes;
import gtnhqol.betterfoliagelegacy.client.Sprites;
import gtnhqol.betterfoliagelegacy.core.CubeFace;
import gtnhqol.betterfoliagelegacy.core.Dir;
import gtnhqol.betterfoliagelegacy.core.Mesh;
import gtnhqol.betterfoliagelegacy.core.Quad;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import net.neoforged.neoforge.client.model.quad.BakedNormals;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** A block's own model, changed where the mod's mesh for its position says so. */
final class FoliageStateModel implements DynamicBlockStateModel {

    private final BlockStateModel original;

    FoliageStateModel(BlockStateModel original) {
        this.original = original;
    }

    /** One list of quads per side (by ordinal) and one, last, for the quads that are never hidden. */
    private record Part(List<List<BakedQuad>> quads, Material.Baked particle, boolean occlusion, int flags)
            implements BlockStateModelPart {

        @Override
        public List<BakedQuad> getQuads(Direction side) {
            return quads.get(side == null ? 6 : side.ordinal());
        }

        @Override
        public boolean useAmbientOcclusion() {
            return occlusion;
        }

        @Override
        public Material.Baked particleMaterial() {
            return particle;
        }

        @Override
        public int materialFlags() {
            return flags;
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public Material.Baked particleMaterial() {
        return original.particleMaterial();
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return original.particleMaterial(level, pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public int materialFlags() {
        return original.materialFlags();
    }

    @Override
    public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return original.materialFlags(level, pos, state);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            List<BlockStateModelPart> parts) {
        Mesh mesh = Meshes.at(level, pos, state);
        if (mesh == null) {
            original.collectParts(level, pos, state, random, parts);
            return;
        }
        Material.Baked particle = original.particleMaterial(level, pos, state);
        switch (mesh.base) {
            case KEEP -> original.collectParts(level, pos, state, random, parts);
            case CONNECTED_GRASS, SNOWED -> parts.add(covered(mesh, level, pos, state, random, particle));
            case OTHER_BLOCK -> parts.add(borrowed(mesh, level, pos, random, particle));
            case NONE -> {
            }
        }
        if (mesh.quads.isEmpty()) {
            return;
        }
        List<BakedQuad> added = new ArrayList<>(mesh.quads.size());
        for (Quad quad : mesh.quads) {
            added.add(added(quad));
        }
        parts.add(new Part(List.of(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), added), particle,
                false, original.materialFlags(level, pos, state)));
    }

    /** The block's own quads, with a full face of the top or snow texture where the sides were. */
    private Part covered(Mesh mesh, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            Material.Baked particle) {
        List<BlockStateModelPart> own = new ArrayList<>();
        original.collectParts(level, pos, state, random, own);
        boolean snowed = mesh.base == Mesh.Base.SNOWED;
        BakedQuad top = null;
        for (BlockStateModelPart part : own) {
            if (top == null && !part.getQuads(Direction.UP).isEmpty()) {
                top = part.getQuads(Direction.UP).get(0);
            }
        }
        List<List<BakedQuad>> quads = new ArrayList<>(7);
        for (Direction side : Direction.values()) {
            List<BakedQuad> kept = new ArrayList<>();
            for (BlockStateModelPart part : own) {
                kept.addAll(part.getQuads(side));
            }
            boolean replace = snowed || top != null && side.getAxis().isHorizontal();
            if (!replace || kept.isEmpty()) {
                quads.add(kept);
                continue;
            }
            BakedQuad.MaterialInfo old = kept.get(0).materialInfo();
            TextureAtlasSprite sprite = snowed ? Sprites.resolve(mesh.snowSprite) : top.materialInfo().sprite();
            int tint = snowed ? -1 : top.materialInfo().tintIndex();
            ChunkSectionLayer layer = snowed ? ChunkSectionLayer.SOLID : top.materialInfo().layer();
            quads.add(List.of(face(side, sprite, Materials.changed(old, sprite, layer, tint))));
        }
        List<BakedQuad> loose = new ArrayList<>();
        for (BlockStateModelPart part : own) {
            loose.addAll(part.getQuads(null));
        }
        quads.add(loose);
        return new Part(quads, particle, own.isEmpty() || own.get(0).useAmbientOcclusion(),
                original.materialFlags(level, pos, state));
    }

    /** The model of the block the mesh points at, in that block's colours. */
    private Part borrowed(Mesh mesh, BlockAndTintGetter level, BlockPos pos, RandomSource random,
            Material.Baked particle) {
        BlockState other = level.getBlockState(pos.offset(mesh.dx, mesh.dy, mesh.dz));
        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(other);
        if (model instanceof FoliageStateModel wrapped) {
            model = wrapped.original;
        }
        List<BlockStateModelPart> found = new ArrayList<>();
        model.collectParts(level, pos, other, random, found);
        List<List<BakedQuad>> quads = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            Direction side = i == 6 ? null : Direction.values()[i];
            List<BakedQuad> list = new ArrayList<>();
            for (BlockStateModelPart part : found) {
                for (BakedQuad quad : part.getQuads(side)) {
                    list.add(tinted(quad, other, level, pos));
                }
            }
            quads.add(list);
        }
        return new Part(quads, particle, found.isEmpty() || found.get(0).useAmbientOcclusion(),
                model.materialFlags(level, pos, other));
    }

    /** A neighbour's quad keeps the neighbour's colour, which the game would take from this block instead. */
    private static BakedQuad tinted(BakedQuad quad, BlockState other, BlockAndTintGetter level, BlockPos pos) {
        BakedQuad.MaterialInfo info = quad.materialInfo();
        if (!info.isTinted()) {
            return quad;
        }
        List<BlockTintSource> sources = Minecraft.getInstance().getBlockColors().getTintSources(other);
        int color = info.tintIndex() < sources.size()
                ? sources.get(info.tintIndex()).colorInWorld(other, level, pos) | 0xFF000000
                : -1;
        BakedColors colors = quad.bakedColors();
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(),
                Materials.changed(info, info.sprite(), info.layer(), -1), quad.bakedNormals(),
                BakedColors.of(ARGB.multiply(colors.color(0), color), ARGB.multiply(colors.color(1), color),
                        ARGB.multiply(colors.color(2), color), ARGB.multiply(colors.color(3), color)));
    }

    /** A full face of the block, for the game to tint and light. */
    private static BakedQuad face(Direction side, TextureAtlasSprite sprite, BakedQuad.MaterialInfo info) {
        Dir face = Dir.values()[side.ordinal()];
        Vector3fc[] corner = new Vector3fc[4];
        long[] uv = new long[4];
        for (int i = 0; i < 4; i++) {
            corner[i] = new Vector3f(CubeFace.position(face, i, 0), CubeFace.position(face, i, 1),
                    CubeFace.position(face, i, 2));
            uv[i] = UVPair.pack(sprite.getU(CubeFace.u(i)), sprite.getV(CubeFace.v(i)));
        }
        return new BakedQuad(corner[0], corner[1], corner[2], corner[3], uv[0], uv[1], uv[2], uv[3], side, info);
    }

    private static BakedQuad added(Quad quad) {
        TextureAtlasSprite sprite = Sprites.resolve(quad.sprite);
        Vector3fc[] corner = new Vector3fc[4];
        long[] uv = new long[4];
        int[] light = new int[4];
        for (int i = 0; i < 4; i++) {
            corner[i] = new Vector3f(quad.pos[i * 3], quad.pos[i * 3 + 1], quad.pos[i * 3 + 2]);
            uv[i] = UVPair.pack(sprite.getU(quad.uv[i * 2]), sprite.getV(quad.uv[i * 2 + 1]));
            light[i] = quad.light[i];
        }
        BakedQuad baked = new BakedQuad(corner[0], corner[1], corner[2], corner[3], uv[0], uv[1], uv[2], uv[3],
                Direction.UP, Materials.added(sprite), BakedNormals.UNSPECIFIED,
                BakedColors.of(quad.color[0], quad.color[1], quad.color[2], quad.color[3]));
        ((AddedQuad) (Object) baked).betterfoliagelegacy$setLight(light);
        return baked;
    }
}
//#endif
