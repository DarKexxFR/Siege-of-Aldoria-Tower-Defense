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
    private final List<List<int[]>> paths;
    private final List<int[]> path; // chemin principal (paths.get(0))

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
        paths = buildPaths(level);
        path = paths.get(0);
        initGrid(level);
    }

    // ── Path definitions ───────────────────────────────────────────────────
    /** Tous les chemins du niveau : le principal, plus une entrée ou un raccourci secondaire. */
    private List<List<int[]>> buildPaths(int lvl) {
        List<int[]> a = buildPath(lvl);
        List<List<int[]>> out = new ArrayList<>();
        out.add(a);
        if (lvl == 3) {
            // Double entrée : une seconde colonne descend du nord et rejoint la route en (7,3)
            List<int[]> b = new ArrayList<>();
            for (int r = 0; r <= 2; r++) b.add(new int[]{7, r});
            b.addAll(from(a, 7, 3));
            out.add(b);
        } else if (lvl == 6) {
            // Fourche : un raccourci par la ligne 3 coupe le haut de la boucle nord puis rejoint la route
            List<int[]> b = new ArrayList<>(upTo(a, 13, 3));
            for (int c = 14; c <= 16; c++) b.add(new int[]{c, 3});
            b.addAll(from(a, 17, 3));
            out.add(b);
        } else if (lvl == 4) {
            // Fourche en (3,6) : le bras sud longe le marécage au plus court et retrouve la route en (16,9)
            List<int[]> b = new ArrayList<>(upTo(a, 3, 6));
            line(b, 3, 9);
            line(b, 16, 9);
            b.addAll(from(a, 16, 10));
            out.add(b);
        } else if (lvl == 5) {
            // Seconde brèche au sud-ouest, en miroir de la première ; les deux colonnes se rejoignent en (3,7)
            List<int[]> b = new ArrayList<>(List.of(new int[]{0, 12}));
            line(b, 13, 12);
            line(b, 13, 9);
            line(b, 3, 9);
            line(b, 3, 7);
            b.addAll(from(a, 4, 7));
            out.add(b);
        }
        return out;
    }

    /** Prolonge un chemin en ligne droite jusqu'à la case (c, r) comprise. */
    private static void line(List<int[]> p, int c, int r) {
        int[] at = p.get(p.size() - 1);
        int x = at[0], y = at[1];
        while (x != c || y != r) {
            x += Integer.signum(c - x);
            y += Integer.signum(r - y);
            p.add(new int[]{x, y});
        }
    }

    private static int indexOf(List<int[]> p, int c, int r) {
        for (int i = 0; i < p.size(); i++) if (p.get(i)[0] == c && p.get(i)[1] == r) return i;
        throw new IllegalStateException("case absente du chemin : " + c + "," + r);
    }
    private static List<int[]> from(List<int[]> p, int c, int r) { return p.subList(indexOf(p, c, r), p.size()); }
    private static List<int[]> upTo(List<int[]> p, int c, int r) { return p.subList(0, indexOf(p, c, r) + 1); }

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

    /** Level 4 — Marecages Sombres : la passerelle contourne le grand marécage par le nord et revient à l'ouest */
    private List<int[]> buildPathLevel4() {
        List<int[]> p = new ArrayList<>(List.of(new int[]{0, 6}));
        line(p, 3, 6);
        line(p, 3, 1);
        line(p, 16, 1);
        line(p, 16, 12);
        line(p, 0, 12);
        return p;
    }

    /** Level 5 — Forteresse : brèche nord-ouest, repli dans la cour, puis l'avenue jusqu'à la porte royale */
    private List<int[]> buildPathLevel5() {
        List<int[]> p = new ArrayList<>(List.of(new int[]{0, 2}));
        line(p, 13, 2);
        line(p, 13, 5);
        line(p, 3, 5);
        line(p, 3, 7);
        line(p, Game.MAP_COLS - 1, 7);
        return p;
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

        for (List<int[]> p : paths)
            for (int[] wp : p)
                grid[wp[1]][wp[0]] = new Tile(TileType.PATH);

        int[][] stones;
        int[][] waters;

        switch (lvl) {
            case 2 -> {
                // Bosquets, puits et ruine : voir scenes() ; un étang dans chaque U du chemin
                stones = new int[][]{{1,2},{2,2},{1,3},{2,3},{9,9},{10,9},{9,10},{10,10},{3,10},{4,10},{3,11},{4,11},
                                     {15,5},{15,6},{18,0},{19,0},{18,1},{19,1},{1,12},{2,12},{1,13},{2,13}};
                waters = new int[][]{{0,9},{0,10},{1,9},{9,4},{10,4},{9,5},{10,5},{15,13},{16,13},
                                     {3,5},{4,5}};
            }
            case 3 -> {
                // Campement, ruines, ossuaire et rocailles : voir scenes()
                stones = new int[][]{{5,7},{6,7},{7,7},{5,8},{6,8},{7,8},{13,5},{14,5},{15,5},{13,6},{14,6},{15,6},
                                     {18,6},{19,6},{18,7},{19,7},{0,7},{1,7},{0,8},{1,8},{13,1},{14,1}};
                waters = new int[][]{{0,2},{0,3},{1,2},{1,3},{17,12},{18,12},{19,12},{5,11},{6,11}};
            }
            case 4 -> {
                // Une case décorée est une case bloquée : tout le reste est constructible
                stones = new int[][]{{5,3},{6,3},{5,4},{13,3},{5,7},{6,7},{13,7},{14,7},{0,1},{1,1},{0,2},{1,2},
                                     {18,6},{19,6},{18,0},{19,0},{18,1},{19,1},{18,11},{19,11},{18,12},{19,12},{18,13},{19,13}};
                waters = rect(7, 3, 6, 5, rect(6, 4, 1, 3, rect(13, 4, 1, 3, rect(18, 3, 2, 2, new int[0][]))));
            }
            case 5 -> {
                stones = new int[][]{{14,0},{15,0},{14,1},{15,1},{14,12},{15,12},{14,13},{15,13},{0,6},{1,6},{0,7},{1,7},
                                     {0,8},{4,3},{8,3},{9,3},{10,10},{11,10},{15,6},{15,8}};
                waters = rect(16, 0, 2, Game.MAP_ROWS, new int[0][]); // la douve ; la route la franchit
            }
            case 6 -> {
                stones = new int[][]{{1,3},{1,7},{2,7},{5,1},{6,1},{10,6},{11,6},{15,4},{16,4},{1,9}};
                waters = new int[][]{{1,0},{1,1},{1,2},{5,8},{6,8},{10,3},{11,3},{15,7},{15,8},{18,11},{19,11}};
            }
            default -> { // level 1
                // Bosquets, campement et champ de tir : voir scenes()
                stones = new int[][]{{1,4},{0,5},{1,5},{2,5},{7,3},{8,3},{12,8},{13,8},{12,9},{13,9},{17,5},{18,5},{17,6},{18,6},
                                     {10,12},{11,12},{2,12},{3,12},{2,13},{3,13}};
                waters = new int[][]{{0,8},{0,9},{1,8},{1,9},{18,1},{19,1},{18,2},{6,11},{7,11},{6,12},{7,12}};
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

    /** Ajoute les cases d'un rectangle (colonne, ligne, largeur, hauteur) à une liste de cases. */
    private static int[][] rect(int c, int r, int w, int h, int[][] more) {
        int[][] out = java.util.Arrays.copyOf(more, more.length + w * h);
        for (int i = 0; i < w * h; i++) out[more.length + i] = new int[]{c + i % w, r + i / w};
        return out;
    }

    // ── Scènes composées à la main ─────────────────────────────────────────
    /** Objet d'une scène : image <thème>_obj_<nom>.png, pied posé en (x, y) exprimés en cases. */
    private record Item(String name, double x, double y, boolean mirror) {
        Item(String name, double x, double y) { this(name, x, y, false); }
    }

    private static List<Item> scenes(int lvl) {
        return switch (lvl) {
            case 1 -> List.of(
                // Bosquet de l'ouest
                new Item("tree_dark", 1.45, 4.85), new Item("tree", 0.60, 5.45), new Item("tree_warm", 2.40, 5.50, true),
                new Item("tree", 1.55, 5.90, true), new Item("fern", 2.55, 5.95),
                // Bosquet de la première boucle
                new Item("tree_dark", 7.95, 3.45), new Item("tree", 7.40, 3.90), new Item("tree_warm", 8.55, 3.95, true),
                new Item("mushrooms", 7.98, 4.00),
                // Campement
                new Item("tent", 12.75, 8.95), new Item("logs", 13.65, 8.80), new Item("campfire", 13.35, 9.50),
                new Item("bench", 12.55, 9.75), new Item("sacks", 13.75, 9.90),
                // Bosquet de l'est
                new Item("tree", 17.50, 5.75), new Item("tree_dark", 18.45, 5.85, true), new Item("beehive", 17.20, 6.60),
                new Item("tree_warm", 18.00, 6.75), new Item("tree", 18.75, 6.95, true),
                // Champ de tir
                new Item("target", 10.45, 12.75), new Item("bow_rack", 11.30, 12.90),
                // Bosquet du sud
                new Item("tree_dark", 2.60, 12.80), new Item("tree", 3.50, 13.05, true), new Item("tree_warm", 2.35, 13.75),
                new Item("stump", 3.35, 13.85));
            case 2 -> List.of(
                // Bosquet du nord-ouest
                new Item("tree", 1.45, 2.80), new Item("tree_dark", 2.45, 2.95, true), new Item("tree_warm", 1.15, 3.65),
                new Item("tree", 2.10, 3.85, true), new Item("bush", 2.75, 3.95),
                // Bosquet du centre
                new Item("tree_dark", 9.55, 9.75), new Item("tree", 10.50, 9.90, true), new Item("tree_warm", 10.05, 10.50),
                new Item("trunk", 10.55, 10.95), new Item("toadstools", 9.35, 10.85),
                // Halte du puits
                new Item("well", 3.55, 10.90), new Item("cart", 4.45, 11.10), new Item("sacks", 3.40, 11.65),
                new Item("barrel", 4.05, 11.75),
                // Ruine
                new Item("arch", 15.50, 6.10), new Item("standing_stone", 15.25, 6.80), new Item("fern", 15.80, 6.90),
                // Bosquet du nord-est
                new Item("tree_dark", 18.45, 0.95), new Item("tree", 19.40, 1.10, true), new Item("tree_warm", 18.90, 1.75),
                new Item("bush", 18.30, 1.90),
                // Bosquet du sud-ouest
                new Item("tree", 1.50, 12.75), new Item("tree_dark", 2.40, 12.95, true), new Item("tree_warm", 1.80, 13.65),
                new Item("rock", 2.65, 13.90));
            case 3 -> List.of(
                // Campement nomade, au bord de l'oasis
                new Item("palm", 5.35, 7.75), new Item("tent", 6.45, 7.90), new Item("rug", 7.50, 7.90),
                new Item("amphora", 5.40, 8.55), new Item("campfire", 6.45, 8.65), new Item("dates", 7.30, 8.60),
                new Item("jar", 5.75, 8.85), new Item("crate", 7.65, 8.90),
                // Ruines ensablées
                new Item("arch", 13.70, 5.75), new Item("obelisk", 14.90, 5.90), new Item("column", 15.50, 6.45),
                new Item("ruins", 13.45, 6.65), new Item("broken_vase", 14.05, 6.85), new Item("anubis", 14.75, 6.97),
                // Ossuaire
                new Item("dead_tree", 18.55, 6.80), new Item("horned_skull", 19.40, 6.95), new Item("ribs", 18.75, 7.70),
                new Item("bones", 19.50, 7.75), new Item("buried", 19.30, 7.98),
                // Rocailles et cactus
                new Item("mesa", 0.65, 7.85), new Item("cactus", 1.55, 7.90), new Item("barrel_cactus", 0.50, 8.70),
                new Item("cairn", 1.35, 8.75), new Item("tumbleweed", 1.80, 8.95),
                new Item("cactus", 13.45, 1.75), new Item("barrel_cactus", 14.20, 1.70), new Item("tumbleweed", 14.70, 1.85));
            case 4 -> List.of(
                // Bosquet de la rive nord-ouest
                new Item("dead_tree", 5.55, 3.85), new Item("broken_trunk", 6.45, 3.75, true),
                new Item("brambles", 6.05, 4.15), new Item("root_stump", 5.35, 4.80),
                // Bosquet de la rive sud-est
                new Item("dead_tree", 14.45, 7.55, true), new Item("mossy_stump", 13.65, 7.75), new Item("brambles", 14.55, 7.95),
                // Rocher et roseaux au nord-est, ponton au sud-ouest
                new Item("rock", 13.50, 3.80), new Item("reeds", 13.05, 3.98),
                new Item("dock", 6.30, 7.70), new Item("lantern", 5.60, 7.75, true),
                // Ossements
                new Item("dead_tree", 19.40, 11.85, true), new Item("broken_trunk", 18.55, 11.95), new Item("brambles", 19.05, 12.15),
                new Item("skull_pike", 19.50, 12.75), new Item("ribs", 18.50, 12.95), new Item("horned_skull", 19.30, 13.30),
                new Item("bones", 18.60, 13.60),
                // Bois mort du coin nord-est
                new Item("dead_tree", 18.55, 1.35), new Item("dead_tree", 19.45, 1.15, true), new Item("root_stump", 19.25, 1.85),
                new Item("brambles", 18.45, 1.90),
                // Coupe de bois
                new Item("logs", 0.75, 1.85), new Item("stump", 1.60, 2.00), new Item("hollow_log", 0.90, 2.60),
                new Item("glow", 1.65, 2.65),
                // Près de la petite mare
                new Item("dead_tree", 19.15, 6.80), new Item("glow", 18.55, 6.92),
                // Sur l'eau
                new Item("boat", 10.75, 5.55), new Item("lily", 8.30, 6.30));
            case 5 -> List.of(
                // Garnison
                new Item("crate", 14.35, 0.95), new Item("tent", 15.15, 1.25), new Item("table", 14.50, 1.80),
                new Item("barrel", 15.45, 1.75),
                // Artillerie
                new Item("cannon", 14.75, 12.90), new Item("balls", 15.55, 13.10), new Item("sandbags", 14.60, 13.65),
                new Item("ammo", 15.40, 13.80),
                // Gravats entre les deux brèches
                new Item("ruined_wall", 0.95, 6.95), new Item("blocks", 1.50, 7.65), new Item("wheel", 0.70, 7.80),
                new Item("rubble", 0.65, 8.55),
                // Puits de la cour
                new Item("well", 9.35, 3.85), new Item("bench", 8.50, 3.85), new Item("bucket", 8.90, 3.98),
                // La brèche nord a cédé la première : gravats et étendard tombé dans sa boucle
                new Item("torn_flag", 4.70, 3.70), new Item("rubble", 4.45, 3.95),
                // Forge
                new Item("rack", 11.40, 10.80), new Item("anvil", 10.50, 10.85), new Item("shields", 10.95, 10.98),
                // Les statues gardent la tête de pont
                new Item("statue", 15.50, 6.85), new Item("statue", 15.50, 8.85, true));
            case 6 -> List.of(
                // Éboulis aux deux bouts de la crevasse
                new Item("obstacle4", 1.40, 0.92), new Item("obstacle12", 1.25, 3.10), new Item("obstacle4", 1.80, 3.22, true));
            default -> List.of();
        };
    }

    /** Traces au sol, à plat sous la route et les tours : elles ne bloquent aucune case. */
    private static List<Item> marks(int lvl) {
        if (lvl != 5) return List.of();
        return List.of(
            // Autour de la brèche nord, la plus pilonnée
            new Item("mark_impact1", 3.70, 2.10), new Item("mark_crack1", 2.30, 4.60), new Item("mark_impact2", 6.45, 4.55),
            new Item("mark_impact3", 11.60, 4.50), new Item("mark_crack2", 5.60, 1.55), new Item("obj_debris", 1.90, 4.10),
            new Item("obj_polearms", 6.30, 1.70),
            // Quelques coups isolés au sud et sur l'avenue
            new Item("mark_impact2", 6.60, 11.75, true), new Item("mark_crack1", 11.70, 9.05, true), new Item("mark_crack2", 14.90, 10.40),
            new Item("obj_debris", 4.55, 10.70, true));
    }

    /** Niveaux dont tout le décor est composé à la main ; les autres gardent des objets répartis automatiquement. */
    private static boolean composed(int lvl) { return lvl <= 5; }

    /** Image d'un objet de scène : <thème>_obj_<nom>, sinon <thème>_<nom> ; « tree… » est l'arbre du thème en trois teintes. */
    private java.awt.image.BufferedImage sprite(String name) {
        String theme = tileThemeFor(level);
        if (name.startsWith("tree")) {
            java.awt.image.BufferedImage d = optTile(theme + "_deco");
            if (d == null) return null;
            int size = name.equals("tree") ? 64 : name.equals("tree_dark") ? 70 : 58;
            java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(name.equals("tree") ? d : name.equals("tree_dark") ? tint(d, 0.82, 0.88, 0.80) : tint(d, 1.08, 1.03, 0.88),
                    0, 0, size, size, null);
            g.dispose();
            return out;
        }
        java.awt.image.BufferedImage d = optTile(theme + "_obj_" + name);
        return d != null ? d : optTile(theme + "_" + name);
    }

    /** Dessine les scènes du niveau, les objets du fond d'abord : ceux de devant recouvrent un peu leurs voisins. */
    private void drawScenes(Graphics2D g2, List<Item> items) {
        int ts = Game.TILE_SIZE;
        List<Item> sorted = new ArrayList<>(items);
        sorted.sort(java.util.Comparator.comparingDouble(Item::y));
        for (Item it : sorted) {
            java.awt.image.BufferedImage d = sprite(it.name());
            if (d == null) continue;
            int w = d.getWidth(), h = d.getHeight(), x = (int) (it.x() * ts) - w / 2, y = (int) (it.y() * ts) - h;
            if (grid[(int) it.y()][(int) it.x()].getType() != TileType.WATER) {
                g2.setColor(new Color(0, 0, 0, 55));
                g2.fillOval(x + w / 10, y + h - 7, w * 4 / 5, 9);
            }
            if (it.mirror()) g2.drawImage(d, x + w, y, -w, h, null);
            else             g2.drawImage(d, x, y, null);
        }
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
    private static String tileThemeFor(int lvl) {
        return switch (lvl) {
            case 1, 2 -> "forest";
            case 3    -> "desert";
            case 4    -> "swamp";
            case 5    -> "fortress";
            case 6    -> "volcano";
            default   -> null;
        };
    }

    private static final String[] TILE_PARTS = {"ground", "path", "deco", "water"};

    /** [sol, chemin, décor, eau] (/assets/tiles/<thème>_<partie>.png) ou null si une image manque. */
    private static java.awt.image.BufferedImage[] loadTiles(int lvl) {
        String theme = tileThemeFor(lvl);
        if (theme == null) return null;
        java.awt.image.BufferedImage[] t = new java.awt.image.BufferedImage[4];
        for (int i = 0; i < 4; i++) {
            try (var in = GameMap.class.getResourceAsStream("/assets/tiles/" + theme + "_" + TILE_PARTS[i] + ".png")) {
                if (in == null) return null;
                t[i] = javax.imageio.ImageIO.read(in);
            } catch (Exception e) {
                return null;
            }
        }
        return t;
    }

    /** Variantes optionnelles : <thème>_<nom>2.png, 3… (décors) ou <thème>_decal1.png, 2… (détails au sol). */
    private static List<java.awt.image.BufferedImage> loadVariants(int lvl, String base, int first) {
        List<java.awt.image.BufferedImage> out = new ArrayList<>();
        String theme = tileThemeFor(lvl);
        if (theme == null) return out;
        for (int i = first; i < first + 40; i++) {
            try (var in = GameMap.class.getResourceAsStream("/assets/tiles/" + theme + "_" + base + i + ".png")) {
                if (in == null) break;
                out.add(javax.imageio.ImageIO.read(in));
            } catch (Exception e) {
                break;
            }
        }
        return out;
    }

    /** Image optionnelle /assets/tiles/<nom>.png, ou null. */
    private static java.awt.image.BufferedImage optTile(String name) {
        try (var in = GameMap.class.getResourceAsStream("/assets/tiles/" + name + ".png")) {
            return in == null ? null : javax.imageio.ImageIO.read(in);
        } catch (Exception e) {
            return null;
        }
    }

    /** Texture raccordable ancrée sur la carte, à sa taille réelle (même échelle pour toutes les textures). */
    private static TexturePaint texture(java.awt.image.BufferedImage tex) {
        return new TexturePaint(tex, new java.awt.Rectangle(0, 0, tex.getWidth(), tex.getHeight()));
    }


    /**
     * Forme d'une case de chemin ou d'eau qui se raccorde à ses voisines du même type :
     * bras vers chaque voisine, angles arrondis aux virages, coins pleins dans les zones larges.
     */
    private java.awt.geom.Area joinedShape(int c, int r, int ts, int m, int rad, TileType type) {
        int px = c * ts, py = r * ts, h = ts / 2;
        boolean n = same(c, r - 1, type), so = same(c, r + 1, type);
        boolean w = same(c - 1, r, type), e = same(c + 1, r, type);
        if (rad > ts / 2 && n != so && e != w) {
            // Virage à grand rayon : un arc au ras de la bordure extérieure, et l'angle intérieur laissé au sol
            java.awt.geom.Area bend = new java.awt.geom.Area(new Rectangle(w ? px : px + m, n ? py : py + m, ts - m, ts - m));
            int ox = w ? px + ts - m - rad : px + m, oy = n ? py + ts - m - rad : py + m;
            java.awt.geom.Area corner = new java.awt.geom.Area(new Rectangle(ox, oy, rad, rad));
            corner.subtract(new java.awt.geom.Area(new java.awt.geom.Ellipse2D.Double(w ? ox - rad : ox, n ? oy - rad : oy, 2 * rad, 2 * rad)));
            bend.subtract(corner);
            bend.subtract(new java.awt.geom.Area(new Rectangle(w ? px : px + ts - m, n ? py : py + ts - m, m, m)));
            return bend;
        }
        java.awt.geom.Area a = new java.awt.geom.Area(
            new java.awt.geom.RoundRectangle2D.Double(px + m, py + m, ts - 2 * m, ts - 2 * m, rad * 2, rad * 2));
        if (n)  a.add(new java.awt.geom.Area(new java.awt.Rectangle(px + m, py, ts - 2 * m, h)));
        if (so) a.add(new java.awt.geom.Area(new java.awt.Rectangle(px + m, py + h, ts - 2 * m, h)));
        if (w)  a.add(new java.awt.geom.Area(new java.awt.Rectangle(px, py + m, h, ts - 2 * m)));
        if (e)  a.add(new java.awt.geom.Area(new java.awt.Rectangle(px + h, py + m, h, ts - 2 * m)));
        if (n && w && same(c - 1, r - 1, type))  a.add(new java.awt.geom.Area(new java.awt.Rectangle(px, py, h, h)));
        if (n && e && same(c + 1, r - 1, type))  a.add(new java.awt.geom.Area(new java.awt.Rectangle(px + h, py, h, h)));
        if (so && w && same(c - 1, r + 1, type)) a.add(new java.awt.geom.Area(new java.awt.Rectangle(px, py + h, h, h)));
        if (so && e && same(c + 1, r + 1, type)) a.add(new java.awt.geom.Area(new java.awt.Rectangle(px + h, py + h, h, h)));
        return a;
    }

    /**
     * Rendu « peint » avec les textures : sol partout, puis chemin et eau incrustés avec un bord
     * irrégulier (masque flouté + bruit), une bordure sombre côté intérieur et, pour l'eau, un reflet.
     */
    private boolean spritePools = false;

    private void renderTextured(Graphics2D g2, java.awt.image.BufferedImage img, java.awt.image.BufferedImage[] tiles) {
        int W = img.getWidth(), H = img.getHeight();
        String theme = tileThemeFor(level);
        java.awt.image.BufferedImage road  = optTile(theme + "_road");
        java.awt.image.BufferedImage gvar  = optTile(theme + "_groundvar");
        java.awt.image.BufferedImage pool1 = optTile(theme + "_pool1");
        java.awt.image.BufferedImage pool2 = optTile(theme + "_pool2");
        boolean volcano = level == 6;

        // Ordre des couches : sol, eau et bassins, détails au sol, puis la route par-dessus tout le reste
        boolean slabs = gvar != null && gvar.getHeight() == Game.TILE_SIZE;
        int[] dst = slabs ? slabLayer(tiles[0], gvar, W, H) : groundLayer(tiles[0], gvar, W, H);
        int[] water = mask(W, H, TileType.WATER, 5, 18);
        if (volcano) glow(dst, W, H, water, 0xff6a1a, pool1 != null ? 0.35 : 0.55);
        if (pool1 == null) {
            overlay(dst, W, H, tiles[3], water, null, volcano ? 0.24 : 0.16,
                    volcano ? 0x1e1410 : 0x4a3418, 0.75, volcano ? 0xffa040 : 0xdcf0ff, 0.35);
        }
        img.setRGB(0, 0, W, H, dst, 0, W);
        spritePools = pool1 != null;
        List<Pool> pools = !spritePools ? List.of() : slabs ? stonePools() : pools(pool2 != null);
        java.awt.image.BufferedImage marsh = optTile(theme + "_marsh");
        List<Rectangle> taken = new ArrayList<>(); // détails déjà posés au sol
        for (Pool p : pools) {
            if (slabs) drawStonePool(g2, p, pool1, pool2);
            else if (marsh != null && p.elongated()) g2.drawImage(marsh, p.box().x, p.box().y, null);
            else       drawPool(g2, p, p.elongated() ? pool2 : pool1);
        }
        for (Pool p : pools)
            if (slabs && p.elongated()) shadeUnderBridges(g2, p.box());
        for (Item m : marks(level)) {
            java.awt.image.BufferedImage d = sprite(m.name());
            if (d == null) continue;
            int w = d.getWidth(), x = (int) (m.x() * Game.TILE_SIZE) - w / 2, y = (int) (m.y() * Game.TILE_SIZE) - d.getHeight();
            g2.drawImage(d, m.mirror() ? x + w : x, y, m.mirror() ? -w : w, d.getHeight(), null);
        }
        if (gvar == null || slabs) {
            List<java.awt.image.BufferedImage> decals = loadVariants(level, "decal", 1);
            // Sans planche d'objets, ceux du sol sont posés deux fois
            placeDecals(g2, decals, loadVariants(level, "prop", 1).isEmpty() ? 2 : 1, pools, taken);
        }
        placeProps(loadVariants(level, "prop", 1), pools, taken);
        img.getRGB(0, 0, W, H, dst, 0, W);

        if (road != null) {
            // Chemin auto-raccordé : une tuile par case selon ses voisines, bords fondus dans le sol.
            // À partir du marais : masque au ras de la bordure, sinon le carré de sol de la tuile tranche les motifs
            overlay(dst, W, H, roadLayer(road, W, H),
                    level == 4 ? mask(W, H, TileType.PATH, 5, 36) : level > 4 ? mask(W, H, TileType.PATH, 7, 33) : mask(W, H, TileType.PATH, 3, 10), null, 0.10,
                    0, 0, -1, 0);
        } else {
            overlay(dst, W, H, tiles[1], mask(W, H, TileType.PATH, 8, 14), verticalWeight(W, H), 0.22,
                    volcano ? 0x0c0a08 : 0x3c2810, volcano ? 0.6 : 0.45, -1, 0);
        }
        img.setRGB(0, 0, W, H, dst, 0, W);
    }

    /**
     * Tuile de route selon les voisines, en bits N=1, S=2, E=4, O=8.
     * Planche : 0 horizontale, 1 verticale, 2 N-E, 3 N-O, 4 S-E, 5 S-O, 6 N-S-E, 7 N-S-O, 8 E-O-N, 9 E-O-S, 10 croix.
     */
    private static final int[] ROAD_TILE = {0, 1, 1, 1, 0, 2, 4, 6, 0, 3, 5, 7, 0, 8, 9, 10};

    private int roadMask(int c, int r) {
        return (same(c, r - 1, TileType.PATH) ? 1 : 0) | (same(c, r + 1, TileType.PATH) ? 2 : 0)
             | (same(c + 1, r, TileType.PATH) ? 4 : 0) | (same(c - 1, r, TileType.PATH) ? 8 : 0);
    }

    private java.awt.image.BufferedImage roadLayer(java.awt.image.BufferedImage road, int W, int H) {
        int ts = Game.TILE_SIZE, cell = road.getHeight();
        java.awt.image.BufferedImage layer = new java.awt.image.BufferedImage(W, H, java.awt.image.BufferedImage.TYPE_INT_RGB);
        Graphics2D g = layer.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for (int r = 0; r < Game.MAP_ROWS; r++)
            for (int c = 0; c < Game.MAP_COLS; c++) {
                if (grid[r][c].getType() != TileType.PATH) continue;
                int bits = roadMask(c, r), tile = ROAD_TILE[bits];
                boolean n = (bits & 1) != 0, so = (bits & 2) != 0, e = (bits & 4) != 0, w = (bits & 8) != 0;
                if (tile >= road.getWidth() / cell) {
                    // Embranchement absent de la planche : la droite de l'axe principal, puis le bras perpendiculaire par-dessus
                    boolean vertical = n && so;
                    drawRoad(g, road, vertical ? 1 : 0, c, r, null);
                    int a = (int) (ts * 0.12), b = ts - 2 * a, h = ts / 2;
                    if (vertical) {
                        if (w) drawRoad(g, road, 0, c, r, new Rectangle(c * ts, r * ts + a, h + 4, b));
                        if (e) drawRoad(g, road, 0, c, r, new Rectangle(c * ts + h - 4, r * ts + a, h + 4, b));
                    } else {
                        if (n) drawRoad(g, road, 1, c, r, new Rectangle(c * ts + a, r * ts, b, h + 4));
                        if (so) drawRoad(g, road, 1, c, r, new Rectangle(c * ts + a, r * ts + h - 4, b, h + 4));
                    }
                    continue;
                }
                drawRoad(g, road, tile, c, r, null);
            }
        g.dispose();
        return layer;
    }

    private static void drawRoad(Graphics2D g, java.awt.image.BufferedImage road, int i, int c, int r, Rectangle clip) {
        int ts = Game.TILE_SIZE, cell = road.getHeight();
        g.setClip(clip);
        g.drawImage(road, c * ts, r * ts, (c + 1) * ts, (r + 1) * ts, i * cell, 0, (i + 1) * cell, cell, null);
        g.setClip(null);
    }

    /** Bassin (étang, oasis, cratère…) : un sprite par groupe de cases d'eau, avec sa place exacte sur la carte. */
    private record Pool(Rectangle box, boolean elongated, boolean horizontal) {}

    /** Groupes de cases d'eau voisines, en rectangles de cases. */
    private List<Rectangle> waterGroups() {
        List<Rectangle> out = new ArrayList<>();
        boolean[][] seen = new boolean[Game.MAP_ROWS][Game.MAP_COLS];
        for (int r = 0; r < Game.MAP_ROWS; r++)
            for (int c = 0; c < Game.MAP_COLS; c++) {
                if (seen[r][c] || grid[r][c].getType() != TileType.WATER) continue;
                int c0 = c, c1 = c, r0 = r, r1 = r;
                java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
                q.add(new int[]{c, r});
                seen[r][c] = true;
                while (!q.isEmpty()) {
                    int[] t = q.poll();
                    c0 = Math.min(c0, t[0]); c1 = Math.max(c1, t[0]);
                    r0 = Math.min(r0, t[1]); r1 = Math.max(r1, t[1]);
                    for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
                        int nc = t[0] + d[0], nr = t[1] + d[1];
                        if (nc < 0 || nr < 0 || nc >= Game.MAP_COLS || nr >= Game.MAP_ROWS) continue;
                        if (seen[nr][nc] || grid[nr][nc].getType() != TileType.WATER) continue;
                        seen[nr][nc] = true;
                        q.add(new int[]{nc, nr});
                    }
                }
                out.add(new Rectangle(c0, r0, c1 - c0 + 1, r1 - r0 + 1));
            }
        return out;
    }

    private List<Pool> pools(boolean hasElongated) {
        int ts = Game.TILE_SIZE;
        List<Pool> out = new ArrayList<>();
        for (Rectangle w : waterGroups()) {
            double bw = w.width * ts, bh = w.height * ts, cx = w.x * ts + bw / 2, cy = w.y * ts + bh / 2;
            java.awt.image.BufferedImage marsh = w.width >= 5 ? optTile(tileThemeFor(level) + "_marsh") : null;
            if (marsh != null) {
                // Grand marécage : son image a déjà la taille voulue
                out.add(new Pool(centered(cx, cy, marsh.getWidth(), marsh.getHeight()), true, false));
                continue;
            }
            if (hasElongated && Math.max(bw, bh) >= 2.5 * Math.min(bw, bh)) {
                double len = Math.max(bw, bh) * 1.45, wid = Math.min(bw, bh) * 2.1;
                out.add(new Pool(centered(cx, cy, bw > bh ? len : wid, bw > bh ? wid : len), true, bw > bh));
                continue;
            }
            // Étirement limité : un bassin de 2 cases reste un bassin, pas une ellipse aplatie ni dressée
            double dw = bw * 1.75, dh = bh * 1.75;
            if (dw > dh * 1.35) dh = dw / 1.35;
            if (dh > dw) dw = dh;
            // Réduit tant qu'il déborde sur une case de route
            Rectangle box = centered(cx, cy, dw, dh);
            for (double k = 0.97; k > 0.4 && touches(box, TileType.PATH); k -= 0.03) box = centered(cx, cy, dw * k, dh * k);
            out.add(new Pool(box, false, false));
        }
        return out;
    }

    /** Bassins maçonnés : au ras de leurs cases, avec une margelle qui dépasse un peu, sans sortir de la carte. */
    private List<Pool> stonePools() {
        int ts = Game.TILE_SIZE, over = 5;
        Rectangle map = new Rectangle(3, 3, Game.MAP_COLS * ts - 6, Game.MAP_ROWS * ts - 6);
        List<Pool> out = new ArrayList<>();
        for (Rectangle w : waterGroups()) {
            Rectangle b = new Rectangle(w.x * ts - over, w.y * ts - over, w.width * ts + 2 * over, w.height * ts + 2 * over);
            boolean canal = w.height >= 5 && w.width == 2;
            if (canal) {
                // Une douve est continue : elle passe sous la route, qui sert de pont
                Rectangle moat = new Rectangle(w.x * ts, 0, w.width * ts, Game.MAP_ROWS * ts);
                if (out.stream().noneMatch(p -> p.box().equals(moat))) out.add(new Pool(moat, true, false));
                continue;
            }
            out.add(new Pool(b.intersection(map), false, false));
        }
        return out;
    }

    /** Ombre portée du pont sur l'eau, juste en aval de la route. */
    private void shadeUnderBridges(Graphics2D g2, Rectangle moat) {
        int ts = Game.TILE_SIZE;
        for (int r = 0; r < Game.MAP_ROWS; r++) {
            if (grid[r][moat.x / ts].getType() != TileType.PATH) continue;
            int y = (r + 1) * ts - 9;
            g2.setPaint(new GradientPaint(0, y, new Color(0, 0, 0, 130), 0, y + 14, new Color(0, 0, 0, 0)));
            g2.fillRect(moat.x + 17, y, moat.width - 34, 14);
        }
    }

    /** Bassin étiré par tranches : angles et margelle gardent leur taille. Une douve traverse la carte. */
    private static void drawStonePool(Graphics2D g2, Pool p, java.awt.image.BufferedImage basin, java.awt.image.BufferedImage canal) {
        Rectangle b = p.box();
        if (p.elongated() && canal != null) {
            // Douve : le tronçon se répète d'un bord à l'autre de la carte
            java.awt.Shape clip = g2.getClip();
            g2.clip(b);
            for (int y = 0; y < b.y + b.height; y += canal.getHeight())
                g2.drawImage(canal, b.x + (b.width - canal.getWidth()) / 2, y, null);
            g2.setClip(clip);
            return;
        }
        int w = basin.getWidth(), h = basin.getHeight();
        double k = 0.62; // épaisseur de la margelle, à l'échelle des bordures de route
        int[] sx = {0, 25, w - 25, w}, sy = {0, 38, h - 26, h};
        int l = (int) (25 * k), t = (int) (38 * k), d = (int) (26 * k);
        int[] dx = {b.x, b.x + l, b.x + b.width - l, b.x + b.width}, dy = {b.y, b.y + t, b.y + b.height - d, b.y + b.height};
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                g2.drawImage(basin, dx[i], dy[j], dx[i + 1], dy[j + 1], sx[i], sy[j], sx[i + 1], sy[j + 1], null);
    }

    private static Rectangle centered(double cx, double cy, double w, double h) {
        return new Rectangle((int) (cx - w / 2), (int) (cy - h / 2), (int) w, (int) h);
    }

    /** Vrai si le rectangle recouvre une case de ce type. */
    private boolean touches(Rectangle b, TileType type) {
        int ts = Game.TILE_SIZE;
        for (int r = Math.max(0, b.y / ts); r <= Math.min(Game.MAP_ROWS - 1, (b.y + b.height - 1) / ts); r++)
            for (int c = Math.max(0, b.x / ts); c <= Math.min(Game.MAP_COLS - 1, (b.x + b.width - 1) / ts); c++)
                if (grid[r][c].getType() == type) return true;
        return false;
    }

    private static void drawPool(Graphics2D g2, Pool p, java.awt.image.BufferedImage img) {
        Rectangle b = p.box();
        if (!p.horizontal()) {
            g2.drawImage(img, b.x, b.y, b.width, b.height, null);
            return;
        }
        // Le sprite allongé est vertical : on le couche
        java.awt.geom.AffineTransform old = g2.getTransform();
        g2.translate(b.getCenterX(), b.getCenterY());
        g2.rotate(Math.PI / 2);
        g2.drawImage(img, -b.height / 2, -b.width / 2, b.height, b.width, null);
        g2.setTransform(old);
    }

    /**
     * Détails au sol (souche, ruines, ossements, fissures…) posés entiers : jamais sur la route, un bassin,
     * un arbre ou les abords d'une porte, et répartis le plus loin possible les uns des autres.
     */
    /** Objet posé au milieu d'une case constructible : il disparaît quand on y bâtit une tour. */
    private record Prop(java.awt.image.BufferedImage img, int col, int row, int x, int y) {}
    private final List<Prop> props = new ArrayList<>();

    /** Répartit les objets sur les cases libres, chacun loin des autres, des portes et de l'eau. */
    private void placeProps(List<java.awt.image.BufferedImage> sprites, List<Pool> pools, List<Rectangle> decals) {
        int ts = Game.TILE_SIZE;
        java.util.Random rnd = new java.util.Random(level * 7907L);
        List<int[]> gates = gateCenters();
        List<int[]> free = new ArrayList<>();
        for (int r = 0; r < Game.MAP_ROWS; r++)
            for (int c = 0; c < Game.MAP_COLS; c++) {
                Rectangle cell = new Rectangle(c * ts + 6, r * ts + 6, ts - 12, ts - 12);
                if (grid[r][c].getType() != TileType.GRASS || nearGate(gates, (int) cell.getCenterX(), (int) cell.getCenterY())) continue;
                // Un obstacle dépasse vers le haut de sa case
                if (r + 1 < Game.MAP_ROWS && grid[r + 1][c].getType() == TileType.STONE) continue;
                if (pools.stream().anyMatch(p -> p.box().intersects(cell)) || decals.stream().anyMatch(cell::intersects)) continue;
                free.add(new int[]{c, r});
            }
        for (int i = 0; i < sprites.size() && !free.isEmpty(); i++) {
            // Ordre décalé : deux niveaux du même thème n'ont pas les mêmes objets aux mêmes endroits
            java.awt.image.BufferedImage d = sprites.get((i + level * 9) % sprites.size());
            int[] best = null;
            double bestGap = -1;
            for (int t = 0; t < 24; t++) {
                int[] c = free.get(rnd.nextInt(free.size()));
                double gap = 99;
                for (Prop p : props) gap = Math.min(gap, Math.hypot(p.col() - c[0], p.row() - c[1]));
                if (gap > bestGap) { bestGap = gap; best = c; }
            }
            free.remove(best);
            int x = best[0] * ts + (ts - d.getWidth()) / 2 + rnd.nextInt(7) - 3;
            int y = best[1] * ts + (ts - d.getHeight()) / 2 + rnd.nextInt(7) - 3;
            props.add(new Prop(d, best[0], best[1], x, y));
        }
    }

    private void drawProps(Graphics2D g2) {
        for (Prop p : props)
            if (!grid[p.row()][p.col()].isOccupied()) g2.drawImage(p.img(), p.x(), p.y(), null);
    }

    private void placeDecals(Graphics2D g2, List<java.awt.image.BufferedImage> decals, int passes, List<Pool> pools,
                             List<Rectangle> taken) {
        int W = Game.MAP_COLS * Game.TILE_SIZE, H = Game.MAP_ROWS * Game.TILE_SIZE;
        java.util.Random rnd = new java.util.Random(level * 104729L);
        List<int[]> gates = gateCenters();
        Rectangle[] twins = new Rectangle[decals.size()];
        for (Pool p : pools) taken.add(p.box());
        for (int i = 0; i < decals.size() * passes; i++) {
            java.awt.image.BufferedImage d = decals.get(i % decals.size());
            int w = d.getWidth(), h = d.getHeight();
            Rectangle best = null;
            double bestGap = 0;
            for (int t = 0; t < 400; t++) {
                Rectangle b = new Rectangle(rnd.nextInt(W - w), rnd.nextInt(H - h), w, h);
                Rectangle core = new Rectangle(b.x + w / 10, b.y + h / 10, w * 4 / 5, h * 4 / 5); // sans le bord fondu
                // Les obstacles dépassent vers le haut de leur case : on garde aussi le pied de l'objet à distance
                Rectangle foot = new Rectangle(core.x, core.y, core.width, core.height + 16);
                if (touches(core, TileType.PATH) || touches(foot, TileType.STONE)) continue;
                if (nearGate(gates, (int) b.getCenterX(), (int) b.getCenterY())) continue;
                double gap = Double.MAX_VALUE;
                for (Rectangle o : taken)
                    gap = Math.min(gap, o.intersects(core) ? 0
                            : Math.hypot(o.getCenterX() - b.getCenterX(), o.getCenterY() - b.getCenterY()));
                // Le jumeau (même objet, premier passage) doit être nettement plus loin
                if (i >= decals.size() && twins[i - decals.size()] != null) {
                    Rectangle o = twins[i - decals.size()];
                    gap = Math.min(gap, Math.hypot(o.getCenterX() - b.getCenterX(), o.getCenterY() - b.getCenterY()) / 4);
                }
                if (gap > bestGap) { bestGap = gap; best = b; }
            }
            if (best == null) continue;
            taken.add(best);
            if (i < decals.size()) twins[i] = best;
            // Second passage en miroir, pour ne pas voir deux fois le même objet
            if (i < decals.size()) g2.drawImage(d, best.x, best.y, null);
            else                   g2.drawImage(d, best.x + w, best.y, -w, h, null);
        }
    }

    private boolean nearWater(int c, int r) {
        for (int dr = -1; dr <= 1; dr++)
            for (int dc = -1; dc <= 1; dc++) {
                int nc = c + dc, nr = r + dr;
                if (nc >= 0 && nr >= 0 && nc < Game.MAP_COLS && nr < Game.MAP_ROWS
                        && grid[nr][nc].getType() == TileType.WATER) return true;
            }
        return false;
    }

    /**
     * Sol : la texture et sa version tournée/miroir, mélangées par un bruit à grande échelle,
     * pour casser la répétition du motif.
     */
    private int[] groundLayer(java.awt.image.BufferedImage tex, java.awt.image.BufferedImage gvar, int W, int H) {
        int tw = tex.getWidth(), th = tex.getHeight();
        int[] t = tex.getRGB(0, 0, tw, th, null, 0, tw);
        // Variantes (fissures, ossements, ruines…) : 4 textures en planche, posées par taches (~25 % du sol)
        int vs = gvar == null ? 0 : gvar.getHeight();
        int nv = gvar == null ? 0 : gvar.getWidth() / vs;
        int[] gv = gvar == null ? null : gvar.getRGB(0, 0, gvar.getWidth(), vs, null, 0, gvar.getWidth());
        int[] dst = new int[W * H];
        List<int[]> gates = gateCenters();
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) {
                // Pas de ruines ni de fissures collées aux portes
                double gd = Double.MAX_VALUE;
                for (int[] gc : gates) gd = Math.min(gd, Math.hypot(x - gc[0], y - gc[1]));
                double nearGate = smooth(40, 90, gd);
                int a = t[(y % th) * tw + (x % tw)];
                // Marais : miroir décalé plutôt que rotation, ses herbes ont un haut et un bas
                int b = level == 4 ? t[((y + th / 2) % th) * tw + (tw - 1 - (x % tw))]
                                   : t[(x % th) * tw + (tw - 1 - (y % tw))];
                double k = smooth(-0.25, 0.25, vnoise(x / 85.0 + level * 3.1, y / 85.0));
                int r = (int) ((a >> 16 & 255) * (1 - k) + (b >> 16 & 255) * k);
                int g = (int) ((a >> 8 & 255) * (1 - k) + (b >> 8 & 255) * k);
                int bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
                if (level == 6) {
                    // Veines de lave éteintes par zones : sinon les mêmes points brillants reviennent en quadrillage
                    double cold = 0.85 * smooth(0, 90, r - bl - 25) * smooth(-0.35, 0.45, vnoise(x / 95.0 + 31, y / 95.0 + 7));
                    r  = (int) (r  + (46 - r)  * cold);
                    g  = (int) (g  + (38 - g)  * cold);
                    bl = (int) (bl + (36 - bl) * cold);
                }
                // Légères variations de teinte à grande échelle
                for (int v = 0; v < nv; v++) {
                    double kv = nearGate * smooth(0.25, 0.80, vnoise(x / 70.0 + 13.7 * v + level, y / 70.0 + 5.3 * v));
                    if (kv <= 0) continue;
                    int c = gv[(y % vs) * gvar.getWidth() + v * vs + (x % vs)];
                    r  = (int) (r  * (1 - kv) + (c >> 16 & 255) * kv);
                    g  = (int) (g  * (1 - kv) + (c >> 8 & 255) * kv);
                    bl = (int) (bl * (1 - kv) + (c & 255) * kv);
                }
                double sh = 1.0 + 0.07 * vnoise(x / 140.0 + 9, y / 140.0 + level);
                dst[y * W + x] = 0xff000000 | clamp(r * sh) << 16 | clamp(g * sh) << 8 | clamp(bl * sh);
            }
        return dst;
    }

    /** Sol dallé : une dalle par case, tirée au sort parmi celles du sol et, une fois sur trois, de la planche de variantes. */
    private int[] slabLayer(java.awt.image.BufferedImage tex, java.awt.image.BufferedImage extra, int W, int H) {
        int ts = Game.TILE_SIZE, cols = tex.getWidth() / ts, rows = tex.getHeight() / ts, more = extra.getWidth() / ts;
        java.awt.image.BufferedImage layer = new java.awt.image.BufferedImage(W, H, java.awt.image.BufferedImage.TYPE_INT_RGB);
        Graphics2D g = layer.createGraphics();
        java.util.Random rnd = new java.util.Random(level * 15485863L);
        for (int r = 0; r < Game.MAP_ROWS; r++)
            for (int c = 0; c < Game.MAP_COLS; c++) {
                boolean v = rnd.nextInt(3) == 0;
                int sx = (v ? rnd.nextInt(more) : rnd.nextInt(cols)) * ts, sy = v ? 0 : rnd.nextInt(rows) * ts;
                g.drawImage(v ? extra : tex, c * ts, r * ts, (c + 1) * ts, (r + 1) * ts, sx, sy, sx + ts, sy + ts, null);
            }
        g.dispose();
        int[] dst = layer.getRGB(0, 0, W, H, null, 0, W);
        for (int i = 0; i < dst.length; i++) {
            // Grandes zones un peu plus claires ou plus sombres : le quadrillage paraît moins uniforme
            double sh = 1.0 + 0.09 * vnoise(i % W / 120.0 + 9, i / W / 120.0 + level);
            dst[i] = 0xff000000 | clamp((dst[i] >> 16 & 255) * sh) << 16 | clamp((dst[i] >> 8 & 255) * sh) << 8 | clamp((dst[i] & 255) * sh);
        }
        return dst;
    }

    private static int clamp(double v) { return (int) Math.max(0, Math.min(255, v)); }

    /** Halo coloré autour d'un masque (lave qui chauffe la roche autour). */
    private static void glow(int[] dst, int W, int H, int[] mk, int rgb, double strength) {
        int[] g = mk.clone();
        boxBlur(g, W, H, 7);
        boxBlur(g, W, H, 7);
        int gr = rgb >> 16 & 255, gg = rgb >> 8 & 255, gb = rgb & 255;
        for (int i = 0; i < dst.length; i++) {
            if (g[i] == 0) continue;
            double k = strength * Math.min(1, g[i] / 140.0) * (0.75 + 0.25 * noise(i % W, i / W));
            int d = dst[i];
            int r = clamp((d >> 16 & 255) + gr * k * 0.6);
            int gn = clamp((d >> 8 & 255) + gg * k * 0.6);
            int b = clamp((d & 255) + gb * k * 0.6);
            dst[i] = 0xff000000 | r << 16 | gn << 8 | b;
        }
    }

    /** Masque flouté (0-255) des cases d'un type. */
    private int[] mask(int W, int H, TileType type, int m, int rad) {
        int ts = Game.TILE_SIZE;
        java.awt.image.BufferedImage mk = new java.awt.image.BufferedImage(W, H, java.awt.image.BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = mk.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        for (int r = 0; r < Game.MAP_ROWS; r++)
            for (int c = 0; c < Game.MAP_COLS; c++)
                if (grid[r][c].getType() == type) g.fill(joinedShape(c, r, ts, m, rad, type));
        g.dispose();
        int[] v = new int[W * H];
        java.awt.image.Raster ras = mk.getRaster();
        ras.getSamples(0, 0, W, H, 0, v);
        boxBlur(v, W, H, 4);
        boxBlur(v, W, H, 4);
        return v;
    }

    /** Poids (0-255) des portions verticales du chemin, flouté pour des virages sans couture. */
    private int[] verticalWeight(int W, int H) {
        int ts = Game.TILE_SIZE;
        int[] v = new int[W * H];
        for (int r = 0; r < Game.MAP_ROWS; r++)
            for (int c = 0; c < Game.MAP_COLS; c++) {
                if (grid[r][c].getType() != TileType.PATH) continue;
                boolean vert = same(c, r - 1, TileType.PATH) || same(c, r + 1, TileType.PATH);
                boolean hor  = same(c - 1, r, TileType.PATH) || same(c + 1, r, TileType.PATH);
                if (!vert || hor) continue;
                for (int y = r * ts; y < (r + 1) * ts; y++)
                    java.util.Arrays.fill(v, y * W + c * ts, y * W + (c + 1) * ts, 255);
            }
        boxBlur(v, W, H, 8);
        boxBlur(v, W, H, 8);
        return v;
    }

    private static void boxBlur(int[] v, int W, int H, int rad) {
        int[] t = new int[v.length];
        int d = rad * 2 + 1;
        for (int y = 0; y < H; y++) {
            int sum = 0, row = y * W;
            for (int x = -rad; x <= rad; x++) sum += v[row + Math.max(0, Math.min(W - 1, x))];
            for (int x = 0; x < W; x++) {
                t[row + x] = sum / d;
                sum += v[row + Math.min(W - 1, x + rad + 1)] - v[row + Math.max(0, x - rad)];
            }
        }
        for (int x = 0; x < W; x++) {
            int sum = 0;
            for (int y = -rad; y <= rad; y++) sum += t[Math.max(0, Math.min(H - 1, y)) * W + x];
            for (int y = 0; y < H; y++) {
                v[y * W + x] = sum / d;
                sum += t[Math.min(H - 1, y + rad + 1) * W + x] - t[Math.max(0, y - rad) * W + x];
            }
        }
    }

    /** Bruit de valeur lissé, ∈ [-1, 1], deux octaves. */
    private static double noise(int x, int y) {
        return 0.65 * vnoise(x / 7.0, y / 7.0) + 0.35 * vnoise(x / 3.0 + 17, y / 3.0 + 31);
    }

    private static double vnoise(double x, double y) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double fx = x - xi, fy = y - yi;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        double a = hash(xi, yi), b = hash(xi + 1, yi), c = hash(xi, yi + 1), d = hash(xi + 1, yi + 1);
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fy;
    }

    private static double hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xffff) / 32767.5 - 1.0;
    }

    /** Incruste une texture selon un masque, avec bord irrégulier, liseré sombre et reflet optionnel. */
    private static void overlay(int[] dst, int W, int H, java.awt.image.BufferedImage tex, int[] mk,
                                int[] vertical, double rough, int rimRgb, double rimStrength, int shineRgb, double shineStrength) {
        int tw = tex.getWidth(), th = tex.getHeight();
        int[] t = tex.getRGB(0, 0, tw, th, null, 0, tw);
        int rr = rimRgb >> 16 & 255, rg = rimRgb >> 8 & 255, rb = rimRgb & 255;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int i = y * W + x;
                if (mk[i] == 0) continue;
                double v = mk[i] / 255.0 + noise(x, y) * rough;
                double a = smooth(0.44, 0.56, v);
                if (a <= 0) continue;
                int tc = t[(y % th) * tw + (x % tw)];
                double cr = tc >> 16 & 255, cg = tc >> 8 & 255, cb = tc & 255;
                if (vertical != null && vertical[i] > 0) {
                    // Texture tournée de 90° sur les portions verticales
                    int tv = t[(x % th) * tw + (y % tw)];
                    double k = vertical[i] / 255.0;
                    cr += ((tv >> 16 & 255) - cr) * k;
                    cg += ((tv >> 8 & 255) - cg) * k;
                    cb += ((tv & 255) - cb) * k;
                }
                // Liseré sombre juste à l'intérieur du bord
                double rim = rimStrength * Math.exp(-Math.pow((v - 0.6) / 0.09, 2));
                cr += (rr - cr) * rim; cg += (rg - cg) * rim; cb += (rb - cb) * rim;
                if (shineRgb >= 0) {
                    double sh = shineStrength * Math.exp(-Math.pow((v - 0.78) / 0.06, 2));
                    cr += ((shineRgb >> 16 & 255) - cr) * sh;
                    cg += ((shineRgb >> 8 & 255) - cg) * sh;
                    cb += ((shineRgb & 255) - cb) * sh;
                }
                int dc = dst[i];
                int r = (int) ((dc >> 16 & 255) * (1 - a) + cr * a);
                int g = (int) ((dc >> 8 & 255) * (1 - a) + cg * a);
                int b = (int) ((dc & 255) * (1 - a) + cb * a);
                dst[i] = 0xff000000 | r << 16 | g << 8 | b;
            }
        }
    }

    private static double smooth(double e0, double e1, double v) {
        double t = Math.max(0, Math.min(1, (v - e0) / (e1 - e0)));
        return t * t * (3 - 2 * t);
    }

    private boolean same(int c, int r, TileType type) {
        if (c < 0 || c >= Game.MAP_COLS || r < 0 || r >= Game.MAP_ROWS) return type == TileType.PATH; // le chemin sort de la carte
        return grid[r][c].getType() == type;
    }


    public void draw(Graphics2D g2) {
        if (cache == null) cache = renderStatic();
        g2.drawImage(cache, 0, 0, null);
        drawAnimatedWater(g2);
        drawProps(g2);
        if (showGateLabels)
            for (GateLabel l : gateLabels) drawPlaque(g2, l.px(), l.ly(), l.color(), l.label());
    }

    /** Plaques « Entrée » / « Sortie » : affichées seulement pendant la préparation. */
    public void setShowGateLabels(boolean show) { showGateLabels = show; }

    private record GateLabel(int px, int ly, Color color, String label) {}
    private final List<GateLabel> gateLabels = new ArrayList<>();
    private boolean showGateLabels = true;

    /** Centres (px) des portes, pour garder leurs abords dégagés. */
    private List<int[]> gateCenters() {
        int ts = Game.TILE_SIZE;
        List<int[]> out = new ArrayList<>();
        for (List<int[]> p : paths) out.add(new int[]{p.get(0)[0] * ts + ts / 2, p.get(0)[1] * ts + ts / 2});
        out.add(new int[]{path.get(path.size() - 1)[0] * ts + ts / 2, path.get(path.size() - 1)[1] * ts + ts / 2});
        return out;
    }

    private static boolean nearGate(List<int[]> gates, int x, int y) {
        for (int[] g : gates) if (Math.hypot(x - g[0], y - g[1]) < 80) return true;
        return false;
    }

    private static java.awt.image.BufferedImage tint(java.awt.image.BufferedImage src, double kr, double kg, double kb) {
        int w = src.getWidth(), h = src.getHeight();
        java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        int[] px = src.getRGB(0, 0, w, h, null, 0, w);
        for (int i = 0; i < px.length; i++) {
            int v = px[i];
            px[i] = (v & 0xff000000) | clamp((v >> 16 & 255) * kr) << 16 | clamp((v >> 8 & 255) * kg) << 8 | clamp((v & 255) * kb);
        }
        out.setRGB(0, 0, w, h, px, 0, w);
        return out;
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
        List<java.awt.image.BufferedImage> decos = new ArrayList<>();
        // Débris au sol (rochers moussus, rondins, fougères…) : <thème>_litter1.png, 2…
        List<java.awt.image.BufferedImage> litter = tiles != null ? loadVariants(level, "litter", 1) : List.of();
        List<int[]> gates = gateCenters();
        // Obstacles détourés à leur taille (<thème>_obstacle1.png…), sans deux fois le même d'affilée
        List<java.awt.image.BufferedImage> obstacles = tiles != null ? loadVariants(level, "obstacle", 1) : List.of();
        int nextObstacle = level * 5;
        if (tiles != null) {
            List<java.awt.image.BufferedImage> base = new ArrayList<>();
            base.add(tiles[2]);
            base.addAll(loadVariants(level, "deco", 2));
            // Chaque décor existe en trois teintes (normale, plus sombre, plus chaude) pour varier les bosquets
            for (java.awt.image.BufferedImage d : base) {
                decos.add(d);
                decos.add(level == 5 ? tint(d, 0.86, 0.87, 0.90) : tint(d, 0.82, 0.88, 0.80));
                decos.add(level == 5 ? tint(d, 1.08, 1.07, 1.05) : tint(d, 1.08, 1.03, 0.88));
            }
        }
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (tiles != null) renderTextured(g2, img, tiles);

        for (int r = 0; r < Game.MAP_ROWS; r++) {
            for (int c = 0; c < Game.MAP_COLS; c++) {
                int px = c * ts, py = r * ts;
                Tile tile = grid[r][c];
                boolean checker = (r + c) % 2 == 0;
                Color ground = checker ? th.ground1() : th.ground2();

                if (tiles != null) {
                    if (composed(level) && tile.getType() == TileType.STONE) continue;
                    if (tile.getType() == TileType.GRASS) {
                        if (!litter.isEmpty() && rnd.nextInt(100) < (props.isEmpty() && !composed(level) ? 13 : 5) && props.stream().noneMatch(p -> p.col() == px / ts && p.row() == py / ts)
                                && !(spritePools && nearWater(c, r))
                                && !nearGate(gates, px + ts / 2, py + ts / 2)) {
                            java.awt.image.BufferedImage d = litter.get(rnd.nextInt(litter.size()));
                            int dx = 2 + rnd.nextInt(Math.max(1, ts - d.getWidth() - 3));
                            int dy = 2 + rnd.nextInt(Math.max(1, ts - d.getHeight() - 3));
                            if (rnd.nextBoolean()) g2.drawImage(d, px + dx, py + dy, null);
                            else g2.drawImage(d, px + dx + d.getWidth(), py + dy, -d.getWidth(), d.getHeight(), null);
                        }
                    } else if (tile.getType() == TileType.STONE && !(level == 6 && c == 1 && r == 3) && !obstacles.isEmpty()
                            && (level == 6 || (r + c) % 2 == 0)) { // désert : en alternance avec les cactus
                        java.awt.image.BufferedImage d = obstacles.get(nextObstacle++ % obstacles.size());
                        g2.setColor(new Color(0, 0, 0, 55));
                        g2.fillOval(px + ts / 2 - d.getWidth() * 2 / 5, py + ts - 13, d.getWidth() * 4 / 5, 11);
                        g2.drawImage(d, px + ts / 2 - d.getWidth() / 2, py + ts - 3 - d.getHeight(), null);
                    } else if (tile.getType() == TileType.STONE) {
                        java.awt.image.BufferedImage d = decos.get(rnd.nextInt(decos.size()));
                        boolean flip = rnd.nextBoolean();
                        // Taille variable (85-115 %), pied posé en bas de la case, léger décalage
                        int sz = (int) ((ts + 4) * (0.85 + 0.3 * rnd.nextDouble()));
                        int dx = px + ts / 2 - sz / 2 + rnd.nextInt(7) - 3, dy = py + ts - sz;
                        g2.setColor(new Color(0, 0, 0, 45));
                        g2.fillOval(px + ts / 2 - sz * 2 / 5, py + ts - 12, sz * 4 / 5, 10);
                        if (flip) g2.drawImage(d, dx + sz, dy, -sz, sz, null);
                        else      g2.drawImage(d, dx, dy, sz, sz, null);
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

        if (tiles != null) drawScenes(g2, scenes(level));

        // Entrée / sortie du chemin
        gateLabels.clear();
        java.util.Set<String> starts = new java.util.HashSet<>();
        for (List<int[]> p : paths) {
            int[] start = p.get(0);
            if (starts.add(start[0] + "," + start[1]))
                addGateLabel(start, new Color(170, 40, 40), "Entrée");
        }
        addGateLabel(path.get(path.size() - 1), new Color(50, 90, 190), "Sortie");
        g2.dispose();
        return img;
    }

    /** Plaque « Entrée » ou « Sortie » sous la route, au bord de la carte (au-dessus si la route longe le bas). */
    private void addGateLabel(int[] cell, Color c, String label) {
        int ts = Game.TILE_SIZE, py = cell[1] * ts;
        gateLabels.add(new GateLabel(cell[0] * ts, cell[1] == Game.MAP_ROWS - 1 ? py - 14 : py + ts - 2, c, label));
    }

    private static final Font PLAQUE_FONT = com.siegeofaldoria.ui.Theme.BOLD.deriveFont(14f);

    private void drawPlaque(Graphics2D g2, int px, int ly, Color c, String label) {
        int ts = Game.TILE_SIZE;
        g2.setFont(PLAQUE_FONT);
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(label) + 12;
        int lx = Math.max(2, Math.min(Game.MAP_COLS * ts - w - 2, px + ts / 2 - w / 2));
        ly = Math.max(2, ly);
        g2.setColor(new Color(0x0D0F16));
        g2.fillRect(lx, ly, w, 18);
        g2.setColor(c.brighter());
        g2.drawRect(lx + 1, ly + 1, w - 3, 15);
        g2.setColor(Color.WHITE);
        g2.drawString(label, lx + 6, ly + 13);
    }

    private boolean isPath(int c, int r) {
        if (c < 0 || c >= Game.MAP_COLS || r < 0 || r >= Game.MAP_ROWS) return true; // bord de carte
        return grid[r][c].getType() == TileType.PATH;
    }

    private void drawAnimatedWater(Graphics2D g2) {
        if (spritePools) return; // les sprites de bassin ont leur propre rendu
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

    /** Tous les chemins (le premier est le principal). */
    public List<List<int[]>> getPaths() { return paths; }

    /** Toutes les cases de chemin, tous chemins confondus (pour la caserne). */
    public List<int[]> getAllPathTiles() {
        List<int[]> out = new ArrayList<>();
        for (List<int[]> p : paths) out.addAll(p);
        return out;
    }
}
