package gtnhqol.betterfoliagelegacy.neoforge;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
//#if <=1.21.1
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import java.util.Map;
//#else
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import java.util.Map;
//#endif

/**
 * Wraps every block model once the game has built them. Which blocks actually change is decided while meshing,
 * since the lists can name tags that are not known yet.
 */
final class ModelWrappers {

    static void register(IEventBus modBus) {
        modBus.addListener((ModelEvent.ModifyBakingResult event) -> {
            for (Block block : BuiltInRegistries.BLOCK) {
                for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                    if (state.getRenderShape() != RenderShape.MODEL) {
                        continue;
                    }
                    //#if <=1.21.1
                    Map<ModelResourceLocation, BakedModel> models = event.getModels();
                    ModelResourceLocation id = BlockModelShaper.stateToModelLocation(state);
                    BakedModel model = models.get(id);
                    if (model != null && !(model instanceof FoliageModel)) {
                        models.put(id, new FoliageModel(model));
                    }
                    //#else
                    Map<BlockState, BlockStateModel> models = event.getBakingResult().blockStateModels();
                    BlockStateModel model = models.get(state);
                    if (model != null && !(model instanceof FoliageStateModel)) {
                        models.put(state, new FoliageStateModel(model));
                    }
                    //#endif
                }
            }
        });
    }

    private ModelWrappers() {
    }
}
