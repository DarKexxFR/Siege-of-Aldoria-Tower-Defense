package com.siegeofaldoria.enemies;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

import com.siegeofaldoria.entities.Enemy;

/**
 * Feu follet — âme d'un druide. Ni les soldats ni les ralentissements n'ont de prise sur lui.
 */
public class Wisp extends Enemy {

    private double anim = 0;

    public Wisp(List<int[]> path, double boost) {
        super(path);
        name        = "Feu follet";
        maxHp       = (int) (115 * boost);
        hp          = maxHp;
        speed       = scaledSpeed(82, boost);
        goldReward  = 16;
        scoreReward = 22;
        color       = new Color(90, 220, 205);
        size        = 24;
        loadWalk("wisp_walk", 40, 9.0);
    }

    @Override public boolean isGrounded() { return false; }
    @Override public void applySlow(double factor, double dur) {}

    @Override
    public void update(double dt) {
        super.update(dt);
        anim += dt;
        lift = 5 + (int) Math.round(Math.sin(anim * 4) * 2);
    }

    @Override
    protected void drawGround(Graphics2D g2) {
        for (int i = 3; i > 0; i--) { // lueur sur la route, à la place de l'ombre
            int w = 10 + i * 10;
            g2.setColor(new Color(110, 240, 220, 34));
            g2.fillOval((int) x - w / 2, (int) y + 12 - w / 5, w, w * 2 / 5);
        }
    }
}
