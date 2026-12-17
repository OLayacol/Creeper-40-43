package com.creeperclient.hud;

import com.creeperclient.config.ConfigManager;
import com.creeperclient.config.Setting;
import com.creeperclient.config.Theme;
import com.creeperclient.config.VisualSettings;
import com.creeperclient.modules.Module;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Modulo que se dibuja en pantalla. La posicion se guarda como fraccion del tamano de la interfaz
 * (0..1), asi se adapta a cualquier resolucion y escala de GUI.
 *
 * Aspecto (todo por modulo y guardado automaticamente):
 * - Fondo translucido: color oscuro + opacidad real 10-50 % (canal alfa ARGB, nunca un gris solido).
 * - Borde fino con el verde del tema (opcional) y linea de acento verde a la izquierda (opcional).
 * - Texto siempre a opacidad completa, blanco por defecto, para que se lea sobre cualquier escena.
 */
public abstract class HudModule extends Module {
    /** Alfa del borde fino: discreto pero visible. */
    private static final int BORDER_ALPHA = 0x66;
    /** Alfa de la linea de acento (y del borde de una tecla pulsada). */
    private static final int ACCENT_ALPHA = 0xE6;

    public final Setting.Int scale = add(new Setting.Int("scale", "Size", 100, 50, 300, 10, "%"));
    public final Setting.Color color = add(new Setting.Color("color", "Text color", 0xFFFFFFFF));
    public final Setting.Bool shadow = add(new Setting.Bool("shadow", "Text shadow", true));
    public final Setting.Bool background = add(new Setting.Bool("background", "Background", true));
    public final Setting.Int bgOpacity = add(new Setting.Int("bgopacity", "Background opacity", 30, 10, 50, 5, "%"));
    public final Setting.Color bgColor = add(new Setting.Color("bgcolor", "Background color", 0xFF1B1F1C, Setting.Color.DARK_PALETTE));
    public final Setting.Bool border = add(new Setting.Bool("border", "Border", true));
    public final Setting.Bool accentLine = add(new Setting.Bool("accentline", "Green accent line", true));

    private final float defaultX;
    private final float defaultY;
    public float x;
    public float y;

    protected HudModule(String id, String name, String description, boolean isNew, boolean defaultEnabled, float defaultX, float defaultY) {
        super(id, name, description, Category.HUD, isNew, defaultEnabled);
        this.defaultX = defaultX;
        this.defaultY = defaultY;
        this.x = defaultX;
        this.y = defaultY;
    }

    protected HudModule(String id, String name, String description, Category category, boolean isNew, boolean defaultEnabled, float defaultX, float defaultY) {
        super(id, name, description, category, isNew, defaultEnabled);
        this.defaultX = defaultX;
        this.defaultY = defaultY;
        this.x = defaultX;
        this.y = defaultY;
    }

    /** Ancho del contenido (sin relleno ni escala). */
    protected abstract int contentWidth(Minecraft mc, boolean editing);

    protected abstract int contentHeight(Minecraft mc, boolean editing);

    protected abstract void drawContent(GuiGraphicsExtractor g, Minecraft mc, boolean editing);

    /** Relleno horizontal entre el borde y el contenido (compacto a proposito). */
    protected int padX() {
        return 4;
    }

    /** Relleno vertical entre el borde y el contenido. */
    protected int padY() {
        return 2;
    }

    /** true si el modulo dibuja su propio fondo por elementos (por ejemplo cada tecla), sin caja contenedora. */
    protected boolean ownsBackground() {
        return false;
    }

    public final int boxWidth(Minecraft mc, boolean editing) {
        return contentWidth(mc, editing) + padX() * 2;
    }

    public final int boxHeight(Minecraft mc, boolean editing) {
        return contentHeight(mc, editing) + padY() * 2;
    }

    /** El texto siempre se dibuja a opacidad completa: solo el fondo es translucido. */
    public final int tint(int argb) {
        return argb;
    }

    public final float factor() {
        return scale.get() / 100f;
    }

    // ---------------------------------------------------------------- aspecto

    /** Color de fondo ARGB: el color elegido con alfa real (opacidad configurable 10-50 %). */
    public final int bgArgb() {
        int alpha = Math.round(255f * bgOpacity.get() / 100f);
        return (alpha << 24) | (bgColor.get() & 0x00FFFFFF);
    }

    /** Verde del tema actual (respeta la intensidad de verde del menu) con el alfa indicado. */
    public static int accentArgb(int alpha) {
        return (alpha << 24) | (VisualSettings.tint(Theme.accent()) & 0x00FFFFFF);
    }

    /** Rectangulo relleno con las esquinas recortadas 1 px, sin solapar rellenos (el alfa queda uniforme). */
    protected static void softFill(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
        if (w <= 2 || h <= 2) {
            g.fill(x, y, x + w, y + h, argb);
            return;
        }
        g.fill(x + 1, y, x + w - 1, y + 1, argb);
        g.fill(x, y + 1, x + w, y + h - 1, argb);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, argb);
    }

    /** Marco de 1 px que sigue las esquinas recortadas de softFill. */
    protected static void softFrame(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
        if (w <= 2 || h <= 2) {
            return;
        }
        g.fill(x + 1, y, x + w - 1, y + 1, argb);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, argb);
        g.fill(x, y + 1, x + 1, y + h - 1, argb);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
    }

    /** Fondo, borde fino y linea de acento de una caja segun los ajustes del modulo. */
    protected final void drawBox(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        if (background.get()) {
            softFill(g, x, y, w, h, bgArgb());
        }
        if (border.get()) {
            softFrame(g, x, y, w, h, accentArgb(BORDER_ALPHA));
        }
        if (accentLine.get() && h > 2) {
            g.fill(x, y + 1, x + 1, y + h - 1, accentArgb(ACCENT_ALPHA));
        }
    }

    /** Variante para una tecla/celda: pulsada = relleno verde translucido y borde verde nitido. */
    protected final void drawCell(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean active, int activeColor) {
        if (active) {
            softFill(g, x, y, w, h, (activeColor & 0x00FFFFFF) | 0x99000000);
            softFrame(g, x, y, w, h, accentArgb(ACCENT_ALPHA));
            return;
        }
        if (background.get()) {
            softFill(g, x, y, w, h, bgArgb());
        }
        if (border.get()) {
            softFrame(g, x, y, w, h, accentArgb(BORDER_ALPHA));
        }
        if (accentLine.get() && h > 2) {
            g.fill(x, y + 1, x + 1, y + h - 1, accentArgb(ACCENT_ALPHA));
        }
    }

    /** Copia el estilo (fondo, opacidad, color, borde, acento) de otro HUD. No toca tamano ni posicion. */
    public final void copyStyleFrom(HudModule other) {
        background.set(other.background.get());
        bgOpacity.set(other.bgOpacity.get());
        bgColor.set(other.bgColor.get());
        border.set(other.border.get());
        accentLine.set(other.accentLine.get());
    }

    // ---------------------------------------------------------------- posicion

    /** Rectangulo en pixeles de GUI: {x, y, ancho, alto} ya escalado. */
    public final float[] bounds(Minecraft mc, boolean editing) {
        int guiW = mc.getWindow().getGuiScaledWidth();
        int guiH = mc.getWindow().getGuiScaledHeight();
        float f = factor();
        return new float[]{x * guiW, y * guiH, boxWidth(mc, editing) * f, boxHeight(mc, editing) * f};
    }

    public final void moveTo(Minecraft mc, float pixelX, float pixelY) {
        int guiW = mc.getWindow().getGuiScaledWidth();
        int guiH = mc.getWindow().getGuiScaledHeight();
        float[] b = bounds(mc, true);
        float maxX = Math.max(0f, guiW - b[2]);
        float maxY = Math.max(0f, guiH - b[3]);
        x = Math.max(0f, Math.min(maxX, pixelX)) / guiW;
        y = Math.max(0f, Math.min(maxY, pixelY)) / guiH;
        ConfigManager.markDirty();
    }

    /** Centra el elemento en la pantalla (horizontal y vertical). */
    public final void center(Minecraft mc) {
        float[] b = bounds(mc, true);
        moveTo(mc, (mc.getWindow().getGuiScaledWidth() - b[2]) / 2f, (mc.getWindow().getGuiScaledHeight() - b[3]) / 2f);
    }

    /** Devuelve posicion y escala a sus valores por defecto (no toca colores ni el interruptor). */
    public final void resetLayout() {
        x = defaultX;
        y = defaultY;
        scale.reset();
        ConfigManager.markDirty();
    }

    public final void render(GuiGraphicsExtractor g, Minecraft mc, boolean editing) {
        int guiW = mc.getWindow().getGuiScaledWidth();
        int guiH = mc.getWindow().getGuiScaledHeight();
        float f = factor();
        int w = boxWidth(mc, editing);
        int h = boxHeight(mc, editing);
        g.pose().pushMatrix();
        g.pose().translate(x * guiW, y * guiH);
        g.pose().scale(f, f);
        if (!ownsBackground()) {
            drawBox(g, 0, 0, w, h);
        }
        g.pose().pushMatrix();
        g.pose().translate((float) padX(), (float) padY());
        drawContent(g, mc, editing);
        g.pose().popMatrix();
        g.pose().popMatrix();
    }

    /** Dibuja este HUD (con su aspecto actual) dentro de la caja dada, reducido si no cabe. Para vistas previas. */
    public final void renderPreview(GuiGraphicsExtractor g, Minecraft mc, int boxX, int boxY, int boxW, int boxH) {
        int w = boxWidth(mc, true);
        int h = boxHeight(mc, true);
        if (w <= 0 || h <= 0) {
            return;
        }
        float f = Math.min(factor(), Math.min((boxW - 6) / (float) w, (boxH - 6) / (float) h));
        f = Math.max(0.2f, f);
        g.pose().pushMatrix();
        g.pose().translate(boxX + (boxW - w * f) / 2f, boxY + (boxH - h * f) / 2f);
        g.pose().scale(f, f);
        if (!ownsBackground()) {
            drawBox(g, 0, 0, w, h);
        }
        g.pose().pushMatrix();
        g.pose().translate((float) padX(), (float) padY());
        drawContent(g, mc, true);
        g.pose().popMatrix();
        g.pose().popMatrix();
    }

    @Override
    public void resetToDefaults() {
        super.resetToDefaults();
        x = defaultX;
        y = defaultY;
    }

    @Override
    protected void writeExtra(JsonObject o) {
        o.addProperty("x", x);
        o.addProperty("y", y);
    }

    @Override
    protected void readExtra(JsonObject o) {
        if (o.has("x") && o.get("x").isJsonPrimitive()) {
            x = Math.max(0f, Math.min(1f, o.get("x").getAsFloat()));
        }
        if (o.has("y") && o.get("y").isJsonPrimitive()) {
            y = Math.max(0f, Math.min(1f, o.get("y").getAsFloat()));
        }
    }
}
