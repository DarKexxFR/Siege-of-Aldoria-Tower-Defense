package com.siegeofaldoria.enemies;

import java.awt.Color;
import java.util.List;

import com.siegeofaldoria.entities.Enemy;

/**
 * Loup affamé — le plus rapide au sol. Il saute par-dessus le premier soldat qui lui barre la route.
 */
public class Wolf extends Enemy {

    private static final double LEAP = 115; // px, de quoi retomber derrière le soldat

    private final double run;
    private boolean leaped = false;
    private double  leapLeft = 0;

    public Wolf(List<int[]> path, double boost) {
        super(path);
        name        = "Loup affamé";
        maxHp       = (int) (70 * boost);
        hp          = maxHp;
        run         = scaledSpeed(130, boost);
        speed       = run;
        goldReward  = 11;
        scoreReward = 14;
        color       = new Color(130, 122, 124);
        size        = 24;
        loadWalk("wolf_walk", 46, 14.0);
    }

    @Override
    public void setBlocked(boolean b) {
        if (b && !leaped) { leaped = true; leapLeft = LEAP; }
        super.setBlocked(b && leapLeft <= 0);
    }

    @Override public boolean isGrounded() { return leapLeft <= 0; }

    @Override
    public void update(double dt) {
        double from = progress;
        speed = leapLeft > 0 ? run * 1.5 : run;
        super.update(dt);
        if (leapLeft > 0) leapLeft -= Math.max(progress - from, 1e-3);
        lift = leapLeft > 0 ? (int) (Math.sin(Math.PI * leapLeft / LEAP) * 24) : 0;
    }
}
