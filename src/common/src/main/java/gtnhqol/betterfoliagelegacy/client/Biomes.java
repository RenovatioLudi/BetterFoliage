package gtnhqol.betterfoliagelegacy.client;

import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import gtnhqol.betterfoliagelegacy.core.BFConfig;
import gtnhqol.betterfoliagelegacy.core.Filters;
import gtnhqol.betterfoliagelegacy.core.WorldView;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/** Which biomes reeds, algae and coral grow in. */
public final class Biomes {

    private static final class Table {
        final Map<WorldView.Feature, List<Filters.BiomeRule>> rules = new EnumMap<>(WorldView.Feature.class);
        final Map<WorldView.Feature, Map<Biome, Boolean>> answers = new EnumMap<>(WorldView.Feature.class);
    }

    private static volatile Table table;

    public static void reload(ResourceManager manager) {
        Table next = new Table();
        for (WorldView.Feature feature : WorldView.Feature.values()) {
            BFConfig.Option option = switch (feature) {
                case REEDS -> BFConfig.REEDS_BIOMES;
                case ALGAE -> BFConfig.ALGAE_BIOMES;
                case CORAL -> BFConfig.CORAL_BIOMES;
            };
            String file = switch (feature) {
                case REEDS -> "biomesReeds";
                case ALGAE -> "biomesAlgae";
                case CORAL -> "biomesCoral";
            };
            List<Filters.BiomeRule> rules = new ArrayList<>();
            for (String entry : Filters.ordered(option.list(), ResourceLists.files(manager, file))) {
                Filters.BiomeRule rule = Filters.biome(entry);
                if (rule == null) {
                    BetterFoliageLegacy.LOGGER.warn("Can't read the {} entry '{}'", file, entry);
                } else {
                    rules.add(rule);
                }
            }
            next.rules.put(feature, rules);
            next.answers.put(feature, new ConcurrentHashMap<>());
        }
        table = next;
    }

    public static void forget() {
        Table current = table;
        if (current != null) {
            current.answers.values().forEach(Map::clear);
        }
    }

    static boolean allows(WorldView.Feature feature, Holder<Biome> holder) {
        Table current = table;
        if (current == null) {
            return false;
        }
        return current.answers.get(feature).computeIfAbsent(holder.value(), biome -> {
            for (Filters.BiomeRule rule : current.rules.get(feature)) {
                if (fits(rule, holder, biome)) {
                    return !rule.blocking();
                }
            }
            return false;
        });
    }

    private static boolean fits(Filters.BiomeRule rule, Holder<Biome> holder, Biome biome) {
        String id = id(holder);
        boolean selected = switch (rule.kind()) {
            case ANY -> true;
            case ID -> id.equals(rule.value());
            case TAG -> {
                try {
                    yield holder.is(TagKey.create(Registries.BIOME, Ids.parse(rule.value())));
                } catch (RuntimeException e) {
                    // not a valid tag id; this is asked while chunks are built, so it must not throw
                    yield false;
                }
            }
            case CLASS -> false;
        };
        if (!selected) {
            return false;
        }
        boolean wet = biome.hasPrecipitation();
        boolean snows = wet && biome.getBaseTemperature() < 0.15f;
        return rule.conditionsFit(id.substring(id.indexOf(':') + 1), wet && !snows, snows, biome.getBaseTemperature(),
                downfall(biome));
    }

    /** The biome's humidity. The game has no getter for it, so it is read from the biome written out as data. */
    static float downfall(Biome biome) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return 0.5f;
        }
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        return Biome.NETWORK_CODEC.encodeStart(ops, biome).result()
                .filter(json -> json.isJsonObject() && json.getAsJsonObject().has("downfall"))
                .map(json -> json.getAsJsonObject().get("downfall").getAsFloat())
                .orElse(0.5f);
    }

    static String id(Holder<Biome> holder) {
        //#if <=1.21.1
        return holder.unwrapKey().map(key -> key.location().toString()).orElse("");
        //#else
        return holder.unwrapKey().map(key -> key.identifier().toString()).orElse("");
        //#endif
    }

    private Biomes() {
    }
}
