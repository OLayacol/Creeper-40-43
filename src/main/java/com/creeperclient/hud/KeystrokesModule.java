package com.creeperclient.hud;

import com.creeperclient.config.Setting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class KeystrokesModule extends HudModule {
    private static final int KEY = 18;
    private static final int GAP = 2;

    private final Setting.Bool mouse = add(new Setting.Bool("mouse", "Show mouse buttons", true));
    private final Setting.Bool space = add(new Setting.Bool("space", "Show space bar", true));
    private final Setting.Color pressed = add(new Setting.Color("pressed", "Pressed color", 0xFF35D235));

    public KeystrokesModule() {
        super("keystrokes", "Keystrokes", "Muestra las teclas de movimiento y los botones del raton cuando los pulsas.", true, false, 0.01f, 0.45f);
    }

    /** Cada tecla lleva su propio fondo translucido: no hace falta una caja grande alrededor. */
    @Override
    protected boolean ownsBackground() {
        return true;
    }

    @Override
    protected int padX() {
        return 0;
    }

    @Override
    protected int padY() {
        return 0;
    }

    @Override
    protected int contentWidth(Minecraft mc, boolean editing) {
        return KEY * 3 + GAP * 2;
    }

    @Override
    protected int contentHeight(Minecraft mc, boolean editing) {
        int h = KEY * 2 + GAP;
        if (mouse.get()) {
            h += KEY + GAP;
        }
        if (space.get()) {
            h += 10 + GAP;
        }
        return h;
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g, Minecraft mc, boolean editing) {
        var o = mc.options;
        key(g, mc, o.keyUp, KEY + GAP, 0, KEY, KEY);
        key(g, mc, o.keyLeft, 0, KEY + GAP, KEY, KEY);
        key(g, mc, o.keyDown, KEY + GAP, KEY + GAP, KEY, KEY);
        key(g, mc, o.keyRight, (KEY + GAP) * 2, KEY + GAP, KEY, KEY);
        int y = (KEY + GAP) * 2;
        if (mouse.get()) {
            int half = (contentWidth(mc, editing) - GAP) / 2;
            key(g, mc, o.keyAttack, 0, y, half, KEY, "LMB");
            key(g, mc, o.keyUse, half + GAP, y, half, KEY, "RMB");
            y += KEY + GAP;
        }
        if (space.get()) {
            key(g, mc, o.keyJump, 0, y, contentWidth(mc, editing), 10, "----");
        }
    }

    private void key(GuiGraphicsExtractor g, Minecraft mc, KeyMapping mapping, int x, int y, int w, int h) {
        key(g, mc, mapping, x, y, w, h, mapping.getTranslatedKeyMessage().getString());
    }

    private void key(GuiGraphicsExtractor g, Minecraft mc, KeyMapping mapping, int x, int y, int w, int h, String label) {
        boolean down = mapping.isDown();
        drawCell(g, x, y, w, h, down, pressed.get());
        String text = label.length() > 4 ? label.substring(0, 4) : label;
        int tx = x + (w - mc.font.width(text)) / 2;
        int ty = y + (h - mc.font.lineHeight) / 2 + 1;
        g.text(mc.font, text, tx, ty, down ? 0xFFFFFFFF : tint(color.get()), shadow.get());
    }
}
