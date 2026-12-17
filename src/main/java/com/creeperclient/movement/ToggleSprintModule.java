package com.creeperclient.movement;

import com.creeperclient.config.Setting;
import com.creeperclient.modules.Module;
import net.minecraft.client.Minecraft;

/**
 * Modo "Toggle": usa la opcion nativa de Minecraft "Sprint: Toggle" (sin interferir con otros mods).
 * Modo "Always": mantiene el sprint pulsado mientras avanzas.
 */
public final class ToggleSprintModule extends Module {
    private final Setting.Choice behavior = add(new Setting.Choice("behavior", "Behavior", 0, "Toggle key", "Always sprint"));

    private Boolean savedToggle;
    /** true mientras este modulo mantiene pulsada la tecla de sprint (para soltarla al parar o al desactivar). */
    private boolean forcing;

    public ToggleSprintModule() {
        super("togglesprint", "Toggle Sprint", "Activa el sprint con un toque o lo mantiene automaticamente al avanzar.", Category.MECHANIC, false, false);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (!enabled() || mc.player == null) {
            return;
        }
        var options = mc.options;
        if (behavior.get() == 0) {
            releaseForced(mc);
            if (savedToggle == null) {
                savedToggle = options.toggleSprint().get();
            }
            if (!options.toggleSprint().get()) {
                options.toggleSprint().set(true);
            }
        } else {
            restore(mc);
            if (options.keyUp.isDown() && !options.keyShift.isDown()) {
                options.keySprint.setDown(true);
                forcing = true;
            } else {
                releaseForced(mc);
            }
        }
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        restore(mc);
        releaseForced(mc);
    }

    @Override
    public String liveStatus() {
        if (!enabled()) {
            return "OFF";
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return "ARMED - waiting for a world";
        }
        if (behavior.get() == 0) {
            return "ACTIVE - sprint key toggles (game option " + (mc.options != null && mc.options.toggleSprint().get() ? "ON" : "OFF") + ")";
        }
        return forcing ? "ACTIVE - auto-sprinting" : "ACTIVE - sprints when you move forward";
    }

    private void releaseForced(Minecraft mc) {
        if (forcing && mc.options != null) {
            mc.options.keySprint.setDown(false);
        }
        forcing = false;
    }

    private void restore(Minecraft mc) {
        if (savedToggle != null && mc.options != null) {
            mc.options.toggleSprint().set(savedToggle);
        }
        savedToggle = null;
    }
}
