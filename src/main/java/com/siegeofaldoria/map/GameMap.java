package com.siegeofaldoria.map;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.map.Tile.TileType;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Holds the grid of tiles and the enemy path.
 * Layout: 20 cols × 14 rows. Six levels with different paths.
 */
public class GameMap {

    private final Tile[][]    grid;
    private final List<int[]> path;

    private static final Color C_GRASS  = new Color(86, 130, 58);
    private static final Color C_GRASS2 = new Color(96, 145, 64);
    private static final Color C_PATH   = new Color(185, 155, 100);
    private static final Color C_PATH2  = new Color(170, 142, 88);
    private static final Color C_STONE  = new Color(130, 120, 115);
    private static final Color C_WATER  = new Color(70, 130, 180);

    // Swamp tint for level 4
    private static final Color C_SWAMP  = new Color(72, 105, 72);
    private static final Color C_SWAMP2 = new Color(80, 115, 78);
    // Volcanic rock for level 6
    private static final Color C_LAVA   = new Color(120, 50, 30);

    private final int level;

    public GameMap(int level) {
        this.level = level;
        grid = new Tile[Game.MAP_ROWS][Game.MAP_COLS];
        path = buildPath(level);
        initGrid(level);
    }

    // ── Path definitions ───────────────────────────────────────────────────
    private List<int[]> buildPath(int lvl) {
        return switch (lvl) {
            case 2  -> buildPathLevel2();
            case 3  -> buildPathLevel3();
            case 4  -> buildPathLevel4();
            case 5  -> buildPathLevel5();
            case 6  -> buildPathLevel6();
            default -> buildPathLevel1();
        };
    }

    /** Level 1 — Foret d'Aldoria : chemin en S */
    private List<int[]> buildPathLevel1() {
        List<int[]> p = new ArrayList<>();
        for (int c = 0; c <= 4; c++)   p.add(new int[]{c, 2});
        for (int r = 2; r <= 6; r++)   p.add(new int[]{4, r});
        for (int c = 4; c <= 10; c++)  p.add(new int[]{c, 6});
        for (int r = 6; r >= 2; r--)   p.add(new int[]{10, r});
        for (int c = 10; c <= 15; c++) p.add(new int[]{c, 2});
        for (int r = 2; r <= 11; r++)  p.add(new int[]{15, r});
        for (int c = 15; c < Game.MAP_COLS; c++) p.add(new int[]{c, 11});
        return deduplicate(p);
    }

    /** Level 2 — Plaines du Roi : courbes douces */
    private List<int[]> buildPathLevel2() {
        List<int[]> p = new ArrayList<>();
        for (int c = 0; c <= 6; c++)   p.add(new int[]{c, 7});
        for (int r = 7; r >= 2; r--)   p.add(new int[]{6, r});
        for (int c = 6; c <= 13; c++)  p.add(new int[]{c, 2});
        for (int r = 2; r <= 11; r++)  p.add(new int[]{13, r});
        for (int c = 13; c <= 17; c++) p.add(new int[]{c, 11});
        for (int r = 11; r >= 4; r--)  p.add(new int[]{17, r});
        for (int c = 17; c < Game.MAP_COLS; c++) p.add(new int[]{c, 4});
        return deduplicate(p);
    }

    /** Level 3 — Desert Brulant : serpentin vertical */
    private List<int[]> buildPathLevel3() {
        List<int[]> p = new ArrayList<>();
        for (int c = 0; c <= 3; c++)   p.add(new int[]{c, 12});
        for (int r = 12; r >= 3; r--)  p.add(new int[]{3, r});
        for (int c = 3; c <= 11; c++)  p.add(new int[]{c, 3});
        for (int r = 3; r <= 10; r++)  p.add(new int[]{11, r});
        for (int c = 11; c <= 16; c++) p.add(new int[]{c, 10});
        for (int r = 10; r >= 2; r--)  p.add(new int[]{16, r});
        for (int c = 16; c < Game.MAP_COLS; c++) p.add(new int[]{c, 2});
        return deduplicate(p);
    }

    /** Level 4 — Marecages Sombres : chemin tortueux */
    private List<int[]> buildPathLevel4() {
        List<int[]> p = new ArrayList<>();
        for (int c = 0; c <= 4; c++)   p.add(new int[]{c, 3});
        for (int r = 3; r <= 9; r++)   p.add(new int[]{4, r});
        for (int c = 4; c <= 11; c++)  p.add(new int[]{c, 9});
        for (int r = 9; r >= 2; r--)   p.add(new int[]{11, r});
        for (int c = 11; c <= 16; c++) p.add(new int[]{c, 2});
        for (int r = 2; r <= 12; r++)  p.add(new int[]{16, r});
        for (int c = 16; c < Game.MAP_COLS; c++) p.add(new int[]{c, 12});
        return deduplicate(p);
    }

    /** Level 5 — Forteresse : zigzag complexe */
    private List<int[]> buildPathLevel5() {
        List<int[]> p = new ArrayList<>();
        for (int c = 0; c <= 4; c++)   p.add(new int[]{c, 6});
        for (int r = 6; r >= 1; r--)   p.add(new int[]{4, r});
        for (int c = 4; c <= 9; c++)   p.add(new int[]{c, 1});
        for (int r = 1; r <= 11; r++)  p.add(new int[]{9, r});
        for (int c = 9; c <= 14; c++)  p.add(new int[]{c, 11});
        for (int r = 11; r >= 3; r--)  p.add(new int[]{14, r});
        for (int c = 14; c <= 18; c++) p.add(new int[]{c, 3});
        for (int r = 3; r <= 10; r++)  p.add(new int[]{18, r});
        for (int c = 18; c < Game.MAP_COLS; c++) p.add(new int[]{c, 10});
        return deduplicate(p);
    }

    /** Level 6 — Mont du Dragon : labyrinthe volcanique */
    private List<int[]> buildPathLevel6() {
        List<int[]> p = new ArrayList<>();
        for (int c = 0; c <= 3; c++)   p.add(new int[]{c, 12});
        for (int r = 12; r >= 4; r--)  p.add(new int[]{3, r});
        for (int c = 3; c <= 8; c++)   p.add(new int[]{c, 4});
        for (int r = 4; r <= 11; r++)  p.add(new int[]{8, r});
        for (int c = 8; c <= 13; c++)  p.add(new int[]{c, 11});
        for (int r = 11; r >= 1; r--)  p.add(new int[]{13, r});
        for (int c = 13; c <= 17; c++) p.add(new int[]{c, 1});
        for (int r = 1; r <= 8; r++)   p.add(new int[]{17, r});
        for (int c = 17; c < Game.MAP_COLS; c++) p.add(new int[]{c, 8});
        return deduplicate(p);
    }

    private List<int[]> deduplicate(List<int[]> raw) {
        List<int[]> out = new ArrayList<>();
        for (int[] wp : raw) {
            if (out.isEmpty()) { out.add(wp); continue; }
            int[] last = out.get(out.size() - 1);
            if (last[0] != wp[0] || last[1] != wp[1]) out.add(wp);
        }
        return out;
    }

    // ── Grid init ──────────────────────────────────────────────────────────
    private void initGrid(int lvl) {
        for (int r = 0; r < Game.MAP_ROWS; r++)
            for (int c = 0; c < Game.MAP_COLS; c++)
                grid[r][c] = new Tile(TileType.GRASS);

        for (int[] wp : path)
            grid[wp[1]][wp[0]] = new Tile(TileType.PATH);

        int[][] stones;
        int[][] waters;

        switch (lvl) {
            case 2 -> {
                stones = new int[][]{{2,4},{3,9},{8,4},{9,9},{14,5},{15,8},{18,2},{18,10},{1,12}};
                waters = new int[][]{{0,9},{0,10},{1,9},{8,6},{9,6},{15,12},{16,13},{4,5},{5,5}};
            }
            case 3 -> {
                stones = new int[][]{{1,7},{2,7},{5,5},{6,8},{8,6},{13,5},{14,8},{18,5},{19,7}};
                waters = new int[][]{{0,2},{0,3},{1,2},{1,3},{17,12},{18,12},{19,12},{5,11},{6,12}};
            }
            case 4 -> {
                stones = new int[][]{{1,5},{2,5},{6,5},{7,5},{13,5},{14,5},{1,11},{2,11},{17,8}};
                waters = new int[][]{{6,11},{7,11},{8,11},{8,5},{8,6},{14,9},{15,9},{0,6},{0,7}};
            }
            case 5 -> {
                stones = new int[][]{{2,3},{2,9},{6,4},{7,9},{11,4},{12,8},{15,5},{16,8},{1,12}};
                waters = new int[][]{{0,3},{0,4},{1,4},{7,6},{8,6},{11,7},{16,6},{17,11},{18,12}};
            }
            case 6 -> {
                stones = new int[][]{{1,7},{2,7},{5,1},{6,1},{10,6},{11,6},{15,4},{16,4},{1,9}};
                waters = new int[][]{{0,2},{5,8},{6,8},{10,3},{11,3},{14,8},{15,8},{18,11},{19,11}};
            }
            default -> { // level 1
                stones = new int[][]{{1,5},{2,5},{3,8},{7,3},{8,10},{12,4},{13,9},{17,5},{18,8}};
                waters = new int[][]{{0,8},{0,9},{1,8},{1,9},{18,1},{19,1},{18,2},{6,11},{7,12}};
            }
        }

        for (int[] s : stones)
            if (s[1] < Game.MAP_ROWS && s[0] < Game.MAP_COLS
                    && grid[s[1]][s[0]].getType() == TileType.GRASS)
                grid[s[1]][s[0]] = new Tile(TileType.STONE);

        for (int[] w : waters)
            if (w[1] < Game.MAP_ROWS && w[0] < Game.MAP_COLS
                    && grid[w[1]][w[0]].getType() == TileType.GRASS)
                grid[w[1]][w[0]] = new Tile(TileType.WATER);
    }

    // ── Draw ───────────────────────────────────────────────────────────────
    /** Palette d'un niveau. */
    private record Theme(Color ground1, Color ground2, Color path1, Color path2,
                         Color stone, Color water, Color deco) {}

    private static Theme themeFor(int lvl) {
        return switch (lvl) {
            case 2 -> new Theme(new Color(118, 150, 64), new Color(128, 160, 70), C_PATH, C_PATH2,
                                C_STONE, C_WATER, new Color(225, 205, 90));
            case 3 -> new Theme(new Color(214, 180, 112), new Color(205, 170, 104), new Color(170, 120, 70), new Color(160, 112, 64),
                                new Color(165, 120, 80), new Color(60, 150, 170), new Color(90, 140, 60));
            case 4 -> new Theme(C_SWAMP, C_SWAMP2, new Color(120, 105, 75), new Color(110, 96, 68),
                                new Color(90, 95, 85), new Color(50, 80, 60), new Color(150, 170, 90));
            case 5 -> new Theme(new Color(105, 110, 100), new Color(112, 118, 106), new Color(150, 145, 135), new Color(140, 135, 125),
                                new Color(80, 80, 90), new Color(70, 110, 150), new Color(130, 135, 120));
            case 6 -> new Theme(new Color(65, 55, 45), new Color(75, 62, 50), new Color(140, 80, 50), new Color(120, 68, 40),
                                C_LAVA, new Color(230, 90, 30), new Color(255, 140, 40));
            default -> new Theme(C_GRASS, C_GRASS2, C_PATH, C_PATH2, C_STONE, C_WATER, new Color(40, 90, 35));
        };
    }

    private java.awt.image.BufferedImage cache;

    // ── Tuiles Gemini optionnelles : 4 cases (sol, chemin, décor, eau) ─────
    private static String tileSheetFor(int lvl) {
        return switch (lvl) {
            case 1, 2 -> "/assets/tiles/forest.png";
            case 3    -> "/assets/tiles/desert.png";
            case 6    -> "/assets/tiles/volcano.png";
            default   -> null;
        };
    }

    /** [sol, chemin, décor, eau] ou null si la planche du niveau est absente. */
    private static java.awt.image.BufferedImage[] loadTiles(int lvl) {
        String p = tileSheetFor(lvl);
        if (p == null) return null;
        try (var in = GameMap.class.getResourceAsStream(p)) {
            if (in == null) return null;
            java.awt.image.BufferedImage sheet = javax.imageio.ImageIO.read(in);
            int s = sheet.getHeight();
            java.awt.image.BufferedImage[] t = new java.awt.image.BufferedImage[4];
            for (int i = 0; i < 4; i++) t[i] = sheet.getSubimage(i * s, 0, s, s);
            return t;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Dessine une case de chemin ou d'eau qui se raccorde à ses voisines du même type :
     * bras vers chaque voisine, angles arrondis aux virages, bord ombré côté herbe.
     */
    private void drawJoined(Graphics2D g2, java.awt.image.BufferedImage tex, int c, int r,
                            int px, int py, int ts, int m, int rad, TileType type,
                            Color edge, Color shine) {
        boolean n = same(c, r - 1, type), so = same(c, r + 1, type);
        boolean w = same(c - 1, r, type), e = same(c + 1, r, type);
        int o = 6; // les bras dépassent de la case : leur contour est coupé par le clip
        java.awt.geom.Area a = new java.awt.geom.Area(
            new java.awt.geom.RoundRectangle2D.Double(px + m, py + m, ts - 2 * m, ts - 2 * m, rad * 2, rad * 2));
        if (n)  a.add(new java.awt.geom.Area(new java.awt.Rectangle(px + m, py - o, ts - 2 * m, ts / 2 + o)));
        if (so) a.add(new java.awt.geom.Area(new java.awt.Rectangle(px + m, py + ts / 2, ts - 2 * m, ts / 2 + o)));
        if (w)  a.add(new java.awt.geom.Area(new java.awt.Rectangle(px - o, py + m, ts / 2 + o, ts - 2 * m)));
        if (e)  a.add(new java.awt.geom.Area(new java.awt.Rectangle(px + ts / 2, py + m, ts / 2 + o, ts - 2 * m)));
        // Coins intérieurs des zones larges (étang 2×2…)
        int h = ts / 2;
        if (n && w && same(c - 1, r - 1, type))  a.add(new java.awt.geom.Area(new java.awt.Rectangle(px - o, py - o, h + o, h + o)));
        if (n && e && same(c + 1, r - 1, type))  a.add(new java.awt.geom.Area(new java.awt.Rectangle(px + h, py - o, h + o, h + o)));
        if (so && w && same(c - 1, r + 1, type)) a.add(new java.awt.geom.Area(new java.awt.Rectangle(px - o, py + h, h + o, h + o)));
        if (so && e && same(c + 1, r + 1, type)) a.add(new java.awt.geom.Area(new java.awt.Rectangle(px + h, py + h, h + o, h + o)));

        Shape oldClip = g2.getClip();
        g2.clipRect(px, py, ts, ts);
        g2.setPaint(new TexturePaint(tex, new java.awt.Rectangle(0, 0, ts * 2, ts * 2)));
        g2.fill(a);
        Stroke oldStroke = g2.getStroke();
        g2.setColor(edge);
        g2.setStroke(new BasicStroke(3f));
        g2.draw(a);
        if (shine != null) {
            g2.setColor(shine);
            g2.setStroke(new BasicStroke(1f));
            java.awt.geom.AffineTransform at = java.awt.geom.AffineTransform.getTranslateInstance(0, 2);
            g2.draw(at.createTransformedShape(a));
        }
        g2.setStroke(oldStroke);
        g2.setClip(oldClip);
    }

    private boolean same(int c, int r, TileType type) {
        if (c < 0 || c >= Game.MAP_COLS || r < 0 || r >= Game.MAP_ROWS) return type == TileType.PATH; // le chemin sort de la carte
        return grid[r][c].getType() == type;
    }

    /** Remplit une case avec une texture raccordable, ancrée sur la carte (une répétition = 2 cases). */
    private static void fillTexture(Graphics2D g2, java.awt.image.BufferedImage tex, int px, int py, int ts) {
        g2.setPaint(new TexturePaint(tex, new java.awt.Rectangle(0, 0, ts * 2, ts * 2)));
        g2.fillRect(px, py, ts, ts);
    }

    public void draw(Graphics2D g2) {
        if (cache == null) cache = renderStatic();
        g2.drawImage(cache, 0, 0, null);
        drawAnimatedWater(g2);
    }

    private java.awt.image.BufferedImage renderStatic() {
        int ts = Game.TILE_SIZE;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(
                Game.MAP_COLS * ts, Game.MAP_ROWS * ts, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Theme th = themeFor(level);
        java.util.Random rnd = new java.util.Random(level * 7919L);
        java.awt.image.BufferedImage[] tiles = loadTiles(level);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        for (int r = 0; r < Game.MAP_ROWS; r++) {
            for (int c = 0; c < Game.MAP_COLS; c++) {
                int px = c * ts, py = r * ts;
                Tile tile = grid[r][c];
                boolean checker = (r + c) % 2 == 0;
                Color ground = checker ? th.ground1() : th.ground2();

                if (tiles != null) {
                    switch (tile.getType()) {
                        case GRASS -> {
                            fillTexture(g2, tiles[0], px, py, ts);
                            g2.setColor(new Color(0, 0, 0, 14));
                            g2.drawRect(px, py, ts - 1, ts - 1);
                        }
                        case PATH -> {
                            fillTexture(g2, tiles[0], px, py, ts);
                            drawJoined(g2, tiles[1], c, r, px, py, ts, 8, 14, TileType.PATH,
                                       level == 6 ? new Color(25, 22, 20, 160) : new Color(70, 45, 20, 120), null);
                        }
                        case STONE -> {
                            fillTexture(g2, tiles[0], px, py, ts);
                            g2.drawImage(tiles[2], px - 2, py - 4, ts + 4, ts + 4, null);
                        }
                        case WATER -> {
                            fillTexture(g2, tiles[0], px, py, ts);
                            drawJoined(g2, tiles[3], c, r, px, py, ts, 4, 16, TileType.WATER,
                                       level == 6 ? new Color(35, 25, 20, 230) : new Color(105, 80, 45, 220),
                                       level == 6 ? new Color(255, 170, 60, 110) : new Color(220, 240, 255, 90));
                        }
                    }
                    continue;
                }

                switch (tile.getType()) {
                    case GRASS -> {
                        g2.setColor(ground);
                        g2.fillRect(px, py, ts, ts);
                        // Petits décors (touffes, cailloux) purement visuels
                        int n = rnd.nextInt(3);
                        for (int i = 0; i < n; i++) {
                            int dx = 6 + rnd.nextInt(ts - 12), dy = 6 + rnd.nextInt(ts - 12);
                            g2.setColor(new Color(th.deco().getRed(), th.deco().getGreen(), th.deco().getBlue(), 120));
                            if (level == 3 || level == 5) g2.fillOval(px + dx, py + dy, 3, 2);
                            else {
                                g2.drawLine(px + dx, py + dy, px + dx - 2, py + dy - 4);
                                g2.drawLine(px + dx, py + dy, px + dx + 2, py + dy - 4);
                            }
                        }
                        g2.setColor(new Color(0, 0, 0, 18));
                        g2.drawRect(px, py, ts - 1, ts - 1);
                    }
                    case PATH -> {
                        g2.setColor(checker ? th.path1() : th.path2());
                        g2.fillRect(px, py, ts, ts);
                        g2.setColor(new Color(0, 0, 0, 25));
                        for (int i = 0; i < 4; i++)
                            g2.fillOval(px + 4 + rnd.nextInt(ts - 10), py + 4 + rnd.nextInt(ts - 10), 3, 3);
                        // Bordures du chemin côté terrain
                        g2.setColor(new Color(0, 0, 0, 45));
                        if (!isPath(c, r - 1)) g2.fillRect(px, py, ts, 3);
                        if (!isPath(c, r + 1)) g2.fillRect(px, py + ts - 3, ts, 3);
                        if (!isPath(c - 1, r)) g2.fillRect(px, py, 3, ts);
                        if (!isPath(c + 1, r)) g2.fillRect(px + ts - 3, py, 3, ts);
                    }
                    case STONE -> {
                        g2.setColor(ground);
                        g2.fillRect(px, py, ts, ts);
                        if (level == 1 || level == 2 || level == 4) {
                            // Arbre
                            g2.setColor(new Color(0, 0, 0, 50));
                            g2.fillOval(px + 8, py + 30, ts - 16, 12);
                            g2.setColor(new Color(90, 60, 30));
                            g2.fillRect(px + ts / 2 - 3, py + 24, 6, 14);
                            Color leaf = level == 4 ? new Color(60, 90, 55) : new Color(40, 105, 40);
                            g2.setColor(leaf);
                            g2.fillOval(px + 6, py + 4, ts - 12, ts - 18);
                            g2.setColor(leaf.brighter());
                            g2.fillOval(px + 12, py + 8, 12, 10);
                        } else {
                            Color sc = th.stone();
                            g2.setColor(new Color(0, 0, 0, 50));
                            g2.fillRoundRect(px + 8, py + 10, ts - 12, ts - 12, 10, 10);
                            g2.setColor(sc);
                            g2.fillRoundRect(px + 6, py + 6, ts - 12, ts - 12, 10, 10);
                            g2.setColor(sc.brighter());
                            g2.fillRoundRect(px + 10, py + 9, ts - 26, 8, 6, 6);
                            g2.setColor(sc.darker());
                            g2.drawRoundRect(px + 6, py + 6, ts - 12, ts - 12, 10, 10);
                        }
                    }
                    case WATER -> {
                        g2.setColor(th.water());
                        g2.fillRect(px, py, ts, ts);
                    }
                }
            }
        }

        // Entrée / sortie du chemin
        if (!path.isEmpty()) {
            int[] start = path.get(0), end = path.get(path.size() - 1);
            drawGate(g2, start[0] * ts, start[1] * ts, new Color(150, 40, 40), "Entree");
            drawGate(g2, end[0] * ts, end[1] * ts, new Color(60, 90, 170), "Sortie");
        }
        g2.dispose();
        return img;
    }

    private void drawGate(Graphics2D g2, int px, int py, Color c, String label) {
        int ts = Game.TILE_SIZE;
        g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 90));
        g2.fillRect(px, py, ts, ts);
        g2.setColor(c.brighter());
        g2.setStroke(new BasicStroke(2f));
        g2.drawRect(px + 1, py + 1, ts - 3, ts - 3);
        g2.setFont(new Font("SansSerif", Font.BOLD, 9));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(label, px + (ts - fm.stringWidth(label)) / 2, py + ts / 2 + 3);
    }

    private boolean isPath(int c, int r) {
        if (c < 0 || c >= Game.MAP_COLS || r < 0 || r >= Game.MAP_ROWS) return true; // bord de carte
        return grid[r][c].getType() == TileType.PATH;
    }

    private void drawAnimatedWater(Graphics2D g2) {
        int ts = Game.TILE_SIZE;
        double t = System.currentTimeMillis() / 1000.0;
        Color wc = themeFor(level).water().brighter();
        g2.setColor(new Color(wc.getRed(), wc.getGreen(), wc.getBlue(), 150));
        g2.setStroke(new BasicStroke(1.5f));
        for (int r = 0; r < Game.MAP_ROWS; r++)
            for (int c = 0; c < Game.MAP_COLS; c++) {
                if (grid[r][c].getType() != TileType.WATER) continue;
                int px = c * ts, py = r * ts;
                for (int i = 1; i <= 2; i++) {
                    int off = (int) ((t * 10 + c * 7 + i * 13) % (ts - 16));
                    int ly = py + i * ts / 3;
                    g2.drawLine(px + 4 + off, ly, px + 14 + off, ly);
                }
            }
    }

    // ── Queries ────────────────────────────────────────────────────────────
    public boolean isBuildable(int col, int row) {
        if (col < 0 || col >= Game.MAP_COLS || row < 0 || row >= Game.MAP_ROWS) return false;
        return grid[row][col].isBuildable();
    }

    public void setOccupied(int col, int row, boolean occupied) {
        if (col < 0 || col >= Game.MAP_COLS || row < 0 || row >= Game.MAP_ROWS) return;
        grid[row][col].setOccupied(occupied);
    }

    public Tile.TileType getTileType(int col, int row) {
        if (col < 0 || col >= Game.MAP_COLS || row < 0 || row >= Game.MAP_ROWS)
            return TileType.GRASS;
        return grid[row][col].getType();
    }

    public List<int[]> getPath() { return path; }
}
