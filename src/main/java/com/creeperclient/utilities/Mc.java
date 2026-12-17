package com.creeperclient.utilities;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Acceso centralizado a las partes de Minecraft que cambian entre versiones. */
public final class Mc {
    private Mc() {
    }

    public static Minecraft get() {
        return Minecraft.getInstance();
    }

    public static Screen screen() {
        return get().gui.screen();
    }

    public static void setScreen(Screen screen) {
        get().gui.setScreen(screen);
    }

    public static long nowMs() {
        return System.nanoTime() / 1_000_000L;
    }

    private static boolean hideGuiResolved;
    private static java.lang.reflect.Field hideGuiField;
    private static java.lang.reflect.Method hideGuiMethod;

    /** F1 (ocultar interfaz). Resuelto por reflexion una sola vez: sirve si en 26.3 es campo o metodo. */
    public static boolean hideGui() {
        Object options = get().options;
        if (options == null) {
            return false;
        }
        try {
            if (!hideGuiResolved) {
                hideGuiResolved = true;
                try {
                    hideGuiField = options.getClass().getDeclaredField("hideGui");
                    hideGuiField.setAccessible(true);
                } catch (ReflectiveOperationException e) {
                    hideGuiField = null;
                    hideGuiMethod = options.getClass().getMethod("hideGui");
                }
            }
            if (hideGuiField != null) {
                return hideGuiField.getBoolean(options);
            }
            if (hideGuiMethod != null) {
                Object v = hideGuiMethod.invoke(options);
                if (v != null && !(v instanceof Boolean)) {
                    v = v.getClass().getMethod("get").invoke(v);
                }
                return Boolean.TRUE.equals(v);
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // si no se puede leer, se asume que la interfaz NO esta oculta
        }
        return false;
    }
}
