package com.creeperclient.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;

/**
 * Ajustes del aspecto del menu (pestana APPEARANCE). Son globales (no dependen del perfil) y se guardan en
 * config/creeperclient/config.json. No usa clases de Minecraft, asi que se puede probar sin el juego.
 */
public final class VisualSettings {
    public static final Setting.Int green = new Setting.Int("green", "Green intensity", 100, 60, 140, 5, "%");
    public static final Setting.Int borderGlow = new Setting.Int("borderglow", "Border glow", 60, 0, 100, 5, "%");
    public static final Setting.Int creeperSize = new Setting.Int("creepersize", "Creeper size", 100, 50, 150, 5, "%");
    public static final Setting.Bool sideCreepers = new Setting.Bool("sidecreepers", "Side Creepers", true);
    public static final Setting.Bool cornerHeads = new Setting.Bool("cornerheads", "Corner heads", true);
    public static final Setting.Bool explodingHeads = new Setting.Bool("explodingheads", "Exploding heads", true);
    public static final Setting.Int panelOpacity = new Setting.Int("panelopacity", "Panel opacity", 90, 40, 100, 5, "%");
    public static final Setting.Bool animations = new Setting.Bool("animations", "Animations", true);

    private static final List<Setting<?>> ALL = List.of(
            green, borderGlow, creeperSize, sideCreepers, cornerHeads, explodingHeads, panelOpacity, animations);

    private VisualSettings() {
    }

    public static List<Setting<?>> all() {
        return ALL;
    }

    public static void resetAll() {
        for (Setting<?> s : ALL) {
            s.reset();
        }
    }

    /** Aplica la intensidad del verde a un color ARGB (multiplica R, G y B; conserva el alfa). */
    public static int tint(int argb) {
        return tint(argb, green.get());
    }

    public static int tint(int argb, int percent) {
        float f = percent / 100f;
        int r = Math.min(255, Math.round(((argb >> 16) & 0xFF) * f));
        int g = Math.min(255, Math.round(((argb >> 8) & 0xFF) * f));
        int b = Math.min(255, Math.round((argb & 0xFF) * f));
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    public static JsonObject toJson() {
        JsonObject o = new JsonObject();
        for (Setting<?> s : ALL) {
            o.add(s.key, s.toJson());
        }
        return o;
    }

    public static void fromJson(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return;
        }
        JsonObject o = element.getAsJsonObject();
        for (Setting<?> s : ALL) {
            if (o.has(s.key)) {
                s.fromJson(o.get(s.key));
            }
        }
    }
}
