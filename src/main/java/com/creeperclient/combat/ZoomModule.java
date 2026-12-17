package com.creeperclient.combat;

import com.creeperclient.CreeperClient;
import com.creeperclient.config.Setting;
import com.creeperclient.modules.Module;
import com.creeperclient.modules.ModuleManager;
import com.creeperclient.utilities.Mc;
import net.minecraft.client.Minecraft;

/** Zoom real: reduce el campo de vision de la camara mediante un mixin en Camera#calculateFov (solo en el cliente). */
public final class ZoomModule extends Module {
    private final Setting.Int level = add(new Setting.Int("level", "Zoom level", 4, 2, 10, 1, "x"));
    private final Setting.Bool smooth = add(new Setting.Bool("smooth", "Smooth transition", true));
    private final Setting.Choice mode = add(new Setting.Choice("mode", "Key mode", 0, "Hold", "Toggle"));

    private boolean zooming;
    private float current = 1f;
    private long lastNanos = System.nanoTime();

    public ZoomModule() {
        super("zoom", "Zoom", "Acercamiento de camara con tecla configurable (Opciones > Controles).", Category.MECHANIC, false, true);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (!enabled()) {
            zooming = false;
            while (CreeperClient.keyZoom.consumeClick()) {
                // vaciar pulsaciones pendientes
            }
            return;
        }
        boolean free = Mc.screen() == null;
        if (mode.get() == 0) {
            zooming = free && CreeperClient.keyZoom.isDown();
        } else {
            while (CreeperClient.keyZoom.consumeClick()) {
                if (free) {
                    zooming = !zooming;
                }
            }
            if (!free) {
                zooming = false;
            }
        }
    }

    public boolean isZooming() {
        return zooming;
    }

    @Override
    public String liveStatus() {
        if (!enabled()) {
            return "OFF";
        }
        return zooming ? "ZOOMING x" + level.get() : "READY - hold " + (mode.get() == 0 ? "" : "(toggle) ") + "C to zoom x" + level.get();
    }

    /** Llamado desde CameraFovMixin con el FOV que calcula Camera#calculateFov. */
    public static float applyFov(float fov) {
        ZoomModule z = ModuleManager.get(ZoomModule.class);
        if (z == null || !z.enabled()) {
            return fov;
        }
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - z.lastNanos) / 1_000_000_000f);
        z.lastNanos = now;
        float target = z.zooming ? z.level.get() : 1f;
        if (z.smooth.get()) {
            z.current += (target - z.current) * Math.min(1f, dt * 14f);
            if (Math.abs(target - z.current) < 0.005f) {
                z.current = target;
            }
        } else {
            z.current = target;
        }
        return z.current <= 1.001f ? fov : fov / z.current;
    }
}
