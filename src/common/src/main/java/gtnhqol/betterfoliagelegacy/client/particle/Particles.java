package gtnhqol.betterfoliagelegacy.client.particle;

import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import gtnhqol.betterfoliagelegacy.client.BlockKinds;
import gtnhqol.betterfoliagelegacy.client.LevelView;
import gtnhqol.betterfoliagelegacy.client.RoundLeaves;
import gtnhqol.betterfoliagelegacy.client.Sprites;
import gtnhqol.betterfoliagelegacy.core.BFConfig;
import gtnhqol.betterfoliagelegacy.core.Kinds;
import gtnhqol.betterfoliagelegacy.core.LeafFlight;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

/** Rising souls and falling leaves. */
public final class Particles {

    private static final Random RANDOM = new Random();
    private static final Map<String, List<String>> PICTURES = new ConcurrentHashMap<>();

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
            List<String> heads = pictures("rising_soul_");
            if (!heads.isEmpty()) {
                add(new SoulParticle(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, any(heads)));
            }
        }
        if ((kinds & Kinds.FALLING_LEAVES) != 0 && BFConfig.FALLING_ENABLED.on()
                && RANDOM.nextDouble() < BFConfig.FALLING_CHANCE.asDouble()
                && level.getBlockState(pos.below()).isAir()) {
            RoundLeaves.Leaf leaf = RoundLeaves.of(state);
            if (leaf == null) {
                return;
            }
            List<String> pictures = pictures("falling_leaf_" + leaf.particle() + "_");
            if (pictures.isEmpty()) {
                return;
            }
            int tint = new LevelView(level).tint(pos.getX(), pos.getY(), pos.getZ());
            add(new LeafParticle(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    any(pictures),
                    LeafFlight.color(leaf.color(), tint)));
        }
    }

    /** The particle pictures any resource pack has whose names start like this. */
    private static List<String> pictures(String prefix) {
        return PICTURES.computeIfAbsent(prefix, key -> Minecraft.getInstance().getResourceManager()
                .listResources("textures/particle", id -> id.getNamespace().equals(BetterFoliageLegacy.MODID)
                        && id.getPath().startsWith("textures/particle/" + key) && id.getPath().endsWith(".png"))
                .keySet().stream()
                .map(id -> id.getPath().substring("textures/particle/".length(), id.getPath().length() - 4))
                .toList());
    }

    private static TextureAtlasSprite any(List<String> pictures) {
        return Sprites.particle(BetterFoliageLegacy.MODID + ":" + pictures.get(RANDOM.nextInt(pictures.size())));
    }

    /** Called when resources reload. */
    public static void forget() {
        PICTURES.clear();
    }

    static void add(net.minecraft.client.particle.Particle particle) {
        Minecraft.getInstance().particleEngine.add(particle);
    }
}
