package com.creeperclient.hud;

import com.creeperclient.config.Setting;
import com.creeperclient.gui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/** Modulo HUD que muestra una o varias lineas de texto. */
public abstract class TextHudModule extends HudModule {
    protected TextHudModule(String id, String name, String description, boolean isNew, boolean defaultEnabled, float x, float y) {
        super(id, name, description, isNew, defaultEnabled, x, y);
    }

    protected TextHudModule(String id, String name, String description, Category category, boolean isNew, boolean defaultEnabled, float x, float y) {
        super(id, name, description, category, isNew, defaultEnabled, x, y);
    }

    /** Lineas actuales. Con editing=true y sin partida cargada debe devolver un ejemplo. */
    protected abstract List<String> lines(Minecraft mc, boolean editing);

    private List<String> cache = List.of();
    private long cacheNanos;
    private boolean cacheEditing;

    /**
     * render() pide ancho, alto y contenido en el mismo fotograma: se reutiliza el resultado durante 2 ms
     * en vez de recalcular las lineas (listas, formato de texto) tres veces por fotograma y por modulo.
     */
    private List<String> cached(Minecraft mc, boolean editing) {
        long now = System.nanoTime();
        if (now - cacheNanos > 2_000_000L || cacheEditing != editing) {
            cache = lines(mc, editing);
            cacheNanos = now;
            cacheEditing = editing;
        }
        return cache;
    }

    /** Icono pixelado 8x8 en verde delante del texto: se ve bien y solo ocupa 11 px de ancho. */
    public final Setting.Bool showIcon = add(new Setting.Bool("icon", "Show icon", true));

    private static final int ICON_SIZE = 8;
    private static final int ICON_GAP = 3;

    private int iconWidth() {
        return showIcon.get() ? ICON_SIZE + ICON_GAP : 0;
    }

    @Override
    protected int contentWidth(Minecraft mc, boolean editing) {
        int w = 0;
        for (String line : cached(mc, editing)) {
            w = Math.max(w, mc.font.width(line));
        }
        return Math.max(w, 10) + iconWidth();
    }

    @Override
    protected int contentHeight(Minecraft mc, boolean editing) {
        return Math.max(1, cached(mc, editing).size()) * (mc.font.lineHeight + 1) - 1;
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g, Minecraft mc, boolean editing) {
        int textX = iconWidth();
        if (showIcon.get()) {
            Icons.draw(g, id, 0, 0, 1, accentArgb(0xFF));
        }
        int row = 0;
        for (String line : cached(mc, editing)) {
            g.text(mc.font, line, textX, row * (mc.font.lineHeight + 1), tint(color.get()), shadow.get());
            row++;
        }
    }
}
