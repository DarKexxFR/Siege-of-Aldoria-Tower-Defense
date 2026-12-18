package com.siegeofaldoria.enemies;

import com.siegeofaldoria.entities.Enemy;

import java.awt.*;
import java.awt.geom.GeneralPath;
import java.util.List;

/**
 * Dragon — ennemi volant : ignore les soldats de la Caserne (non bloqué, non attaqué au corps-à-corps).
 * Coûte 3 vies s'il atteint la sortie.
 */
public class Dragon extends Enemy {

    protected double wingAnim = 0; // wing flap angle
    protected Color  wingColor = new Color(180, 30, 20, 180);
    protected double wingScale = 1.0;

    public Dragon(List<int[]> path, double boost) {
        super(path);
        name        = "Dragon";
        maxHp       = (int)(900 * boost);
        hp          = maxHp;
        speed       = scaledSpeed(80, boost);
        goldReward  = 80;
        scoreReward = 150;
        livesCost   = 3;
        flying      = true;
        color       = new Color(200, 50, 30);
        size        = 36;
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        wingAnim += dt * 6.0; // flap frequency
    }

    @Override
    public void draw(Graphics2D g2) {
        int px = (int) x;
        int py = (int) y - 6; // en vol : légèrement au-dessus de son ombre

        // Ombre au sol
        g2.setColor(new Color(0, 0, 0, 50));
        g2.fillOval(px - size / 2, (int) y + size / 2 - 4, size, 10);

        // Wings
        double ws = wingScale;
        double wFlap = Math.sin(wingAnim) * 12 * ws;
        g2.setColor(wingColor);
        GeneralPath leftWing = new GeneralPath();
        leftWing.moveTo(px, py);
        leftWing.curveTo(px - 28 * ws, py - 20 * ws + wFlap, px - 22 * ws, py + 10 * ws, px - 8 * ws, py + 6 * ws);
        leftWing.closePath();
        g2.fill(leftWing);
        GeneralPath rightWing = new GeneralPath();
        rightWing.moveTo(px, py);
        rightWing.curveTo(px + 28 * ws, py - 20 * ws + wFlap, px + 22 * ws, py + 10 * ws, px + 8 * ws, py + 6 * ws);
        rightWing.closePath();
        g2.fill(rightWing);

        // Body
        int half = size / 2;
        g2.setColor(hitFlash > 0 ? color.brighter() : color);
        g2.fillOval(px - half, py - half, size, size);
        g2.setColor(color.darker());
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(px - half, py - half, size, size);

        // Eyes
        g2.setColor(Color.YELLOW);
        g2.fillOval(px - 8, py - 6, 6, 6);
        g2.fillOval(px + 2, py - 6, 6, 6);
        g2.setColor(Color.BLACK);
        g2.fillOval(px - 6, py - 5, 3, 3);
        g2.fillOval(px + 4, py - 5, 3, 3);

        drawHpBar(g2);
        drawSlowRing(g2);
    }
}
