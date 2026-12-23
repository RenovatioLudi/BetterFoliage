package gtnhqol.betterfoliagelegacy.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import gtnhqol.betterfoliagelegacy.client.InfoCommand;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//#if <=1.21.1
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//#else
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.resources.Identifier;
//#endif
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
//#if <=1.21.1
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
//#endif

/** The Fabric entry point (fabric.mod.json, "client"). */
public final class FabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        BetterFoliageLegacy.init(FabricLoader.getInstance().getConfigDir(),
                FabricLoader.getInstance().isModLoaded(BetterFoliageLegacy.RENEWED));

        //#if <=1.21.1
        BetterFoliageLegacy.settingsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                BetterFoliageLegacy.KEY_SETTINGS, InputConstants.Type.KEYSYM, InputConstants.KEY_F8,
                BetterFoliageLegacy.CATEGORY));
        //#elif <=26.2
        BetterFoliageLegacy.settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                BetterFoliageLegacy.KEY_SETTINGS, InputConstants.Type.KEYSYM, InputConstants.KEY_F8,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(BetterFoliageLegacy.MODID, "main"))));
        //#else
        BetterFoliageLegacy.settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                BetterFoliageLegacy.KEY_SETTINGS, InputConstants.Type.KEYBOARD, InputConstants.KEY_F8,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(BetterFoliageLegacy.MODID, "main"))));
        //#endif

        ModelWrappers.register();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> BetterFoliageLegacy.onClientTick());
        //#if <=1.21.1
        ClientTickEvents.END_CLIENT_TICK.register(new ClientTickEvents.EndTick() {
            private boolean keysSorted;
            private boolean warned;

            @Override
            public void onEndTick(Minecraft mc) {
                // with no options file yet, nothing has rebuilt the key table for KeyMappingMixin to act on
                if (!keysSorted) {
                    keysSorted = true;
                    KeyMapping.resetMapping();
                }
                if (warned || mc.player == null) {
                    return;
                }
                warned = true;
                if (needsIndium()) {
                    BetterFoliageLegacy.LOGGER.warn("This Sodium version needs Indium, or Better Foliage can't draw");
                    mc.gui.getChat().addMessage(Component.translatable("betterfoliagelegacy.warning.indium")
                            .withStyle(ChatFormatting.YELLOW));
                }
            }
        });
        //#endif
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            dispatcher.register(InfoCommand.<FabricClientCommandSource>build("betterfoliage"));
            dispatcher.register(InfoCommand.<FabricClientCommandSource>build("bf"));
        });
    }
    //#if <=1.21.1

    /** Sodium before 0.6 skips the drawing hooks this mod uses unless Indium is there to add them back. */
    private static boolean needsIndium() {
        FabricLoader loader = FabricLoader.getInstance();
        return !loader.isModLoaded("indium") && loader.getModContainer("sodium")
                .map(sodium -> sodium.getMetadata().getVersion().getFriendlyString().matches("0\\.[0-5]\\..*"))
                .orElse(false);
    }
    //#endif
}
