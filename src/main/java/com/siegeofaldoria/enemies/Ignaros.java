package com.siegeofaldoria.enemies;

import java.awt.Color;
import java.util.List;

import com.siegeofaldoria.fx.Effects;

/**
 * Ignaros — le Dragon ancestral corrompu. Boss volant du Mont du Dragon.
 * Périodiquement, un souffle ardent le rend plus rapide pendant quelques secondes.
 */
public class Ignaros extends Dragon {

    private double rageTimer = 6.0;
    private double rageLeft  = 0;
    private final double baseSpeed;

    public Ignaros(List<int[]> path, double boost) {
        super(path, boost);
        name        = "Ignaros";
        maxHp       = (int)(4500 * boost);
        hp          = maxHp;
        speed       = scaledSpeed(45, boost);
        baseSpeed   = speed;
        goldReward  = 300;
        scoreReward = 1000;
        livesCost   = 10;
        boss        = true;
        armor       = 0.15;
        color       = new Color(150, 20, 40);
        wingColor   = new Color(90, 10, 20, 200);
        wingScale   = 1.8;
        size        = 54;
        loadSprite("/assets/enemies/ignaros.png", 72); // absent → dessin vectoriel du boss
    }

    @Override protected String spritePath() { return "/assets/enemies/ignaros.png"; }

    @Override
    protected void drawGround(java.awt.Graphics2D g2) {
        if (dirAnims != null) {
            // Aura de braises : on distingue le boss des dragons ordinaires
            int r = 38 + (int) (Math.sin(wingAnim * 0.7) * 3) + (rageLeft > 0 ? 8 : 0);
            g2.setColor(new Color(255, rageLeft > 0 ? 90 : 60, 20, rageLeft > 0 ? 70 : 45));
            g2.fillOval((int) x - r, (int) y - r - 6, r * 2, r * 2);
        }
        super.drawGround(g2);
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        rageTimer -= dt;
        if (rageTimer <= 0) {
            rageTimer = 9.0;
            rageLeft  = 2.5;
            Effects.shockwave(x, y, 90, new Color(255, 120, 30));
            Effects.floatingText(x, y - 40, "RAGE !", new Color(255, 140, 40));
        }
        if (rageLeft > 0) {
            rageLeft -= dt;
            speed = baseSpeed * 1.6;
            if (Math.random() < dt * 25) Effects.burst(x, y, new Color(255, 130, 20), 1, 40);
        } else {
            speed = baseSpeed;
        }
    }
}
