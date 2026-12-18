package com.siegeofaldoria.enemies;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;

import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.util.Animation;
import com.siegeofaldoria.util.SpriteManager;
import com.siegeofaldoria.util.SpriteSheet;

/**
 * Slime — esprit des sources corrompu. Rapide et fragile.
 * Sprite sheet : /assets/enemies/slime_spritesheet.png (9 × 5, ligne 1 = déplacement).
 */
public class Slim extends Enemy {

    private static final String PATH      = "/assets/enemies/slime_spritesheet.png";
    private static final int    COLS      = 9;
    private static final int    ROWS      = 5;
    private static final int    MOVE_ROW  = 1;
    private static final int    MOVE_FRAMES = 8;
    private static final int    DISPLAY_W = 28;

    private static Animation.Frames cachedFrames;

    public Slim(List<int[]> path, double boost) {
        super(path);
        name        = "Slime";
        maxHp       = (int)(45 * boost);
        hp          = maxHp;
        speed       = scaledSpeed(75, boost);
        goldReward  = 10;
        scoreReward = 7;
        color       = new Color(50, 125, 230);
        size        = 18;
        loadAnims();
    }

    private void loadAnims() {
        if (cachedFrames == null) {
            BufferedImage[] row = SpriteSheet.extractRow(PATH, COLS, ROWS, MOVE_ROW);
            if (row == null) return;
            BufferedImage[] frames = new BufferedImage[MOVE_FRAMES];
            System.arraycopy(row, 0, frames, 0, MOVE_FRAMES);
            frames = SpriteSheet.cropToContent(frames);
            int w = DISPLAY_W;
            int h = Math.max(1, (int) Math.round(w * frames[0].getHeight() / (double) frames[0].getWidth()));
            for (int i = 0; i < frames.length; i++) frames[i] = SpriteManager.scale(frames[i], w, h);
            cachedFrames = new Animation.Frames(frames, w, h);
        }
        spriteW = cachedFrames.w();
        spriteH = cachedFrames.h();
        dirAnims = new Animation[4];
        for (int d = 0; d < 4; d++) dirAnims[d] = new Animation(cachedFrames.frames(), 10.0);
    }
}
