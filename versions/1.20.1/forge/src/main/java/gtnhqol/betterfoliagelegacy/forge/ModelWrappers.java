package gtnhqol.betterfoliagelegacy.forge;

import java.util.Map;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Wraps every block model once the game has built them. Which blocks actually change is decided while meshing,
 * since the lists can name tags that are not known yet.
 */
final class ModelWrappers {

    static void register(IEventBus modBus) {
        modBus.addListener((ModelEvent.ModifyBakingResult event) -> {
            Map<ResourceLocation, BakedModel> models = event.getModels();
            for (Block block : BuiltInRegistries.BLOCK) {
                for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                    if (state.getRenderShape() != RenderShape.MODEL) {
                        continue;
                    }
                    ResourceLocation id = BlockModelShaper.stateToModelLocation(state);
                    BakedModel model = models.get(id);
                    if (model != null && !(model instanceof FoliageModel)) {
                        models.put(id, new FoliageModel(model));
                    }
                }
            }
        });
    }

    private ModelWrappers() {
    }
}
