package com.siegeofaldoria.enemies;

import java.awt.Color;
import java.util.List;

import com.siegeofaldoria.entities.Enemy;

/**
 * Goblin — fast but fragile. Scouts that slip through gaps.
 */
public class Goblin extends Enemy {

    public Goblin(List<int[]> path, double boost) {
        super(path);
        name        = "Goblin";
        maxHp       = (int)(55 * boost);
        hp          = maxHp;
        speed       = 110 * boost;
        goldReward  = 11;
        scoreReward = 10;
        color       = new Color(120, 200, 70);
        size        = 22;
    }
}
