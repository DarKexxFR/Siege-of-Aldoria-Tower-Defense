package com.siegeofaldoria.util;

import java.awt.image.BufferedImage;

/**
 * Découpe une sprite sheet en frames individuelles.
 * Usage : SpriteSheet.extractRow("/assets/enemies/orc.png", 6, 4, 3)
 *   → extrait les 6 frames de la ligne 3 (dernière = marche)
 */
public class SpriteSheet {

    /**
     * Extrait toutes les frames d'une ligne donnée.
     *
     * @param path     Chemin classpath de l'image (ex: "/assets/enemies/orc.png")
     * @param cols     Nombre de colonnes dans la sheet
     * @param rows     Nombre de lignes dans la sheet
     * @param rowIndex Ligne à extraire (0 = première, rows-1 = dernière)
     * @return Tableau de frames, ou null si l'image est introuvable
     */
    public static BufferedImage[] extractRow(String path, int cols, int rows, int rowIndex) {
        BufferedImage sheet = SpriteManager.load(path);
        if (sheet == null) return null;

        int frameW = sheet.getWidth()  / cols;
        int frameH = sheet.getHeight() / rows;

        BufferedImage[] frames = new BufferedImage[cols];
        for (int c = 0; c < cols; c++) {
            frames[c] = sheet.getSubimage(c * frameW, rowIndex * frameH, frameW, frameH);
        }
        return frames;
    }

    /**
     * Extrait une frame précise [col, row].
     */
    public static BufferedImage extractFrame(String path, int cols, int rows, int col, int row) {
        BufferedImage sheet = SpriteManager.load(path);
        if (sheet == null) return null;
        int frameW = sheet.getWidth()  / cols;
        int frameH = sheet.getHeight() / rows;
        return sheet.getSubimage(col * frameW, row * frameH, frameW, frameH);
    }

    /**
     * Recadre un ensemble de frames sur la boîte englobante commune
     * de leurs pixels non transparents (utile pour les sheets avec beaucoup de vide).
     */
    public static BufferedImage[] cropToContent(BufferedImage[] frames) {
        if (frames == null || frames.length == 0) return frames;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = -1, maxY = -1;
        for (BufferedImage f : frames) {
            for (int y = 0; y < f.getHeight(); y++)
                for (int x = 0; x < f.getWidth(); x++)
                    if ((f.getRGB(x, y) >>> 24) > 16) {
                        if (x < minX) minX = x; if (y < minY) minY = y;
                        if (x > maxX) maxX = x; if (y > maxY) maxY = y;
                    }
        }
        if (maxX < 0) return frames;
        BufferedImage[] out = new BufferedImage[frames.length];
        for (int i = 0; i < frames.length; i++)
            out[i] = frames[i].getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
        return out;
    }
}
