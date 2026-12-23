package gtnhqol.betterfoliagelegacy.client;

import gtnhqol.betterfoliagelegacy.core.BFConfig;
import gtnhqol.betterfoliagelegacy.core.Features;
import gtnhqol.betterfoliagelegacy.core.Kinds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
//#if <=1.21.1
import net.minecraft.world.level.BlockAndTintGetter;
//#else
import net.minecraft.client.renderer.block.BlockAndTintGetter;
//#endif

/** What the mod changes about how the game itself draws the blocks around logs and leaves. */
public final class RenderHooks {

    /** Whether faces towards this neighbour are needed although it is a full block: a round log leaves gaps. */
    public static boolean showsFacesTowards(BlockState neighbor) {
        return BFConfig.ENABLED.on() && BFConfig.LOGS_ENABLED.on() && (BlockKinds.of(neighbor) & Kinds.LOG) != 0;
    }

    /**
     * The light a round log, or a leaf block drawn without its block, passes on: the brightest around it, since the
     * light inside a full block is nothing. Returns -1 to leave the game's answer alone.
     */
    public static int seeThroughLight(Object level, BlockState state, BlockPos pos) {
        // asked for every light lookup, so the settings are looked at before anything else
        if (!BFConfig.ENABLED.on() || !BFConfig.LOGS_ENABLED.on() && BFConfig.leavesKeepBase()
                || (BlockKinds.of(state) & (Kinds.LOG | Kinds.EXTRA_LEAVES)) == 0
                || !(level instanceof BlockAndTintGetter world)) {
            return -1;
        }
        LevelView view = new LevelView(world);
        if (!Features.seeThrough(view, pos.getX(), pos.getY(), pos.getZ())) {
            return -1;
        }
        return Features.light(view, pos.getX(), pos.getY(), pos.getZ());
    }

    private RenderHooks() {
    }
}
