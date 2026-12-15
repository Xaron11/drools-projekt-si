package pl.put.si.wine.gui;

import java.util.ResourceBundle;

final class Texts {

    private static final ResourceBundle BUNDLE = ResourceBundle.getBundle("i18n.messages");

    private Texts() {
    }

    static String ui(String key) {
        return BUNDLE.getString("ui." + key);
    }

    static String of(Object symbol) {
        return BUNDLE.getString(key(symbol));
    }

    static String unit(Object questionId) {
        return BUNDLE.getString(key(questionId) + ".unit");
    }

    static String description(Object symbol) {
        String key = key(symbol) + ".description";
        return BUNDLE.containsKey(key) ? BUNDLE.getString(key) : "";
    }

    private static String key(Object symbol) {
        Enum<?> value = (Enum<?>) symbol;
        return value.getDeclaringClass().getSimpleName() + "." + value.name();
    }
}
