package gtnhqol.betterfoliagelegacy.fabric;

//#if 1.20.1
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.resources.model.ModelResourceLocation;
//#elif 1.21.1
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.resources.model.ModelResourceLocation;
//#else
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.world.level.block.RenderShape;
//#endif

/**
 * Wraps every block model once the game has built it. Which blocks actually change is decided while meshing,
 * since the lists can name tags that are not known yet.
 */
final class ModelWrappers {

    static void register() {
        ModelLoadingPlugin.register(context -> {
            //#if 1.20.1
            context.modifyModelAfterBake().register((model, baking) -> {
                if (model != null && baking.id() instanceof ModelResourceLocation id
                        && !id.getVariant().equals("inventory")) {
                    return new FoliageModel(model);
                }
                return model;
            });
            //#elif 1.21.1
            context.modifyModelAfterBake().register((model, baking) -> {
                ModelResourceLocation id = baking.topLevelId();
                if (model != null && id != null && !id.getVariant().equals("inventory")) {
                    return new FoliageModel(model);
                }
                return model;
            });
            //#else
            context.modifyBlockModelAfterBake().register((model, baking) -> baking.state().getRenderShape()
                    == RenderShape.MODEL ? new FoliageStateModel(model) : model);
            //#endif
        });
    }

    private ModelWrappers() {
    }
}
