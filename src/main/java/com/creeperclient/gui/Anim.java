package com.creeperclient.gui;

import com.creeperclient.config.VisualSettings;

import java.util.HashMap;
import java.util.Map;

/**
 * Animaciones suaves por clave. Cada valor se acerca a su objetivo con suavizado exponencial (independiente de los
 * FPS). Con "Animations" desactivado en APPEARANCE, todos los valores saltan directamente al objetivo.
 * No usa clases de Minecraft, asi que se puede probar sin el juego.
 */
public final class Anim {
    private final Map<String, Float> values = new HashMap<>();
    private float dt = 0.016f;
    private long last = System.nanoTime();
    private boolean enabled = true;
    private boolean manual;

    /** Llamar una vez por fotograma: mide el tiempo transcurrido. */
    public void frame() {
        if (manual) {
            return;
        }
        long now = System.nanoTime();
        dt = Math.max(0.0005f, Math.min(0.05f, (now - last) / 1_000_000_000f));
        last = now;
        enabled = VisualSettings.animations.get();
    }

    /** Reloj manual (solo pruebas): cada fotograma avanza exactamente "seconds". */
    public void manualClock(float seconds, boolean animationsOn) {
        manual = true;
        dt = seconds;
        enabled = animationsOn;
    }

    public float dt() {
        return dt;
    }

    public boolean enabled() {
        return enabled;
    }

    /** Valor animado hacia target; la primera vez empieza ya en target. speed ~ 8 (lento) .. 24 (rapido). */
    public float to(String key, float target, float speed) {
        Float cur = values.get(key);
        if (cur == null || !enabled) {
            values.put(key, target);
            return target;
        }
        float next = cur + (target - cur) * (1f - (float) Math.exp(-speed * dt));
        if (Math.abs(target - next) < 0.002f) {
            next = target;
        }
        values.put(key, next);
        return next;
    }

    /** Como to(), pero la primera vez empieza en initial (para animaciones de entrada). */
    public float from(String key, float initial, float target, float speed) {
        if (!values.containsKey(key)) {
            values.put(key, enabled ? initial : target);
        }
        return to(key, target, speed);
    }

    public void set(String key, float value) {
        values.put(key, value);
    }

    public float value(String key) {
        Float v = values.get(key);
        return v == null ? 0f : v;
    }

    public void forget(String prefix) {
        values.keySet().removeIf(k -> k.startsWith(prefix));
    }

    // ---------------------------------------------------------------- utilidades de curvas y color

    public static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    public static float easeOut(float t) {
        float k = 1f - clamp01(t);
        return 1f - k * k * k;
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static int fade(int argb, float f) {
        int a = (int) (((argb >>> 24) & 0xFF) * clamp01(f));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    public static int lerpColor(int a, int b, float t) {
        t = clamp01(t);
        int aa = (int) (((a >>> 24) & 0xFF) * (1f - t) + ((b >>> 24) & 0xFF) * t);
        int r = (int) (((a >> 16) & 0xFF) * (1f - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) (((a >> 8) & 0xFF) * (1f - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1f - t) + (b & 0xFF) * t);
        return (aa << 24) | (r << 16) | (g << 8) | bl;
    }

    public static int brighten(int argb, int amount) {
        int r = Math.min(255, ((argb >> 16) & 0xFF) + amount);
        int g = Math.min(255, ((argb >> 8) & 0xFF) + amount);
        int b = Math.min(255, (argb & 0xFF) + amount);
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }
}
