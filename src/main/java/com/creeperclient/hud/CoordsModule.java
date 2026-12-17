package com.creeperclient.hud;

import com.creeperclient.config.Setting;
import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.Locale;

public final class CoordsModule extends TextHudModule {
    private final Setting.Int decimals = add(new Setting.Int("decimals", "Decimals", 0, 0, 3, 1, ""));
    private final Setting.Choice layout = add(new Setting.Choice("layout", "Layout", 0, "Vertical", "Horizontal"));

    public CoordsModule() {
        super("coords", "Coordinates", "Coordenadas X, Y y Z del jugador.", false, true, 0.01f, 0.12f);
    }

    @Override
    protected List<String> lines(Minecraft mc, boolean editing) {
        double px = 0;
        double py = 64;
        double pz = 0;
        if (mc.player != null) {
            px = mc.player.getX();
            py = mc.player.getY();
            pz = mc.player.getZ();
        }
        String fmt = "%." + decimals.get() + "f";
        String sx = String.format(Locale.ROOT, fmt, px);
        String sy = String.format(Locale.ROOT, fmt, py);
        String sz = String.format(Locale.ROOT, fmt, pz);
        if (layout.get() == 1) {
            return List.of("XYZ: " + sx + " / " + sy + " / " + sz);
        }
        return List.of("X: " + sx, "Y: " + sy, "Z: " + sz);
    }
}
