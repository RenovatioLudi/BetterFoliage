package gtnhqol.betterfoliagelegacy;

import com.mojang.logging.LogUtils;
import gtnhqol.betterfoliagelegacy.client.Biomes;
import gtnhqol.betterfoliagelegacy.client.BlockKinds;
import gtnhqol.betterfoliagelegacy.client.gui.ConfigScreen;
import gtnhqol.betterfoliagelegacy.client.particle.Particles;
import gtnhqol.betterfoliagelegacy.core.BFConfig;
import gtnhqol.betterfoliagelegacy.core.Wind;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

/**
 * The shared part of the mod. The loader modules (fabric/, neoforge/, and forge/ for 1.20.1) register the key and
 * the command, wrap the block models and call the hooks below.
 */
public final class BetterFoliageLegacy {

    public static final String MODID = "betterfoliagelegacy";
    public static final String NAME = "Better Foliage - Legacy Edition";
    /** The mod id of Better Foliage Renewed, which draws some of the same effects. */
    public static final String RENEWED = "betterfoliage";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final String KEY_SETTINGS = "key." + MODID + ".settings";
    //#if <=1.21.1
    /** The controls screen section: a translation key before 26.1, a KeyMapping.Category made by the loader after. */
    public static final String CATEGORY = "key.categories." + MODID;
    //#endif

    /** Set by the loader module before key registration. */
    public static KeyMapping settingsKey;

    private static Path configFile;
    private static Object lastLevel;
    private static volatile boolean unsaved;

    private BetterFoliageLegacy() {
    }

    /** Called while the game starts, before it loads any resources. */
    public static void init(Path configDir, boolean renewedInstalled) {
        configFile = configDir.resolve(BFConfig.FILE_NAME);
        BFConfig.setRenewedInstalled(renewedInstalled);
        // a file that can't be read is left as it is
        String text = readConfig();
        if (text != null) {
            BFConfig.load(text);
            save();
        }
    }

    /** The config file's text, empty if there is no file yet, or null if it can't be read. */
    private static String readConfig() {
        try {
            if (!Files.exists(configFile)) {
                return "";
            }
            // not readString: one stray byte from a hand edit must not lose the whole file
            String text = new String(Files.readAllBytes(configFile), StandardCharsets.UTF_8);
            return text.startsWith("\uFEFF") ? text.substring(1) : text;
        } catch (IOException e) {
            LOGGER.warn("Could not read {}", configFile, e);
            return null;
        }
    }

    private static synchronized void save() {
        try {
            Files.createDirectories(configFile.getParent());
            // written beside the file and moved over it, so a crash can't leave half a file
            Path temporary = configFile.resolveSibling(configFile.getFileName() + ".tmp");
            Files.writeString(temporary, BFConfig.save(), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, configFile, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, configFile, StandardCopyOption.REPLACE_EXISTING);
            }
            unsaved = false;
        } catch (IOException e) {
            unsaved = true;
            LOGGER.warn("Could not write {}", configFile, e);
        }
    }

    /** As in the original, reloading resources inside a world also reads edits made to the config file. */
    public static void reloadConfig() {
        // after a failed save the file is older than the settings, so it is not read back
        if (configFile == null || unsaved || Minecraft.getInstance().level == null) {
            return;
        }
        String text = readConfig();
        if (text != null) {
            // a line that was taken out goes back to its default
            BFConfig.resetAll();
            BFConfig.load(text);
            save();
        }
    }

    /** Reads the block and biome lists, from the config and from resource packs. */
    public static void loadLists(ResourceManager manager) {
        BlockKinds.reload(manager);
        Biomes.reload(manager);
    }

    /**
     * Runs a change to the settings, saves it and redraws the world. The lists the generated textures depend on
     * need the textures reloaded as well.
     */
    public static void applySettings(Runnable change) {
        List<Object> before = textureLists();
        change.run();
        save();
        Minecraft mc = Minecraft.getInstance();
        if (!before.equals(textureLists())) {
            mc.reloadResourcePacks();
            return;
        }
        loadLists(mc.getResourceManager());
        redraw(mc);
    }

    private static List<Object> textureLists() {
        return List.of(BFConfig.BLOCKS_GRASS.get(), BFConfig.BLOCKS_EXTRA_LEAVES.get(),
                BFConfig.BLOCKS_FALLING_LEAVES.get());
    }

    private static void redraw(Minecraft mc) {
        if (mc.level == null) {
            return;
        }
        //#if <=26.1.2
        mc.levelRenderer.allChanged();
        //#else
        mc.levelRenderer.invalidateCompiledGeometry(mc.level, mc.options, mc.gameRenderer.mainCamera(),
                mc.getBlockColors());
        //#endif
    }

    public static Screen settingsScreen(Screen parent) {
        return ConfigScreen.create(parent);
    }

    /** The time of day, which stands still with the daylight cycle off. 1.7.10 timed the wind with it. */
    private static long dayTime(ClientLevel level) {
        //#if <=1.21.1
        return level.getDayTime();
        //#else
        return level.getOverworldClockTime();
        //#endif
    }

    /** Called at the end of every client tick. */
    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (settingsKey != null) {
            while (settingsKey.consumeClick()) {
                //#if <=26.1.2
                mc.setScreen(settingsScreen(null));
                //#else
                mc.gui.setScreen(settingsScreen(null));
                //#endif
            }
        }
        ClientLevel level = mc.level;
        if (level != lastLevel) {
            // block and biome tags belong to the world, so the answers that used them are dropped
            lastLevel = level;
            BlockKinds.forget();
            Biomes.forget();
            if (level != null) {
                Wind.change(dayTime(level), level.isRaining());
            }
        }
        if (level != null && !mc.isPaused()) {
            Wind.tick(dayTime(level), level.isRaining());
            if (mc.player != null) {
                Particles.tick(level, mc.player);
            }
        }
    }
}
