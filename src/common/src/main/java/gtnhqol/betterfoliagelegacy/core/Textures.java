package gtnhqol.betterfoliagelegacy.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The mod's block textures, grouped into sets and picked from the way the original picks them. */
public final class Textures {

    public static final String NAMESPACE = "betterfoliagelegacy";

    /** A numbered set such as better_algae_0..3, listed in the order the original's sprite list has. */
    public static final class Set2 {
        private final String[] ids;

        private Set2(String name, int count) {
            ids = originalOrder(name, count).toArray(new String[0]);
        }

        public String pick(int x, int y, int z, int side) {
            return ids[Math.abs(BFMath.hashCoords(x, y, z, side) % ids.length)];
        }
    }

    /**
     * The original collects its textures in a HashSet of 1.7.10 ResourceLocations, so which file gets which number
     * depends on their hash codes. Reproduced so the same position shows the same picture.
     */
    private static List<String> originalOrder(String name, int count) {
        Set<OldLocation> found = new HashSet<>();
        for (int i = 0; i < count; i++) {
            found.add(new OldLocation("textures/blocks/" + name + "_" + i + ".png", name + "_" + i));
        }
        List<String> order = new ArrayList<>(count);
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

    /** Made at resource load from the game's own short grass texture. */
    public static final String GENERATED_GRASS = NAMESPACE + ":block/generated_grass";
    public static final String GENERATED_GRASS_SNOW = NAMESPACE + ":block/generated_grass_snowed";
}
