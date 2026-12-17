package com.creeperclient.config;

/** Temas de color: todos conservan la identidad verde de Creeper Client. */
public final class Theme {
    public static final String[] NAMES = {"CREEPER", "LIME", "EMERALD", "AQUA"};
    public static final int[] ACCENT = {0xFF35D235, 0xFF9BE62A, 0xFF14B87A, 0xFF2BC7C7};
    public static final int COUNT = NAMES.length;

    private Theme() {
    }

    public static int accent() {
        return ACCENT[ConfigManager.theme()];
    }

    public static String name() {
        return NAMES[ConfigManager.theme()];
    }
}
