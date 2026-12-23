package gtnhqol.betterfoliagelegacy.client;

import gtnhqol.betterfoliagelegacy.core.Dir;
import gtnhqol.betterfoliagelegacy.core.WorldView;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
//#if <=1.21.1
import net.minecraft.world.level.BlockAndTintGetter;
//#else
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
//#endif

/** The world as the renderers see it. One per block being meshed: it is not thread safe. */
public final class LevelView implements WorldView {

    private final BlockAndTintGetter level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    public LevelView(BlockAndTintGetter level) {
        this.level = level;
    }

    private BlockState state(int x, int y, int z) {
        return level.getBlockState(pos.set(x, y, z));
    }

    @Override
    public int kinds(int x, int y, int z) {
        return BlockKinds.of(state(x, y, z));
    }

    @Override
    public Object block(int x, int y, int z) {
        return state(x, y, z).getBlock();
    }

    @Override
    public boolean opaque(int x, int y, int z) {
        //#if <=1.21.1
        return state(x, y, z).isSolidRender(level, pos);
        //#else
        return state(x, y, z).isSolidRender();
        //#endif
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean solid(int x, int y, int z) {
        BlockState state = state(x, y, z);
        return state.isSolid() || !state.getFluidState().isEmpty();
    }

    @Override
    public boolean air(int x, int y, int z) {
        return state(x, y, z).isAir();
    }

    @Override
    public boolean water(int x, int y, int z) {
        BlockState state = state(x, y, z);
        return state.is(Blocks.WATER) || state.is(Blocks.BUBBLE_COLUMN);
    }

    @Override
    public boolean snow(int x, int y, int z) {
        BlockState state = state(x, y, z);
        return state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW);
    }

    @Override
    public float aoValue(int x, int y, int z) {
        BlockState state = state(x, y, z);
        return state.getShadeBrightness(level, pos);
    }

    @Override
    public int light(int x, int y, int z) {
        BlockState state = state(x, y, z);
        //#if <=26.1.2
        boolean glows = state.emissiveRendering(level, pos);
        //#else
        boolean glows = state.emissiveRendering();
        //#endif
        if (glows) {
            return 15 << 20 | 15 << 4;
        }
        int sky = level.getBrightness(LightLayer.SKY, pos);
        int block = Math.max(level.getBrightness(LightLayer.BLOCK, pos), state.getLightEmission());
        return sky << 20 | block << 4;
    }

    @Override
    public boolean emitsLight(int x, int y, int z) {
        return state(x, y, z).getLightEmission() > 0;
    }

    @Override
    public boolean smoothLighting() {
        return Minecraft.getInstance().options.ambientOcclusion().get();
    }

    @Override
    public boolean fancyGraphics() {
        //#if <=1.21.1
        return Minecraft.useFancyGraphics();
        //#else
        return Minecraft.getInstance().options.cutoutLeaves().get();
        //#endif
    }

    /** The block's tint as RGB, or -1 if the game does not tint it. */
    private int rawTint(int x, int y, int z) {
        BlockState state = state(x, y, z);
        //#if <=1.21.1
        int color = Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0);
        return color == -1 ? -1 : color & 0xFFFFFF;
        //#else
        BlockTintSource source = Minecraft.getInstance().getBlockColors().getTintSource(state, 0);
        return source == null ? -1 : source.colorInWorld(state, level, pos) & 0xFFFFFF;
        //#endif
    }

    @Override
    public int tint(int x, int y, int z) {
        int tint = rawTint(x, y, z);
        return tint == -1 ? 0xFFFFFF : tint;
    }

    @Override
    public int grassColor(int x, int y, int z) {
        int tint = rawTint(x, y, z);
        if (tint != -1 && tint != 0xFFFFFF) {
            return tint;
        }
        // grass that is coloured in its texture: take the texture's average
        return SpriteColors.average(Sprites.face(state(x, y, z), Direction.UP), 0xFFFFFF);
    }

    @Override
    public int logAxis(int x, int y, int z) {
        BlockState state = state(x, y, z);
        if (!state.hasProperty(RotatedPillarBlock.AXIS)) {
            return 0;
        }
        return switch (state.getValue(RotatedPillarBlock.AXIS)) {
            case X -> 1;
            case Z -> 2;
            case Y -> 0;
        };
    }

    @Override
    public boolean biome(Feature feature, int x, int y, int z) {
        var world = Minecraft.getInstance().level;
        return world != null && Biomes.allows(feature, world.getBiome(pos.set(x, y, z)));
    }

    @Override
    public Object leafSprite(int x, int y, int z) {
        return RoundLeaves.sprite(state(x, y, z));
    }

    @Override
    public Object faceSprite(int x, int y, int z, Dir side) {
        return Sprites.face(state(x, y, z), direction(side));
    }

    /** Both enums list the faces in the same order. */
    public static Direction direction(Dir dir) {
        return Direction.values()[dir.ordinal()];
    }
}
