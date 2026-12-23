package gtnhqol.betterfoliagelegacy.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The block and biome lists, with the original's order: the config's blocking entries, its other entries, then the
 * same for the lists shipped in resource packs. The first entry that fits decides.
 */
public final class Filters {

    public enum Kind {
        /** {@code <modid:name>} */
        ID,
        /** {@code #modid:tag} */
        TAG,
        /** A class name. */
        CLASS,
        /** {@code *}: every biome. */
        ANY
    }

    /** A block entry. */
    public record Rule(boolean blocking, Kind kind, String value) {
    }

    /** A biome entry; a null condition is not asked about. */
    public record BiomeRule(boolean blocking, Kind kind, String value, String name, Boolean rain, Boolean snow,
            Float minTemperature, Float maxTemperature, Float minDownfall, Float maxDownfall) {

        /** Whether the conditions fit. The selector itself is the caller's business. */
        public boolean conditionsFit(String biomeName, boolean rains, boolean snows, float temperature,
                float downfall) {
            return (name == null || name.equals(biomeName))
                    && (rain == null || rain == rains)
                    && (snow == null || snow == snows)
                    && (minTemperature == null || temperature >= minTemperature)
                    && (maxTemperature == null || temperature <= maxTemperature)
                    && (minDownfall == null || downfall >= minDownfall)
                    && (maxDownfall == null || downfall <= maxDownfall);
        }
    }

    /**
     * Orders the entries of the config and of the resource files, highest pack first, and drops comments and repeats.
     */
    public static List<String> ordered(List<String> configured, List<List<String>> packs) {
        List<String> out = new ArrayList<>();
        addBlockingFirst(out, configured, new HashSet<>());
        Set<String> seen = new HashSet<>();
        for (List<String> file : packs) {
            addBlockingFirst(out, file, seen);
        }
        return out;
    }

    private static void addBlockingFirst(List<String> out, List<String> lines, Set<String> seen) {
        List<String> rest = new ArrayList<>();
        for (String line : lines) {
            String entry = line.trim();
            if (entry.isEmpty() || entry.startsWith("#!") || entry.startsWith("//") || !seen.add(entry)) {
                continue;
            }
            (entry.startsWith("-") ? out : rest).add(entry);
        }
        out.addAll(rest);
    }

    /** A block entry, or null if it can't be read. */
    public static Rule block(String entry) {
        boolean blocking = entry.startsWith("-");
        String text = (blocking ? entry.substring(1) : entry).trim();
        if (text.startsWith("<")) {
            if (!text.endsWith(">") || text.indexOf(':') < 0 || text.length() < 4) {
                return null;
            }
            return new Rule(blocking, Kind.ID, text.substring(1, text.length() - 1));
        }
        if (text.startsWith("#")) {
            return text.indexOf(':') > 1 ? new Rule(blocking, Kind.TAG, text.substring(1)) : null;
        }
        return text.isEmpty() ? null : new Rule(blocking, Kind.CLASS, text);
    }

    public static boolean matches(List<Rule> rules, Predicate<Rule> fits) {
        for (Rule rule : rules) {
            if (fits.test(rule)) {
                return !rule.blocking;
            }
        }
        return false;
    }

    /**
     * A biome entry, or null if it can't be read: {@code *}, {@code <modid:biome>}, {@code modid:biome} or
     * {@code #modid:tag}, then any of {@code :nName :rtrue :strue :t0.4 :T1.0 :h0.4 :H1.0}.
     */
    public static BiomeRule biome(String entry) {
        boolean blocking = entry.startsWith("-");
        String text = (blocking ? entry.substring(1) : entry).trim();
        Kind kind;
        String value;
        String conditions;
        if (text.startsWith("<")) {
            int close = text.indexOf('>');
            if (close < 0) {
                return null;
            }
            kind = Kind.ID;
            value = text.substring(1, close);
            conditions = text.substring(close + 1);
        } else if (text.startsWith("*")) {
            kind = Kind.ANY;
            value = "";
            conditions = text.substring(1);
        } else {
            kind = text.startsWith("#") ? Kind.TAG : Kind.ID;
            if (kind == Kind.TAG) {
                text = text.substring(1);
            }
            int first = text.indexOf(':');
            if (first < 1) {
                return null;
            }
            int second = text.indexOf(':', first + 1);
            value = second < 0 ? text : text.substring(0, second);
            conditions = second < 0 ? "" : text.substring(second);
        }
        String name = null;
        Boolean rain = null, snow = null;
        Float minT = null, maxT = null, minH = null, maxH = null;
        if (!conditions.isEmpty()) {
            if (!conditions.startsWith(":")) {
                return null;
            }
            for (String part : conditions.substring(1).split(":", -1)) {
                if (part.isEmpty()) {
                    return null;
                }
                String rest = part.substring(1);
                try {
                    switch (part.charAt(0)) {
                        case 'n' -> name = rest;
                        case 'r' -> rain = bool(rest);
                        case 's' -> snow = bool(rest);
                        case 't' -> minT = Float.parseFloat(rest);
                        case 'T' -> maxT = Float.parseFloat(rest);
                        case 'h' -> minH = Float.parseFloat(rest);
                        case 'H' -> maxH = Float.parseFloat(rest);
                        default -> {
                            return null;
                        }
                    }
                } catch (IllegalArgumentException e) {
                    return null;
                }
            }
        }
        return new BiomeRule(blocking, kind, value, name, rain, snow, minT, maxT, minH, maxH);
    }

    private static boolean bool(String text) {
        if (!text.equalsIgnoreCase("true") && !text.equalsIgnoreCase("false")) {
            throw new IllegalArgumentException(text);
        }
        return Boolean.parseBoolean(text);
    }

    private Filters() {
    }
}
