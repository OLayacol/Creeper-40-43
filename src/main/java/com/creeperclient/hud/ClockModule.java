package com.creeperclient.hud;

import com.creeperclient.config.Setting;
import net.minecraft.client.Minecraft;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class ClockModule extends TextHudModule {
    private final Setting.Bool hour24 = add(new Setting.Bool("hour24", "24 hour format", true));
    private final Setting.Bool seconds = add(new Setting.Bool("seconds", "Show seconds", false));

    public ClockModule() {
        super("clock", "Clock", "Reloj con la hora de tu sistema.", false, false, 0.01f, 0.35f);
    }

    @Override
    protected List<String> lines(Minecraft mc, boolean editing) {
        String pattern;
        if (hour24.get()) {
            pattern = seconds.get() ? "HH:mm:ss" : "HH:mm";
        } else {
            pattern = seconds.get() ? "hh:mm:ss a" : "hh:mm a";
        }
        return List.of(LocalTime.now().format(DateTimeFormatter.ofPattern(pattern)));
    }
}
