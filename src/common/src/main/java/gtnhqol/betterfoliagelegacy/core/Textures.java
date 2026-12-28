package gtnhqol.betterfoliagelegacy.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The mod's block textures, grouped into sets and picked from the way the original picks them. */
public final class Textures {

    public static final String NAMESPACE = "betterfoliagelegacy";

    private static final List<Set2> SETS = new ArrayList<>();

    /** A set such as better_algae_0..3, listed in the order the original's sprite list has. */
    public static final class Set2 {
        private final String name;
        private volatile String[] ids;

        private Set2(String name, int count) {
            this.name = name;
            List<String> shipped = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                shipped.add(name + "_" + i);
            }
            ids = originalOrder(shipped).toArray(new String[0]);
            SETS.add(this);
        }

        public String[] all() {
            return ids.clone();
        }

        public String pick(int x, int y, int z, int side) {
            String[] current = ids;
            return current[Math.abs(BFMath.hashCoords(x, y, z, side) % current.length)];
        }
    }

    /** Takes the names of the mod's block textures, so that a resource pack can add pictures to a set. */
    public static void found(Collection<String> files) {
        for (Set2 set : SETS) {
            List<String> matching = files.stream().filter(file -> file.startsWith(set.name + "_")).sorted().toList();
            if (!matching.isEmpty()) {
                set.ids = originalOrder(matching).toArray(new String[0]);
            }
        }
    }

    /**
     * The original collects its textures in a HashSet of 1.7.10 ResourceLocations, so which file gets which number
     * depends on their hash codes. Reproduced so the same position shows the same picture.
     */
    private static List<String> originalOrder(List<String> files) {
        Set<OldLocation> found = new HashSet<>();
        for (String file : files) {
            found.add(new OldLocation("textures/blocks/" + file + ".png", file));
        }
        List<String> order = new ArrayList<>(files.size());
        for (OldLocation location : found) {
            order.add(NAMESPACE + ":block/" + location.file);
        }
        return order;
    }

    private record OldLocation(String path, String file) {
        @Override
        public int hashCode() {
            return 31 * "bettergrassandleaves".hashCode() + path.hashCode();
        }
    }

    public static String single(String name) {
        return NAMESPACE + ":block/" + name;
    }

    public static final Set2 SHORT_GRASS = new Set2("better_grass_long", 5);
    public static final Set2 SHORT_GRASS_SNOW = new Set2("better_grass_snowed", 2);
    public static final Set2 LEAVES_SNOW = new Set2("better_leaves_snowed", 3);
    public static final Set2 ALGAE = new Set2("better_algae", 4);
    public static final Set2 REEDS = new Set2("better_reed", 4);
    public static final Set2 CORAL = new Set2("better_coral", 6);
    public static final Set2 CRUST = new Set2("better_crust", 4);
    public static final Set2 NETHERRACK = new Set2("better_netherrack", 3);
    public static final Set2 MYCELIUM = new Set2("better_mycel", 4);
    public static final Set2 CACTUS_ARM = new Set2("better_cactus_arm", 2);
    public static final Set2 LILY_ROOTS = new Set2("better_lilypad_roots", 3);
    public static final Set2 LILY_FLOWER = new Set2("better_lilypad_flower", 2);

    /** As the original, reeds are drawn from a copy of their picture padded to a square, made at resource load. */
    public static String padded(String reed) {
        return reed.replace(":block/", ":" + PADDED_REEDS);
    }

    public static final String PADDED_REEDS = "reeds/";

    /** Made at resource load from the game's own short grass texture. */
    public static final String GENERATED_GRASS = NAMESPACE + ":block/generated_grass";
    public static final String GENERATED_GRASS_SNOW = NAMESPACE + ":block/generated_grass_snowed";
}
