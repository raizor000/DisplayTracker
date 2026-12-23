package dev.raizor.displaytracker.client.config;

import java.util.Locale;

public enum ModLanguage {
    EN("en", "English"),
    RU("ru", "Русский");

    public final String code;
    public final String displayName;

    ModLanguage(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public static ModLanguage fromCode(String code) {
        if (code == null) return EN;
        String normalized = code.trim().toLowerCase(Locale.ROOT);
        for (ModLanguage language : values()) {
            if (language.code.equals(normalized)) return language;
        }
        return EN;
    }

    public ModLanguage next() {
        ModLanguage[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }
}
