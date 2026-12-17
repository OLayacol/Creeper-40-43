package com.creeperclient.gui;

import com.creeperclient.config.Setting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Kit de widgets animados (interruptores con perilla, sliders suaves, botones con brillo, selector segmentado,
 * paleta de colores) con su propio registro de zonas clicables. Una pantalla lo usa asi:
 * begin() al dibujar, click()/drag()/release()/scroll() al recibir entrada.
 * Solo usa las llamadas de dibujo que el proyecto ya emplea (fill, outline, text, scissor).
 */
public final class Ui {
    public static final int RED = 0xFFB8174A;
    public static final int TEXT = 0xFFFFFFFF;
    public static final int TEXT_DIM = 0xFF9AA39C;
    public static final int DARK = 0xFF1B211C;
    public static final int DARK2 = 0xFF263027;

    /** Zona clicable. slider != null permite arrastre y rueda. */
    public record Hit(String id, int x, int y, int w, int h, int clipTop, int clipBottom,
                      Runnable left, Runnable right, Setting.Int slider, int trackX, int trackW) {
        public boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h && my >= clipTop && my < clipBottom;
        }

        public int centerX() {
            return x + w / 2;
        }

        public int centerY() {
            return y + h / 2;
        }
    }

    public final Anim anim = new Anim();
    public GuiGraphicsExtractor g;
    public Font font;
    public int mx;
    public int my;
    /** Multiplicador de opacidad global (animaciones de entrada y salida). */
    public float alpha = 1f;

    private final List<Hit> hits = new ArrayList<>();
    private int clipTop = 0;
    private int clipBottom = Integer.MAX_VALUE;
    private Setting.Int dragSlider;
    private int dragX;
    private int dragW;

    public void begin(GuiGraphicsExtractor graphics, Font f, int mouseX, int mouseY) {
        this.g = graphics;
        this.font = f;
        this.mx = mouseX;
        this.my = mouseY;
        hits.clear();
        clipTop = 0;
        clipBottom = Integer.MAX_VALUE;
        anim.frame();
    }

    public List<Hit> hits() {
        return hits;
    }

    public Hit find(String id) {
        for (Hit h : hits) {
            if (h.id().equals(id)) {
                return h;
            }
        }
        return null;
    }

    public boolean dragging() {
        return dragSlider != null;
    }

    // ---------------------------------------------------------------- primitivas

    public int a(int argb) {
        return Anim.fade(argb, alpha);
    }

    public boolean hover(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h && my >= clipTop && my < clipBottom;
    }

    /** Rectangulo con esquinas redondeadas (radio r) hecho con franjas: barato y sin texturas. */
    public void rrect(int x, int y, int w, int h, int r, int argb) {
        if (w <= 0 || h <= 0) {
            return;
        }
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) {
            g.fill(x, y, x + w, y + h, argb);
            return;
        }
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0.0, (double) r * r - dy * dy)));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, argb);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, argb);
        }
        if (h - 2 * r > 0) {
            g.fill(x, y + r, x + w, y + h - r, argb);
        }
    }

    public void text(String s, int x, int y, int argb) {
        g.text(font, s, x, y, a(argb), false);
    }

    public void textC(String s, int cx, int y, int argb) {
        g.text(font, s, cx - font.width(s) / 2, y, a(argb), false);
    }

    public void textR(String s, int right, int y, int argb) {
        g.text(font, s, right - font.width(s), y, a(argb), false);
    }

    public String trim(String s, int maxWidth) {
        if (font.width(s) <= maxWidth) {
            return s;
        }
        String t = s;
        while (t.length() > 1 && font.width(t + "..") > maxWidth) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "..";
    }

    /** Ejecuta body con recorte (scissor) y con las zonas clicables limitadas al mismo rectangulo. */
    public void clip(int x, int y, int w, int h, Runnable body) {
        int oldTop = clipTop;
        int oldBottom = clipBottom;
        g.enableScissor(x, y, x + w, y + h);
        clipTop = Math.max(oldTop, y);
        clipBottom = Math.min(oldBottom, y + h);
        body.run();
        g.disableScissor();
        clipTop = oldTop;
        clipBottom = oldBottom;
    }

    public void addHit(String id, int x, int y, int w, int h, Runnable left, Runnable right) {
        hits.add(new Hit(id, x, y, w, h, clipTop, clipBottom, left, right, null, 0, 0));
    }

    // ---------------------------------------------------------------- widgets

    /**
     * Boton con brillo al pasar el raton y destello al pulsar. Si enabled es false se dibuja apagado y no reacciona.
     */
    public void button(String id, int x, int y, int w, int h, String label, int bg, int fg, boolean enabled, Runnable action) {
        boolean over = enabled && hover(x, y, w, h);
        float t = anim.to(id + ".h", over ? 1f : 0f, 18f);
        float press = anim.to(id + ".p", 0f, 9f);
        int base = (bg & 0x00FFFFFF) | 0xFF000000;
        int col = Anim.lerpColor(base, Anim.brighten(base, 34), t);
        if (!enabled) {
            col = 0xFF3A3F3B;
        }
        if (t > 0.01f && enabled) {
            g.outline(x - 1, y - 1, w + 2, h + 2, a(Anim.fade(0xFFFFFFFF, 0.25f * t)));
        }
        rrect(x, y, w, h, 2, a(col));
        if (press > 0.01f) {
            rrect(x, y, w, h, 2, a(Anim.fade(0xFFFFFFFF, 0.35f * press)));
        }
        textC(label, x + w / 2, y + (h - 8) / 2 + 1, enabled ? fg : TEXT_DIM);
        if (enabled) {
            final String pid = id;
            addHit(id, x, y, w, h, () -> {
                anim.set(pid + ".p", 1f);
                action.run();
            }, null);
        }
    }

    /**
     * Interruptor con perilla que se desliza, color rojo a verde y brillo. label (opcional) va en el lado libre.
     * enabled=false lo deja gris e inerte (modulo N/A).
     */
    public void switchPill(String id, int x, int y, int w, int h, boolean on, int accent, String label, boolean enabled, Runnable toggle) {
        float t = anim.to(id + ".sw", on ? 1f : 0f, 14f);
        boolean over = enabled && hover(x, y, w, h);
        float ho = anim.to(id + ".h", over ? 1f : 0f, 18f);
        int bg = enabled ? Anim.lerpColor(RED, accent, t) : 0xFF3A3F3B;
        if (enabled && t > 0.01f) {
            g.outline(x - 1, y - 1, w + 2, h + 2, a(Anim.fade(accent, 0.30f * t)));
        }
        rrect(x, y, w, h, h / 2, a(Anim.brighten(bg, (int) (24 * ho))));
        int knob = h - 4;
        int kx = x + 2 + Math.round(t * (w - knob - 4));
        rrect(kx, y + 2, knob, knob, knob / 2, a(0xFFFFFFFF));
        if (label != null && !label.isEmpty()) {
            // el texto ocupa el lado libre, el opuesto a la perilla
            int cxText = t < 0.5f ? (kx + knob + (x + w - 2)) / 2 : (x + 2 + kx) / 2;
            textC(label, cxText, y + (h - 8) / 2 + 1, on ? 0xFF06120A : TEXT);
        }
        if (enabled) {
            addHit(id, x, y, w, h, () -> {
                anim.set(id + ".h", 1f);
                toggle.run();
            }, null);
        }
    }

    /**
     * Slider suave: la perilla se desliza hacia el valor, aparece una burbuja con el valor al pasar o arrastrar,
     * clic derecho = valor por defecto, rueda = un paso.
     */
    public void slider(String id, Setting.Int s, int x, int y, int w, int accent) {
        int h = 16;
        boolean over = hover(x - 4, y, w + 8, h) || dragSlider == s;
        float bubble = anim.to(id + ".b", over ? 1f : 0f, 18f);
        float shown = anim.to(id + ".v", s.fraction(), dragSlider == s ? 34f : 18f);
        int ty = y + h / 2 - 1;
        rrect(x, ty, w, 3, 1, a(0xFF2F3A31));
        int filled = Math.round(w * shown);
        rrect(x, ty, Math.max(2, filled), 3, 1, a(accent));
        int kw = 6 + Math.round(2 * bubble);
        int kh = 10 + Math.round(2 * bubble);
        rrect(x + filled - kw / 2, y + h / 2 - kh / 2, kw, kh, 2, a(TEXT));
        if (bubble > 0.05f) {
            String v = s.get() + s.suffix;
            int bw = font.width(v) + 8;
            int bx = Math.max(x - 4, Math.min(x + w - bw + 4, x + filled - bw / 2));
            int by = y - 12 - Math.round(2 * bubble);
            rrect(bx, by, bw, 11, 3, a(Anim.fade(0xFF0A0E0B, 0.92f * bubble)));
            g.text(font, v, bx + 4, by + 2, a(Anim.fade(accent, bubble)), false);
        }
        hits.add(new Hit(id, x - 4, y, w + 8, h, clipTop, clipBottom, () -> {
            dragSlider = s;
            dragX = x;
            dragW = w;
        }, s::reset, s, x, w));
    }

    /** Selector segmentado: el resaltado se desliza hasta la opcion elegida. */
    public void segmented(String id, Setting.Choice c, int x, int y, int w, int h, int accent) {
        int n = c.options.length;
        int segW = Math.max(1, w / n);
        int total = segW * n;
        rrect(x, y, total, h, 3, a(0xFF222A24));
        float hx = anim.to(id + ".seg", c.get() * (float) segW, 16f);
        rrect(x + Math.round(hx), y, segW, h, 3, a(accent));
        for (int i = 0; i < n; i++) {
            final int idx = i;
            int sx = x + i * segW;
            boolean sel = c.get() == i;
            boolean over = hover(sx, y, segW, h);
            textC(trim(c.options[i], segW - 4), sx + segW / 2, y + (h - 8) / 2 + 1, sel ? 0xFF06120A : (over ? TEXT : TEXT_DIM));
            addHit(id + "." + i, sx, y, segW, h, () -> c.set(idx), () -> c.set(c.get() - 1));
        }
    }

    /** Paleta de colores: cada muestra crece al pasar el raton y el anillo de seleccion aparece suavemente. Devuelve el ancho. */
    public int swatches(String id, Setting.Color c, int rightX, int y) {
        int sw = 11;
        int gap = 3;
        int[] palette = c.palette();
        int total = palette.length * (sw + gap) - gap;
        int sx = rightX - total;
        for (int i = 0; i < palette.length; i++) {
            final int argb = palette[i];
            boolean over = hover(sx, y, sw, sw);
            float grow = anim.to(id + ".g" + i, over ? 1f : 0f, 20f);
            float sel = anim.to(id + ".s" + i, argb == c.get() ? 1f : 0f, 16f);
            int e = Math.round(grow * 2);
            g.fill(sx - e, y - e, sx + sw + e, y + sw + e, a(argb));
            g.outline(sx - e, y - e, sw + 2 * e, sw + 2 * e, a(0x40FFFFFF));
            if (sel > 0.02f) {
                g.outline(sx - 2, y - 2, sw + 4, sw + 4, a(Anim.fade(0xFFFFFFFF, sel)));
            }
            addHit(id + "." + i, sx, y, sw, sw, () -> c.set(argb), null);
            sx += sw + gap;
        }
        return total;
    }

    // ---------------------------------------------------------------- entrada

    public boolean click(double x, double y, int button) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.contains(x, y)) {
                Runnable action = button == 1 ? h.right() : (button == 0 ? h.left() : null);
                if (action != null) {
                    action.run();
                    if (dragSlider != null) {
                        drag(x);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    public boolean drag(double x) {
        if (dragSlider != null && dragW > 0) {
            dragSlider.setFraction((float) ((x - dragX) / dragW));
            return true;
        }
        return false;
    }

    public boolean release() {
        if (dragSlider != null) {
            dragSlider = null;
            return true;
        }
        return false;
    }

    /** Rueda sobre un slider: un paso. Devuelve true si habia un slider bajo el raton. */
    public boolean scroll(double x, double y, double dy) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.slider() != null && h.contains(x, y)) {
                Setting.Int s = h.slider();
                s.set(s.get() + (dy > 0 ? s.step : -s.step));
                return true;
            }
        }
        return false;
    }
}
