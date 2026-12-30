package gtnhqol.betterfoliagelegacy.client.gui;

import gtnhqol.betterfoliagelegacy.BetterFoliageLegacy;
import gtnhqol.betterfoliagelegacy.core.BFConfig;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** The settings, in the layout of the original's 1.7.10 screen: the general values, then a button per category. */
public final class ConfigScreen extends ListScreen {

    private static final String PREFIX = "betterfoliagelegacy.config.";
    /** Settings that share one label and tooltip across categories, as in the original's language file. */
    private static final Set<String> SHARED = Set.of("enabled", "hOffset", "vOffset", "heightMin", "heightMax",
            "size", "maxLifetime", "threshold", "biomes");
    private static final Pattern WHOLE = Pattern.compile("-?[0-9]*");
    private static final Pattern DECIMAL = Pattern.compile("-?[0-9]*\\.?[0-9]*");

    private final Session session;
    /** Null on the first screen. */
    private final String category;
    private boolean applyGlobally;

    private int labelX;
    private int controlX;
    private int controlWidth;
    private int scrollBarX;
    private Button globallyBox;

    public static ConfigScreen create(Screen parent) {
        return new ConfigScreen(parent, new Session(), null);
    }

    private ConfigScreen(Screen parent, Session session, String category) {
        super(parent, category == null ? List.of(BetterFoliageLegacy.NAME)
                : List.of(BetterFoliageLegacy.NAME, I18n.get(PREFIX + category)));
        this.session = session;
        this.category = category;
    }

    static String langKey(BFConfig.Option option) {
        return PREFIX + (!option.category.equals("general") && SHARED.contains(option.name) ? option.name
                : option.category + "." + option.name);
    }

    static String label(BFConfig.Option option) {
        String key = langKey(option);
        return Language.getInstance().has(key) ? I18n.get(key) : option.name;
    }

    private List<BFConfig.Option> options() {
        List<BFConfig.Option> options = BFConfig.categories().get(category == null ? "general" : category);
        // the Renewed switch is this port's own, so it only shows when there is a Renewed to leave things to
        return BFConfig.renewedInstalled() ? options
                : options.stream().filter(o -> o != BFConfig.DEFER_TO_RENEWED).toList();
    }

    private List<String> subcategories() {
        return category == null ? BFConfig.categories().keySet().stream().filter(c -> !c.equals("general")).toList()
                : List.of();
    }

    @Override
    protected void init() {
        rows.clear();
        int labelWidth = 0;
        for (BFConfig.Option option : options()) {
            labelWidth = Math.max(labelWidth, font.width(label(option)));
        }
        int viewWidth = labelWidth + 8 + width / 2;
        labelX = width / 2 - viewWidth / 2;
        controlX = labelX + labelWidth + 8;
        int right = width / 2 + viewWidth / 2 - 45 + 40;
        if (!subcategories().isEmpty()) {
            right = Math.max(right, width / 2 + 155 + 22 + 18);
        }
        scrollBarX = right + 5;
        controlWidth = right - controlX - 45;

        // the footer goes first so that a row half under it never takes its clicks
        Button[] undo = new Button[1];
        Button[] reset = new Button[1];
        String globally = I18n.get("betterfoliagelegacy.gui.applyGlobally");
        int after = footer(font.width(globally) + 13, this::done, undo, reset, this::undoAll, this::resetAll);
        undoButton = undo[0];
        resetButton = reset[0];
        globallyBox = Button.builder(Component.empty(), button -> applyGlobally = !applyGlobally).bounds(after, height - 24, 11, 11).build();
        footerWidget(globallyBox);

        for (BFConfig.Option option : options()) {
            rows.add(new PropertyRow(option));
        }
        for (String name : subcategories()) {
            rows.add(new CategoryRow(name));
        }
    }

    @Override
    protected int scrollBarX() {
        return scrollBarX;
    }

    private void done() {
        if (!(parent instanceof ConfigScreen) && session.anyChanged()) {
            BetterFoliageLegacy.applySettings(session::apply);
        }
        open(parent);
    }

    private List<BFConfig.Option> inScope() {
        if (category == null && applyGlobally) {
            return BFConfig.categories().values().stream().flatMap(List::stream).toList();
        }
        return options();
    }

    private void undoAll() {
        inScope().forEach(session::undo);
        refresh();
    }

    private void resetAll() {
        inScope().forEach(session::reset);
        refresh();
    }

    private void refresh() {
        rows.forEach(row -> {
            if (row instanceof PropertyRow property) {
                property.show();
            }
        });
    }

    @Override
    protected void updateButtons() {
        List<BFConfig.Option> scope = inScope();
        undoButton.active = scope.stream().anyMatch(session::changed);
        resetButton.active = !scope.stream().allMatch(session::isDefault);
    }

    @Override
    protected void footerTooltips(int mouseX, int mouseY) {
        hover(undoButton, undoButton.isMouseOver(mouseX, mouseY), tip("undoAll"), mouseY);
        hover(resetButton, resetButton.isMouseOver(mouseX, mouseY), tip("resetAll"), mouseY);
        int textEnd = globallyBox.getX() + 13 + font.width(I18n.get("betterfoliagelegacy.gui.applyGlobally"));
        hover(globallyBox, mouseX >= globallyBox.getX() && mouseX < textEnd && mouseY >= globallyBox.getY()
                && mouseY < globallyBox.getY() + 11, tip("applyGlobally.tooltip"), mouseY);
    }

    @Override
    protected void footerText(Canvas canvas) {
        // Forge's 1.7.10 checkbox is always the dark box of a disabled button, though it can be clicked
        globallyBox.active = false;
        canvas.widget(globallyBox, -1, -1, 0);
        globallyBox.active = true;
        if (applyGlobally) {
            canvas.text(font, "x", globallyBox.getX() + 3, globallyBox.getY() + 1, 0xE0E0E0);
        }
        canvas.text(font, I18n.get("betterfoliagelegacy.gui.applyGlobally"), globallyBox.getX() + 13,
                globallyBox.getY() + 2, 0xE0E0E0);
    }

    private List<FormattedCharSequence> tip(String key) {
        return font.split(Component.translatable("betterfoliagelegacy.gui." + key), 300);
    }

    /** The two small buttons at the end of every line. */
    private abstract class EntryRow extends Row {
        final Button undo = input(Button.builder(Component.empty(), button -> undo()).bounds(0, 0, 18, 18)
                .build());
        final Button reset = input(Button.builder(Component.empty(), button -> reset()).bounds(0, 0, 18, 18)
                .build());

        abstract void undo();

        abstract void reset();

        abstract boolean changed();

        abstract boolean isDefault();

        void placeEnd(int y, boolean shown) {
            undo.setX(scrollBarX - 44);
            undo.setY(y);
            reset.setX(scrollBarX - 22);
            reset.setY(y);
            setShown(undo, shown);
            setShown(reset, shown);
        }

        void drawEnd(Canvas canvas, int mouseX, int mouseY, float partialTick) {
            undo.active = changed();
            reset.active = !isDefault();
            canvas.widget(undo, mouseX, mouseY, partialTick);
            canvas.widget(reset, mouseX, mouseY, partialTick);
            drawSymbol(canvas, undo, UNDO);
            drawSymbol(canvas, reset, RESET);
            hover(undo, undo.isMouseOver(mouseX, mouseY), tip("undoChanges"), mouseY);
            hover(reset, reset.isMouseOver(mouseX, mouseY), tip("resetToDefault"), mouseY);
        }
    }

    private void drawSymbol(Canvas canvas, Button button, Component symbol) {
        canvas.glyph(font, symbol, button.getX() + (button.getWidth() - font.width(symbol)) / 2, button.getY() + 5,
                labelColor(button));
    }

    private final class PropertyRow extends EntryRow {
        private final BFConfig.Option option;
        private final Button button;
        private final EditBox box;
        private final List<FormattedCharSequence> tooltip;
        private String last;

        PropertyRow(BFConfig.Option option) {
            this.option = option;
            tooltip = describe(option);
            if (option.type == BFConfig.Type.INTEGER || option.type == BFConfig.Type.DOUBLE) {
                button = null;
                box = input(new EditBox(font, controlX + 2, 0, controlWidth - 4, 16, Component.literal(label(option))));
                box.setMaxLength(10000);
                last = session.text(option);
                box.setValue(last);
                Pattern allowed = option.type == BFConfig.Type.INTEGER ? WHOLE : DECIMAL;
                box.setResponder(text -> {
                    if (text.equals(last)) {
                        return;
                    }
                    if (allowed.matcher(text).matches()) {
                        last = text;
                        session.put(option, text);
                    } else {
                        box.setValue(last);
                    }
                });
            } else {
                box = null;
                button = input(Button.builder(Component.empty(), pressed -> press()).bounds(controlX, 0, controlWidth, 18)
                        .build());
                show();
            }
        }

        private void press() {
            if (option.type == BFConfig.Type.BOOLEAN) {
                session.put(option, !session.on(option));
                show();
            } else {
                open(new ListEditScreen(ConfigScreen.this, session, option,
                        List.of(BetterFoliageLegacy.NAME, I18n.get(PREFIX + option.category), label(option))));
            }
        }

        /** Puts the current value in the control. */
        void show() {
            if (box != null) {
                last = session.text(option);
                box.setValue(last);
            } else if (option.type == BFConfig.Type.BOOLEAN) {
                boolean on = session.on(option);
                button.setMessage(Component.literal(Boolean.toString(on))
                        .withStyle(on ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED));
            } else {
                StringBuilder text = new StringBuilder();
                for (String entry : session.list(option)) {
                    text.append(text.isEmpty() ? "[" : ", [").append(entry).append(']');
                }
                String shown = text.toString();
                if (font.width(shown) > controlWidth - 6) {
                    shown = font.plainSubstrByWidth(shown, controlWidth - 6 - font.width("...")).trim() + "...";
                }
                button.setMessage(Component.literal(shown));
            }
        }

        @Override
        void undo() {
            session.undo(option);
            show();
        }

        @Override
        void reset() {
            session.reset(option);
            show();
        }

        @Override
        boolean changed() {
            return session.changed(option);
        }

        @Override
        boolean isDefault() {
            return session.isDefault(option);
        }

        @Override
        void place(int y, boolean shown) {
            if (box != null) {
                box.setY(y + 1);
                setShown(box, shown);
            } else {
                button.setY(y);
                setShown(button, shown);
            }
            placeEnd(y, shown);
        }

        @Override
        void draw(Canvas canvas, int y, int mouseX, int mouseY, float partialTick) {
            boolean changed = changed();
            String color = !session.valid(option) ? "\u00a7c" : changed ? "\u00a7f" : "\u00a77";
            canvas.text(font, color + (changed ? "\u00a7o" : "") + label(option), labelX, y + 4, 0xFFFFFF);
            canvas.widget(box != null ? box : button, mouseX, mouseY, partialTick);
            drawEnd(canvas, mouseX, mouseY, partialTick);
            hover(option, mouseX >= 2 && mouseX < controlX - 8 && mouseY >= y && mouseY < y + 16, tooltip, mouseY);
        }
    }

    private final class CategoryRow extends EntryRow {
        private final String name;
        private final Button button;
        private final List<FormattedCharSequence> tooltip;

        CategoryRow(String name) {
            this.name = name;
            button = input(Button.builder(Component.translatable(PREFIX + name),
                    pressed -> open(new ConfigScreen(ConfigScreen.this, session, name)))
                    .bounds(width / 2 - 150, 0, 300, 18).build());
            tooltip = wrap(I18n.get(PREFIX + name), ChatFormatting.GREEN);
            tooltip.addAll(wrap(I18n.get(PREFIX + name + ".tooltip"), ChatFormatting.YELLOW));
        }

        private List<BFConfig.Option> children() {
            return BFConfig.categories().get(name);
        }

        @Override
        void undo() {
            children().forEach(session::undo);
        }

        @Override
        void reset() {
            children().forEach(session::reset);
        }

        @Override
        boolean changed() {
            return children().stream().anyMatch(session::changed);
        }

        @Override
        boolean isDefault() {
            return children().stream().allMatch(session::isDefault);
        }

        @Override
        void place(int y, boolean shown) {
            button.setY(y);
            setShown(button, shown);
            placeEnd(y, shown);
        }

        @Override
        void draw(Canvas canvas, int y, int mouseX, int mouseY, float partialTick) {
            canvas.widget(button, mouseX, mouseY, partialTick);
            drawEnd(canvas, mouseX, mouseY, partialTick);
            hover(button, button.isMouseOver(mouseX, mouseY), tooltip, mouseY);
        }
    }

    private List<FormattedCharSequence> describe(BFConfig.Option option) {
        List<FormattedCharSequence> lines = wrap(label(option), ChatFormatting.GREEN);
        String key = langKey(option) + ".tooltip";
        lines.addAll(Language.getInstance().has(key) ? wrap(I18n.get(key), ChatFormatting.YELLOW)
                : wrap("No tooltip defined.", ChatFormatting.RED));
        boolean ranged = option.type == BFConfig.Type.DOUBLE
                || option.type == BFConfig.Type.INTEGER && option != BFConfig.SEED;
        String range;
        if (ranged) {
            boolean whole = option.type == BFConfig.Type.INTEGER;
            range = I18n.get("betterfoliagelegacy.gui.defaultNumeric",
                    whole ? Integer.toString((int) option.min) : Double.toString(option.min),
                    whole ? Integer.toString((int) option.max) : Double.toString(option.max),
                    option.defaultValue);
        } else {
            range = I18n.get("betterfoliagelegacy.gui.default", option.defaultValue);
        }
        lines.addAll(wrap(range, ChatFormatting.AQUA));
        return lines;
    }
}
