package com.creeperclient.gui;

import com.creeperclient.CreeperClient;
import com.creeperclient.config.ConfigManager;
import com.creeperclient.config.Setting;
import com.creeperclient.config.Theme;
import com.creeperclient.config.VisualSettings;
import com.creeperclient.hud.HudModule;
import com.creeperclient.modules.Module;
import com.creeperclient.modules.ModuleManager;
import com.creeperclient.optimization.RenderTweaksModule;
import com.creeperclient.rendering.HeadAnimation;
import com.creeperclient.utilities.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Menu principal de Creeper Client (tecla U). El fondo es el mundo real del juego, que sigue
 * ejecutandose detras: solo se oscurece ligeramente. Todo se calcula a partir del tamano de la GUI.
 */
public class CreeperMenuScreen extends Screen {
    private static final Identifier LOGO = CreeperClient.id("textures/gui/logo.png");
    private static final Identifier CREEPER_LEFT = CreeperClient.id("textures/gui/creeper_left.png");
    private static final Identifier CREEPER_RIGHT = CreeperClient.id("textures/gui/creeper_right.png");
    private static final int LOGO_W = 500, LOGO_H = 200;
    private static final Identifier CREEPER_HEAD = CreeperClient.id("textures/gui/creeper_head.png");
    private static final int LEFT_W = 261, LEFT_H = 547;
    private static final int RIGHT_W = 243, RIGHT_H = 423;
    private static final int HEAD_TEX = 64;
    private static final int HEAD_SIZE = 12;
    private static final int GREEN_DARK = 0xFF1E8C1E;

    private static final int PANEL_BG = 0xE6101412;
    private static final int PANEL_EDGE = 0xFF2A332C;
    private static final int CARD_BG = 0xCC171C19;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFF9AA39C;
    private static final int RED = 0xFFB8174A;
    private static final int RED_HOVER = 0xFFD42B62;
    private static final int OPEN_MS = 220;
    private static final int CLOSE_MS = 160;

    private enum Tab {
        ALL("ALL", "ALL"), NEW("NEW", "NEW"), HUD("HUD", "HUD"), SERVER("SERVER", "SRV"), MECHANIC("MECHANIC", "MECH"), APPEARANCE("APPEARANCE", "LOOK");

        final String label;
        final String shortLabel;

        Tab(String label, String shortLabel) {
            this.label = label;
            this.shortLabel = shortLabel;
        }
    }

    private record Hit(int x, int y, int w, int h, int clipTop, int clipBottom, Runnable left, Runnable right) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h && my >= clipTop && my < clipBottom;
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private Tab tab = Tab.ALL;
    private EditBox search;
    private String query = "";
    private final ModuleOptionsPanel panel = new ModuleOptionsPanel();
    private Setting.Int draggingSlider;
    private int sliderX;
    private int sliderW;
    private float scroll;
    private Module tipModule;
    private boolean narrowTabs;
    private long clickAt;
    private int clickX;
    private int clickY;
    private final java.util.Map<String, Long> toggledAt = new java.util.HashMap<>();
    private int clipTop = 0;
    private int clipBottom = Integer.MAX_VALUE;

    private final long openedAt = Mc.nowMs();
    private long closingAt;
    private long tabChangedAt = Mc.nowMs();
    private String status = "";
    private long statusAt;

    // geometria calculada en init()
    private int logoW, logoH, px, py, pw, ph, sideW, mainX, mainW, tabsY, cardsY, cardsH;

    public CreeperMenuScreen() {
        super(Component.literal("Creeper Client"));
        panel.setOnMove(h -> {
            ConfigManager.save();
            Mc.setScreen(new HudEditorScreen(h));
        });
    }

    @Override
    public boolean isPauseScreen() {
        return false; // el mundo sigue vivo detras del menu
    }

    @Override
    protected void init() {
        logoH = Math.max(28, Math.min(80, (int) (height * 0.2f)));
        logoW = logoH * LOGO_W / LOGO_H;
        int panelTop = 4 + (int) (logoH * 0.8f);
        pw = Math.min(width - 16, 620);
        px = (width - pw) / 2;
        py = panelTop;
        ph = Math.max(150, Math.min(height - panelTop - 8, 330));
        sideW = Math.max(86, pw / 5);
        mainX = px + sideW + 6;
        mainW = px + pw - 6 - mainX;
        tabsY = py + 26;
        cardsY = tabsY + 22;
        cardsH = py + ph - 6 - cardsY;

        int tabsLong = 0;
        for (Tab t : Tab.values()) {
            tabsLong += font.width(t.label) + 14 + 3;
        }
        narrowTabs = tabsLong + 56 > mainW;
        int tabsEnd = 0;
        for (Tab t : Tab.values()) {
            tabsEnd += font.width(narrowTabs ? t.shortLabel : t.label) + 14 + 3;
        }
        int searchW = Math.max(40, Math.min(110, mainW - tabsEnd - 4));
        search = new EditBox(font, px + pw - 6 - searchW, tabsY, searchW, 14, Component.literal("search"));
        search.setHint(Component.literal("search"));
        search.setMaxLength(24);
        search.setValue(query);
        search.setResponder(text -> {
            query = text.toLowerCase(Locale.ROOT).trim();
            scroll = 0;
            tabChangedAt = Mc.nowMs();
        });
        addRenderableWidget(search);
    }

    // ---------------------------------------------------------------- animacion

    private float animation() {
        if (!VisualSettings.animations.get()) {
            return closingAt != 0 ? 0f : 1f;
        }
        long now = Mc.nowMs();
        float t;
        if (closingAt != 0) {
            t = 1f - Math.min(1f, (now - closingAt) / (float) CLOSE_MS);
        } else {
            t = Math.min(1f, (now - openedAt) / (float) OPEN_MS);
        }
        return t * t * (3f - 2f * t); // smoothstep
    }

    private static int fade(int argb, float f) {
        int a = (int) (((argb >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, f)));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    private void requestClose() {
        if (closingAt == 0) {
            closingAt = Mc.nowMs();
            ConfigManager.save();
            if (!VisualSettings.animations.get()) {
                Mc.setScreen(null);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (closingAt != 0 && Mc.nowMs() - closingAt >= CLOSE_MS) {
            Mc.setScreen(null);
        }
    }

    @Override
    public void onClose() {
        if (panel.visible() && panel.isOpen()) {
            panel.close(); // ESC cierra primero la ventana de OPTIONS
            return;
        }
        requestClose();
    }

    // ---------------------------------------------------------------- dibujo

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        hits.clear();
        tipModule = null;
        // La busqueda solo existe en las pestanas de modulos y fuera de la pagina OPTIONS de un modulo.
        boolean searchUsable = tab != Tab.APPEARANCE && !panel.visible();
        search.visible = searchUsable;
        search.active = searchUsable;
        if (!searchUsable && search.isFocused()) {
            setFocused(null);
        }
        clipTop = 0;
        clipBottom = Integer.MAX_VALUE;
        float anim = animation();
        int accent = VisualSettings.tint(Theme.accent());

        // El mundo real se ve detras: solo un oscurecido suave, sin desenfoque ni captura estatica.
        g.fill(0, 0, width, height, fade(0x70000000, anim));

        drawCreepers(g, anim);
        drawLogo(g, anim);

        // panel con marco verde
        g.fill(px, py, px + pw, py + ph, fade(PANEL_BG, anim * VisualSettings.panelOpacity.get() / 100f));
        drawFrame(g, anim, accent);
        drawHeader(g, mx, my, anim, accent);
        drawSidebar(g, mx, my, anim, accent);
        drawTabs(g, mx, my, anim, accent);

        if (tab == Tab.APPEARANCE) {
            drawVisual(g, mx, my, anim, accent);
        } else {
            drawCards(g, mx, my, anim, accent);
        }
        drawCornerHeads(g, anim, accent);
        drawClickEffect(g, accent);
        if (tipModule != null && !panel.visible() && closingAt == 0) {
            drawTooltip(g, mx, my, accent);
        }
        // ventana de OPTIONS del modulo: modal, por encima de todo
        panel.render(g, font, minecraft, width, height, mx, my, accent);
    }

    /**
     * Creepers laterales (tus imagenes, sin deformar). Se colocan en el hueco libre entre el borde de la pantalla
     * y el panel; si no cabe con el tamano pedido se reducen, y si quedarian minusculos no se dibujan.
     */
    private void drawCreepers(GuiGraphicsExtractor g, float anim) {
        if (!VisualSettings.sideCreepers.get()) {
            return;
        }
        int baseH = Math.min((int) (height * 0.45f), 170);
        int target = Math.max(1, baseH * VisualSettings.creeperSize.get() / 100);
        int slide = (int) ((1f - anim) * 30);
        int bob = VisualSettings.animations.get() ? Math.round((float) Math.sin(Mc.nowMs() / 700.0) * 1.5f) : 0;
        int margin = 4;

        int availL = px - margin * 2;
        int hl = Math.min(target, availL * LEFT_H / LEFT_W);
        if (hl >= 40) {
            int wl = hl * LEFT_W / LEFT_H;
            g.blit(RenderPipelines.GUI_TEXTURED, CREEPER_LEFT, px - wl - margin - slide, height - hl - 2 + bob, 0, 0, wl, hl, LEFT_W, LEFT_H, LEFT_W, LEFT_H);
        }
        int availR = width - (px + pw) - margin * 2;
        int hr = Math.min(target, availR * RIGHT_H / RIGHT_W);
        if (hr >= 40) {
            int wr = hr * RIGHT_W / RIGHT_H;
            g.blit(RenderPipelines.GUI_TEXTURED, CREEPER_RIGHT, px + pw + margin + slide, height - hr - 2 - bob, 0, 0, wr, hr, RIGHT_W, RIGHT_H, RIGHT_W, RIGHT_H);
        }
    }

    /** Marco verde: halo suave (brillo), borde definido, linea interior oscura y adornos pixelados. */
    private void drawFrame(GuiGraphicsExtractor g, float anim, int accent) {
        float glow = VisualSettings.borderGlow.get() / 100f;
        float pulse = VisualSettings.animations.get() ? 0.85f + 0.15f * (float) Math.sin(Mc.nowMs() / 900.0) : 1f;
        float k = glow * pulse * anim;
        float[] halo = {0.35f, 0.20f, 0.10f};
        for (int i = 3; i >= 1; i--) {
            g.outline(px - i, py - i, pw + 2 * i, ph + 2 * i, fade(accent, k * halo[i - 1]));
        }
        g.outline(px, py, pw, ph, fade(accent, anim));
        g.outline(px + 1, py + 1, pw - 2, ph - 2, fade(VisualSettings.tint(GREEN_DARK), anim));
        // adornos pixelados a lo largo de los bordes (lejos de las esquinas, donde van las cabezas)
        int step = 20;
        for (int i = 0, x = px + 24; x < px + pw - 24; x += step, i++) {
            int c = i % 3 == 0 ? accent : (i % 3 == 1 ? VisualSettings.tint(GREEN_DARK) : 0);
            if (c != 0) {
                g.fill(x, py - 2, x + 3, py, fade(c, anim));
                g.fill(x, py + ph, x + 3, py + ph + 2, fade(c, anim));
            }
        }
        for (int i = 0, y = py + 24; y < py + ph - 24; y += step, i++) {
            int c = i % 3 == 0 ? VisualSettings.tint(GREEN_DARK) : (i % 3 == 1 ? accent : 0);
            if (c != 0) {
                g.fill(px - 2, y, px, y + 3, fade(c, anim));
                g.fill(px + pw, y, px + pw + 2, y + 3, fade(c, anim));
            }
        }
    }

    /** Cabezas de Creeper en las cuatro esquinas, con brillo al abrir y ciclo de explosion (si esta activado). */
    private void drawCornerHeads(GuiGraphicsExtractor g, float anim, int accent) {
        if (!VisualSettings.cornerHeads.get()) {
            return;
        }
        int size = HEAD_SIZE;
        int off = size / 2; // la mitad queda fuera del panel: no pisa el contenido (que empieza a 6 px del borde)
        int[][] pos = {
                {px - off, py - off},
                {px + pw - size + off, py - off},
                {px - off, py + ph - size + off},
                {px + pw - size + off, py + ph - size + off}};
        long elapsed = Mc.nowMs() - openedAt;
        boolean animated = VisualSettings.animations.get() && closingAt == 0;
        for (int i = 0; i < 4; i++) {
            int x = pos[i][0];
            int y = pos[i][1];
            if (animated && elapsed < 700) {
                float k = 1f - elapsed / 700f;
                g.fill(x - 2, y - 2, x + size + 2, y + size + 2, fade(accent, 0.5f * k * anim));
            }
            HeadAnimation.State st = animated && VisualSettings.explodingHeads.get() ? HeadAnimation.at(elapsed, i) : HeadAnimation.IDLE;
            int cx = x + size / 2;
            int cy = y + size / 2;
            if (st.visible()) {
                int sz = Math.max(1, Math.round(size * st.size()));
                int hx = cx - sz / 2;
                int hy = cy - sz / 2;
                g.blit(RenderPipelines.GUI_TEXTURED, CREEPER_HEAD, hx, hy, 0, 0, sz, sz, HEAD_TEX, HEAD_TEX, HEAD_TEX, HEAD_TEX);
                g.outline(hx, hy, sz, sz, fade(0xFF0A0A0A, anim));
                if (st.flash() > 0f) {
                    g.fill(hx, hy, hx + sz, hy + sz, fade(0xFFFFFFFF, st.flash()));
                }
            } else {
                drawExplosion(g, cx, cy, st.boom());
            }
        }
    }

    private static final int[] BOOM_COLORS = {0xFF35D235, 0xFF1E8C1E, 0xFF0A0A0A, 0xFF9AA39C};

    /** Estallido en pixeles: anillo blanco que se expande y 12 particulas que salen despedidas y se desvanecen. */
    private void drawExplosion(GuiGraphicsExtractor g, int cx, int cy, float p) {
        float ease = 1f - (1f - p) * (1f - p);
        int half = 3 + Math.round(10 * ease);
        g.outline(cx - half, cy - half, half * 2, half * 2, fade(0xFFFFFFFF, 1f - p));
        for (int i = 0; i < 12; i++) {
            double angle = Math.toRadians(i * 30 + (i % 2) * 15);
            float dist = (5 + 5 * (i % 3)) * ease;
            int x = cx + (int) Math.round(Math.cos(angle) * dist);
            int y = cy + (int) Math.round(Math.sin(angle) * dist);
            g.fill(x - 1, y - 1, x + 1, y + 1, fade(BOOM_COLORS[i % BOOM_COLORS.length], 1f - p));
        }
    }

    /** Pequeno anillo que se expande donde se pulsa (se omite con Animations desactivado). */
    private void drawClickEffect(GuiGraphicsExtractor g, int accent) {
        if (!VisualSettings.animations.get() || clickAt == 0) {
            return;
        }
        long d = Mc.nowMs() - clickAt;
        if (d < 220) {
            float k = d / 220f;
            int r = 2 + Math.round(10 * k);
            g.outline(clickX - r, clickY - r, r * 2, r * 2, fade(accent, 1f - k));
        }
    }

    /** Pestana APPEARANCE: los ajustes visuales, con scroll y boton para restablecer el diseno original. */
    private void drawVisual(GuiGraphicsExtractor g, int mx, int my, float anim, int accent) {
        List<Setting<?>> settings = VisualSettings.all();
        int rowH = 22;
        float maxScroll = Math.max(0, settings.size() * rowH + 22 - cardsH);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        g.enableScissor(mainX, cardsY, mainX + mainW, cardsY + cardsH);
        clipTop = cardsY;
        clipBottom = cardsY + cardsH;
        int row = cardsY - (int) scroll;
        for (Setting<?> s : settings) {
            drawSettingRow(g, mx, my, s, mainX, row, mainW - 10, accent);
            row += rowH;
        }
        smallButton(g, mx, my, mainX, row + 2, 130, 14, "RESET DESIGN", 0xFF3A1F27, () -> {
            VisualSettings.resetAll();
            setStatus("Diseno original restaurado");
        });
        g.disableScissor();
        clipTop = 0;
        clipBottom = Integer.MAX_VALUE;
    }

    private void drawLogo(GuiGraphicsExtractor g, float anim) {
        int y = 4 - (int) ((1f - anim) * (logoH + 8));
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, (width - logoW) / 2, y, 0, 0, logoW, logoH, LOGO_W, LOGO_H, LOGO_W, LOGO_H);
    }

    private void drawHeader(GuiGraphicsExtractor g, int mx, int my, float anim, int accent) {
        Icons.creeperFace(g, px + 8, py + 6, 2, accent);
        g.text(font, "CREEPER CLIENT", px + 30, py + 9, fade(TEXT, anim), false);
        int active = 0;
        for (Module mod : ModuleManager.all()) {
            if (mod.enabled()) {
                active++;
            }
        }
        g.text(font, active + " ACTIVE", px + 30 + font.width("CREEPER CLIENT") + 8, py + 9, fade(accent, anim), false);
        if (!status.isEmpty() && Mc.nowMs() - statusAt < 5000) {
            int sw = font.width(status);
            g.text(font, status, px + pw - 30 - sw, py + 9, fade(accent, anim), false);
        }
        int bx = px + pw - 22;
        int by = py + 5;
        boolean hover = inside(mx, my, bx, by, 16, 16);
        g.fill(bx, by, bx + 16, by + 16, hover ? 0xFF3A433C : 0xFF222923);
        g.outline(bx, by, 16, 16, 0xFF4A554C);
        g.text(font, "x", bx + 6, by + 4, TEXT, false);
        hits.add(new Hit(bx, by, 16, 16, 0, Integer.MAX_VALUE, this::requestClose, null));
    }

    private void drawSidebar(GuiGraphicsExtractor g, int mx, int my, float anim, int accent) {
        int sx = px + 6;
        int sy = py + 26;
        int sw = sideW - 4;
        g.text(font, "PROFILES", sx + 2, sy - 1, fade(TEXT_DIM, anim), false);
        int row = sy + 11;
        for (String name : ConfigManager.profiles()) {
            boolean active = name.equals(ConfigManager.activeProfile());
            boolean hover = inside(mx, my, sx, row, sw, 16);
            g.fill(sx, row, sx + sw, row + 16, hover ? 0xFF262E28 : 0xFF1B211C);
            if (active) {
                g.outline(sx, row, sw, 16, accent);
            }
            g.text(font, trim(name, sw - 8), sx + 4, row + 4, active ? TEXT : TEXT_DIM, false);
            final String profile = name;
            hits.add(new Hit(sx, row, sw, 16, 0, Integer.MAX_VALUE,
                    () -> {
                        if (ConfigManager.switchProfile(profile)) {
                            setStatus("Perfil: " + profile);
                            panel.close();
                        }
                    },
                    () -> setStatus(ConfigManager.deleteProfile(profile) ? "Perfil eliminado" : "No se puede eliminar")));
            row += 18;
            if (row > py + ph - 101) {
                break;
            }
        }
        // botones inferiores
        int by = py + ph - 95;
        int half = (sw - 2) / 2;
        smallButton(g, mx, my, sx, by, half, 14, "EXPORT", 0xFF263027, () -> {
            try {
                Path p = ConfigManager.exportActive();
                setStatus("Exportado: " + p.getFileName());
            } catch (java.io.IOException e) {
                setStatus("Error al exportar");
            }
        });
        smallButton(g, mx, my, sx + half + 2, by, half, 14, "IMPORT", 0xFF263027, () -> {
            int n = ConfigManager.importAll();
            setStatus(n == 0 ? "Nada en imports/" : "Importados: " + n);
        });
        smallButton(g, mx, my, sx, by + 17, sw, 14, "THEME: " + Theme.name(), 0xFF263027, () -> ConfigManager.setTheme(ConfigManager.theme() + 1));
        smallButton(g, mx, my, sx, by + 34, sw, 14, "SAVE AS NEW PROFILE", 0xFF1F3A22, () -> {
            panel.close();
            setStatus("Creado: " + ConfigManager.createProfile());
        });
        smallButton(g, mx, my, sx, by + 51, sw, 14, "EDIT HUD LAYOUT", accent & 0x00FFFFFF | 0xFF000000, () -> {
            ConfigManager.save();
            Mc.setScreen(new HudEditorScreen());
        });
        smallButton(g, mx, my, sx, by + 68, sw, 14, "HUD CONFIG", 0xFF1F5A24, () -> {
            ConfigManager.save();
            Mc.setScreen(new HudConfigScreen(this));
        });
    }

    private void smallButton(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int h, String label, int bg, Runnable action) {
        boolean hover = inside(mx, my, x, y, w, h);
        int base = (bg & 0x00FFFFFF) | 0xFF000000;
        g.fill(x, y, x + w, y + h, hover ? brighten(base) : base);
        centered(g, trim(label, w - 4), x + w / 2, y + (h - font.lineHeight) / 2 + 1, TEXT);
        hits.add(new Hit(x, y, w, h, clipTop, clipBottom, action, null));
    }

    private void drawTabs(GuiGraphicsExtractor g, int mx, int my, float anim, int accent) {
        int x = mainX;
        for (Tab t : Tab.values()) {
            String tabLabel = narrowTabs ? t.shortLabel : t.label;
            int w = font.width(tabLabel) + 14;
            boolean selected = t == tab;
            boolean hover = inside(mx, my, x, tabsY, w, 14);
            int bg = selected ? accent : (hover ? 0xFF2F3A31 : 0xFF222A24);
            g.fill(x, tabsY, x + w, tabsY + 14, fade(bg, anim));
            centered(g, tabLabel, x + w / 2, tabsY + 3, selected ? 0xFF06120A : fade(TEXT, anim));
            final Tab target = t;
            hits.add(new Hit(x, tabsY, w, 14, 0, Integer.MAX_VALUE, () -> {
                tab = target;
                panel.close();
                scroll = 0;
                tabChangedAt = Mc.nowMs();
            }, null));
            x += w + 3;
        }
    }

    private List<Module> filtered() {
        List<Module> list = new ArrayList<>();
        for (Module m : ModuleManager.all()) {
            boolean inTab = switch (tab) {
                case ALL -> true;
                case NEW -> m.isNew;
                case HUD -> m.category == Module.Category.HUD;
                case SERVER -> m.category == Module.Category.SERVER;
                case MECHANIC -> m.category == Module.Category.MECHANIC;
                case APPEARANCE -> false;
            };
            if (inTab && (query.isEmpty() || m.name.toLowerCase(Locale.ROOT).contains(query) || m.id.contains(query))) {
                list.add(m);
            }
        }
        return list;
    }

    private static final int CARD_H = 78;
    private static final int CARD_MIN_W = 108;

    private void drawCards(GuiGraphicsExtractor g, int mx, int my, float anim, int accent) {
        List<Module> modules = filtered();
        int gap = 6;
        int avail = mainW - 10;
        int cols = Math.max(1, (avail + gap) / (CARD_MIN_W + gap));
        int cw = Math.min(140, (avail - (cols - 1) * gap) / cols);
        int chh = CARD_H;
        int gridW = cols * cw + (cols - 1) * gap;
        int gx = mainX + Math.max(0, (avail - gridW) / 2);
        int rows = (modules.size() + cols - 1) / cols;
        float maxScroll = Math.max(0, rows * (chh + gap) - cardsH);
        scroll = Math.max(0, Math.min(maxScroll, scroll));

        if (modules.isEmpty()) {
            String msg = query.isEmpty() ? "No hay modulos en esta categoria." : "Sin resultados para \"" + query + "\".";
            centered(g, msg, mainX + mainW / 2, cardsY + 20, TEXT_DIM);
            return;
        }

        g.enableScissor(mainX, cardsY, mainX + mainW, cardsY + cardsH);
        clipTop = cardsY;
        clipBottom = cardsY + cardsH;
        long now = Mc.nowMs();
        for (int i = 0; i < modules.size(); i++) {
            Module m = modules.get(i);
            float rise = VisualSettings.animations.get() ? 1f - Math.max(0f, Math.min(1f, (now - tabChangedAt - i * 25L) / 180f)) : 0f;
            int x = gx + (i % cols) * (cw + gap);
            int y = cardsY + (i / cols) * (chh + gap) - (int) scroll + (int) (rise * 10);
            if (y + chh < cardsY || y > cardsY + cardsH) {
                continue;
            }
            drawCard(g, mx, my, m, x, y, cw, chh, accent, anim);
        }
        g.disableScissor();
        clipTop = 0;
        clipBottom = Integer.MAX_VALUE;

        if (maxScroll > 0) {
            int trackH = cardsH;
            int thumbH = Math.max(12, (int) (trackH * (cardsH / (cardsH + maxScroll))));
            int thumbY = cardsY + (int) ((trackH - thumbH) * (scroll / maxScroll));
            g.fill(mainX + mainW - 3, cardsY, mainX + mainW - 1, cardsY + trackH, 0xFF1B211C);
            g.fill(mainX + mainW - 3, thumbY, mainX + mainW - 1, thumbY + thumbH, accent);
        }
    }

    /**
     * Tarjeta compacta. Tres bandas que nunca se superponen:
     * icono (y+6 .. y+30), nombre y descripcion (y+33 .. y+53) y fila de botones pequenos (y+h-18 .. y+h-4).
     */
    private void drawCard(GuiGraphicsExtractor g, int mx, int my, Module m, int x, int y, int w, int h, int accent, float anim) {
        String reason = m.unavailableReason();
        boolean on = m.enabled() && reason == null;
        long now = Mc.nowMs();
        Long changed = toggledAt.get(m.id);
        boolean fx = VisualSettings.animations.get();
        float since = changed == null || !fx ? 1f : Math.min(1f, (now - changed) / 160f);
        float flash = changed == null || !fx ? 0f : Math.max(0f, 1f - (now - changed) / 350f);

        boolean hoverCard = inside(mx, my, x, y, w, h) && my >= clipTop && my < clipBottom;
        g.fill(x, y, x + w, y + h, fade(hoverCard ? 0xCC1F2822 : CARD_BG, anim));
        g.outline(x, y, w, h, on ? fade(accent, 0.8f) : (hoverCard ? fade(accent, 0.55f) : fade(VisualSettings.tint(0xFF1F5A24), anim)));
        if (hoverCard && VisualSettings.animations.get()) {
            g.outline(x - 1, y - 1, w + 2, h + 2, fade(accent, 0.25f));
        }
        if (flash > 0f) {
            g.outline(x - 1, y - 1, w + 2, h + 2, fade(0xFFFFFFFF, flash));
        }
        if (m.isNew) {
            g.fill(x + w - 13, y + 3, x + w - 3, y + 11, accent);
            g.text(font, "N", x + w - 10, y + 3, 0xFF06120A, false);
        }

        // 1) icono pequeno (24x24)
        Icons.draw(g, m.id, x + (w - 24) / 2, y + 6, 3, reason != null ? 0xFF6A706B : (on ? TEXT : 0xFFB5BDB7));
        // 2) nombre completo (recortado con ".." solo si no cabe; el tooltip muestra el nombre entero) + descripcion
        centered(g, trim(m.name, w - 8), x + w / 2, y + 33, TEXT);
        centered(g, trim(m.description, w - 8), x + w / 2, y + 44, TEXT_DIM);

        // 3) fila inferior: OPTIONS pequeno (solo si el modulo tiene ajustes) + interruptor compacto
        int by = y + h - 18;
        boolean hasOptions = !m.settings().isEmpty();
        int optW = hasOptions ? 44 : 0;
        int optX = x + 4;
        if (hasOptions) {
            boolean hoverOpt = inside(mx, my, optX, by, optW, 14);
            g.fill(optX, by, optX + optW, by + 14, hoverOpt ? 0xFF2F3A31 : 0xFF242C26);
            centered(g, "OPTIONS", optX + optW / 2, by + 3, TEXT);
            hits.add(new Hit(optX, by, optW, 14, clipTop, clipBottom, () -> {
                System.out.println("[CreeperClient] OPTIONS " + m.id);
                panel.open(m);
            }, null));
        }

        int tx = hasOptions ? optX + optW + 3 : optX;
        int tw = x + w - 4 - tx;
        boolean hoverTog = inside(mx, my, tx, by, tw, 14);
        int bg;
        String label;
        if (reason != null) {
            bg = 0xFF3A3F3B;
            label = reason;
        } else {
            float state = on ? since : 1f - since; // transicion suave entre rojo y verde
            bg = lerpColor(RED, accent, state);
            if (hoverTog) {
                bg = brighten(bg);
            }
            label = on ? "ENABLED" : "DISABLED";
        }
        g.fill(tx, by, tx + tw, by + 14, bg);
        centered(g, trim(label, tw - 2), tx + tw / 2, by + 3, on ? 0xFF06120A : TEXT);
        hits.add(new Hit(tx, by, tw, 14, clipTop, clipBottom, () -> toggleModule(m), null));

        if (inside(mx, my, x, y, w, h) && my >= clipTop && my < clipBottom) {
            tipModule = m;
        }
    }

    /** Unico punto por el que se activa/desactiva un modulo desde el menu: cambia el estado real y avisa. */
    private void toggleModule(Module m) {
        if (m.unavailableReason() != null) {
            setStatus(m.name + ": no disponible");
            return;
        }
        m.toggle();
        ConfigManager.save();
        toggledAt.put(m.id, Mc.nowMs());
        setStatus(m.name + (m.enabled() ? ": ENABLED" : ": DISABLED"));
    }

    private void drawTooltip(GuiGraphicsExtractor g, int mx, int my, int accent) {
        Module m = tipModule;
        List<String> lines = new ArrayList<>();
        lines.add(m.name);
        lines.addAll(wrap(m.description, 190));
        String reason = m.unavailableReason();
        if (reason != null && !reason.equals("N/A")) {
            lines.add("Estado: " + reason);
        }
        int tw = 0;
        for (String l : lines) {
            tw = Math.max(tw, font.width(l));
        }
        int bw = tw + 8;
        int bh = lines.size() * 10 + 6;
        int bx = Math.min(width - bw - 2, mx + 10);
        int by = Math.min(height - bh - 2, my + 10);
        g.fill(bx, by, bx + bw, by + bh, 0xF0101412);
        g.outline(bx, by, bw, bh, accent);
        for (int i = 0; i < lines.size(); i++) {
            g.text(font, lines.get(i), bx + 4, by + 4 + i * 10, i == 0 ? accent : TEXT, false);
        }
    }

    private List<String> wrap(String text, int maxWidth) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (font.width(candidate) > maxWidth && line.length() > 0) {
                out.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            out.add(line.toString());
        }
        return out;
    }

    private static int lerpColor(int a, int b, float t) {
        int r = (int) (((a >> 16) & 0xFF) * (1f - t) + ((b >> 16) & 0xFF) * t);
        int gr = (int) (((a >> 8) & 0xFF) * (1f - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1f - t) + (b & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (gr << 8) | bl;
    }

    // ---------------------------------------------------------------- filas de ajustes (pestana APPEARANCE)

    private void drawSettingRow(GuiGraphicsExtractor g, int mx, int my, Setting<?> s, int x, int y, int w, int accent) {
        g.fill(x, y, x + w, y + 20, 0xB0171C19);
        g.text(font, s.label, x + 6, y + 6, TEXT, false);
        int cx = x + w - 6;
        if (s instanceof Setting.Bool b) {
            int bw = 44;
            int bx = cx - bw;
            boolean on = b.get();
            boolean hover = inside(mx, my, bx, y + 3, bw, 14);
            g.fill(bx, y + 3, bx + bw, y + 17, on ? (hover ? brighten(accent) : accent) : (hover ? RED_HOVER : RED));
            centered(g, on ? "ON" : "OFF", bx + bw / 2, y + 6, on ? 0xFF06120A : TEXT);
            hits.add(new Hit(bx, y + 3, bw, 14, clipTop, clipBottom, b::toggle, null));
        } else if (s instanceof Setting.Int n) {
            int trackW = Math.max(60, Math.min(130, w / 2 - 20));
            String value = n.get() + n.suffix;
            int vw = font.width(value);
            int tx = cx - vw - 6 - trackW;
            g.fill(tx, y + 9, tx + trackW, y + 12, 0xFF2F3A31);
            int filled = (int) (trackW * n.fraction());
            g.fill(tx, y + 9, tx + filled, y + 12, accent);
            g.fill(tx + filled - 2, y + 5, tx + filled + 2, y + 16, TEXT);
            g.text(font, value, cx - vw, y + 6, TEXT, false);
            final int trackX = tx;
            final int trackWidth = trackW;
            hits.add(new Hit(tx - 3, y + 3, trackW + 6, 14, clipTop, clipBottom, () -> {
                draggingSlider = n;
                sliderX = trackX;
                sliderW = trackWidth;
            }, null));
        } else if (s instanceof Setting.Color c) {
            int sw = 11;
            int gapC = 2;
            int[] palette = c.palette();
            int total = palette.length * (sw + gapC);
            int sx = cx - total;
            for (int argb : palette) {
                g.fill(sx, y + 4, sx + sw, y + 4 + sw, argb);
                g.outline(sx, y + 4, sw, sw, 0x40FFFFFF);
                if (argb == c.get()) {
                    g.outline(sx - 1, y + 3, sw + 2, sw + 2, 0xFFFFFFFF);
                }
                final int pick = argb;
                hits.add(new Hit(sx, y + 4, sw, sw, clipTop, clipBottom, () -> c.set(pick), null));
                sx += sw + gapC;
            }
        } else if (s instanceof Setting.Choice ch) {
            int bw = Math.max(60, font.width(ch.name()) + 14);
            int bx = cx - bw;
            boolean hover = inside(mx, my, bx, y + 3, bw, 14);
            g.fill(bx, y + 3, bx + bw, y + 17, hover ? 0xFF3A463D : 0xFF2A332C);
            centered(g, ch.name(), bx + bw / 2, y + 6, TEXT);
            hits.add(new Hit(bx, y + 3, bw, 14, clipTop, clipBottom, ch::cycle, null));
        }
    }

    // ---------------------------------------------------------------- entrada

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (closingAt != 0) {
            return true;
        }
        if (panel.visible()) {
            panel.click(event.x(), event.y(), event.button());
            return true;
        }
        clickAt = Mc.nowMs();
        clickX = (int) event.x();
        clickY = (int) event.y();
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        setFocused(null);
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.contains(event.x(), event.y())) {
                Runnable action = event.button() == 1 && h.right() != null ? h.right() : (event.button() == 0 ? h.left() : null);
                if (action != null) {
                    action.run();
                    if (draggingSlider != null) {
                        updateSlider(event.x());
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (panel.drag(event.x())) {
            return true;
        }
        if (draggingSlider != null) {
            updateSlider(event.x());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (panel.release()) {
            return true;
        }
        if (draggingSlider != null) {
            draggingSlider = null;
            return true;
        }
        return super.mouseReleased(event);
    }

    private void updateSlider(double mouseX) {
        if (draggingSlider != null && sliderW > 0) {
            draggingSlider.setFraction((float) ((mouseX - sliderX) / sliderW));
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (panel.visible()) {
            return panel.scroll(mouseX, mouseY, scrollY);
        }
        if (mouseX >= mainX && mouseX <= mainX + mainW && mouseY >= cardsY && mouseY <= py + ph) {
            scroll -= (float) scrollY * 24f;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (CreeperClient.keyMenu.matches(event) && !search.isFocused()) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    // ---------------------------------------------------------------- utilidades

    private void setStatus(String text) {
        status = text;
        statusAt = Mc.nowMs();
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void centered(GuiGraphicsExtractor g, String text, int cx, int y, int color) {
        g.text(font, text, cx - font.width(text) / 2, y, color, false);
    }

    private String trim(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String s = text;
        while (s.length() > 1 && font.width(s + "..") > maxWidth) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "..";
    }

    private static int brighten(int argb) {
        int r = Math.min(255, ((argb >> 16) & 0xFF) + 28);
        int gr = Math.min(255, ((argb >> 8) & 0xFF) + 28);
        int b = Math.min(255, (argb & 0xFF) + 28);
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }
}
