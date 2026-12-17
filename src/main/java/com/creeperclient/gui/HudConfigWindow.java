package com.creeperclient.gui;

import com.creeperclient.config.ConfigManager;
import com.creeperclient.hud.HudModule;
import com.creeperclient.modules.Module;
import com.creeperclient.modules.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Ventana "HUD CONFIGURATION": una fila por HUD con interruptor ENABLED, escala, posicion y EDIT ON SCREEN.
 * Se puede arrastrar por la barra de titulo, colapsar con "-", y sus filas entran con animacion escalonada.
 * Mientras esta abierta el HUD real se ve detras y reacciona al instante a cada cambio.
 * Clase normal (no Screen): HudConfigScreen le pasa dibujo y entrada.
 */
public final class HudConfigWindow {
    private static final int ROW_H = 46;
    private static final int TITLE_H = 24;
    private static final float READY = 0.85f;

    private final Ui ui = new Ui();
    private boolean open = true;
    private float progress;
    private int winX = Integer.MIN_VALUE;
    private int winY;
    private int ww;
    private int wh;
    private boolean dragWin;
    private int grabX;
    private int grabY;
    private boolean collapsed;
    private float scrollTarget;
    private float maxScroll;
    private long flashAt;
    private final Map<String, Integer> lastScale = new HashMap<>();
    private Consumer<HudModule> onEdit = h -> {
    };
    private Runnable onBack = () -> {
    };

    public Ui ui() {
        return ui;
    }

    public void setOnEdit(Consumer<HudModule> onEdit) {
        this.onEdit = onEdit;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    public void close() {
        open = false;
        ui.release();
    }

    /** true cuando la animacion de cierre ha terminado y la pantalla puede cerrarse. */
    public boolean finished() {
        return !open && progress <= 0.01f;
    }

    public float progress() {
        return progress;
    }

    private List<HudModule> huds() {
        List<HudModule> list = new ArrayList<>();
        for (Module m : ModuleManager.all()) {
            if (m instanceof HudModule h) {
                list.add(h);
            }
        }
        return list;
    }

    // ---------------------------------------------------------------- dibujo

    public void render(GuiGraphicsExtractor g, Font font, Minecraft mc, int sw, int sh, int mx, int my, int accent) {
        ui.begin(g, font, mx, my);
        progress = ui.anim.from("w.open", 0f, open ? 1f : 0f, 14f);
        float e = Anim.easeOut(progress);
        ui.alpha = progress;

        ww = Math.min(sw - 20, 450);
        wh = Math.min(sh - 20, 300);
        if (winX == Integer.MIN_VALUE) {
            winX = (sw - ww) / 2;
            winY = (sh - wh) / 2;
        }
        winX = Math.max(0, Math.min(sw - ww, winX));
        winY = Math.max(0, Math.min(sh - TITLE_H, winY));
        float col = ui.anim.to("w.col", collapsed ? 1f : 0f, 14f);
        int curH = Math.round(Anim.lerp(wh, TITLE_H + 2, col));
        int x = winX;
        int y = winY + Math.round((1f - e) * 16f);

        float pulse = 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 800.0);
        for (int i = 2; i >= 1; i--) {
            g.outline(x - i, y - i, ww + 2 * i, curH + 2 * i, ui.a(Anim.fade(accent, 0.25f * pulse / i)));
        }
        ui.rrect(x, y, ww, curH, 4, ui.a(0xF2101412));
        g.outline(x, y, ww, curH, ui.a(accent));

        drawTitle(x, y, accent);
        if (col < 0.98f) {
            ui.clip(x, y + TITLE_H, ww, Math.max(0, curH - TITLE_H), () -> {
                drawContent(mc, sw, sh, x, y, accent, 1f - col);
            });
        }
    }

    private void drawTitle(int x, int y, int accent) {
        ui.rrect(x + 1, y + 1, ww - 2, TITLE_H - 2, 3, ui.a(0xFF161C18));
        ui.text("CREEPER CLIENT - HUD CONFIGURATION", x + 10, y + 8, Ui.TEXT);
        long since = System.currentTimeMillis() - flashAt;
        if (flashAt != 0 && since < 1600) {
            float k = since < 1200 ? 1f : 1f - (since - 1200) / 400f;
            ui.textR("SAVED", x + ww - 62, y + 8, Anim.fade(accent, k));
        }
        ui.button("w.min", x + ww - 40, y + 5, 16, 14, collapsed ? "+" : "-", Ui.DARK2, Ui.TEXT, true, () -> collapsed = !collapsed);
        ui.button("w.close", x + ww - 22, y + 5, 16, 14, "x", Ui.RED, Ui.TEXT, true, this::close);
    }

    private void drawContent(Minecraft mc, int sw, int sh, int x, int y, int accent, float visible) {
        float oldAlpha = ui.alpha;
        ui.alpha = oldAlpha * visible;
        ui.text("ACTIVE HUD MODULES & SCALE SETTINGS", x + 10, y + TITLE_H + 6, Ui.TEXT_DIM);

        int listY = y + TITLE_H + 20;
        int footH = 46;
        int listH = wh - TITLE_H - 20 - footH;
        List<HudModule> huds = huds();
        maxScroll = Math.max(0, huds.size() * ROW_H - listH);
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
        float scroll = ui.anim.to("w.scroll", scrollTarget, 16f);
        int rowW = ww - 16 - (maxScroll > 0 ? 6 : 0);
        final int fListY = listY;

        ui.clip(x + 4, listY, ww - 8, listH, () -> {
            for (int i = 0; i < huds.size(); i++) {
                int ry = fListY + i * ROW_H - Math.round(scroll);
                if (ry + ROW_H < fListY || ry > fListY + listH) {
                    continue;
                }
                drawRow(huds.get(i), i, mc, sw, sh, x + 8, ry, rowW, accent);
            }
        });
        if (maxScroll > 0) {
            int thumbH = Math.max(16, (int) (listH * (listH / (listH + maxScroll))));
            int thumbY = listY + (int) ((listH - thumbH) * (scroll / maxScroll));
            ui.g.fill(x + ww - 9, listY, x + ww - 7, listY + listH, ui.a(0xFF1B211C));
            ui.rrect(x + ww - 9, thumbY, 2, thumbH, 1, ui.a(accent));
        }

        int fy = y + wh - footH + 6;
        int half = (ww - 30) / 2;
        ui.button("w.apply", x + 10, fy, half, 18, "APPLY CHANGES", accent, 0xFF06120A, true, () -> {
            ConfigManager.save();
            flashAt = System.currentTimeMillis();
            System.out.println("[CreeperClient] HUD configuration applied and saved");
        });
        ui.button("w.back", x + 20 + half, fy, half, 18, "BACK TO GAME", Ui.DARK2, Ui.TEXT, true, () -> {
            ConfigManager.save();
            onBack.run();
            close();
        });
        ui.textC(ui.trim("Drag this window by its title  |  Scroll or use sliders to resize  |  EDIT ON SCREEN to move", ww - 20),
                x + ww / 2, fy + 24, Ui.TEXT_DIM);
        ui.alpha = oldAlpha;
    }

    private void drawRow(HudModule h, int index, Minecraft mc, int sw, int sh, int rx, int ry, int rw, int accent) {
        float oldAlpha = ui.alpha;
        float ent = Anim.clamp01((progress - 0.1f - index * 0.07f) / 0.4f);
        boolean on = h.enabled();
        ui.alpha = oldAlpha * ent * (on ? 1f : 0.72f);
        int off = Math.round((1f - Anim.easeOut(ent)) * 18f);
        int x = rx + off;
        int rh = ROW_H - 4;

        boolean over = ui.hover(rx, ry, rw, rh);
        float t = ui.anim.to("w.row." + h.id, over ? 1f : 0f, 16f);
        ui.rrect(x, ry, rw, rh, 3, ui.a(Anim.lerpColor(0xC0171C19, 0xE0232D26, t)));
        if (t > 0.02f) {
            ui.g.outline(x, ry, rw, rh, ui.a(Anim.fade(accent, 0.55f * t)));
        }
        float live = ui.anim.to("w.on." + h.id, on ? 1f : 0f, 14f);
        ui.g.fill(x, ry + 3, x + 2, ry + rh - 3, ui.a(Anim.lerpColor(Ui.RED, accent, live)));

        // columna izquierda: nombre + interruptor
        ui.text(ui.trim(h.name, 110), x + 10, ry + 6, Ui.TEXT);
        ui.switchPill("w.en." + h.id, x + 10, ry + 21, 76, 14, on, accent, on ? "ENABLED" : "DISABLED", true, h::toggle);

        // columna central: escala
        int sx = x + 100;
        boolean wide = rw >= 360;
        int rightBlock = wide ? 176 : 92;
        int trackW = Math.max(40, Math.min(130, rw - 100 - rightBlock - 22));
        String value = String.format(Locale.ROOT, "%.1fx", h.scale.get() / 100f);
        ui.text("Size " + value, sx, ry + 6, Ui.TEXT);
        ui.slider("w.sc." + h.id, h.scale, sx, ry + 18, trackW, accent);
        int nowScale = h.scale.get();
        Integer prev = lastScale.put(h.id, nowScale);
        if (prev != null && prev.intValue() != nowScale) {
            float[] b = h.bounds(mc, false);
            h.moveTo(mc, b[0], b[1]); // mantiene el HUD dentro de la pantalla al crecer
        }

        // columna derecha: posicion + EDIT ON SCREEN
        int bx = x + rw - 8 - 84;
        if (wide) {
            int cx = x + rw - 8 - rightBlock;
            ui.text("Position:", cx, ry + 6, Ui.TEXT_DIM);
            ui.text("X: " + Math.round(h.x * sw) + ", Y: " + Math.round(h.y * sh), cx, ry + 25, Ui.TEXT);
        }
        ui.button("w.edit." + h.id, bx, ry + 21, 84, 14, "EDIT ON SCREEN", Ui.DARK2, Ui.TEXT, on, () -> {
            ConfigManager.save();
            onEdit.accept(h);
        });
        ui.alpha = oldAlpha;
    }

    // ---------------------------------------------------------------- entrada

    public boolean click(double x, double y, int button) {
        if (!open || progress < READY) {
            return true;
        }
        if (ui.click(x, y, button)) {
            return true;
        }
        boolean inTitle = x >= winX && x < winX + ww && y >= winY && y < winY + TITLE_H;
        if (inTitle && button == 0) {
            dragWin = true;
            grabX = (int) x - winX;
            grabY = (int) y - winY;
            return true;
        }
        return false;
    }

    public boolean drag(double x, double y) {
        if (ui.dragging()) {
            return ui.drag(x);
        }
        if (dragWin) {
            winX = (int) x - grabX;
            winY = (int) y - grabY;
            return true;
        }
        return false;
    }

    public boolean release() {
        boolean was = ui.release() || dragWin;
        dragWin = false;
        if (was) {
            ConfigManager.save();
        }
        return was;
    }

    public boolean scroll(double x, double y, double dy) {
        if (ui.scroll(x, y, dy)) {
            return true;
        }
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget - (float) dy * ROW_H));
        return true;
    }
}
