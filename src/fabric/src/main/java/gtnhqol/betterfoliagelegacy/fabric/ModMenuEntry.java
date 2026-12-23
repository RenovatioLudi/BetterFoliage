package gtnhqol.betterfoliagelegacy.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;

/** The Config button in Mod Menu's list; only Mod Menu loads this class. */
public final class ModMenuEntry implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return BetterFoliageLegacy::settingsScreen;
    }
}
