package com.creeperclient.hud;

import com.creeperclient.modules.Module;
import com.creeperclient.modules.ModuleManager;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/** Indicador visual en pantalla de los modulos que estan realmente activados (como la lista de los clientes PvP). */
public final class ActiveModulesModule extends TextHudModule {
    public ActiveModulesModule() {
        super("activemodules", "Active Modules", "Lista en pantalla de los modulos activados ahora mismo.", true, false, 0.82f, 0.35f);
    }

    @Override
    protected List<String> lines(Minecraft mc, boolean editing) {
        List<String> out = new ArrayList<>();
        for (Module m : ModuleManager.all()) {
            if (m != this && m.enabled() && m.unavailableReason() == null) {
                out.add(m.name);
            }
        }
        if (out.isEmpty()) {
            out.add(editing ? "FPS" : "No active modules");
        }
        return out;
    }
}
