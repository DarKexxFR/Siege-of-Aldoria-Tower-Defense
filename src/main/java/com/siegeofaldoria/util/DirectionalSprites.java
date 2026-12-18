package com.siegeofaldoria.util;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Charge (une seule fois) une sprite sheet de marche directionnelle :
 * N colonnes × 4 lignes — ligne 0 BAS, 1 HAUT, 2 GAUCHE, 3 DROITE.
 * Renvoie null si le fichier est absent : l'ennemi garde alors son dessin vectoriel.
 */
public final class DirectionalSprites {

    private static final Map<String, Animation.Frames[]> CACHE = new HashMap<>();

    private DirectionalSprites() {}

    public static Animation.Frames[] load(String path, int cols, int displayH) {
        String key = path + "@" + cols + "x" + displayH;
        if (CACHE.containsKey(key)) return CACHE.get(key);
        Animation.Frames[] out = null;
        BufferedImage sheet = SpriteManager.load(path);
        if (sheet != null) {
            int fw = sheet.getWidth() / cols, fh = sheet.getHeight() / 4;
            int h = displayH, w = Math.max(1, (int) (displayH * (double) fw / fh));
            out = new Animation.Frames[4];
            for (int row = 0; row < 4; row++) {
                BufferedImage[] frames = SpriteSheet.extractRow(path, cols, 4, row);
                for (int i = 0; i < frames.length; i++) frames[i] = SpriteManager.scale(frames[i], w, h);
                out[row] = new Animation.Frames(frames, w, h);
            }
        }
        CACHE.put(key, out);
        return out;
    }

    /** Construit les 4 animations d'un ennemi, ou null si pas de sprite. */
    public static Animation[] animations(Animation.Frames[] frames, double fps) {
        if (frames == null) return null;
        Animation[] a = new Animation[4];
        for (int i = 0; i < 4; i++) a[i] = new Animation(frames[i].frames(), fps);
        return a;
    }
}
