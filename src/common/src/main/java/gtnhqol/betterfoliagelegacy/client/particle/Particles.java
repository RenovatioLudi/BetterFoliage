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
import net.minecraft.world.level.block.state.BlockState;

/** Rising souls and falling leaves. */
public final class Particles {

    private static final Random RANDOM = new Random();
    private static final Map<String, Integer> LEAF_PICTURES = new ConcurrentHashMap<>();

    public static void spawn(ClientLevel level, BlockPos pos) {
        if (!BFConfig.ENABLED.on() || BFConfig.leftToRenewed()) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        int kinds = BlockKinds.of(state);
        if ((kinds & Kinds.SOUL_SAND) != 0 && BFConfig.SOULS_ENABLED.on()
                && RANDOM.nextDouble() < BFConfig.SOULS_CHANCE.asDouble() && level.getBlockState(pos.above()).isAir()) {
            add(new SoulParticle(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    Sprites.particle(BetterFoliageLegacy.MODID + ":rising_soul_" + RANDOM.nextInt(2))));
        }
        if ((kinds & Kinds.FALLING_LEAVES) != 0 && BFConfig.FALLING_ENABLED.on()
                && RANDOM.nextDouble() < BFConfig.FALLING_CHANCE.asDouble()
                && level.getBlockState(pos.below()).isAir()) {
            RoundLeaves.Leaf leaf = RoundLeaves.of(state);
            if (leaf == null) {
                return;
            }
            int pictures = pictures(leaf.particle());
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

    /** How many numbered pictures a leaf type has, counting up from 0. */
    private static int pictures(String type) {
        return LEAF_PICTURES.computeIfAbsent(type, key -> {
            int count = 0;
            while (Minecraft.getInstance().getResourceManager().getResource(Ids.of(BetterFoliageLegacy.MODID,
                    "textures/particle/falling_leaf_" + key + "_" + count + ".png")).isPresent()) {
                count++;
            }
            return count;
        });
    }

    /** Called when resources reload. */
    public static void forget() {
        LEAF_PICTURES.clear();
    }

    static void add(net.minecraft.client.particle.Particle particle) {
        Minecraft.getInstance().particleEngine.add(particle);
    }
}
