package gtnhqol.betterfoliagelegacy.client.particle;

import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import gtnhqol.betterfoliagelegacy.client.BlockKinds;
import gtnhqol.betterfoliagelegacy.client.Ids;
import gtnhqol.betterfoliagelegacy.client.LevelView;
import gtnhqol.betterfoliagelegacy.client.RoundLeaves;
import gtnhqol.betterfoliagelegacy.client.Sprites;
import gtnhqol.betterfoliagelegacy.core.BFConfig;
import gtnhqol.betterfoliagelegacy.core.Kinds;
import gtnhqol.betterfoliagelegacy.core.LeafFlight;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

/** Rising souls and falling leaves. */
public final class Particles {

    private static final Random RANDOM = new Random();
    private static final Map<String, Integer> PICTURES = new ConcurrentHashMap<>();

    /**
     * Looks at 1000 random blocks around the player's eyes every tick, as 1.7.10 did for its own block effects. The
     * game now looks at fewer of the near ones, which would thin out the leaves and souls.
     */
    public static void tick(ClientLevel level, Entity player) {
        if (!BFConfig.ENABLED.on() || BFConfig.leftToRenewed()
                || !BFConfig.SOULS_ENABLED.on() && !BFConfig.FALLING_ENABLED.on()) {
            return;
        }
        int x = Mth.floor(player.getX()), y = Mth.floor(player.getEyeY()), z = Mth.floor(player.getZ());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 1000; i++) {
            pos.set(x + RANDOM.nextInt(16) - RANDOM.nextInt(16), y + RANDOM.nextInt(16) - RANDOM.nextInt(16),
                    z + RANDOM.nextInt(16) - RANDOM.nextInt(16));
            spawn(level, pos);
        }
    }

    private static void spawn(ClientLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        int kinds = BlockKinds.of(state);
        if ((kinds & Kinds.SOUL_SAND) != 0 && BFConfig.SOULS_ENABLED.on()
                && RANDOM.nextDouble() < BFConfig.SOULS_CHANCE.asDouble() && level.getBlockState(pos.above()).isAir()) {
            int heads = pictures("rising_soul_");
            if (heads > 0) {
                add(new SoulParticle(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        Sprites.particle(BetterFoliageLegacy.MODID + ":rising_soul_" + RANDOM.nextInt(heads))));
            }
        }
        if ((kinds & Kinds.FALLING_LEAVES) != 0 && BFConfig.FALLING_ENABLED.on()
                && RANDOM.nextDouble() < BFConfig.FALLING_CHANCE.asDouble()
                && level.getBlockState(pos.below()).isAir()) {
            RoundLeaves.Leaf leaf = RoundLeaves.of(state);
            if (leaf == null) {
                return;
            }
            int pictures = pictures("falling_leaf_" + leaf.particle() + "_");
            if (pictures == 0) {
                return;
            }
            int tint = new LevelView(level).tint(pos.getX(), pos.getY(), pos.getZ());
            add(new LeafParticle(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    Sprites.particle(BetterFoliageLegacy.MODID + ":falling_leaf_" + leaf.particle() + "_"
                            + RANDOM.nextInt(pictures)),
                    LeafFlight.color(leaf.color(), tint)));
        }
    }

    /** How many numbered particle pictures start with this name, counting up from 0. */
    private static int pictures(String prefix) {
        return PICTURES.computeIfAbsent(prefix, key -> {
            int count = 0;
            try {
                while (Minecraft.getInstance().getResourceManager().getResource(Ids.of(BetterFoliageLegacy.MODID,
                        "textures/particle/" + key + count + ".png")).isPresent()) {
                    count++;
                }
            } catch (RuntimeException e) {
                BetterFoliageLegacy.LOGGER.warn("Can't look for the {} pictures", key, e);
            }
            return count;
        });
    }

    /** Called when resources reload. */
    public static void forget() {
        PICTURES.clear();
    }

    static void add(net.minecraft.client.particle.Particle particle) {
        Minecraft.getInstance().particleEngine.add(particle);
    }
}
