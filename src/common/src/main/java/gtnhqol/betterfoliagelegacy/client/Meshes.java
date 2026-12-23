package gtnhqol.betterfoliagelegacy.client;

import gtnhqol.betterfoliagelegacy.core.BFConfig;
import gtnhqol.betterfoliagelegacy.core.Features;
import gtnhqol.betterfoliagelegacy.core.Kinds;
import gtnhqol.betterfoliagelegacy.core.Mesh;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
//#if <=1.21.1
import net.minecraft.world.level.BlockAndTintGetter;
//#else
import net.minecraft.client.renderer.block.BlockAndTintGetter;
//#endif

/** Where the model wrappers of each loader ask what a block should look like. */
public final class Meshes {

    /** What to draw for this block, or null to leave it to the game. */
    public static Mesh at(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        if (!BFConfig.ENABLED.on() || (BlockKinds.of(state) & Kinds.RENDERED) == 0) {
            return null;
        }
        Mesh mesh = Features.build(new LevelView(level), pos.getX(), pos.getY(), pos.getZ());
        return mesh.unchanged() ? null : mesh;
    }

    private Meshes() {
    }
}
