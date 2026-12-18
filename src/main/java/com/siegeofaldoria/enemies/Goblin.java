package com.siegeofaldoria.enemies;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

import com.siegeofaldoria.entities.Enemy;

/**
 * Goblin — rapide mais fragile. Éclaireurs qui se faufilent entre les défenses.
 */
public class Goblin extends Enemy {

    public Goblin(List<int[]> path, double boost) {
        super(path);
        name        = "Goblin";
        maxHp       = (int)(55 * boost);
        hp          = maxHp;
        speed       = scaledSpeed(110, boost);
        goldReward  = 11;
        scoreReward = 10;
        color       = new Color(120, 200, 70);
        size        = 22;
        com.siegeofaldoria.util.Animation.Frames[] fr =
            com.siegeofaldoria.util.DirectionalSprites.load("/assets/enemies/goblin_walk.png", 8, 34);
        if (fr != null) {
            spriteW = fr[0].w(); spriteH = fr[0].h();
            dirAnims = com.siegeofaldoria.util.DirectionalSprites.animations(fr, 10.0);
        }
    }

    @Override
    protected void drawFallback(Graphics2D g2) {
        // Oreilles pointues
        int cx = (int) x, cy = (int) y, h = size / 2;
        g2.setColor(color.darker());
        g2.fillPolygon(new int[]{cx - h + 2, cx - h - 6, cx - h + 6}, new int[]{cy - 4, cy - 10, cy - 8}, 3);
        g2.fillPolygon(new int[]{cx + h - 2, cx + h + 6, cx + h - 6}, new int[]{cy - 4, cy - 10, cy - 8}, 3);
        super.drawFallback(g2);
        // Dague
        g2.setColor(new Color(200, 200, 210));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(cx + h - 2, cy + 4, cx + h + 6, cy - 2);
    }
}
