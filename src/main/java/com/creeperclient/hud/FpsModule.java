package com.creeperclient.hud;

import com.creeperclient.config.Setting;
import com.creeperclient.utilities.Metrics;
import net.minecraft.client.Minecraft;

import java.util.List;

public final class FpsModule extends TextHudModule {
    private final Setting.Bool label = add(new Setting.Bool("label", "Show 'FPS' text", true));

    public FpsModule() {
        super("fps", "FPS", "Fotogramas por segundo reales, medidos por el cliente.", false, true, 0.01f, 0.02f);
    }

    @Override
    protected List<String> lines(Minecraft mc, boolean editing) {
        return List.of(label.get() ? Metrics.fps + " FPS" : String.valueOf(Metrics.fps));
    }
}
