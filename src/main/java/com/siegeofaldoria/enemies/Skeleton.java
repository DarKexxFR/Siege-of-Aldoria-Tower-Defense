package com.siegeofaldoria.enemies;

import java.awt.Color;
import java.util.List;

import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.fx.Effects;

/**
 * Squelette — sort du sol en plein milieu de la route, déjà loin de l'entrée.
 */
public class Skeleton extends Enemy {

    private static final double RISE = 1.5; // secondes pour sortir de terre

    private double rising = RISE;

    /** @param where point de sortie, en part de la route (0 = entrée, 1 = arrivée). */
    public Skeleton(List<int[]> path, double boost, double where) {
        super(path);
        name        = "Squelette";
        maxHp       = (int) (90 * boost);
        hp          = maxHp;
        speed       = scaledSpeed(68, boost);
        goldReward  = 12;
        scoreReward = 16;
        color       = new Color(222, 212, 186);
        size        = 24;
        sunk        = 1;
        loadWalk("skeleton_walk", 42, 10.0);
        placeAt(pathLength() * where);
        Effects.burst(x, y + 12, new Color(120, 92, 62), 8, 70);
    }

    @Override public boolean isHidden() { return rising > 0; }

    @Override
    public void update(double dt) {
        if (rising > 0) {
            rising -= dt;
            sunk = Math.max(0, Math.min(1, rising / (RISE - 0.3)));
            if (rising <= 0) Effects.burst(x, y + 14, new Color(120, 92, 62), 6, 60);
            return;
        }
        super.update(dt);
    }
}
