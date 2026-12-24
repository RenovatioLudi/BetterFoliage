package gtnhqol.betterfoliagelegacy.forge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import gtnhqol.betterfoliagelegacy.client.InfoCommand;
import net.minecraft.client.KeyMapping;
import net.minecraft.commands.CommandSourceStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** The Forge 1.20.1 entry point. Client-only: on a dedicated server it does nothing. */
@Mod(BetterFoliageLegacy.MODID)
public final class ForgeEntry {

    public ForgeEntry() {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
        Client.init(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Kept in its own class so a server never loads the client classes it names. */
    private static final class Client {
        static void init(IEventBus modBus) {
            BetterFoliageLegacy.init(FMLPaths.CONFIGDIR.get(), ModList.get().isLoaded(BetterFoliageLegacy.RENEWED));
            // no default key: 1.7.10 had F8, which other mods want; the mods list or a key under Controls opens them
            BetterFoliageLegacy.settingsKey = new KeyMapping(BetterFoliageLegacy.KEY_SETTINGS,
                    KeyConflictContext.IN_GAME, InputConstants.UNKNOWN.getType(), InputConstants.UNKNOWN.getValue(),
                    BetterFoliageLegacy.CATEGORY);
            modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(BetterFoliageLegacy.settingsKey));
            ModelWrappers.register(modBus);
            ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory(
                            (mc, parent) -> BetterFoliageLegacy.settingsScreen(parent)));
            MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
                if (e.phase == TickEvent.Phase.END) {
                    BetterFoliageLegacy.onClientTick();
                }
            });
            MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> {
                e.getDispatcher().register(InfoCommand.<CommandSourceStack>build("betterfoliage"));
                e.getDispatcher().register(InfoCommand.<CommandSourceStack>build("bf"));
            });
        }
    }
}
