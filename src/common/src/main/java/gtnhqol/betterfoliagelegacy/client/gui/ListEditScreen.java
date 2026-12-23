package gtnhqol.betterfoliagelegacy.client.gui;

import gtnhqol.betterfoliagelegacy.core.BFConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** The editor for a list of filters, like Forge's 1.7.10 one: a text field per line with add and remove buttons. */
final class ListEditScreen extends ListScreen {

    private final Session session;
    private final BFConfig.Option option;
    private final List<String> before;
    private final List<String> entries;

    ListEditScreen(Screen parent, Session session, BFConfig.Option option, List<String> titles) {
        super(parent, titles);
        this.session = session;
        this.option = option;
        before = List.copyOf(session.list(option));
        entries = new ArrayList<>(before);
    }

    @Override
    protected void init() {
        clearWidgets();
        rows.clear();
        Button[] undo = new Button[1];
        Button[] reset = new Button[1];
        footer(0, this::done, undo, reset, () -> replace(before), () -> replace(List.of()));
        undoButton = undo[0];
        resetButton = reset[0];
        for (int i = 0; i <= entries.size(); i++) {
            rows.add(new LineRow(i));
        }
    }

    private void replace(List<String> with) {
        entries.clear();
        entries.addAll(with);
        init();
    }

    private void done() {
        session.put(option, entries.stream().map(String::trim).filter(entry -> !entry.isEmpty()).toList());
        if (parent instanceof ConfigScreen config) {
            open(config);
        } else {
            open(parent);
        }
    }

    @Override
    protected int scrollBarX() {
        return width - width / 4;
    }

    @Override
    protected void updateButtons() {
        undoButton.active = !entries.equals(before);
        resetButton.active = !entries.isEmpty();
    }

    private List<FormattedCharSequence> tip(String key) {
        return font.split(Component.translatable("betterfoliagelegacy.gui." + key), 300);
    }

    /** Line {@code index}; the one past the last entry only has the add button. */
    private final class LineRow extends Row {
        private final EditBox box;
        private final Button add;
        private final Button remove;

        LineRow(int index) {
            add = input(Button.builder(Component.literal("+").withStyle(ChatFormatting.DARK_GREEN), button -> {
                entries.add(index, "");
                init();
            }).bounds(width / 2 + width / 4 - 44, 0, 18, 18).build());
            if (index < entries.size()) {
                box = input(new EditBox(font, width / 4 + 1, 0, width / 2 - 48 - 3, 16, Component.empty()));
                box.setMaxLength(10000);
                box.setValue(entries.get(index));
                box.setResponder(text -> entries.set(index, text));
                remove = input(Button.builder(Component.literal("x").withStyle(ChatFormatting.RED), button -> {
                    entries.remove(index);
                    init();
                }).bounds(width / 2 + width / 4 - 22, 0, 18, 18).build());
            } else {
                box = null;
                remove = null;
            }
        }

        @Override
        void place(int y, boolean shown) {
            add.setY(y);
            setShown(add, shown);
            if (box != null) {
                box.setY(y + 1);
                setShown(box, shown);
                remove.setY(y);
                setShown(remove, shown);
            }
        }

        @Override
        void draw(Canvas canvas, int y, int mouseX, int mouseY, float partialTick) {
            canvas.widget(add, mouseX, mouseY, partialTick);
            hover(add, add.isMouseOver(mouseX, mouseY), tip("addNewEntryAbove"), mouseY);
            if (box != null) {
                canvas.widget(box, mouseX, mouseY, partialTick);
                canvas.widget(remove, mouseX, mouseY, partialTick);
                hover(remove, remove.isMouseOver(mouseX, mouseY), tip("removeEntry"), mouseY);
            }
        }
    }
}
