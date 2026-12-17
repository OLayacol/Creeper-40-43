package com.creeperclient.hud;

import com.creeperclient.config.Setting;
import com.creeperclient.utilities.Metrics;
import net.minecraft.client.Minecraft;

import java.util.List;

public final class CpsModule extends TextHudModule {
    private final Setting.Bool showRight = add(new Setting.Bool("right", "Show right click", true));

    public CpsModule() {
        super("cps", "CPS", "Clics por segundo (ataque y uso), muestreados en cada fotograma.", false, true, 0.01f, 0.07f);
    }

    @Override
    protected List<String> lines(Minecraft mc, boolean editing) {
        String text = showRight.get()
                ? Metrics.cpsLeft() + " | " + Metrics.cpsRight() + " CPS"
                : Metrics.cpsLeft() + " CPS";
        return List.of(text);
    }
}
