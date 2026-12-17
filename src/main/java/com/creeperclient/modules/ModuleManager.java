package com.creeperclient.modules;

import com.creeperclient.combat.ZoomModule;
import com.creeperclient.hud.ActiveModulesModule;
import com.creeperclient.hud.ArmorModule;
import com.creeperclient.hud.ClockModule;
import com.creeperclient.hud.CoordsModule;
import com.creeperclient.hud.CpsModule;
import com.creeperclient.hud.DirectionModule;
import com.creeperclient.hud.EffectsModule;
import com.creeperclient.hud.FpsModule;
import com.creeperclient.hud.KeystrokesModule;
import com.creeperclient.hud.PerformanceModule;
import com.creeperclient.hud.PingModule;
import com.creeperclient.hud.ServerInfoModule;
import com.creeperclient.movement.ToggleSneakModule;
import com.creeperclient.movement.ToggleSprintModule;
import com.creeperclient.optimization.FullBrightModule;
import com.creeperclient.optimization.ParticlesModule;
import com.creeperclient.optimization.RenderTweaksModule;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> ALL = new ArrayList<>();

    private ModuleManager() {
    }

    public static void init() {
        ALL.clear();
        // HUD
        ALL.add(new FpsModule());
        ALL.add(new CpsModule());
        ALL.add(new CoordsModule());
        ALL.add(new DirectionModule());
        ALL.add(new PingModule());
        ALL.add(new ClockModule());
        ALL.add(new EffectsModule());
        ALL.add(new KeystrokesModule());
        ALL.add(new ArmorModule());
        ALL.add(new PerformanceModule());
        ALL.add(new ActiveModulesModule());
        // SERVER
        ALL.add(new ServerInfoModule());
        ALL.add(new UnavailableModule("bedwars", "Bedwars",
                "No disponible: detectar la partida y sus estadisticas requiere datos fiables del servidor que aun no se leen.", Module.Category.SERVER));
        ALL.add(new UnavailableModule("skyblock", "Skyblock",
                "No disponible: requiere leer datos del servidor (scoreboard/tab) que aun no estan implementados.", Module.Category.SERVER));
        // MECHANIC
        ALL.add(new ToggleSprintModule());
        ALL.add(new ToggleSneakModule());
        ALL.add(new ZoomModule());
        ALL.add(new FullBrightModule());
        ALL.add(new ParticlesModule());
        ALL.add(new RenderTweaksModule());
        ALL.add(new UnavailableModule("replay", "Replay",
                "No disponible: grabar y reproducir el mundo exige capturar el flujo de paquetes; aun no se ha empezado.", Module.Category.MECHANIC));
        ALL.add(new UnavailableModule("rewind", "Rewind",
                "No disponible: depende de Replay, que todavia no existe.", Module.Category.MECHANIC));
    }

    public static List<Module> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static <T extends Module> T get(Class<T> type) {
        for (Module m : ALL) {
            if (type.isInstance(m)) {
                return type.cast(m);
            }
        }
        return null;
    }

    public static void tick(Minecraft mc) {
        for (Module m : ALL) {
            m.onTick(mc);
        }
    }

    /** Al cerrar el juego: cada modulo restaura las opciones de Minecraft que haya tocado. */
    public static void shutdown() {
        for (Module m : ALL) {
            if (m.enabled()) {
                m.setEnabledSilently(false);
            }
        }
    }
}
