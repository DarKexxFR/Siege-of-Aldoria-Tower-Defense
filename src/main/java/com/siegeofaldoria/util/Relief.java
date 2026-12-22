package com.siegeofaldoria.util;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Détache les tours et les unités du décor : ombre portée douce au sol et mince contour sombre autour du sprite.
 * Tout est calculé une fois par image puis gardé en mémoire.
 */
public final class Relief {
    private Relief() {}

    private static final int OUTLINE_ALPHA = 215, OPAQUE = 110;
    private static final Map<Integer, BufferedImage> SHADOWS = new HashMap<>();
    private static final Map<BufferedImage, BufferedImage> OUTLINED = new WeakHashMap<>();
    private static final Map<BufferedImage, Rectangle> BOUNDS = new WeakHashMap<>();

    /** Ombre au pied d'un personnage ou d'une tour ; (cx, footY) : milieu de sa base. */
    public static void shadow(Graphics2D g2, int cx, int footY, int width) {
        int w = Math.max(10, Math.round(width * 1.55f)), h = Math.max(6, Math.round(width * 0.58f));
        BufferedImage s = SHADOWS.computeIfAbsent(w << 10 | h, k -> softEllipse(w, h));
        g2.drawImage(s, cx - w / 2 + Math.max(2, width / 9), footY - h / 2, null); // lumière en haut à gauche
    }

    private static BufferedImage softEllipse(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            double dx = (x + .5) / w * 2 - 1, dy = (y + .5) / h * 2 - 1, d = Math.sqrt(dx * dx + dy * dy);
            double t = Math.max(0, Math.min(1, (1 - d) / .55));
            img.setRGB(x, y, (int) (205 * t * t * (3 - 2 * t)) << 24 | 0x06080C);
        }
        return img;
    }

    /** Partie opaque de l'image. */
    public static Rectangle bounds(BufferedImage img) {
        return BOUNDS.computeIfAbsent(img, k -> {
            int x0 = k.getWidth(), y0 = k.getHeight(), x1 = -1, y1 = -1;
            for (int y = 0; y < k.getHeight(); y++) for (int x = 0; x < k.getWidth(); x++)
                if (k.getRGB(x, y) >>> 24 > OPAQUE) {
                    x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y);
                }
            return x1 < 0 ? new Rectangle(0, 0, k.getWidth(), k.getHeight()) : new Rectangle(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
        });
    }

    /** L'image agrandie d'un pixel de chaque côté, avec un contour sombre d'un pixel autour de sa partie opaque. */
    public static BufferedImage outlined(BufferedImage img) {
        return OUTLINED.computeIfAbsent(img, k -> {
            int w = k.getWidth(), h = k.getHeight();
            BufferedImage out = new BufferedImage(w + 2, h + 2, BufferedImage.TYPE_INT_ARGB);
            for (int y = -1; y <= h; y++) for (int x = -1; x <= w; x++)
                if (!solid(k, x, y) && (solid(k, x - 1, y) || solid(k, x + 1, y) || solid(k, x, y - 1) || solid(k, x, y + 1)))
                    out.setRGB(x + 1, y + 1, OUTLINE_ALPHA << 24 | 0x06080C);
            Graphics2D g = out.createGraphics();
            g.drawImage(k, 1, 1, null);
            g.dispose();
            return out;
        });
    }

    private static final Map<BufferedImage, BufferedImage> FIGHTERS = new WeakHashMap<>(), FLASHES = new WeakHashMap<>();

    /** Sprite d'ennemi : contraste et couleurs légèrement relevés, contour net, pour ressortir sur les pavés gris. */
    public static BufferedImage fighter(BufferedImage img) {
        return FIGHTERS.computeIfAbsent(img, k -> {
            BufferedImage out = new BufferedImage(k.getWidth(), k.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < k.getHeight(); y++) for (int x = 0; x < k.getWidth(); x++) {
                int p = k.getRGB(x, y), r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255;
                double l = r * .3 + g * .59 + b * .11, up = (l - 96) * .22 + 8; // sombres plus sombres, clairs plus clairs
                out.setRGB(x, y, p & 0xFF000000 | clamp(l + (r - l) * 1.18 + up) << 16 | clamp(l + (g - l) * 1.18 + up) << 8
                        | clamp(l + (b - l) * 1.18 + up));
            }
            return outlined(out);
        });
    }

    /** Silhouette blanche translucide, pour l'éclair d'un coup reçu. */
    public static BufferedImage flash(BufferedImage img) {
        return FLASHES.computeIfAbsent(img, k -> {
            BufferedImage out = new BufferedImage(k.getWidth(), k.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < k.getHeight(); y++) for (int x = 0; x < k.getWidth(); x++)
                if (solid(k, x, y)) out.setRGB(x, y, 70 << 24 | 0xFFFFFF);
            return out;
        });
    }

    private static int clamp(double v) { return (int) Math.max(0, Math.min(255, v)); }

    private static boolean solid(BufferedImage k, int x, int y) {
        return x >= 0 && y >= 0 && x < k.getWidth() && y < k.getHeight() && k.getRGB(x, y) >>> 24 > OPAQUE;
    }

    private static final Map<BufferedImage, Map<Integer, BufferedImage>> SCALED = new WeakHashMap<>();

    /** L'image réduite à w × h (réduction lissée), prête à recevoir un contour net. */
    public static BufferedImage scaled(BufferedImage img, int w, int h) {
        return SCALED.computeIfAbsent(img, k -> new HashMap<>()).computeIfAbsent(w << 12 | h, k -> {
            BufferedImage src = img;
            while (src.getWidth() > w * 2 && src.getHeight() > h * 2) src = resize(src, src.getWidth() / 2, src.getHeight() / 2);
            return resize(src, w, h);
        });
    }

    private static BufferedImage resize(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }
}
