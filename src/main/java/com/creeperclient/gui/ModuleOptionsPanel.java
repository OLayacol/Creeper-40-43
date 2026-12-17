package com.creeperclient.gui;

import com.creeperclient.config.ConfigManager;
import com.creeperclient.config.Setting;
import com.creeperclient.hud.HudModule;
import com.creeperclient.modules.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;
import java.util.function.Consumer;

/**
 * Ventana flotante de OPTIONS de un modulo (estilo Lunar): se abre con deslizamiento y fundido, tiene un interruptor
 * ENABLED/DISABLED con perilla animada, una linea de estado REAL del efecto, una vista previa en vivo (para los HUD)
 * y los ajustes con controles animados. Todo cambia el valor real al instante.
 * Es una clase normal (no una Screen): la pantalla del menu le pasa dibujo y entrada.
 */
public final class ModuleOptionsPanel {
    private static final int ROW_H = 26;
    /** Hasta que la animacion de apertura no pasa de este punto, los clics se ignoran (evita pulsar sin querer). */
    private static final float READY = 0.85f;

    private final Ui ui = new Ui();
    private Module module;
    private boolean open;
    private float progress;
    private float scrollTarget;
    private float maxScroll;
    private int px;
    private int py;
    private int pw;
    private int ph;
    private Consumer<HudModule> onMove = h -> {
    };

    public Ui ui() {
        return ui;
    }

    public void setOnMove(Consumer<HudModule> onMove) {
        this.onMove = onMove;
    }

    public Module module() {
        return module;
    }

    /** true mientras se ve (incluida la animacion de cierre). */
    public boolean visible() {
        return module != null;
    }

    public boolean isOpen() {
        return open;
    }

    public float progress() {
        return progress;
    }

    public void open(Module m) {
        module = m;
        open = true;
        scrollTarget = 0;
        ui.anim.forget("p.");
        ui.anim.set("p.open", 0f);
        progress = 0f;
    }

    public void close() {
        open = false;
        ui.release();
    }

    // ---------------------------------------------------------------- dibujo

    public void render(GuiGraphicsExtractor g, Font font, Minecraft mc, int sw, int sh, int mx, int my, int accent) {
        if (module == null) {
            return;
        }
        ui.begin(g, font, mx, my);
        progress = ui.anim.to("p.open", open ? 1f : 0f, 14f);
        if (!open && progress <= 0.01f) {
            module = null;
            return;
        }
        float e = Anim.easeOut(progress);
        ui.alpha = progress;

        g.fill(0, 0, sw, sh, Anim.fade(0xB0000000, progress));

        pw = Math.min(sw - 20, 420);
        ph = Math.min(sh - 20, 282);
        px = (sw - pw) / 2;
        py = (sh - ph) / 2 + Math.round((1f - e) * 18f);

        // marco con halo que respira
        float pulse = 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 700.0);
        for (int i = 3; i >= 1; i--) {
            g.outline(px - i, py - i, pw + 2 * i, ph + 2 * i, ui.a(Anim.fade(accent, 0.28f * pulse / i)));
        }
        ui.rrect(px, py, pw, ph, 4, ui.a(0xF2101412));
        g.outline(px, py, pw, ph, ui.a(accent));

        drawHeader(accent);
        drawBody(mc, accent);
        drawFooter(accent);
    }

    private void drawHeader(int accent) {
        Module m = module;
        boolean on = m.enabled();
        Icons.draw(ui.g, m.id, px + 10, py + 9, 2, ui.a(on ? accent : Ui.TEXT_DIM));
        ui.text(m.name, px + 32, py + 8, Ui.TEXT);
        ui.text(ui.trim(m.description, pw - 32 - 130 - 30), px + 32, py + 20, Ui.TEXT_DIM);

        ui.button("p.close", px + pw - 24, py + 9, 16, 16, "x", Ui.DARK2, Ui.TEXT, true, this::close);

        String reason = m.unavailableReason();
        String label = reason != null ? reason : (on ? "ENABLED" : "DISABLED");
        ui.switchPill("p.enable", px + pw - 24 - 8 - 92, py + 9, 92, 16, on && reason == null, accent, label, reason == null, m::toggle);

        ui.g.fill(px + 8, py + 36, px + pw - 8, py + 37, ui.a(0xFF2A332C));

        // linea de estado REAL: lo que de verdad esta haciendo el modulo ahora mismo
        String status = reason != null ? "NOT AVAILABLE - " + reason : m.liveStatus();
        float live = (float) (0.6 + 0.4 * Math.sin(System.currentTimeMillis() / 350.0));
        int dot = reason != null ? 0xFF6A706B : (on ? Anim.lerpColor(Anim.fade(accent, 0.5f), accent, live) : Ui.RED);
        ui.g.fill(px + 12, py + 43, px + 18, py + 49, ui.a(dot));
        ui.text(ui.trim(status, pw - 40), px + 24, py + 42, on ? Ui.TEXT : Ui.TEXT_DIM);
    }

    private void drawBody(Minecraft mc, int accent) {
        Module m = module;
        int bodyY = py + 58;
        int bodyH = ph - 58 - 32;
        boolean hasPreview = pw >= 320;
        int prevW = hasPreview ? Math.min(140, pw / 3) : 0;
        int x0 = px + 10 + (hasPreview ? prevW + 10 : 0);
        int w0 = px + pw - 10 - x0;

        if (hasPreview) {
            drawPreview(mc, accent, px + 10, bodyY, prevW, bodyH);
        }

        List<Setting<?>> settings = m.settings();
        if (settings.isEmpty()) {
            ui.textC("This module has no settings.", x0 + w0 / 2, bodyY + bodyH / 2 - 8, Ui.TEXT_DIM);
            ui.textC("Only ENABLED / DISABLED.", x0 + w0 / 2, bodyY + bodyH / 2 + 4, Ui.TEXT_DIM);
            return;
        }
        maxScroll = Math.max(0, settings.size() * ROW_H - bodyH);
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
        float scroll = ui.anim.to("p.scroll", scrollTarget, 16f);
        final float fScroll = scroll;
        final int fx0 = x0;
        final int fw0 = w0;
        final int fy0 = bodyY;
        ui.clip(x0, bodyY, w0, bodyH, () -> {
            for (int i = 0; i < settings.size(); i++) {
                int ry = fy0 + i * ROW_H - Math.round(fScroll);
                if (ry + ROW_H < fy0 || ry > fy0 + bodyH) {
                    continue;
                }
                drawRow(settings.get(i), i, fx0, ry, fw0 - (maxScroll > 0 ? 6 : 0), accent);
            }
        });
        if (maxScroll > 0) {
            int trackH = bodyH;
            int thumbH = Math.max(14, (int) (trackH * (bodyH / (bodyH + maxScroll))));
            int thumbY = bodyY + (int) ((trackH - thumbH) * (fScroll / maxScroll));
            ui.g.fill(x0 + w0 - 3, bodyY, x0 + w0 - 1, bodyY + trackH, ui.a(0xFF1B211C));
            ui.rrect(x0 + w0 - 3, thumbY, 2, thumbH, 1, ui.a(accent));
        }
    }

    private void drawRow(Setting<?> s, int index, int x0, int ry, int w0, int accent) {
        float ent = Anim.clamp01((progress - 0.12f - index * 0.06f) / 0.4f);
        float oldAlpha = ui.alpha;
        ui.alpha = progress * ent;
        int off = Math.round((1f - Anim.easeOut(ent)) * 14f);
        int x = x0 + off;
        int h = ROW_H - 3;
        boolean over = ui.hover(x0, ry, w0, h);
        float t = ui.anim.to("p.row" + index, over ? 1f : 0f, 16f);
        ui.rrect(x, ry, w0, h, 3, ui.a(Anim.lerpColor(0xB0171C19, 0xE02A352D, t)));
        if (t > 0.02f) {
            ui.g.fill(x, ry + 3, x + 2, ry + h - 3, ui.a(Anim.fade(accent, t)));
        }
        ui.text(ui.trim(s.label, Math.max(40, w0 / 2 - 14)), x + 8, ry + (h - 8) / 2 + 1, Ui.TEXT);

        int rx = x + w0 - 8;
        String id = "p.set." + s.key;
        if (s instanceof Setting.Bool b) {
            ui.switchPill(id, rx - 30, ry + (h - 14) / 2, 30, 14, b.get(), accent, null, true, b::toggle);
        } else if (s instanceof Setting.Int n) {
            int trackW = Math.max(50, Math.min(130, w0 - 150));
            ui.slider(id, n, rx - 48 - trackW, ry + (h - 16) / 2, trackW, accent);
            ui.textR(n.get() + n.suffix, rx, ry + (h - 8) / 2 + 1, Ui.TEXT);
        } else if (s instanceof Setting.Color c) {
            ui.swatches(id, c, rx, ry + (h - 11) / 2);
        } else if (s instanceof Setting.Choice ch) {
            int segW = Math.max(60, Math.min(w0 - 110, 58 * ch.options.length));
            ui.segmented(id, ch, rx - segW, ry + (h - 14) / 2, segW, 14, accent);
        }
        ui.alpha = oldAlpha;
    }

    private void drawPreview(Minecraft mc, int accent, int x, int y, int w, int h) {
        Module m = module;
        boolean on = m.enabled();
        ui.rrect(x, y, w, h, 3, ui.a(0xFF0B0F0C));
        // cuadricula suave que se desplaza, para dar sensacion de "escena"
        int shift = (int) ((System.currentTimeMillis() / 90) % 12);
        for (int gx = x + 6 - shift; gx < x + w - 1; gx += 12) {
            if (gx > x) {
                ui.g.fill(gx, y + 14, gx + 1, y + h - 1, ui.a(0xFF141A16));
            }
        }
        for (int gy = y + 14; gy < y + h - 1; gy += 12) {
            ui.g.fill(x + 1, gy, x + w - 1, gy + 1, ui.a(0xFF141A16));
        }
        ui.g.outline(x, y, w, h, ui.a(0xFF2A332C));
        ui.text("LIVE PREVIEW", x + 6, y + 4, Ui.TEXT_DIM);

        if (m instanceof HudModule hud) {
            if (progress > 0.9f) {
                hud.renderPreview(ui.g, mc, x + 3, y + 16, w - 6, h - 20);
            }
            if (!on) {
                ui.g.fill(x + 1, y + 15, x + w - 1, y + h - 1, ui.a(0xB00B0F0C));
                ui.textC("HIDDEN", x + w / 2, y + h / 2 - 4, Ui.RED);
            }
        } else {
            float p = ui.anim.to("p.prev", on ? 1f : 0f, 12f);
            int pulse = (int) (2 * Math.sin(System.currentTimeMillis() / 300.0) * p);
            int col = Anim.lerpColor(0xFF4A524C, accent, p);
            Icons.draw(ui.g, m.id, x + w / 2 - 20 - pulse, y + 22 - pulse, 5, ui.a(col));
            ui.textC(on ? "ACTIVE" : "OFF", x + w / 2, y + h - 18, on ? accent : Ui.RED);
        }
    }

    private void drawFooter(int accent) {
        Module m = module;
        int fy = py + ph - 26;
        int bx = px + 10;
        if (!m.settings().isEmpty()) {
            ui.button("p.reset", bx, fy, 104, 16, "RESET MODULE", Ui.RED, Ui.TEXT, true, this::resetModule);
            bx += 110;
        }
        if (m instanceof HudModule hud) {
            ui.button("p.move", bx, fy, 112, 16, "MOVE ON SCREEN", accent, 0xFF06120A, m.enabled(), () -> {
                ConfigManager.save();
                onMove.accept(hud);
            });
        }
        ui.button("p.done", px + pw - 10 - 72, fy, 72, 16, "DONE", accent, 0xFF06120A, true, this::close);
    }

    private void resetModule() {
        for (Setting<?> s : module.settings()) {
            s.reset();
        }
        ConfigManager.save();
        System.out.println("[CreeperClient] reset settings of " + module.id);
    }

    // ---------------------------------------------------------------- entrada

    /** Devuelve true siempre que el panel este visible (es modal: nada se cuela al menu de debajo). */
    public boolean click(double x, double y, int button) {
        if (module == null) {
            return false;
        }
        if (!open || progress < READY) {
            return true;
        }
        if (ui.click(x, y, button)) {
            return true;
        }
        boolean inside = x >= px && x < px + pw && y >= py && y < py + ph;
        if (!inside) {
            close();
        }
        return true;
    }

    public boolean drag(double x) {
        return module != null && ui.drag(x);
    }

    public boolean release() {
        boolean was = ui.release();
        if (was) {
            ConfigManager.save();
        }
        return module != null && was;
    }

    public boolean scroll(double x, double y, double dy) {
        if (module == null) {
            return false;
        }
        if (ui.scroll(x, y, dy)) {
            return true;
        }
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget - (float) dy * ROW_H));
        return true;
    }
}
