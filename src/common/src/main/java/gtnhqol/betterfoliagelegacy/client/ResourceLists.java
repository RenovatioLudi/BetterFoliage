package gtnhqol.betterfoliagelegacy.client;

import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/** The lists and mappings shipped as resources. Every resource pack's copy is read, so packs can add lines. */
public final class ResourceLists {

    /** The lines of assets/betterfoliagelegacy/filters/&lt;name&gt;.cfg from every pack that has one. */
    public static List<String> lines(String name) {
        return lines(Minecraft.getInstance().getResourceManager(), name);
    }

    public static List<String> lines(ResourceManager manager, String name) {
        List<String> lines = new ArrayList<>();
        for (Resource resource : manager.getResourceStack(Ids.of(BetterFoliageLegacy.MODID, "filters/" + name.toLowerCase(Locale.ROOT) + ".cfg"))) {
            try (BufferedReader reader = resource.openAsReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (!line.isEmpty() && !line.startsWith("//")) {
                        lines.add(line);
                    }
                }
            } catch (IOException e) {
                BetterFoliageLegacy.LOGGER.warn("Could not read the {} list of a resource pack", name, e);
            }
        }
        return lines;
    }

    /** A {@code key=value} mapping; a later pack overrides an earlier one. */
    public static Map<String, String> mapping(ResourceManager manager, String name) {
        Map<String, String> map = new LinkedHashMap<>();
        for (String line : lines(manager, name)) {
            int equals = line.lastIndexOf('=');
            if (equals > 0 && !line.startsWith("#")) {
                map.put(line.substring(0, equals).trim(), line.substring(equals + 1).trim());
            }
        }
        return map;
    }

    private ResourceLists() {
    }
}
