package com.creeperclient.movement;

import com.creeperclient.modules.Module;
import net.minecraft.client.Minecraft;

/** Mantiene el estado de agacharse usando la opcion nativa de Minecraft "Crouch: Toggle". */
public final class ToggleSneakModule extends Module {
    private Boolean savedToggle;

    public ToggleSneakModule() {
        super("togglesneak", "Toggle Sneak", "Pulsa una vez para agacharte y otra para levantarte.", Category.MECHANIC, false, false);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (!enabled() || mc.options == null) {
            return;
        }
        if (savedToggle == null) {
            savedToggle = mc.options.toggleCrouch().get();
        }
        if (!mc.options.toggleCrouch().get()) {
            mc.options.toggleCrouch().set(true);
        }
    }

    @Override
    public String liveStatus() {
        if (!enabled()) {
            return "OFF";
        }
        Minecraft mc = Minecraft.getInstance();
        return "ACTIVE - crouch toggle (game option " + (mc.options != null && mc.options.toggleCrouch().get() ? "ON" : "OFF") + ")";
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (savedToggle != null && mc.options != null) {
            mc.options.toggleCrouch().set(savedToggle);
        }
        savedToggle = null;
    }
}
