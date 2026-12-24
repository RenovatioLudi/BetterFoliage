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

        // no default key: 1.7.10 had F8, which other mods want; Mod Menu or a key set under Controls opens the settings
        //#if <=1.21.1
        BetterFoliageLegacy.settingsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                BetterFoliageLegacy.KEY_SETTINGS, InputConstants.UNKNOWN.getType(), InputConstants.UNKNOWN.getValue(),
                BetterFoliageLegacy.CATEGORY));
        //#else
        BetterFoliageLegacy.settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                BetterFoliageLegacy.KEY_SETTINGS, InputConstants.UNKNOWN.getType(), InputConstants.UNKNOWN.getValue(),
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(BetterFoliageLegacy.MODID, "main"))));
        //#endif

        ModelWrappers.register();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> BetterFoliageLegacy.onClientTick());
        //#if <=1.21.1
        ClientTickEvents.END_CLIENT_TICK.register(new ClientTickEvents.EndTick() {
            private boolean warned;

            @Override
            public void onEndTick(Minecraft mc) {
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
