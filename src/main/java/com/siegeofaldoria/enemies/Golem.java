package com.siegeofaldoria.enemies;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.fx.Effects;

/**
 * Golem de lave — se brise en deux petits golems quand il tombe.
 */
public class Golem extends Enemy {

    private static final int GAP = 16; // px entre les deux morceaux

    private final double boost;
    private final boolean small;

    public Golem(List<int[]> path, double boost) { this(path, boost, false); }

    private Golem(List<int[]> path, double boost, boolean small) {
        super(path);
        this.boost  = boost;
        this.small  = small;
        name        = small ? "Éclat de golem" : "Golem de lave";
        maxHp       = (int) ((small ? 80 : 270) * boost);
        hp          = maxHp;
        speed       = scaledSpeed(small ? 62 : 44, boost);
        goldReward  = small ? 6 : 20;
        scoreReward = small ? 10 : 45;
        livesCost   = small ? 1 : 2;
        armor       = small ? 0 : 0.15;
        color       = new Color(240, 120, 40);
        size        = small ? 20 : 34;
        loadWalk("golem_walk", small ? 30 : 50, small ? 12.0 : 8.0);
    }

    @Override
    public List<Enemy> onDeath() {
        if (small) return super.onDeath();
        Effects.shockwave(x, y, 40, new Color(255, 140, 50));
        List<Enemy> parts = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Golem g = new Golem(path, boost, true);
            g.placeAt(progress - i * GAP);
            g.moveDir = moveDir;
            parts.add(g);
        }
        return parts;
    }
}
