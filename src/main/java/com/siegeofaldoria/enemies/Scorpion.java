package com.siegeofaldoria.enemies;

import java.awt.Color;
import java.util.List;

import com.siegeofaldoria.entities.Enemy;

/**
 * Scorpion des sables — plonge régulièrement sous la route : plus rien ne peut le viser, le blesser ni l'arrêter.
 */
public class Scorpion extends Enemy {

    private static final double ABOVE = 3.4, BELOW = 1.4, DIVE = 0.3; // secondes

    private double clock;

    public Scorpion(List<int[]> path, double boost) {
        super(path);
        name        = "Scorpion des sables";
        maxHp       = (int) (170 * boost);
        hp          = maxHp;
        speed       = scaledSpeed(76, boost);
        goldReward  = 20;
        scoreReward = 28;
        armor       = 0.10;
        color       = new Color(205, 132, 60);
        size        = 28;
        loadWalk("scorpion_walk", 42, 12.0);
    }

    @Override public boolean isHidden() { return clock > ABOVE; }

    @Override
    public void update(double dt) {
        super.update(dt);
        clock = (clock + dt) % (ABOVE + BELOW);
        // Il s'enfonce juste avant de disparaître et ressort juste avant de redevenir vulnérable
        double in = (clock - (ABOVE - DIVE)) / DIVE, out = (ABOVE + BELOW - clock) / DIVE;
        sunk = Math.max(0, Math.min(1, Math.min(in, out)));
    }
}
