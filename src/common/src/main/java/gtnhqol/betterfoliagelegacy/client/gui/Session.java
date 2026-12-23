package gtnhqol.betterfoliagelegacy.client.gui;

import gtnhqol.betterfoliagelegacy.core.BFConfig;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The values as edited so far. Nothing reaches the config until Done on the first screen, and leaving that screen
 * with Escape drops them.
 */
final class Session {

    private final Map<BFConfig.Option, Object> edited = new HashMap<>();

    /** Numbers are edited as text; switches as Boolean and lists as List. */
    private static Object shown(BFConfig.Option option, Object value) {
        return switch (option.type) {
            case INTEGER, DOUBLE -> value.toString();
            case BOOLEAN, LIST -> value;
        };
    }

    Object value(BFConfig.Option option) {
        Object value = edited.get(option);
        return value != null ? value : shown(option, option.get());
    }

    String text(BFConfig.Option option) {
        return (String) value(option);
    }

    boolean on(BFConfig.Option option) {
        return (Boolean) value(option);
    }

    @SuppressWarnings("unchecked")
    List<String> list(BFConfig.Option option) {
        return (List<String>) value(option);
    }

    void put(BFConfig.Option option, Object value) {
        edited.put(option, value);
    }

    boolean changed(BFConfig.Option option) {
        Object value = value(option);
        if (option.type == BFConfig.Type.INTEGER || option.type == BFConfig.Type.DOUBLE) {
            Double number = number(option, (String) value);
            return number == null || number != ((Number) option.get()).doubleValue();
        }
        return !value.equals(option.get());
    }

    boolean isDefault(BFConfig.Option option) {
        return value(option).equals(shown(option, option.defaultValue));
    }

    boolean valid(BFConfig.Option option) {
        if (option.type != BFConfig.Type.INTEGER && option.type != BFConfig.Type.DOUBLE) {
            return true;
        }
        Double number = number(option, text(option));
        return number != null && number >= option.min && number <= option.max;
    }

    private static Double number(BFConfig.Option option, String text) {
        try {
            double number = option.type == BFConfig.Type.INTEGER ? Long.parseLong(text.trim())
                    : Double.parseDouble(text.trim());
            return Double.isNaN(number) ? null : number;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    void undo(BFConfig.Option option) {
        edited.remove(option);
    }

    void reset(BFConfig.Option option) {
        edited.put(option, shown(option, option.defaultValue));
    }

    boolean anyChanged() {
        return edited.keySet().stream().anyMatch(this::changed);
    }

    /**
     * Writes the changed values into the config. A number outside its range is pulled into it, and text that is not
     * a number goes back to the default.
     */
    void apply() {
        for (BFConfig.Option option : edited.keySet()) {
            if (!changed(option)) {
                continue;
            }
            Object value = edited.get(option);
            if (option.type == BFConfig.Type.INTEGER || option.type == BFConfig.Type.DOUBLE) {
                Double number = number(option, (String) value);
                if (number == null) {
                    option.reset();
                } else if (option.type == BFConfig.Type.INTEGER) {
                    option.set((int) Math.max(option.min, Math.min(option.max, number)));
                } else {
                    option.set(number);
                }
            } else {
                option.set(value);
            }
        }
    }
}
