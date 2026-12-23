package gtnhqol.betterfoliagelegacy.client;

import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import gtnhqol.betterfoliagelegacy.core.BFConfig;
import gtnhqol.betterfoliagelegacy.core.Filters;
import gtnhqol.betterfoliagelegacy.core.Kinds;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.MyceliumBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Which of the config's block lists each block is on. */
public final class BlockKinds {

    // Class names a list can use on every loader; anything else is looked up by its full name.
    private static final Map<String, Class<?>> ALIASES = Map.ofEntries(
            Map.entry("BasePressurePlateBlock", BasePressurePlateBlock.class),
            Map.entry("BaseRailBlock", BaseRailBlock.class),
            Map.entry("CactusBlock", CactusBlock.class),
            Map.entry("CarpetBlock", CarpetBlock.class),
            Map.entry("DaylightDetectorBlock", DaylightDetectorBlock.class),
            Map.entry("DiodeBlock", DiodeBlock.class),
            Map.entry("GrassBlock", GrassBlock.class),
            Map.entry("LeavesBlock", LeavesBlock.class),
            Map.entry("MyceliumBlock", MyceliumBlock.class),
            Map.entry("PistonBaseBlock", PistonBaseBlock.class),
            Map.entry("RotatedPillarBlock", RotatedPillarBlock.class));

    /** The short name a list can use for a class, or null. */
    static String alias(Class<?> type) {
        for (Map.Entry<String, Class<?>> alias : ALIASES.entrySet()) {
            if (alias.getValue() == type) {
                return alias.getKey();
            }
        }
        return null;
    }

    private record BlockList(int bit, BFConfig.Option option, String file) {
    }

    private static final List<BlockList> LISTS = List.of(
            new BlockList(Kinds.DIRT, BFConfig.BLOCKS_DIRT, "blocksDirt"),
            new BlockList(Kinds.GRASS, BFConfig.BLOCKS_GRASS, "blocksGrass"),
            new BlockList(Kinds.OBSTRUCTS_GRASS, BFConfig.BLOCKS_OBSTRUCT, "blocksObstructShortGrass"),
            new BlockList(Kinds.EXTRA_LEAVES, BFConfig.BLOCKS_EXTRA_LEAVES, "blocksExtraLeaves"),
            new BlockList(Kinds.FALLING_LEAVES, BFConfig.BLOCKS_FALLING_LEAVES, "blocksFallingLeaves"),
            new BlockList(Kinds.LOG, BFConfig.BLOCKS_LOGS, "blocksLogs"),
            new BlockList(Kinds.SAND, BFConfig.BLOCKS_SAND, "blocksSand"),
            new BlockList(Kinds.LILYPAD, BFConfig.BLOCKS_LILYPAD, "blocksLilypad"),
            new BlockList(Kinds.CACTUS, BFConfig.BLOCKS_CACTUS, "blocksCactus"),
            new BlockList(Kinds.SOUL_SAND, BFConfig.BLOCKS_SOUL_SAND, "blocksSoulSand"));

    private static final class Table {
        final List<List<Filters.Rule>> rules = new ArrayList<>();
        final Map<Block, Integer> kinds = new ConcurrentHashMap<>();
    }

    private static volatile Table table;

    /** Reads the lists again; also called when tags arrive. */
    public static void reload(ResourceManager manager) {
        Table next = new Table();
        for (BlockList list : LISTS) {
            List<Filters.Rule> rules = new ArrayList<>();
            for (String entry : Filters.ordered(list.option.list(), ResourceLists.files(manager, list.file))) {
                Filters.Rule rule = Filters.block(entry);
                if (rule == null) {
                    BetterFoliageLegacy.LOGGER.warn("Can't read the {} entry '{}'", list.file, entry);
                } else if (rule.kind() == Filters.Kind.TAG
                        && (list.bit & (Kinds.EXTRA_LEAVES | Kinds.FALLING_LEAVES)) != 0) {
                    BetterFoliageLegacy.LOGGER.warn("The {} entry '{}' is skipped: the leaf textures are made before "
                            + "tags are known, so the leaf lists take ids and class names only", list.file, entry);
                } else {
                    rules.add(rule);
                }
            }
            next.rules.add(rules);
        }
        table = next;
    }

    /** Forgets the answers, keeping the lists: tags can change from world to world. */
    public static void forget() {
        Table current = table;
        if (current != null) {
            current.kinds.clear();
        }
    }

    public static int of(BlockState state) {
        Table current = table;
        if (current == null) {
            return 0;
        }
        Block block = state.getBlock();
        Integer known = current.kinds.get(block);
        if (known != null) {
            return known;
        }
        int kinds = 0;
        for (int i = 0; i < LISTS.size(); i++) {
            if (Filters.matches(current.rules.get(i), rule -> fits(rule, block))) {
                kinds |= LISTS.get(i).bit;
            }
        }
        if (block == Blocks.NETHERRACK) {
            kinds |= Kinds.NETHERRACK;
        }
        if (block == Blocks.MYCELIUM) {
            kinds |= Kinds.MYCELIUM;
        }
        current.kinds.put(block, kinds);
        return kinds;
    }

    /** Whether a block is on the leaf lists by name or class; textures are made before tags are known. */
    static boolean isLeaf(Block block) {
        Table current = table;
        if (current == null) {
            return false;
        }
        for (int i = 0; i < LISTS.size(); i++) {
            int bit = LISTS.get(i).bit;
            if ((bit == Kinds.EXTRA_LEAVES || bit == Kinds.FALLING_LEAVES)
                    && Filters.matches(current.rules.get(i), rule -> fits(rule, block))) {
                return true;
            }
        }
        return false;
    }

    private static boolean fits(Filters.Rule rule, Block block) {
        return switch (rule.kind()) {
            case ID -> {
                String id = BuiltInRegistries.BLOCK.getKey(block).toString();
                yield id.equals(rule.value().indexOf(':') < 0 ? "minecraft:" + rule.value() : rule.value());
            }
            case TAG -> {
                try {
                    yield block.defaultBlockState().is(TagKey.create(Registries.BLOCK, Ids.parse(rule.value())));
                } catch (RuntimeException e) {
                    yield false;
                }
            }
            case CLASS -> {
                Class<?> type = ALIASES.get(rule.value());
                if (type == null) {
                    try {
                        type = Class.forName(rule.value(), false, BlockKinds.class.getClassLoader());
                    } catch (ClassNotFoundException | LinkageError e) {
                        yield false;
                    }
                }
                yield type.isInstance(block);
            }
            case ANY -> false;
        };
    }

    private BlockKinds() {
    }
}
