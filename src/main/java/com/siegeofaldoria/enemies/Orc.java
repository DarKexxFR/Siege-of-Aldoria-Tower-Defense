package com.siegeofaldoria.enemies;

import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.util.Animation;
import com.siegeofaldoria.util.SpriteManager;
import com.siegeofaldoria.util.SpriteSheet;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Orc — tank équilibré avec animation directionnelle et légère armure.
 *
 * Sprite sheet : /assets/enemies/orc3_run_with_shadow.png
 *   8 colonnes × 4 lignes
 *   Ligne 0 → BAS, 1 → HAUT, 2 → GAUCHE, 3 → DROITE
 */
public class Orc extends Enemy {

    private static final String PATH      = "/assets/enemies/orc3_run_with_shadow.png";
    private static final int    COLS      = 8;
    private static final int    ROWS      = 4;
    private static final double ANIM_FPS  = 10.0;
    private static final int    DISPLAY_H = 42;  // hauteur affichée (px)

    /** Frames mises à l'échelle une seule fois pour toutes les instances. */
    private static Animation.Frames[] cache;
    private static boolean loadFailed = false;

    public Orc(List<int[]> path, double boost) {
        super(path);
        name        = "Orc";
        maxHp       = (int)(180 * boost);
        hp          = maxHp;
        speed       = scaledSpeed(70, boost);
        goldReward  = 15;
        scoreReward = 20;
        armor       = 0.10;
        color       = new Color(60, 160, 60);  // fallback si pas de sprite
        size        = 28;
        loadAnims();
    }

    private void loadAnims() {
        if (cache == null && !loadFailed) {
            BufferedImage sheet = SpriteManager.load(PATH);
            if (sheet == null) {
                loadFailed = true;
                System.err.println("[Orc] Sprite non trouvé : " + PATH + " → fallback cercle");
                return;
            }
            int frameW = sheet.getWidth()  / COLS;
            int frameH = sheet.getHeight() / ROWS;
            int h = DISPLAY_H;
            int w = (int)(DISPLAY_H * (double) frameW / frameH);
            cache = new Animation.Frames[ROWS];
            for (int row = 0; row < ROWS; row++) {
                BufferedImage[] frames = SpriteSheet.extractRow(PATH, COLS, ROWS, row);
                for (int i = 0; i < frames.length; i++) frames[i] = SpriteManager.scale(frames[i], w, h);
                cache[row] = new Animation.Frames(frames, w, h);
            }
        }
        if (cache == null) return;
        spriteW  = cache[0].w();
        spriteH  = cache[0].h();
        dirAnims = new Animation[ROWS];
        for (int row = 0; row < ROWS; row++) dirAnims[row] = new Animation(cache[row].frames(), ANIM_FPS);
    }
}
