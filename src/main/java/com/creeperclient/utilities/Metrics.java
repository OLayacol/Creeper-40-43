package com.creeperclient.utilities;

import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;

/**
 * Metricas medidas por el propio cliente: FPS reales (fotogramas dibujados por segundo) y clics por segundo.
 * Los clics se detectan por muestreo en cada fotograma del estado de las teclas de ataque y uso.
 */
public final class Metrics {
    public static int fps;
    public static float frameMs;

    private static long windowStart = System.nanoTime();
    private static int frames;
    private static boolean lastLeft;
    private static boolean lastRight;
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();

    private Metrics() {
    }

    public static void onFrame(Minecraft mc) {
        long now = System.nanoTime();
        frames++;
        if (now - windowStart >= 1_000_000_000L) {
            fps = frames;
            frameMs = (now - windowStart) / 1_000_000f / frames;
            frames = 0;
            windowStart = now;
        }
        boolean left = mc.options.keyAttack.isDown();
        boolean right = mc.options.keyUse.isDown();
        if (left && !lastLeft) {
            LEFT.addLast(now);
        }
        if (right && !lastRight) {
            RIGHT.addLast(now);
        }
        lastLeft = left;
        lastRight = right;
    }

    public static int cpsLeft() {
        return count(LEFT);
    }

    public static int cpsRight() {
        return count(RIGHT);
    }

    private static int count(ArrayDeque<Long> clicks) {
        long cutoff = System.nanoTime() - 1_000_000_000L;
        while (!clicks.isEmpty() && clicks.peekFirst() < cutoff) {
            clicks.removeFirst();
        }
        return clicks.size();
    }
}
