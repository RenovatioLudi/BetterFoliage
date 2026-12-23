package gtnhqol.betterfoliagelegacy.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** {@code /betterfoliage block|biome}, also {@code /bf}: what to write in the block and biome lists. */
public final class InfoCommand {

    private static final String SEPARATOR = "-----------------------------------------------";

    /** The command for any loader's client command source. */
    public static <S> LiteralArgumentBuilder<S> build(String name) {
        return LiteralArgumentBuilder.<S>literal(name)
                .executes(context -> usage())
                .then(LiteralArgumentBuilder.<S>literal("block").executes(context -> block()))
                .then(LiteralArgumentBuilder.<S>literal("biome").executes(context -> biome()))
                .then(RequiredArgumentBuilder.<S, String>argument("other", StringArgumentType.greedyString())
                        .executes(context -> usage()));
    }

    private static int usage() {
        say(Component.literal("/betterfoliage <block|biome>").withStyle(ChatFormatting.RED));
        return 1;
    }

    private static int block() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK) {
            say(Component.translatable("betterfoliagelegacy.command.block.none"));
            return 0;
        }
        Block block = mc.level.getBlockState(((BlockHitResult) mc.hitResult).getBlockPos()).getBlock();
        separator();
        line("block", "<" + BuiltInRegistries.BLOCK.getKey(block) + ">");
        classes(block.getClass(), Block.class);
        separator();
        return 1;
    }

    private static int biome() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return 0;
        }
        BlockPos pos = mc.player.blockPosition();
        Holder<Biome> holder = mc.level.getBiome(pos);
        Biome biome = holder.value();
        String id = Biomes.id(holder);
        boolean wet = biome.hasPrecipitation();
        boolean snow = wet && biome.getBaseTemperature() < 0.15f;
        separator();
        line("biome.line1", I18n.get("biome." + id.replace(':', '.').replace('/', '.')), id);
        line("biome.line2", yesNo(wet && !snow), yesNo(snow));
        line("biome.line3", Float.toString(biome.getBaseTemperature()), Float.toString(Biomes.downfall(biome)));
        classes(biome.getClass(), Biome.class);
        separator();
        return 1;
    }

    private static String yesNo(boolean yes) {
        return I18n.get("betterfoliagelegacy.command." + (yes ? "yes" : "no"));
    }

    private static void classes(Class<?> type, Class<?> base) {
        say(Component.literal(""));
        say(Component.translatable("betterfoliagelegacy.command.class.title"));
        int index = 0;
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            String name = BlockKinds.alias(current);
            if (name == null) {
                name = current.getCanonicalName();
            }
            if (name == null || name.isEmpty()) {
                name = I18n.get("betterfoliagelegacy.command.class.anonymous") + " " + current.getName();
            }
            String text = I18n.get("betterfoliagelegacy.command.class.line", index++, name);
            if (current == base) {
                say(Component.literal(text + " " + I18n.get("betterfoliagelegacy.command.class.base")));
                return;
            }
            say(Component.literal(text));
        }
    }

    private static void separator() {
        say(Component.literal(SEPARATOR).withStyle(ChatFormatting.GRAY));
    }

    private static void line(String key, Object... values) {
        say(Component.literal(I18n.get("betterfoliagelegacy.command." + key, values)));
    }

    private static void say(Component message) {
        Minecraft mc = Minecraft.getInstance();
        //#if <=1.21.1
        if (mc.player != null) {
            mc.player.displayClientMessage(message, false);
        }
        //#elif <=26.1.2
        mc.gui.getChat().addClientSystemMessage(message);
        //#else
        mc.gui.hud.getChat().addClientSystemMessage(message);
        //#endif
    }

    private InfoCommand() {
    }
}
