package com.siegeofaldoria.util;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Habillage des tours : le sprite agrandi, posé sur un socle de pierre sombre à liseré bleu royal, avec un fanion royal.
 * Aucun élément de décor ne porte ces couleurs : une tour active se reconnaît au premier coup d'œil.
 */
public final class TowerArt {
    private TowerArt() {}

    /** Image composée ; (ax, ay) : point de l'image à poser au milieu du bas de la case ; base : largeur du socle. */
    public record Art(BufferedImage img, int ax, int ay, int base) {}

    /** Agrandissement par niveau, pour une planche de 96 × 128 px par niveau. */
    private static final double[] SCALE = {0.645, 0.60, 0.56};
    private static final int W = 84, H = 104, RIM = 5;
    private static final Color INK = new Color(0x0A0C12), BLUE = new Color(0x3A5A9C), GOLD = new Color(0xC99F48),
            STONE = new Color(0x7D7A72), STONE_DARK = new Color(0x5C5A56), SIDE = new Color(0x4A4B50), SIDE_DARK = new Color(0x33353B);
    private static final Map<BufferedImage, Art> CACHE = new WeakHashMap<>();

    public static Art of(BufferedImage sprite, int level, boolean pennant) {
        return CACHE.computeIfAbsent(sprite, k -> compose(k, level, pennant));
    }

    private static Art compose(BufferedImage sprite, int level, boolean pennant) {
        double k = SCALE[Math.max(1, Math.min(level, 3)) - 1];
        if (Relief.bounds(sprite).height < 55) k *= 1.15;   // tours basses : elles remplissent quand même leur case
        BufferedImage body = Relief.scaled(sprite, (int) Math.round(sprite.getWidth() * k), (int) Math.round(sprite.getHeight() * k));
        Rectangle b = Relief.bounds(body);
        int rx = Math.max(22, Math.min(25, b.width / 2 + 4)), ry = 9, cx = W / 2, cy = H - 3 - RIM - ry;

        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        // Socle : pierre sombre, fin liseré bleu royal en haut du bandeau
        drum(g, cx, cy, rx + 1, ry + 1, RIM, INK);
        drum(g, cx, cy, rx, ry, RIM, SIDE_DARK);
        drum(g, cx, cy, rx, ry, RIM - 1, SIDE);
        drum(g, cx, cy, rx, ry, 2, BLUE);
        disc(g, cx, cy, rx, ry, STONE_DARK);
        disc(g, cx, cy, rx - 1, ry - 1, STONE);
        if (pennant) pennant(g, cx - rx + 4, cy - 1, 30 + 4 * level);
        g.drawImage(Relief.outlined(body), cx - b.x - b.width / 2 - 1, cy + ry - 2 - b.y - b.height, null);
        g.dispose();
        return new Art(out, cx, H - 1, rx * 2);
    }

    private static void disc(Graphics2D g, int cx, int cy, int rx, int ry, Color c) {
        g.setColor(c);
        g.fillOval(cx - rx, cy - ry, rx * 2, ry * 2);
    }

    private static void drum(Graphics2D g, int cx, int cy, int rx, int ry, int h, Color c) {
        disc(g, cx, cy, rx, ry, c);
        disc(g, cx, cy + h, rx, ry, c);
        g.fillRect(cx - rx, cy, rx * 2, h);
    }

    /** Fanion bleu à liseré d'or, flottant vers l'extérieur. */
    private static void pennant(Graphics2D g, int x, int y, int height) {
        int top = y - height;
        g.setColor(INK);
        g.fillRect(x - 1, top - 1, 3, height + 1);
        g.fillPolygon(new int[]{x + 1, x - 13, x - 9, x - 13, x + 1}, new int[]{top, top + 1, top + 6, top + 11, top + 12}, 5);
        g.setColor(GOLD);
        g.fillRect(x, top, 1, height);
        g.fillPolygon(new int[]{x, x - 11, x - 8, x - 11, x}, new int[]{top + 1, top + 2, top + 6, top + 10, top + 11}, 5);
        g.setColor(BLUE);
        g.fillPolygon(new int[]{x, x - 9, x - 6, x - 9, x}, new int[]{top + 3, top + 3, top + 6, top + 9, top + 9}, 5);
    }

    /** Repeint les étoffes vertes d'un sprite en bleu royal. */
    public static BufferedImage royalCloth(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) {
            int p = src.getRGB(x, y), r = p >> 16 & 255, v = p >> 8 & 255, b = p & 255;
            if (v > r + 12 && v > b + 8)
                p = p & 0xFF000000 | (int) (v * .34) << 16 | (int) (v * .56) << 8 | Math.min(255, (int) (v * 1.12));
            out.setRGB(x, y, p);
        }
        return out;
    }
}
