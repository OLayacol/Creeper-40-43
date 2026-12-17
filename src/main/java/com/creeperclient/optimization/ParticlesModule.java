package com.creeperclient.optimization;

import com.creeperclient.config.Setting;
import com.creeperclient.modules.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ParticleStatus;

/** Control de particulas usando la opcion nativa del juego (ALL / DECREASED / MINIMAL). */
public final class ParticlesModule extends Module {
    private static final ParticleStatus[] LEVELS = {ParticleStatus.ALL, ParticleStatus.DECREASED, ParticleStatus.MINIMAL};

    private final Setting.Choice level = add(new Setting.Choice("level", "Particles", 2, "All", "Decreased", "Minimal"));

    private ParticleStatus saved;

    public ParticlesModule() {
        super("particles", "Particles", "Reduce las particulas con la opcion nativa del juego; se restaura al desactivar.", Category.MECHANIC, true, false);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (!enabled() || mc.options == null) {
            return;
        }
        if (saved == null) {
            saved = mc.options.particles().get();
        }
        ParticleStatus wanted = LEVELS[level.get()];
        if (mc.options.particles().get() != wanted) {
            mc.options.particles().set(wanted);
        }
    }

    @Override
    public String liveStatus() {
        if (!enabled()) {
            return "OFF";
        }
        Minecraft mc = Minecraft.getInstance();
        boolean ok = mc.options != null && mc.options.particles().get() == LEVELS[level.get()];
        return (ok ? "ACTIVE - particles: " : "APPLYING - particles: ") + level.name();
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (saved != null && mc.options != null) {
            mc.options.particles().set(saved);
        }
        saved = null;
    }
}
