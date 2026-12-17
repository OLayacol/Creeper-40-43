package com.creeperclient.gui;

import com.creeperclient.config.ConfigManager;
import com.creeperclient.config.Setting;
import com.creeperclient.config.Theme;
import com.creeperclient.hud.HudModule;
import com.creeperclient.hud.TextHudModule;
import com.creeperclient.modules.Module;
import com.creeperclient.modules.ModuleManager;
import com.creeperclient.utilities.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Editor visual del HUD.
 * - Clic izquierdo sobre un elemento: lo selecciona; arrastrar lo mueve (con guias de centrado).
 * - Rueda del raton sobre un elemento: cambia su tamano.
 * - Panel inferior del elemento seleccionado: tamano, color del texto, opacidad y color del fondo, borde, acento, icono,
 *   aplicar el estilo a todos los HUD, centrar, ocultar y restablecer.
 * - Barra superior: un chip por elemento HUD para mostrarlo/ocultarlo de verdad, RESET ALL y DONE.
 * Al ser una pantalla, el juego no recibe clics: no se ataca ni se pulsan botones del mundo mientras se edita.
 */
public class HudEditorScreen extends Screen {
    private static final int RED = 0xFFB8174A;
    private static final int DARK = 0xFF263027;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFF9AA39C;
    private static final float SNAP = 4f;
    private static final float GRID = 8f;

    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private HudModule selected;
    private HudModule dragging;
    private float grabX;
    private float grabY;
    private boolean guideV;
    private boolean guideH;
    private Setting.Int slider;
    private int sliderX;
    private int sliderW;

    private final Supplier<Screen> back;
    private boolean grid;
    private final long openedAt = System.currentTimeMillis();

    public HudEditorScreen() {
        this(null, null);
    }

    /** Abre el editor con un HUD ya seleccionado (desde OPTIONS de ese modulo). */
    public HudEditorScreen(HudModule preselected) {
        this(preselected, null);
    }

    /** back: pantalla a la que volver al terminar (null = el menu principal). */
    public HudEditorScreen(HudModule preselected, Supplier<Screen> back) {
        super(Component.literal("HUD Editor"));
        this.selected = preselected;
        this.back = back;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private List<HudModule> allHud() {
        List<HudModule> list = new ArrayList<>();
        for (Module m : ModuleManager.all()) {
            if (m instanceof HudModule h) {
                list.add(h);
            }
        }
        return list;
    }

    private List<HudModule> enabledHud() {
        List<HudModule> list = new ArrayList<>();
        for (HudModule h : allHud()) {
            if (h.enabled()) {
                list.add(h);
            }
        }
        return list;
    }

    // ---------------------------------------------------------------- dibujo

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        g.fill(0, 0, width, height, 0x66000000);
        int accent = Theme.accent();

        if (selected != null && !selected.enabled()) {
            selected = null;
        }

        if (grid) {
            long age = System.currentTimeMillis() - openedAt;
            int a = (int) (0x30 * Math.min(1f, age / 300f));
            int gridColor = (a << 24) | 0x00FFFFFF;
            for (int gx = 0; gx < width; gx += (int) GRID) {
                g.fill(gx, 0, gx + 1, height, gridColor);
            }
            for (int gy = 0; gy < height; gy += (int) GRID) {
                g.fill(0, gy, width, gy + 1, gridColor);
            }
        }
        if (dragging != null) {
            if (guideV) {
                g.fill(width / 2, 0, width / 2 + 1, height, accent);
            }
            if (guideH) {
                g.fill(0, height / 2, width, height / 2 + 1, accent);
            }
        }

        List<HudModule> modules = enabledHud();
        for (HudModule m : modules) {
            m.render(g, minecraft, true);
            float[] b = m.bounds(minecraft, true);
            boolean hover = mouseX >= b[0] && mouseX <= b[0] + b[2] && mouseY >= b[1] && mouseY <= b[1] + b[3];
            boolean active = m == selected || m == dragging;
            g.outline((int) b[0] - 1, (int) b[1] - 1, (int) b[2] + 2, (int) b[3] + 2, active ? accent : (hover ? 0xFFFFFFFF : 0x80FFFFFF));
            if (active || hover) {
                String label = m.name + " " + m.scale.get() + "%";
                int ly = b[1] >= 22 ? (int) b[1] - 11 : (int) (b[1] + b[3]) + 3;
                g.text(font, label, (int) b[0], ly, accent, true);
            }
        }

        int barBottom = drawTopBar(g, mouseX, mouseY, accent);
        if (selected != null) {
            drawPanel(g, mouseX, mouseY, accent);
        } else {
            String hint = modules.isEmpty()
                    ? "No hay elementos visibles. Activalos con los botones de arriba."
                    : "Clic para seleccionar y arrastrar  |  Rueda: tamano  |  ESC: volver";
            g.text(font, hint, (width - font.width(hint)) / 2, Math.max(barBottom + 4, height - 16), 0xFFFFFFFF, true);
        }
    }

    /** Barra superior: DONE, RESET ALL y un chip por elemento HUD. Devuelve su borde inferior. */
    private int drawTopBar(GuiGraphicsExtractor g, int mx, int my, int accent) {
        int x = 4;
        int y = 4;
        x += button(g, mx, my, x, y, "DONE", accent, 0xFF06120A, this::onClose) + 4;
        x += button(g, mx, my, x, y, "HUD CONFIG", DARK, TEXT, () -> {
            ConfigManager.save();
            Mc.setScreen(new HudConfigScreen(back != null ? back.get() : new CreeperMenuScreen()));
        }) + 4;
        x += button(g, mx, my, x, y, grid ? "GRID: ON" : "GRID: OFF", grid ? accent : DARK, grid ? 0xFF06120A : TEXT, () -> grid = !grid) + 4;
        x += button(g, mx, my, x, y, "RESET ALL", RED, TEXT, () -> {
            for (HudModule h : allHud()) {
                h.resetLayout();
            }
            ConfigManager.save();
        }) + 8;
        for (HudModule h : allHud()) {
            int w = font.width(h.name) + 10;
            if (x + w > width - 4) {
                x = 4;
                y += 17;
            }
            boolean on = h.enabled();
            final HudModule target = h;
            button(g, mx, my, x, y, h.name, on ? accent : 0xFF3A2A30, on ? 0xFF06120A : TEXT_DIM, () -> {
                target.toggle();
                if (!target.enabled() && selected == target) {
                    selected = null;
                }
                ConfigManager.save();
            });
            x += w + 3;
        }
        return y + 14;
    }

    private void drawPanel(GuiGraphicsExtractor g, int mx, int my, int accent) {
        final HudModule m = selected;
        int panelW = Math.min(width - 8, 390);
        int panelH = 76;
        int px = (width - panelW) / 2;
        int py = height - panelH - 6;
        g.fill(px, py, px + panelW, py + panelH, 0xE6101412);
        g.outline(px, py, panelW, panelH, 0xFF2A332C);
        hits.add(new Hit(px, py, panelW, panelH, () -> {
        })); // los clics dentro del panel no deseleccionan

        g.text(font, m.name, px + 6, py + 6, accent, false);

        // fila 1 (alineada a la derecha): CENTER / HIDE / RESET
        int bx = px + panelW - 4;
        int w = font.width("RESET") + 10;
        bx -= w;
        button(g, mx, my, bx, py + 3, "RESET", RED, TEXT, () -> {
            m.resetLayout();
            ConfigManager.save();
        });
        bx -= 3;
        w = font.width("HIDE") + 10;
        bx -= w;
        button(g, mx, my, bx, py + 3, "HIDE", DARK, TEXT, () -> {
            m.setEnabled(false);
            selected = null;
            ConfigManager.save();
        });
        bx -= 3;
        w = font.width("CENTER") + 10;
        bx -= w;
        button(g, mx, my, bx, py + 3, "CENTER", DARK, TEXT, () -> {
            m.center(minecraft);
            ConfigManager.save();
        });

        // fila 2: escala + paleta de colores
        int row2 = py + 21;
        g.text(font, "Scale", px + 6, row2 + 3, TEXT_DIM, false);
        slider(g, m.scale, px + 48, row2, 90, accent);
        int sw = 11;
        int sx = px + panelW - 6 - Setting.Color.PALETTE.length * (sw + 2);
        for (int argb : Setting.Color.PALETTE) {
            g.fill(sx, row2 + 2, sx + sw, row2 + 2 + sw, argb);
            if (argb == m.color.get()) {
                g.outline(sx - 1, row2 + 1, sw + 2, sw + 2, 0xFFFFFFFF);
            }
            final int pick = argb;
            hits.add(new Hit(sx, row2 + 2, sw, sw, () -> {
                m.color.set(pick);
                ConfigManager.save();
            }));
            sx += sw + 2;
        }

        // fila 3: opacidad real del fondo (10-50 %) + color del fondo
        int row3 = py + 39;
        g.text(font, "BG opac.", px + 6, row3 + 3, TEXT_DIM, false);
        slider(g, m.bgOpacity, px + 48, row3, 90, accent);
        int[] dark = m.bgColor.palette();
        int dx = px + panelW - 6 - dark.length * (sw + 2);
        for (int argb : dark) {
            g.fill(dx, row3 + 2, dx + sw, row3 + 2 + sw, argb);
            g.outline(dx, row3 + 2, sw, sw, 0x40FFFFFF);
            if (argb == m.bgColor.get()) {
                g.outline(dx - 1, row3 + 1, sw + 2, sw + 2, 0xFFFFFFFF);
            }
            final int pick = argb;
            hits.add(new Hit(dx, row3 + 2, sw, sw, () -> {
                m.bgColor.set(pick);
                ConfigManager.save();
            }));
            dx += sw + 2;
        }

        // fila 4: interruptores de aspecto + aplicar a todos
        int row4 = py + 57;
        int tx = px + 6;
        tx += toggleButton(g, mx, my, tx, row4, "BG", m.background, accent) + 3;
        tx += toggleButton(g, mx, my, tx, row4, "BORDER", m.border, accent) + 3;
        tx += toggleButton(g, mx, my, tx, row4, "LINE", m.accentLine, accent) + 3;
        if (m instanceof TextHudModule text) {
            tx += toggleButton(g, mx, my, tx, row4, "ICON", text.showIcon, accent) + 3;
        }
        String applyLabel = "APPLY TO ALL";
        int applyW = font.width(applyLabel) + 10;
        button(g, mx, my, px + panelW - 6 - applyW, row4, applyLabel, DARK, TEXT, () -> {
            for (Module other : ModuleManager.all()) {
                if (other instanceof HudModule hud && hud != m) {
                    hud.copyStyleFrom(m);
                }
            }
            ConfigManager.save();
        });
    }

    /** Boton ON/OFF pequeno para un ajuste booleano; devuelve su ancho. */
    private int toggleButton(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, Setting.Bool setting, int accent) {
        boolean on = setting.get();
        return button(g, mx, my, x, y, label + ": " + (on ? "ON" : "OFF"), on ? accent : RED, on ? 0xFF06120A : TEXT, () -> {
            setting.toggle();
            ConfigManager.save();
        });
    }

    private void slider(GuiGraphicsExtractor g, Setting.Int s, int x, int y, int trackW, int accent) {
        g.fill(x, y + 6, x + trackW, y + 9, 0xFF2F3A31);
        int filled = (int) (trackW * s.fraction());
        g.fill(x, y + 6, x + filled, y + 9, accent);
        g.fill(x + filled - 2, y + 2, x + filled + 2, y + 13, TEXT);
        g.text(font, s.get() + s.suffix, x + trackW + 6, y + 3, TEXT, false);
        final int trackX = x;
        hits.add(new Hit(x - 3, y, trackW + 6, 14, () -> {
            slider = s;
            sliderX = trackX;
            sliderW = trackW;
        }));
    }

    /** Boton pequeno; devuelve su ancho. */
    private int button(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, int bg, int fg, Runnable action) {
        int w = font.width(label) + 10;
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 14;
        int base = (bg & 0x00FFFFFF) | 0xFF000000;
        g.fill(x, y, x + w, y + 14, hover ? brighten(base) : base);
        g.text(font, label, x + 5, y + 3, fg, false);
        hits.add(new Hit(x, y, w, 14, action));
        return w;
    }

    private static int brighten(int argb) {
        int r = Math.min(255, ((argb >> 16) & 0xFF) + 28);
        int gr = Math.min(255, ((argb >> 8) & 0xFF) + 28);
        int b = Math.min(255, (argb & 0xFF) + 28);
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }

    // ---------------------------------------------------------------- entrada

    private HudModule elementAt(double mx, double my) {
        List<HudModule> modules = enabledHud();
        for (int i = modules.size() - 1; i >= 0; i--) {
            HudModule m = modules.get(i);
            float[] b = m.bounds(minecraft, true);
            if (mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) {
                return m;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (h.contains(event.x(), event.y())) {
                    h.action().run();
                    if (slider != null) {
                        updateSlider(event.x());
                    }
                    return true;
                }
            }
            HudModule m = elementAt(event.x(), event.y());
            if (m != null) {
                selected = m;
                dragging = m;
                float[] b = m.bounds(minecraft, true);
                grabX = (float) event.x() - b[0];
                grabY = (float) event.y() - b[1];
                return true;
            }
            selected = null;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (slider != null) {
            updateSlider(event.x());
            return true;
        }
        if (dragging != null && event.button() == 0) {
            float[] b = dragging.bounds(minecraft, true);
            float nx = (float) event.x() - grabX;
            float ny = (float) event.y() - grabY;
            guideV = Math.abs(nx + b[2] / 2f - width / 2f) < SNAP;
            guideH = Math.abs(ny + b[3] / 2f - height / 2f) < SNAP;
            if (guideV) {
                nx = width / 2f - b[2] / 2f;
            }
            if (guideH) {
                ny = height / 2f - b[3] / 2f;
            }
            if (grid) {
                nx = Math.round(nx / GRID) * GRID;
                ny = Math.round(ny / GRID) * GRID;
            }
            dragging.moveTo(minecraft, nx, ny);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (slider != null || dragging != null) {
            slider = null;
            dragging = null;
            guideV = false;
            guideH = false;
            ConfigManager.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    private void updateSlider(double mouseX) {
        if (slider != null && sliderW > 0 && selected != null) {
            float[] b = selected.bounds(minecraft, true);
            slider.setFraction((float) ((mouseX - sliderX) / sliderW));
            selected.moveTo(minecraft, b[0], b[1]); // mantiene el elemento dentro de la pantalla al crecer
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        HudModule m = elementAt(mouseX, mouseY);
        if (m != null) {
            float[] b = m.bounds(minecraft, true);
            m.scale.set(m.scale.get() + (scrollY > 0 ? m.scale.step : -m.scale.step));
            m.moveTo(minecraft, b[0], b[1]);
            selected = m;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void onClose() {
        ConfigManager.save();
        Mc.setScreen(back != null ? back.get() : new CreeperMenuScreen());
    }
}
