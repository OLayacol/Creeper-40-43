package com.creeperclient.hud;

import com.creeperclient.utilities.Metrics;
import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.Locale;

/** Informacion de rendimiento: tiempo de fotograma y memoria de Java usada. */
public final class PerformanceModule extends TextHudModule {
    public PerformanceModule() {
        super("performance", "Performance", "Tiempo por fotograma y memoria RAM usada por el juego.", true, false, 0.01f, 0.52f);
    }

    @Override
    protected List<String> lines(Minecraft mc, boolean editing) {
        Runtime rt = Runtime.getRuntime();
        double usedMb = (rt.totalMemory() - rt.freeMemory()) / 1048576.0;
        double maxMb = rt.maxMemory() / 1048576.0;
        return List.of(
                String.format(Locale.ROOT, "Frame: %.1f ms", Metrics.frameMs),
                String.format(Locale.ROOT, "RAM: %.0f/%.0f MB", usedMb, maxMb));
    }
}
