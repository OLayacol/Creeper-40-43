package com.creeperclient.rendering;

/**
 * Ciclo del Creeper de cada esquina: se hincha y parpadea en blanco (mecha), explota en particulas
 * y reaparece. Solo matematicas (sin Minecraft): se calcula a partir del tiempo transcurrido desde que se
 * abrio el menu. Las cuatro esquinas van desfasadas para que explote una cada pocos segundos.
 */
public final class HeadAnimation {
    public static final long PERIOD_MS = 9000L;
    public static final long FIRST_MS = 1500L;
    public static final long FUSE_MS = 600L;
    public static final long BOOM_MS = 450L;
    public static final long RESPAWN_MS = 300L;

    /** size: factor de tamano; flash: 0..1 de blanco; boom: 0..1 durante la explosion o -1; visible: se dibuja la cabeza. */
    public record State(float size, float flash, float boom, boolean visible) {
    }

    public static final State IDLE = new State(1f, 0f, -1f, true);

    private HeadAnimation() {
    }

    public static State at(long elapsedMs, int corner) {
        long t = elapsedMs - FIRST_MS - corner * (PERIOD_MS / 4);
        if (t < 0) {
            return IDLE;
        }
        t %= PERIOD_MS;
        if (t < FUSE_MS) {
            float p = t / (float) FUSE_MS;
            boolean blink = (t / 90L) % 2L == 1L;
            return new State(1f + 0.35f * p, blink ? 0.35f + 0.5f * p : 0f, -1f, true);
        }
        t -= FUSE_MS;
        if (t < BOOM_MS) {
            return new State(0f, 0f, t / (float) BOOM_MS, false);
        }
        t -= BOOM_MS;
        if (t < RESPAWN_MS) {
            float p = t / (float) RESPAWN_MS;
            return new State(p * p * (3f - 2f * p), 0f, -1f, true);
        }
        return IDLE;
    }
}
