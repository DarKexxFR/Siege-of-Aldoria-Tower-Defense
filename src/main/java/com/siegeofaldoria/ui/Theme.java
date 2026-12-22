package com.siegeofaldoria.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.siegeofaldoria.util.SpriteManager;

/**
 * Trousse visuelle de l'interface : pierre, étendard bleu, parchemin et or.
 * Les formes sont posées sur une grille de 2 px pour s'accorder aux sprites, et chaque
 * matière n'est calculée qu'une fois (cache) : le rendu courant se limite à des copies d'images.
 */
public final class Theme {

    // ── Couleurs ───────────────────────────────────────────────────────────
    public static final Color INK     = new Color(0x2B2016);
    public static final Color INK_2   = new Color(0x6A5436);
    public static final Color GOLD    = new Color(0xF2C14E);
    public static final Color GOLD_D  = new Color(0xA8701E);
    public static final Color GOLD_L  = new Color(0xFFE59A);
    public static final Color ON_GOLD = new Color(0x5A3A10);
    public static final Color BLUE_D  = new Color(0x14264F);
    public static final Color NIGHT   = new Color(0x151A26);
    public static final Color IVORY   = new Color(0xF5E9CC);
    public static final Color MUTED   = new Color(0xAFB6C6);
    public static final Color RED     = new Color(0xC8402F);
    public static final Color RED_INK = new Color(0xA32C1E);
    public static final Color PINK    = new Color(0xFFB9A6);
    public static final Color GREEN   = new Color(0x3F7A2A);
    public static final Color OUTLINE = new Color(0x0D0F16);

    // ── Polices (Grenze et Grenze Gotisch, licence OFL) ────────────────────
    public static final Font TEXT  = font("grenze-latin-500-normal", Font.PLAIN);
    public static final Font MED   = font("grenze-latin-600-normal", Font.PLAIN);
    public static final Font BOLD  = font("grenze-latin-700-normal", Font.BOLD);
    public static final Font TITLE = font("grenze-gotisch-latin-600-normal", Font.BOLD);

    /** Styles de panneau et de bouton. */
    public enum Mat { PARCHMENT, PARCHMENT_DIM, STONE, GOLD, GOLD_OFF, FRAME, INSET, CLOTH, CLOTH_RED, CELL, DANGER, KEY, KEY_DARK, CARD, CARD_LOCKED, TAG, TAG_LOCKED }

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    private static final Map<String, Font> FONTS = new HashMap<>();

    private Theme() {}

    private static Font font(String file, int fallbackStyle) {
        try (InputStream in = Theme.class.getResourceAsStream("/assets/fonts/" + file + ".ttf")) {
            if (in != null) return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception ignored) { /* police de secours */ }
        return new Font("Serif", fallbackStyle, 12);
    }

    // ── Cache d'images ─────────────────────────────────────────────────────
    /** Image composée une seule fois puis réutilisée. */
    public static BufferedImage cached(String key, int w, int h, Consumer<Graphics2D> painter) {
        BufferedImage img = CACHE.get(key);
        if (img == null) {
            img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            hints(g);
            painter.accept(g);
            g.dispose();
            CACHE.put(key, img);
        }
        return img;
    }

    public static void hints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    // ── Texte ──────────────────────────────────────────────────────────────
    private static Font sized(Font f, float size) {
        return FONTS.computeIfAbsent(f.getFontName() + size, k -> f.deriveFont(size));
    }

    public static int width(Graphics2D g, Font f, float size, String s) {
        return g.getFontMetrics(sized(f, size)).stringWidth(s);
    }

    public static void text(Graphics2D g, Font f, float size, Color c, String s, int x, int y) {
        g.setFont(sized(f, size));
        g.setColor(c);
        g.drawString(s, x, y);
    }

    public static void textC(Graphics2D g, Font f, float size, Color c, String s, int cx, int y) {
        text(g, f, size, c, s, cx - width(g, f, size, s) / 2, y);
    }

    public static void textR(Graphics2D g, Font f, float size, Color c, String s, int right, int y) {
        text(g, f, size, c, s, right - width(g, f, size, s), y);
    }

    /** Titre gothique avec ombre portée nette. */
    public static void title(Graphics2D g, float size, Color c, String s, int cx, int y) {
        int d = size > 60 ? 3 : 2;
        textC(g, TITLE, size, OUTLINE, s, cx, y + d);
        textC(g, TITLE, size, c, s, cx, y);
    }

    /** Découpe un texte pour tenir dans une largeur. */
    public static java.util.List<String> wrap(Graphics2D g, Font f, float size, String s, int maxW) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : s.split(" ")) {
            String test = cur.length() == 0 ? word : cur + " " + word;
            if (cur.length() > 0 && width(g, f, size, test) > maxW) {
                lines.add(cur.toString());
                cur = new StringBuilder(word);
            } else {
                cur = new StringBuilder(test);
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
    }

    /** Nombre avec espace des milliers : 1 240. */
    public static String num(int n) { return String.format("%,d", n).replaceAll("[^0-9-]", " "); }

    /** Une décimale au plus, avec virgule : 1,2 ; 30. */
    public static String dec(double v) {
        long t = Math.round(v * 10);
        return t % 10 == 0 ? String.valueOf(t / 10) : (t / 10) + "," + Math.abs(t % 10);
    }

    // ── Panneaux ───────────────────────────────────────────────────────────
    public static void panel(Graphics2D g, Mat m, int x, int y, int w, int h) {
        g.drawImage(cached(m + ":" + w + "x" + h, w, h, q -> buildPanel(q, m, w, h)), x, y, null);
    }

    /** Ombre portée d'un panneau. */
    public static void drop(Graphics2D g, int x, int y, int w, int h, int d) {
        g.setColor(new Color(0, 0, 0, 80));
        g.fillRect(x + d + 4, y + d, w - 8, h);
        g.fillRect(x + d, y + d + 4, 4, h - 8);
        g.fillRect(x + d + w - 4, y + d + 4, 4, h - 8);
    }

    private static void buildPanel(Graphics2D g, Mat m, int w, int h) {
        switch (m) {
            case PARCHMENT     -> frame(g, parchment(w, h, w * 7 + h), w, h, 0xFFF3D2, 0xB3935A);
            case PARCHMENT_DIM -> frame(g, tone(parchment(w, h, w * 7 + h), .74, .74, .78), w, h, 0xC9BFA8, 0x7D6A48);
            case STONE         -> frame(g, flat(w, h, 0x4A5163), w, h, 0x7D879F, 0x2A3040);
            case GOLD          -> frame(g, twoTone(w, h, 0xF0BA48, 0xD8A741), w, h, 0xFFE59A, 0xA8701E);
            case GOLD_OFF      -> frame(g, twoTone(w, h, 0xA59A82, 0x978C74), w, h, 0xC4BAA2, 0x6B624F);
            case FRAME         -> frame(g, flat(w, h, 0xF2C14E), w, h, 0xFFE59A, 0xA8701E);
            case INSET         -> frame(g, flat(w, h, 0x151A26), w, h, 0x090B11, 0x39415A);
            case CLOTH         -> frame(g, cloth(w, h, 6, false), w, h, 0x3F6DBE, 0xD39B34);
            case CLOTH_RED     -> frame(g, cloth(w, h, 6, true), w, h, 0xB04A3C, 0xD39B34);
            case CELL          -> frame(g, flat(w, h, 0x14264F), w, h, 0x0D1A38, 0x3560AE);
            case DANGER        -> frame(g, flat(w, h, 0x8E2F24), w, h, 0xCB6450, 0x561A13);
            case KEY           -> frame(g, flat(w, h, 0x39415A), w, h, 0x5A6484, 0x232A3C);
            case KEY_DARK      -> frame(g, flat(w, h, 0x2B2016), w, h, 0x57442E, 0x15100B);
            case CARD          -> frame(g, flat(w, h, 0xF6EAC9), w, h, 0xFFFFFF, 0xB3935A);
            case CARD_LOCKED   -> frame(g, flat(w, h, 0x8B8574), w, h, 0xA39C88, 0x6E6858);
            case TAG           -> frame(g, flat(w, h, 0x23468A), w, h, 0x5D8BDC, 0x14264F);
            case TAG_LOCKED    -> frame(g, flat(w, h, 0x57514A), w, h, 0x7A7368, 0x35302A);
        }
    }

    private static Area stepped(int x, int y, int w, int h) {
        Area a = new Area(new Rectangle(x + 4, y, w - 8, h));
        a.add(new Area(new Rectangle(x + 2, y + 2, w - 4, h - 4)));
        a.add(new Area(new Rectangle(x, y + 4, w, h - 8)));
        return a;
    }

    /** Cadre à coins crantés : contour sombre, matière, arête claire en haut et sombre en bas. */
    private static void frame(Graphics2D g, BufferedImage tex, int w, int h, int light, int dark) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setColor(OUTLINE);
        g.fill(stepped(0, 0, w, h));
        g.setClip(stepped(2, 2, w - 4, h - 4));
        g.drawImage(tex, 0, 0, null);
        g.setColor(new Color(light));
        g.fillRect(2, 2, w - 4, 2);
        g.fillRect(2, 2, 2, h - 4);
        g.setColor(new Color(dark));
        g.fillRect(2, h - 4, w - 4, 2);
        g.fillRect(w - 4, 2, 2, h - 4);
        g.setClip(null);
    }

    /** Étendard à deux pointes, galon doré. */
    public static void banner(Graphics2D g, int x, int y, int w, int h, int notch, boolean red) {
        g.drawImage(cached("banner" + w + "x" + h + ":" + notch + red, w + 6, h + 6, q -> {
            Polygon p = new Polygon(new int[]{0, w, w, w / 2, 0}, new int[]{0, 0, h, h - notch, h}, 5);
            q.setColor(new Color(0, 0, 0, 90));
            q.fill(AffineTransform.getTranslateInstance(5, 5).createTransformedShape(p));
            q.setColor(OUTLINE);
            q.fill(p);
            q.setClip(new Polygon(new int[]{2, w - 2, w - 2, w / 2, 2}, new int[]{0, 0, h - 4, h - notch - 3, h - 4}, 5));
            q.drawImage(cloth(w, h, 5, red), 0, 0, null);
            Polygon trim = new Polygon(new int[]{6, w - 6, w - 6, w / 2, 6}, new int[]{-20, -20, h - 14, h - notch - 10, h - 14}, 5);
            q.setStroke(new BasicStroke(3f));
            q.setColor(GOLD_D);
            q.draw(AffineTransform.getTranslateInstance(0, 1).createTransformedShape(trim));
            q.setStroke(new BasicStroke(2f));
            q.setColor(GOLD);
            q.draw(trim);
        }), x, y, null);
    }

    /** Hampe horizontale en bois à embouts dorés. */
    public static void rod(Graphics2D g, int x, int y, int w) {
        g.setColor(OUTLINE);
        g.fillRect(x, y, w, 12);
        g.fillRect(x - 6, y - 4, 12, 20);
        g.fillRect(x + w - 6, y - 4, 12, 20);
        g.setColor(new Color(0x8A5A2C));
        g.fillRect(x + 6, y + 2, w - 12, 4);
        g.setColor(new Color(0x5E3A1A));
        g.fillRect(x + 6, y + 6, w - 12, 4);
        for (int s : new int[]{x - 4, x + w - 4}) {
            g.setColor(GOLD);   g.fillRect(s, y - 2, 8, 16);
            g.setColor(GOLD_L); g.fillRect(s, y - 2, 2, 16);
            g.setColor(GOLD_D); g.fillRect(s + 6, y - 2, 2, 16);
        }
    }

    /** Touche de clavier ; renvoie sa largeur. */
    public static int key(Graphics2D g, String label, int right, int y, boolean onLight) {
        int w = Math.max(10, width(g, BOLD, 13, label)) + 10;
        panel(g, onLight ? Mat.KEY_DARK : Mat.KEY, right - w, y, w, 20);
        textC(g, BOLD, 13, IVORY, label, right - w / 2, y + 14);
        return w;
    }

    // ── Matières (calculées en demi-résolution puis doublées) ──────────────
    private static BufferedImage flat(int w, int h, int rgb) { return twoTone(w, h, rgb, rgb); }

    private static BufferedImage twoTone(int w, int h, int top, int bottom) {
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) o.setRGB(x, y, y < h / 2 ? top : bottom);
        return o;
    }

    private static BufferedImage parchment(int w, int h, int seed) {
        int gw = w / 2 + 1, gh = h / 2 + 1;
        BufferedImage o = new BufferedImage(gw, gh, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < gh; y++) for (int x = 0; x < gw; x++) {
            double n = Math.round((0.6 * noise(x / 22.0, y / 16.0, seed) + 0.4 * noise(x / 6.0, y / 5.0, seed + 3)) * 3) / 3.0;
            int edge = Math.min(Math.min(x, gw - 1 - x), Math.min(y, gh - 1 - y));
            double k = 1 + 0.035 * n - (edge < 3 ? 0.07 * (3 - edge) / 3 : 0);
            o.setRGB(x, y, rgb(232 * k, 213 * k, 172 * k));
        }
        return zoom(o, 2);
    }

    private static BufferedImage cloth(int w, int h, int seed, boolean red) {
        int gw = w / 2 + 1, gh = h / 2 + 1;
        BufferedImage o = new BufferedImage(gw, gh, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < gh; y++) for (int x = 0; x < gw; x++) {
            double f = Math.sin(x / 9.5 + noise(x / 30.0, y / 60.0, seed)) + 0.35 * Math.sin(x / 4.1 + 1.3);
            f = Math.round(f * 2.2) / 2.2;
            double k = 1 + 0.085 * f + ((x + y) % 2 == 0 ? 0.012 : -0.012) - 0.12 * y / gh;
            o.setRGB(x, y, red ? rgb(112 * k, 34 * k, 32 * k) : rgb(31 * k, 60 * k, 116 * k));
        }
        return zoom(o, 2);
    }

    /** Mur de pierres appareillées. */
    public static BufferedImage stone(int w, int h, int seed, double lum) {
        int gw = w / 2 + 1, gh = h / 2 + 1, rowH = 11;
        BufferedImage o = new BufferedImage(gw, gh, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < gh; y++) {
            int row = y / rowH, yy = y % rowH, b = 0;
            int x = -(int) ((hash(row, 1, seed) + 1) * 9);
            while (x < gw) {
                int bw = 15 + (int) ((hash(row, b + 7, seed) + 1) * 6);
                double v = (1 + 0.10 * hash(row, b + 40, seed)) * lum, warm = hash(b, row, seed + 9);
                for (int i = 0; i < bw && x + i < gw; i++) {
                    if (x + i < 0) continue;
                    double k = v;
                    if (yy == 0 || i == 0)                    k = 0.42 * lum;
                    else if (yy == 1 || i == 1)               k *= 1.20;
                    else if (yy == rowH - 1 || i == bw - 1)   k *= 0.78;
                    else k *= 1 + 0.035 * Math.round(2 * noise((x + i) / 3.0, y / 3.0, seed));
                    o.setRGB(x + i, y, rgb((118 + 5 * warm) * k, (121 + 2 * warm) * k, (128 - 4 * warm) * k));
                }
                x += bw;
                b++;
            }
        }
        return zoom(o, 2);
    }

    static int rgb(double r, double g, double b) { return clamp(r) << 16 | clamp(g) << 8 | clamp(b); }
    private static int clamp(double v) { return (int) Math.max(0, Math.min(255, v)); }

    static double hash(int x, int y, int s) {
        int h = x * 374761393 + y * 668265263 + s * 69069;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xffff) / 32767.5 - 1;
    }

    static double noise(double x, double y, int s) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double fx = x - xi, fy = y - yi;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = hash(xi, yi, s), b = hash(xi + 1, yi, s), c = hash(xi, yi + 1, s), d = hash(xi + 1, yi + 1, s);
        return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy;
    }

    // ── Sprites ────────────────────────────────────────────────────────────
    /** Illustration de l'interface (/assets/ui/nom.png), jamais null. */
    public static BufferedImage art(String name) {
        BufferedImage i = SpriteManager.load("/assets/ui/" + name + ".png");
        return i != null ? i : new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    }

    public static BufferedImage zoom(BufferedImage s, int k) {
        BufferedImage o = new BufferedImage(s.getWidth() * k, s.getHeight() * k, s.getType() == BufferedImage.TYPE_INT_RGB ? s.getType() : BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        g.drawImage(s, 0, 0, o.getWidth(), o.getHeight(), null);
        g.dispose();
        return o;
    }

    /** Recadre sur les pixels visibles. */
    public static BufferedImage crop(BufferedImage s) {
        int x0 = s.getWidth(), y0 = s.getHeight(), x1 = -1, y1 = -1;
        for (int y = 0; y < s.getHeight(); y++) for (int x = 0; x < s.getWidth(); x++)
            if ((s.getRGB(x, y) >>> 24) > 60) {
                x0 = Math.min(x0, x); x1 = Math.max(x1, x);
                y0 = Math.min(y0, y); y1 = Math.max(y1, y);
            }
        return x1 < 0 ? s : s.getSubimage(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
    }

    /** Ajuste à un cadre (moyenne de surface en réduction, pixels nets en agrandissement). */
    public static BufferedImage fit(BufferedImage s, int maxW, int maxH) {
        double k = Math.min(maxW / (double) s.getWidth(), maxH / (double) s.getHeight());
        int w = Math.max(1, (int) Math.round(s.getWidth() * k)), h = Math.max(1, (int) Math.round(s.getHeight() * k));
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        if (k > 1 && k < 2) { // agrandissement non entier : lissé, sinon les pixels sont irréguliers
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(s, 0, 0, w, h, null);
        } else if (k >= 1) g.drawImage(s, 0, 0, w, h, null);
        else        g.drawImage(new javax.swing.ImageIcon(s.getScaledInstance(w, h, Image.SCALE_AREA_AVERAGING)).getImage(), 0, 0, null);
        g.dispose();
        return o;
    }

    public static BufferedImage tone(BufferedImage s, double r, double g, double b) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < s.getHeight(); y++) for (int x = 0; x < s.getWidth(); x++) {
            int v = s.getRGB(x, y);
            o.setRGB(x, y, (v & 0xff000000) | rgb((v >> 16 & 255) * r, (v >> 8 & 255) * g, (v & 255) * b));
        }
        return o;
    }

    public static BufferedImage grey(BufferedImage s, double sat, double lum) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < s.getHeight(); y++) for (int x = 0; x < s.getWidth(); x++) {
            int v = s.getRGB(x, y);
            double r = v >> 16 & 255, g = v >> 8 & 255, b = v & 255, m = .3 * r + .59 * g + .11 * b;
            o.setRGB(x, y, (v & 0xff000000) | rgb((m + (r - m) * sat) * lum, (m + (g - m) * sat) * lum, (m + (b - m) * sat) * lum));
        }
        return o;
    }

    /** Dessine un sprite centré en x, posé sur la ligne de sol. */
    public static void stand(Graphics2D g, BufferedImage s, int cx, int ground) {
        g.drawImage(s, cx - s.getWidth() / 2, ground - s.getHeight(), null);
    }

    public static void shadow(Graphics2D g, int cx, int cy, int w, int h) {
        g.setColor(new Color(0, 0, 0, 110));
        g.fillOval(cx - w / 2, cy - h / 2, w, h);
    }

    /** Tour du magasin, recadrée et ajustée. */
    public static BufferedImage tower(String id, int level, int w, int h) {
        String key = "tower:" + id + level + ":" + w + "x" + h;
        BufferedImage img = CACHE.get(key);
        if (img == null) {
            BufferedImage s = com.siegeofaldoria.entities.Tower.spriteFor("/assets/towers/" + id + ".png", level);
            img = s == null ? new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB) : fit(crop(s), w, h);
            CACHE.put(key, img);
        }
        return img;
    }

    /** Ennemi vu de face ({@code row} 0) ou de profil droit ({@code row} 3), image {@code frame} de sa marche. */
    public static BufferedImage enemy(String type, int row, int frame, int w, int h) {
        if (row == 0 && type.equals("wolf")) row = 3; // de face, un loup n'est qu'une tache : on le montre de profil
        String key = "enemy:" + type + row + ":" + frame + ":" + w + "x" + h;
        BufferedImage img = CACHE.get(key);
        if (img == null) {
            boolean slime = type.equals("slim");
            BufferedImage sheet = SpriteManager.load("/assets/enemies/" + switch (type) {
                case "slim"   -> "slime_spritesheet";
                case "goblin", "wolf", "shaman", "scorpion", "wisp", "skeleton", "golem" -> type + "_walk";
                case "shield" -> "shieldbearer_walk";
                case "orc"    -> "orc3_run_with_shadow";
                case "troll"  -> "troll_walk";
                case "dragon" -> "dragon_fly";
                default       -> type;
            } + ".png");
            if (sheet == null) img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
            else {
                int cw = sheet.getWidth() / (slime ? 9 : 8), ch = sheet.getHeight() / (slime ? 5 : 4);
                // Échelle commune à toute la marche, sinon le sprite « respire »
                int maxW = 1, maxH = 1;
                for (int f = 0; f < 8; f++) {
                    BufferedImage c = crop(sheet.getSubimage(f * cw, (slime ? 1 : row) * ch, cw, ch));
                    maxW = Math.max(maxW, c.getWidth());
                    maxH = Math.max(maxH, c.getHeight());
                }
                double k = Math.min(w / (double) maxW, h / (double) maxH);
                if (k >= 2) k = Math.min(slime ? 5 : 3, Math.floor(k)); // agrandissement entier : pixels réguliers
                BufferedImage c = crop(sheet.getSubimage(frame % 8 * cw, (slime ? 1 : row) * ch, cw, ch));
                img = fit(c, Math.max(1, (int) Math.round(c.getWidth() * k)), 9999);
                if (type.equals("shield")) img = withShield(img, k * ch / 46);
            }
            CACHE.put(key, img);
        }
        return img;
    }

    /** Le porte-bouclier de face, bouclier au bras comme en jeu ; {@code k} = agrandissement par rapport au jeu. */
    private static BufferedImage withShield(BufferedImage img, double k) {
        BufferedImage out = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(img, 0, 0, null);
        g.translate(img.getWidth() * 0.66, img.getHeight() * 0.7);
        g.scale(k, k);
        com.siegeofaldoria.enemies.ShieldBearer.paintShield(g, 0, 0, 14, false);
        g.dispose();
        return out;
    }

    // ── Icônes en pixels ───────────────────────────────────────────────────
    private static final Map<Character, Color> PAL = Map.ofEntries(
        Map.entry('k', OUTLINE), Map.entry('r', RED), Map.entry('R', new Color(0xFF8A70)), Map.entry('d', new Color(0x8A2318)),
        Map.entry('g', GOLD), Map.entry('G', GOLD_L), Map.entry('o', GOLD_D), Map.entry('w', IVORY),
        Map.entry('s', new Color(0x7C869B)), Map.entry('b', new Color(0x3A4254)), Map.entry('v', GREEN));

    public static final String[] HEART  = {".kk.kk.", "kRrkrrk", "kRrrrrk", "krrrrdk", ".krrdk.", "..kdk..", "...k..."};
    public static final String[] COIN   = {"..kkkk..", ".kGGggk.", "kGgGogok", "kGgGogok", "kGgGogok", "kGgGogok", ".kggook.", "..kkkk.."};
    public static final String[] STAR   = {"....k....", "...kGk...", "...kGk...", "kkkGGgkkk", "kGGGGgggk", ".kGGgggk.", "..kGgok..", ".kggkgok.", ".kgk.kok.", ".kk...kk."};
    public static final String[] STAR_0 = {"....k....", "...kbk...", "...kbk...", "kkkbbbkkk", "kbbbbbbbk", ".kbbbbbk.", "..kbbbk..", ".kbbkbbk.", ".kbk.kbk.", ".kk...kk."};
    public static final String[] LOCK   = {"..kkkk..", ".kssssk.", ".ks..sk.", "kkkkkkkk", "kgggggok", "kggkkgok", "kggkkgok", "kgggggok", "kkkkkkkk"};
    public static final String[] PAUSE  = {"ww..ww", "ww..ww", "ww..ww", "ww..ww", "ww..ww", "ww..ww", "ww..ww"};
    public static final String[] PLAY   = {"ww....", "wwww..", "wwwww.", "wwwwww", "wwwww.", "wwww..", "ww...."};
    public static final String[] FAST   = {"w..w...", "ww.ww..", "wwwwww.", "wwwwwww", "wwwwww.", "ww.ww..", "w..w..."};
    public static final String[] GEAR   = {"...w...", ".wwwww.", ".ww.ww.", "ww...ww", ".ww.ww.", ".wwwww.", "...w..."};
    public static final String[] ARROW  = {"v....", "vvv..", "vvvvv", "vvv..", "v...."};
    public static final String[] DAWN   = {
        ".........g.........", "..g......g......g..", "...g.....g.....g...", "....g.........g....", "........ggg........",
        ".g....ggGGGgg....g.", "..g..gGGGGGGGg..g..", ".....gGGGGGGGg.....", "....gGGGGGGGGGg....", "ggggggggggggggggggg",
        "...................", "...ggggggggggggg...", "...................", "......ggggggg......"};

    public static void icon(Graphics2D g, String[] rows, int x, int y, int k) {
        for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++) {
            Color c = PAL.get(rows[j].charAt(i));
            if (c == null) continue;
            g.setColor(c);
            g.fillRect(x + i * k, y + j * k, k, k);
        }
    }

    public static void iconC(Graphics2D g, String[] rows, Rectangle r, int k) {
        icon(g, rows, r.x + (r.width - rows[0].length() * k) / 2, r.y + (r.height - rows.length * k) / 2, k);
    }

    /** Pièce suivie d'un montant ; renvoie la largeur dessinée. */
    public static int coins(Graphics2D g, float size, Color c, String amount, int x, int baseline) {
        icon(g, COIN, x, baseline - 14, 2);
        text(g, BOLD, size, c, amount, x + 20, baseline);
        return 20 + width(g, BOLD, size, amount);
    }

    static void clip(Graphics2D g, Shape s, Runnable r) {
        Shape old = g.getClip();
        g.clip(s);
        r.run();
        g.setClip(old);
    }
}
