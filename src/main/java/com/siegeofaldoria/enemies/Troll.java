package com.siegeofaldoria.enemies;

import com.siegeofaldoria.entities.Enemy;

import java.awt.*;
import java.util.List;

/**
 * Troll de Pierre — lent, énorme réserve de vie, armure épaisse.
 * Se régénère s'il n'a pas été touché depuis 2 secondes. Coûte 2 vies.
 */
public class Troll extends Enemy {

    private static final double REGEN_DELAY = 2.0;
    private static final double REGEN_RATE  = 0.03; // 3 % des PV max / s

    public Troll(List<int[]> path, double boost) {
        super(path);
        name        = "Troll";
        maxHp       = (int)(450 * boost);
        hp          = maxHp;
        speed       = scaledSpeed(42, boost);
        goldReward  = 30;
        scoreReward = 50;
        livesCost   = 2;
        armor       = 0.20;
        color       = new Color(130, 100, 60);
        size        = 34;
        com.siegeofaldoria.util.Animation.Frames[] fr =
            com.siegeofaldoria.util.DirectionalSprites.load("/assets/enemies/troll_walk.png", 8, 48);
        if (fr != null) {
            spriteW = fr[0].w(); spriteH = fr[0].h();
            dirAnims = com.siegeofaldoria.util.DirectionalSprites.animations(fr, 10.0);
        }
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (isAlive() && timeSinceHit > REGEN_DELAY && hp < maxHp) {
            hp = Math.min(maxHp, hp + maxHp * REGEN_RATE * dt);
        }
    }

    @Override
    protected void drawFallback(Graphics2D g2) {
        super.drawFallback(g2);
        int cx = (int) x, cy = (int) y;
        // Défenses
        g2.setColor(new Color(235, 225, 200));
        g2.fillPolygon(new int[]{cx - 7, cx - 4, cx - 2}, new int[]{cy + 6, cy + 13, cy + 6}, 3);
        g2.fillPolygon(new int[]{cx + 7, cx + 4, cx + 2}, new int[]{cy + 6, cy + 13, cy + 6}, 3);
        // Taches de pierre
        g2.setColor(new Color(100, 95, 90));
        g2.fillOval(cx - 12, cy - 12, 7, 6);
        g2.fillOval(cx + 6, cy - 10, 6, 5);
    }

    @Override
    public void draw(Graphics2D g2) {
        super.draw(g2);
        // Indicateur de régénération (sprite ou dessin vectoriel)
        if (isAlive() && timeSinceHit > REGEN_DELAY && hp < maxHp) {
            int r = getSize() / 2;
            g2.setColor(new Color(90, 230, 90, 200));
            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            g2.drawString("+", (int) x + r - 4, (int) y - r + 6);
        }
    }
}
