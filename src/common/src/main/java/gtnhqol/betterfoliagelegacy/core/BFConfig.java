package gtnhqol.betterfoliagelegacy.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every setting of the original with its default and range, kept in the original's file format, so a 1.7.10
 * BetterFoliage_LegacyEdition.cfg can be copied over.
 */
public final class BFConfig {

    public static final String FILE_NAME = "BetterFoliage_LegacyEdition.cfg";

    public enum Type {
        BOOLEAN('B'), INTEGER('I'), DOUBLE('D'), LIST('S');

        public final char tag;

        Type(char tag) {
            this.tag = tag;
        }
    }

    public static final class Option {
        public final String category;
        public final String name;
        public final Type type;
        public final Object defaultValue;
        public final double min;
        public final double max;
        private volatile Object value;

        private Option(String category, String name, Type type, Object defaultValue, double min, double max) {
            this.category = category;
            this.name = name;
            this.type = type;
            this.defaultValue = defaultValue;
            this.min = min;
            this.max = max;
            this.value = defaultValue;
        }

        public boolean on() {
            return (Boolean) value;
        }

        public int asInt() {
            return (Integer) value;
        }

        public double asDouble() {
            return (Double) value;
        }

        public float asFloat() {
            return (float) asDouble();
        }

        @SuppressWarnings("unchecked")
        public List<String> list() {
            return (List<String>) value;
        }

        public Object get() {
            return value;
        }

        /** Sets the value, pulled into range. */
        public void set(Object newValue) {
            value = switch (type) {
                case BOOLEAN -> (Boolean) newValue;
                case INTEGER -> (int) Math.max(min, Math.min(max, (Integer) newValue));
                case DOUBLE -> Math.max(min, Math.min(max, (Double) newValue));
                case LIST -> List.copyOf((List<?>) newValue);
            };
        }

        public void reset() {
            value = defaultValue;
        }

        /** Reads a value typed by hand. False if it is not one. */
        public boolean parse(String text) {
            try {
                switch (type) {
                    case BOOLEAN -> {
                        if (!text.equalsIgnoreCase("true") && !text.equalsIgnoreCase("false")) {
                            return false;
                        }
                        set(Boolean.parseBoolean(text));
                    }
                    case INTEGER -> set(Integer.parseInt(text.trim()));
                    case DOUBLE -> {
                        double parsed = Double.parseDouble(text.trim());
                        if (Double.isNaN(parsed)) {
                            return false;
                        }
                        set(parsed);
                    }
                    case LIST -> {
                        return false;
                    }
                }
                return true;
            } catch (NumberFormatException e) {
                return false;
            }
        }
    }

    private static final Map<String, List<Option>> CATEGORIES = new LinkedHashMap<>();

    private static Option add(String category, String name, Type type, Object def, double min, double max) {
        Option option = new Option(category, name, type, def, min, max);
        CATEGORIES.computeIfAbsent(category, k -> new ArrayList<>()).add(option);
        return option;
    }

    private static Option bool(String category, String name, boolean def) {
        return add(category, name, Type.BOOLEAN, def, 0, 0);
    }

    private static Option number(String category, String name, double def, double min, double max) {
        return add(category, name, Type.DOUBLE, def, min, max);
    }

    private static Option whole(String category, String name, int def, int min, int max) {
        return add(category, name, Type.INTEGER, def, min, max);
    }

    private static Option list(String category, String name) {
        return add(category, name, Type.LIST, List.of(), 0, 0);
    }

    public static final Option ENABLED = bool("general", "enabled", true);
    public static final Option SEED = whole("general", "seed", 402653189, Integer.MIN_VALUE, Integer.MAX_VALUE);
    public static final Option DEFER_TO_RENEWED = bool("general", "deferToRenewed", true);

    public static final Option BLOCKS_DIRT = list("blocks", "dirt");
    public static final Option BLOCKS_GRASS = list("blocks", "grass");
    public static final Option BLOCKS_OBSTRUCT = list("blocks", "obstructShortGrass");
    public static final Option BLOCKS_EXTRA_LEAVES = list("blocks", "extraLeaves");
    public static final Option BLOCKS_FALLING_LEAVES = list("blocks", "fallingLeaves");
    public static final Option BLOCKS_LOGS = list("blocks", "logs");
    public static final Option BLOCKS_SAND = list("blocks", "sand");
    public static final Option BLOCKS_LILYPAD = list("blocks", "lilypad");
    public static final Option BLOCKS_CACTUS = list("blocks", "cactus");
    public static final Option BLOCKS_SOUL_SAND = list("blocks", "soulsand");

    public static final Option CONNECTED_GRASS = bool("connectedGrass", "enabled", true);
    public static final Option CONNECTED_SNOW = bool("connectedGrass", "snowEnabled", false);

    public static final Option GRASS_ENABLED = bool("shortGrass", "grassEnabled", true);
    public static final Option MYCELIUM_ENABLED = bool("shortGrass", "myceliumEnabled", true);
    public static final Option GRASS_SNOW = bool("shortGrass", "snowEnabled", true);
    public static final Option GRASS_H_OFFSET = number("shortGrass", "hOffset", 0.2, 0.0, 0.4);
    public static final Option GRASS_HEIGHT_MIN = number("shortGrass", "heightMin", 0.6, 0.1, 2.5);
    public static final Option GRASS_HEIGHT_MAX = number("shortGrass", "heightMax", 0.8, 0.1, 2.5);
    public static final Option GRASS_SIZE = number("shortGrass", "size", 1.0, 0.5, 1.5);
    public static final Option GRASS_MIX = bool("shortGrass", "mixTextures", true);
    public static final Option GRASS_GENERATED = bool("shortGrass", "useGenerated", false);

    public static final Option LOGS_ENABLED = bool("roundLogs", "enabled", false);
    public static final Option LOGS_RADIUS_SMALL = number("roundLogs", "radiusSmall", 0.25, 0.0, 0.5);
    public static final Option LOGS_RADIUS_LARGE = number("roundLogs", "radiusLarge", 0.5, 0.0, 0.5);
    public static final Option LOGS_CONNECT_SOLIDS = bool("roundLogs", "connectToSolids", false);
    public static final Option LOGS_CONNECT_LENIENT = bool("roundLogs", "connectLenient", true);
    public static final Option LOGS_CONNECT_PERPENDICULAR = bool("roundLogs", "connectPerpendicular", true);
    public static final Option LOGS_CONNECT_GRASS = bool("roundLogs", "connectGrass", true);
    public static final Option LOGS_Z_PROTECTION = number("roundLogs", "zProtection", 0.99, 0.9, 1.0);

    public static final Option LEAVES_ENABLED = bool("extraLeaves", "enabled", true);
    public static final Option LEAVES_SNOW = bool("extraLeaves", "snowEnabled", true);
    public static final Option LEAVES_SURFACE_ONLY = bool("extraLeaves", "surfaceOnly", true);
    public static final Option LEAVES_H_OFFSET = number("extraLeaves", "hOffset", 0.2, 0.0, 0.4);
    public static final Option LEAVES_V_OFFSET = number("extraLeaves", "vOffset", 0.1, 0.0, 0.4);
    public static final Option LEAVES_SIZE = number("extraLeaves", "size", 1.4, 0.75, 2.5);
    public static final Option LEAVES_DENSE = bool("extraLeaves", "dense", false);
    public static final Option LEAVES_BASE_BLOCK = bool("extraLeaves", "renderBaseBlock", true);

    public static final Option FALLING_ENABLED = bool("fallingLeaves", "enabled", true);
    public static final Option FALLING_SPEED = number("fallingLeaves", "speed", 0.05, 0.01, 0.15);
    public static final Option FALLING_ROTATION = number("fallingLeaves", "rotationSpeed", 1.0, 0.0, 5.0);
    public static final Option FALLING_DAMPENING = number("fallingLeaves", "groundDampening", 0.7, 0.0, 1.0);
    public static final Option FALLING_WIND = number("fallingLeaves", "windStrength", 0.5, 0.1, 2.0);
    public static final Option FALLING_STORM = number("fallingLeaves", "stormStrength", 0.8, 0.1, 2.0);
    public static final Option FALLING_SIZE = number("fallingLeaves", "size", 0.075, 0.025, 0.15);
    public static final Option FALLING_CHANCE = number("fallingLeaves", "chance", 0.05, 0.001, 1.0);
    public static final Option FALLING_PERTURB = number("fallingLeaves", "perturb", 0.25, 0.01, 1.0);
    public static final Option FALLING_LIFETIME = number("fallingLeaves", "maxLifetime", 5.0, 1.0, 60.0);
    public static final Option FALLING_FADEOUT = number("fallingLeaves", "fadeoutTime", 1.0, 0.1, 10.0);
    public static final Option FALLING_FADE_ON_GROUND = bool("fallingLeaves", "fadeoutOnGroundHit", false);

    public static final Option SOULS_ENABLED = bool("risingSouls", "enabled", true);
    public static final Option SOULS_SPEED = number("risingSouls", "speed", 0.1, 0.001, 1.0);
    public static final Option SOULS_CHANCE = number("risingSouls", "chance", 0.02, 0.001, 1.0);
    public static final Option SOULS_PERTURB = number("risingSouls", "perturb", 0.05, 0.01, 0.25);
    public static final Option SOULS_HEAD_SIZE = number("risingSouls", "headSize", 1.0, 0.25, 1.5);
    public static final Option SOULS_TRAIL_SIZE = number("risingSouls", "trailSize", 0.75, 0.25, 1.5);
    public static final Option SOULS_TRAIL_DENSITY = whole("risingSouls", "trailDensity", 3, 1, 16);
    public static final Option SOULS_SIZE_DECAY = number("risingSouls", "sizeDecay", 0.97, 0.5, 1.0);
    public static final Option SOULS_OPACITY = number("risingSouls", "opacity", 0.5, 0.01, 1.0);
    public static final Option SOULS_LIFETIME = number("risingSouls", "maxLifetime", 4.0, 1.0, 15.0);

    public static final Option NETHER_ENABLED = bool("netherrack", "enabled", true);
    public static final Option NETHER_H_OFFSET = number("netherrack", "hOffset", 0.2, 0.0, 0.4);
    public static final Option NETHER_HEIGHT_MIN = number("netherrack", "heightMin", 0.6, 0.1, 1.5);
    public static final Option NETHER_HEIGHT_MAX = number("netherrack", "heightMax", 0.8, 0.1, 1.5);
    public static final Option NETHER_SIZE = number("netherrack", "size", 1.0, 0.5, 1.5);
    public static final Option NETHER_MIX = bool("netherrack", "mixTextures", true);

    public static final Option LILY_ENABLED = bool("lilypad", "enabled", true);
    public static final Option LILY_H_OFFSET = number("lilypad", "hOffset", 0.1, 0.0, 0.25);
    public static final Option LILY_FLOWER_CHANCE = number("lilypad", "flowerChance", 0.25, 0.0, 1.0);
    public static final Option LILY_FLOWER_SIZE = number("lilypad", "flowerSize", 0.5, 0.1, 1.0);

    public static final Option CACTUS_STEM = bool("cactus", "renderStem", true);
    public static final Option CACTUS_ARMS = bool("cactus", "renderArms", true);
    public static final Option CACTUS_ARM_OFFSET = number("cactus", "armOffset", 0.1, 0.0, 0.5);
    public static final Option CACTUS_ARM_SIZE = number("cactus", "armSize", 0.8, 0.5, 1.5);
    public static final Option CACTUS_ARM_CHANCE = number("cactus", "armChance", 0.25, 0.0, 1.0);
    public static final Option CACTUS_STEM_VARIATION = number("cactus", "stemSizeVariation", 0.1, 0.0, 0.5);

    public static final Option REEDS_ENABLED = bool("reeds", "enabled", true);
    public static final Option REEDS_H_OFFSET = number("reeds", "hOffset", 0.2, 0.0, 0.4);
    public static final Option REEDS_HEIGHT_MIN = number("reeds", "heightMin", 1.7, 1.5, 3.5);
    public static final Option REEDS_HEIGHT_MAX = number("reeds", "heightMax", 2.2, 1.5, 3.5);
    public static final Option REEDS_SIZE = number("reeds", "size", 1.0, 0.5, 1.5);
    public static final Option REEDS_THRESHOLD = number("reeds", "threshold", 0.5, 0.0, 1.0);
    public static final Option REEDS_MIX = bool("reeds", "mixTextures", true);
    public static final Option REEDS_BIOMES = list("reeds", "biomes");

    public static final Option ALGAE_ENABLED = bool("algae", "enabled", true);
    public static final Option ALGAE_H_OFFSET = number("algae", "hOffset", 0.1, 0.0, 0.5);
    public static final Option ALGAE_SIZE = number("algae", "size", 1.0, 0.5, 1.5);
    public static final Option ALGAE_THRESHOLD = number("algae", "threshold", 0.5, 0.0, 1.0);
    public static final Option ALGAE_MIX = bool("algae", "mixTextures", true);
    public static final Option ALGAE_BIOMES = list("algae", "biomes");

    public static final Option CORAL_BRANCHES = bool("coral", "renderCoral", true);
    public static final Option CORAL_CRUST = bool("coral", "renderCrust", true);
    public static final Option CORAL_SHALLOW = bool("coral", "shallowWater", false);
    public static final Option CORAL_H_OFFSET = number("coral", "hOffset", 0.2, 0.0, 0.4);
    public static final Option CORAL_V_OFFSET = number("coral", "vOffset", 0.1, 0.0, 0.4);
    public static final Option CORAL_SIZE = number("coral", "coralSize", 0.7, 0.5, 1.5);
    public static final Option CORAL_CRUST_SIZE = number("coral", "crustSize", 1.4, 0.5, 1.5);
    public static final Option CORAL_CHANCE = number("coral", "chance", 0.5, 0.0, 1.0);
    public static final Option CORAL_THRESHOLD = number("coral", "threshold", 0.75, 0.0, 1.0);
    public static final Option CORAL_MIX = bool("coral", "mixCoral", true);
    public static final Option CORAL_MIX_CRUST = bool("coral", "mixCrust", true);
    public static final Option CORAL_BIOMES = list("coral", "biomes");

    /** The original keeps the leaf block itself whenever dense mode is off, whatever renderBaseBlock says. */
    public static boolean leavesKeepBase() {
        return LEAVES_BASE_BLOCK.on() || !LEAVES_DENSE.on();
    }

    /** Set by the loader when Better Foliage Renewed is installed. */
    private static volatile boolean renewed;

    public static void setRenewedInstalled(boolean installed) {
        renewed = installed;
    }

    public static boolean renewedInstalled() {
        return renewed;
    }

    /** True when an effect that Better Foliage Renewed also draws is to be left to it. */
    public static boolean leftToRenewed() {
        return renewed && DEFER_TO_RENEWED.on();
    }

    public static int seed() {
        return SEED.asInt();
    }

    public static Map<String, List<Option>> categories() {
        return CATEGORIES;
    }

    /** Takes every value it finds in a config file; the rest stay as they are. */
    public static void load(String text) {
        try (BufferedReader reader = new BufferedReader(new StringReader(text))) {
            String category = null;
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || line.startsWith("~")) {
                    continue;
                }
                if (line.endsWith("{")) {
                    category = line.substring(0, line.length() - 1).trim().replace("\"", "");
                } else if (line.equals("}")) {
                    category = null;
                } else if (line.length() > 2 && line.charAt(1) == ':' && line.endsWith("<")) {
                    String name = line.substring(2, line.length() - 1).trim().replace("\"", "");
                    List<String> entries = new ArrayList<>();
                    String entry;
                    while ((entry = reader.readLine()) != null && !entry.trim().equals(">")) {
                        if (!entry.trim().isEmpty()) {
                            entries.add(entry.trim());
                        }
                    }
                    Option option = find(category, name);
                    if (option != null && option.type == Type.LIST) {
                        option.set(entries);
                    }
                } else if (line.length() > 2 && line.charAt(1) == ':' && line.indexOf('=') > 2) {
                    int equals = line.indexOf('=');
                    Option option = find(category, line.substring(2, equals).trim().replace("\"", ""));
                    if (option != null) {
                        option.parse(line.substring(equals + 1));
                    }
                }
            }
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    public static Option find(String category, String name) {
        for (Option option : CATEGORIES.getOrDefault(category, List.of())) {
            if (option.name.equals(name)) {
                return option;
            }
        }
        return null;
    }

    public static String save() {
        StringBuilder out = new StringBuilder("# Configuration file\n");
        CATEGORIES.forEach((category, options) -> {
            out.append('\n').append(category).append(" {\n");
            for (Option option : options) {
                if (option.type == Type.LIST) {
                    out.append("    S:").append(option.name).append(" <\n");
                    for (String entry : option.list()) {
                        out.append("        ").append(entry).append('\n');
                    }
                    out.append("     >\n");
                } else {
                    out.append("    # [default: ").append(option.defaultValue);
                    if (option.type != Type.BOOLEAN && option != SEED) {
                        boolean whole = option.type == Type.INTEGER;
                        out.append(", range: ").append(whole ? String.valueOf((int) option.min) : option.min)
                                .append(" ~ ").append(whole ? String.valueOf((int) option.max) : option.max);
                    }
                    out.append("]\n");
                    out.append("    ").append(option.type.tag).append(':').append(option.name).append('=')
                            .append(option.get()).append('\n');
                }
            }
            out.append("}\n");
        });
        return out.toString();
    }

    public static void resetAll() {
        CATEGORIES.values().forEach(options -> options.forEach(Option::reset));
    }
}
