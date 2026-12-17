package com.creeperclient.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Objects;

/** Ajuste persistente de un modulo. Cada subtipo sabe guardarse y leerse como JSON. */
public abstract class Setting<T> {
    public final String key;
    public final String label;
    protected T value;
    private final T defaultValue;

    protected Setting(String key, String label, T defaultValue) {
        this.key = key;
        this.label = label;
        this.value = defaultValue;
        this.defaultValue = defaultValue;
    }

    public T get() {
        return value;
    }

    public void set(T newValue) {
        T clean = sanitize(newValue);
        if (!Objects.equals(value, clean)) {
            value = clean;
            ConfigManager.markDirty();
        }
    }

    protected T sanitize(T v) {
        return v;
    }

    public void reset() {
        set(defaultValue);
    }

    public abstract JsonElement toJson();

    public abstract void fromJson(JsonElement element);

    /** Interruptor on/off. */
    public static final class Bool extends Setting<Boolean> {
        public Bool(String key, String label, boolean def) {
            super(key, label, def);
        }

        public void toggle() {
            set(!value);
        }

        @Override
        public JsonElement toJson() {
            return new JsonPrimitive(value);
        }

        @Override
        public void fromJson(JsonElement e) {
            if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean()) {
                value = e.getAsBoolean();
            }
        }
    }

    /** Numero entero dentro de un rango, editable con una barra deslizante. */
    public static final class Int extends Setting<Integer> {
        public final int min;
        public final int max;
        public final int step;
        public final String suffix;

        public Int(String key, String label, int def, int min, int max, int step, String suffix) {
            super(key, label, def);
            this.min = min;
            this.max = max;
            this.step = Math.max(1, step);
            this.suffix = suffix;
            this.value = sanitize(def);
        }

        @Override
        protected Integer sanitize(Integer v) {
            int clamped = Math.max(min, Math.min(max, v));
            int snapped = min + Math.round((clamped - min) / (float) step) * step;
            return Math.max(min, Math.min(max, snapped));
        }

        public float fraction() {
            return max == min ? 0f : (value - min) / (float) (max - min);
        }

        public void setFraction(float f) {
            set(Math.round(min + Math.max(0f, Math.min(1f, f)) * (max - min)));
        }

        @Override
        public JsonElement toJson() {
            return new JsonPrimitive(value);
        }

        @Override
        public void fromJson(JsonElement e) {
            if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
                value = sanitize(e.getAsInt());
            }
        }
    }

    /** Color ARGB elegido de una paleta. */
    public static final class Color extends Setting<Integer> {
        public static final int[] PALETTE = {
                0xFFFFFFFF, 0xFF55FF55, 0xFF35D235, 0xFFA6F03A, 0xFFFFFF55,
                0xFFFFAA00, 0xFFFF5555, 0xFFFF55FF, 0xFF55FFFF, 0xFFAAAAAA
        };

        /** Grises oscuros y verdes profundos para fondos de HUD (se dibujan siempre translucidos). */
        public static final int[] DARK_PALETTE = {
                0xFF1B1F1C, 0xFF262626, 0xFF3A3A3A, 0xFF5A5A5A,
                0xFF0F2A17, 0xFF1D4A2B, 0xFF1D2B33
        };

        private final int[] palette;

        public Color(String key, String label, int argb) {
            this(key, label, argb, PALETTE);
        }

        public Color(String key, String label, int argb, int[] palette) {
            super(key, label, argb);
            this.palette = palette;
        }

        /** Colores que ofrece el menu para este ajuste. */
        public int[] palette() {
            return palette;
        }

        @Override
        public JsonElement toJson() {
            return new JsonPrimitive(value);
        }

        @Override
        public void fromJson(JsonElement e) {
            if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
                value = e.getAsInt() | 0xFF000000;
            }
        }
    }

    /** Lista cerrada de opciones; guarda el indice elegido. */
    public static final class Choice extends Setting<Integer> {
        public final String[] options;

        public Choice(String key, String label, int def, String... options) {
            super(key, label, def);
            this.options = options;
        }

        @Override
        protected Integer sanitize(Integer v) {
            return Math.floorMod(v, options.length);
        }

        public String name() {
            return options[value];
        }

        public void cycle() {
            set(value + 1);
        }

        @Override
        public JsonElement toJson() {
            return new JsonPrimitive(value);
        }

        @Override
        public void fromJson(JsonElement e) {
            if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
                value = sanitize(e.getAsInt());
            }
        }
    }
}
