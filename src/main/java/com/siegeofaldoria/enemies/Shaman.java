package com.siegeofaldoria.enemies;

import java.awt.Color;
import java.util.List;

import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.fx.Effects;

/**
 * Chamane gobelin — soigne à intervalles réguliers les blessés qui marchent près de lui.
 */
public class Shaman extends Enemy {

    private static final double RADIUS = 95;
    private static final double EVERY  = 2.5;
    private static final double SHARE  = 0.10; // part des PV max rendue

    private double timer = EVERY;

    public Shaman(List<int[]> path, double boost) {
        super(path);
        name        = "Chamane gobelin";
        maxHp       = (int) (140 * boost);
        hp          = maxHp;
        speed       = scaledSpeed(64, boost);
        goldReward  = 22;
        scoreReward = 30;
        color       = new Color(80, 190, 120);
        size        = 24;
        loadWalk("shaman_walk", 40, 9.0);
    }

    @Override
    public void act(double dt, List<Enemy> all) {
        timer -= dt;
        if (timer > 0) return;
        boolean healed = false;
        for (Enemy e : all)
            if (e != this && !e.isBoss() && Math.hypot(e.getX() - x, e.getY() - y) <= RADIUS && e.heal(e.getMaxHp() * SHARE)) {
                Effects.floatingText(e.getX() - 4, e.getY() - 16, "+", new Color(120, 240, 130));
                healed = true;
            }
        if (healed) Effects.shockwave(x, y, RADIUS, new Color(110, 230, 130));
        timer = healed ? EVERY : 0.3; // personne à soigner : il regarde à nouveau très vite
    }
}
