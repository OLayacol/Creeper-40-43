package com.creeperclient.optimization;

import com.creeperclient.config.Setting;
import com.creeperclient.modules.Module;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * Ajustes de renderizado mediante opciones nativas (distancia de renderizado y de entidades).
 * Con Sodium instalado funciona igual: Sodium lee la misma opcion de distancia de renderizado.
 * No promete mas FPS: solo aplica los valores que elijas y restaura los originales al desactivar.
 */
public final class RenderTweaksModule extends Module {
    private final Setting.Int renderDistance = add(new Setting.Int("renderdistance", "Render distance", 8, 2, 32, 1, " chunks"));
    private final Setting.Int entityDistance = add(new Setting.Int("entitydistance", "Entity distance", 100, 50, 500, 25, "%"));

    private Integer savedRender;
    private Double savedEntity;

    public RenderTweaksModule() {
        super("rendertweaks", "Render Tweaks", "Distancia de renderizado y de entidades con las opciones nativas del juego.", Category.MECHANIC, true, false);
    }

    public static boolean sodiumPresent() {
        return FabricLoader.getInstance().isModLoaded("sodium");
    }

    @Override
    public void onTick(Minecraft mc) {
        if (!enabled() || mc.options == null) {
            return;
        }
        if (savedRender == null) {
            savedRender = mc.options.renderDistance().get();
            savedEntity = mc.options.entityDistanceScaling().get();
        }
        if (mc.options.renderDistance().get() != renderDistance.get()) {
            mc.options.renderDistance().set(renderDistance.get());
        }
        double scaling = entityDistance.get() / 100.0;
        if (Math.abs(mc.options.entityDistanceScaling().get() - scaling) > 0.001) {
            mc.options.entityDistanceScaling().set(scaling);
        }
    }

    @Override
    public String liveStatus() {
        if (!enabled()) {
            return "OFF";
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null) {
            return "ARMED";
        }
        return "ACTIVE - render distance " + mc.options.renderDistance().get() + " chunks";
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options != null && savedRender != null) {
            mc.options.renderDistance().set(savedRender);
            mc.options.entityDistanceScaling().set(savedEntity);
        }
        savedRender = null;
        savedEntity = null;
    }
}
