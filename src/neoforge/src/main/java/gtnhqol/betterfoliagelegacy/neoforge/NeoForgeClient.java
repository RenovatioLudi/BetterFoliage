package gtnhqol.betterfoliagelegacy.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import gtnhqol.betterfoliagelegacy.client.InfoCommand;
import net.minecraft.client.KeyMapping;
import net.minecraft.commands.CommandSourceStack;
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#endif
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;

/** The NeoForge entry point: a client-only mod (it does nothing on a dedicated server). */
@Mod(value = BetterFoliageLegacy.MODID, dist = Dist.CLIENT)
public final class NeoForgeClient {

    //#if <=1.21.1
    private static final String CATEGORY = BetterFoliageLegacy.CATEGORY;
    //#else
    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(BetterFoliageLegacy.MODID, "main"));
    //#endif

    public NeoForgeClient(IEventBus modBus, ModContainer container) {
        BetterFoliageLegacy.init(FMLPaths.CONFIGDIR.get(), ModList.get().isLoaded(BetterFoliageLegacy.RENEWED));

        // no default key: 1.7.10 had F8, which other mods want; the mods list or a key set under Controls opens the settings
        BetterFoliageLegacy.settingsKey = new KeyMapping(BetterFoliageLegacy.KEY_SETTINGS, KeyConflictContext.IN_GAME,
                InputConstants.UNKNOWN.getType(), InputConstants.UNKNOWN.getValue(), CATEGORY);

        //#if <=1.21.1
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(BetterFoliageLegacy.settingsKey));
        //#else
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.registerCategory(CATEGORY);
            e.register(BetterFoliageLegacy.settingsKey);
        });
        //#endif
        ModelWrappers.register(modBus);
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (mod, parent) -> BetterFoliageLegacy.settingsScreen(parent));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> BetterFoliageLegacy.onClientTick());
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> {
            e.getDispatcher().register(InfoCommand.<CommandSourceStack>build("betterfoliage"));
            e.getDispatcher().register(InfoCommand.<CommandSourceStack>build("bf"));
        });
    }
}
