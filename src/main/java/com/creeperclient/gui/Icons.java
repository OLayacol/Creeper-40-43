package com.creeperclient.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Map;

/** Iconos pixelados 8x8, uno distinto por modulo, dibujados con rectangulos (sin depender de texturas). */
public final class Icons {
    private static final String[] FALLBACK = {
            "########", "#......#", "#..##..#", "#.#..#.#", "#.#..#.#", "#..##..#", "#......#", "########"};

    private static final Map<String, String[]> BITMAPS = Map.ofEntries(
            Map.entry("fps", new String[]{"..####..", ".#....#.", "#...#..#", "#..#...#", "#.#....#", "#......#", "........", "########"}),
            Map.entry("cps", new String[]{"..####..", ".#.##.#.", "#..##..#", "#......#", "#......#", "#......#", ".#....#.", "..####.."}),
            Map.entry("coords", new String[]{"..####..", ".######.", ".##..##.", ".######.", "..####..", "...##...", "...##...", "....#..."}),
            Map.entry("direction", new String[]{"...##...", "..####..", ".#.##.#.", "##.##.##", ".#.##.#.", "..####..", "...##...", "........"}),
            Map.entry("ping", new String[]{"......#.", "......#.", "....#.#.", "....#.#.", "..#.#.#.", "..#.#.#.", "#.#.#.#.", "########"}),
            Map.entry("clock", new String[]{"..####..", ".#.##.#.", "#..##..#", "#..###.#", "#......#", "#......#", ".#....#.", "..####.."}),
            Map.entry("effects", new String[]{"..####..", "...##...", "...##...", "..####..", ".######.", "########", ".######.", "..####.."}),
            Map.entry("keystrokes", new String[]{"########", "#.#.#.##", "#......#", "#.####.#", "#......#", "#.####.#", "#......#", "########"}),
            Map.entry("armor", new String[]{"########", "#......#", "#......#", "#......#", ".#....#.", ".#....#.", "..#..#..", "...##..."}),
            Map.entry("performance", new String[]{"#.......", "#.....#.", "#...#.#.", "#.#.#.#.", "#.#.#.#.", "#.#.#.#.", "#.#.#.#.", "########"}),
            Map.entry("serverinfo", new String[]{"########", "#.####.#", "########", "........", "########", "#.####.#", "########", "........"}),
            Map.entry("togglesprint", new String[]{"...##...", "..####..", "...##...", ".######.", "#.####.#", "...##...", "..#..#..", ".#....#."}),
            Map.entry("togglesneak", new String[]{"........", "...##...", "..####..", "..####..", ".######.", ".######.", "########", "........"}),
            Map.entry("zoom", new String[]{"..####..", ".#....#.", "#......#", "#......#", ".#....#.", "..####.#", "......##", ".......#"}),
            Map.entry("fullbright", new String[]{"#..##..#", ".#.##.#.", "..####..", "########", "########", "..####..", ".#.##.#.", "#..##..#"}),
            Map.entry("particles", new String[]{"#...#...", "...#..#.", "..#...#.", "#...#...", ".#...#.#", "...#....", "#...#..#", "..#....."}),
            Map.entry("rendertweaks", new String[]{"########", "#......#", "#......#", "#......#", "########", "...##...", "..####..", "........"}),
            Map.entry("activemodules", new String[]{"########", "........", "######..", "........", "########", "........", "####....", "........"}),
            Map.entry("bedwars", new String[]{"........", "........", "#.......", "#.######", "########", "########", "#......#", "#......#"}),
            Map.entry("skyblock", new String[]{"........", "...###..", "..#####.", ".#######", "########", "########", ".######.", "........"}),
            Map.entry("replay", new String[]{"#.......", "###.....", "#####...", "#######.", "#######.", "#####...", "###.....", "#......."}),
            Map.entry("rewind", new String[]{"...#...#", "..##..##", ".###.###", "########", "########", ".###.###", "..##..##", "...#...#"})
    );

    private Icons() {
    }

    public static void draw(GuiGraphicsExtractor g, String id, int x, int y, int pixel, int argb) {
        String[] rows = BITMAPS.getOrDefault(id, FALLBACK);
        for (int row = 0; row < rows.length; row++) {
            String line = rows[row];
            for (int col = 0; col < line.length(); col++) {
                if (line.charAt(col) == '#') {
                    g.fill(x + col * pixel, y + row * pixel, x + (col + 1) * pixel, y + (row + 1) * pixel, argb);
                }
            }
        }
    }

    /** Cara de Creeper 8x8 para la cabecera del menu. */
    public static void creeperFace(GuiGraphicsExtractor g, int x, int y, int pixel, int accent) {
        g.fill(x, y, x + 8 * pixel, y + 8 * pixel, accent);
        int black = 0xFF0A0A0A;
        g.fill(x + pixel, y + 2 * pixel, x + 3 * pixel, y + 4 * pixel, black);
        g.fill(x + 5 * pixel, y + 2 * pixel, x + 7 * pixel, y + 4 * pixel, black);
        g.fill(x + 3 * pixel, y + 4 * pixel, x + 5 * pixel, y + 6 * pixel, black);
        g.fill(x + 2 * pixel, y + 5 * pixel, x + 3 * pixel, y + 7 * pixel, black);
        g.fill(x + 5 * pixel, y + 5 * pixel, x + 6 * pixel, y + 7 * pixel, black);
    }
}
