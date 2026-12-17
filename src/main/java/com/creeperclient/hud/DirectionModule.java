package com.creeperclient.hud;

import com.creeperclient.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

import java.util.List;

public final class DirectionModule extends TextHudModule {
    // Con yaw 0 el jugador mira al sur (+Z); el yaw positivo gira hacia el oeste.
    private static final String[] SHORT = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    private static final String[] LONG = {"South", "South-West", "West", "North-West", "North", "North-East", "East", "South-East"};

    private final Setting.Bool full = add(new Setting.Bool("full", "Full names", false));
    private final Setting.Bool degrees = add(new Setting.Bool("degrees", "Show degrees", true));

    public DirectionModule() {
        super("direction", "Direction", "Direccion de la brujula segun hacia donde miras.", false, false, 0.01f, 0.25f);
    }

    @Override
    protected List<String> lines(Minecraft mc, boolean editing) {
        float yaw = mc.player == null ? 0f : Mth.wrapDegrees(mc.player.getYRot());
        int index = Math.floorMod(Math.round(yaw / 45f), 8);
        String name = full.get() ? LONG[index] : SHORT[index];
        if (degrees.get()) {
            float compass = (yaw + 180f) % 360f; // 0 = norte, 90 = este
            if (compass < 0) {
                compass += 360f;
            }
            name = name + " (" + Math.round(compass) + "°)";
        }
        return List.of(name);
    }
}
