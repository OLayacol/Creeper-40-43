package com.creeperclient.gui;

import com.creeperclient.config.ConfigManager;
import com.creeperclient.config.Theme;
import com.creeperclient.utilities.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Pantalla de "HUD CONFIGURATION". Solo delega en HudConfigWindow (dibujo y entrada).
 * El mundo y los HUD siguen visibles detras y reaccionan en vivo.
 */
public class HudConfigScreen extends Screen {
    private final HudConfigWindow window = new HudConfigWindow();
    private final Screen parent;
    private boolean toGame;

    public HudConfigScreen(Screen parent) {
        super(Component.literal("HUD Configuration"));
        this.parent = parent;
        window.setOnEdit(h -> Mc.setScreen(new HudEditorScreen(h, () -> new HudConfigScreen(parent))));
        window.setOnBack(() -> toGame = true);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x40000000);
        window.render(g, font, minecraft, width, height, mouseX, mouseY, Theme.accent());
    }

    @Override
    public void tick() {
        super.tick();
        if (window.finished()) {
            ConfigManager.save();
            Mc.setScreen(toGame ? null : parent);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 || event.button() == 1) {
            if (window.click(event.x(), event.y(), event.button())) {
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (window.drag(event.x(), event.y())) {
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (window.release()) {
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (window.scroll(mouseX, mouseY, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void onClose() {
        window.close();
    }
}
