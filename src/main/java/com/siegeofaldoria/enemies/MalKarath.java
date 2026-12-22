package com.siegeofaldoria.enemies;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import com.siegeofaldoria.fx.Effects;

/**
 * Mal'Karath — le sorcier banni, boss final de la campagne.
 * Invoque des Slimes corrompus et se protège d'un bouclier de Cristal Noir.
 */
public class MalKarath extends com.siegeofaldoria.entities.Enemy {

    private final double boost;
    private final List<int[]> basePath;
    private double summonTimer = 4.0;
    private double shieldTimer = 10.0;
    private double shieldLeft  = 0;
    private double anim        = 0;

    public MalKarath(List<int[]> path, double boost) {
        super(path);
        this.boost    = boost;
        this.basePath = new ArrayList<>(path);
        name        = "Mal'Karath";
        maxHp       = (int)(6000 * boost);
        hp          = maxHp;
        speed       = scaledSpeed(32, boost);
        goldReward  = 500;
        scoreReward = 2500;
        livesCost   = 20;
        boss        = true;
        armor       = 0.10;
        color       = new Color(70, 20, 100);
        size        = 44;
        com.siegeofaldoria.util.Animation.Frames[] fr =
            com.siegeofaldoria.util.DirectionalSprites.load("/assets/enemies/malkarath.png", 8, 64);
        if (fr != null) {
            spriteW = fr[0].w(); spriteH = fr[0].h();
            dirAnims = com.siegeofaldoria.util.DirectionalSprites.animations(fr, 8.0);
        }
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        anim += dt;
        if (!isAlive()) return;

        summonTimer -= dt;
        if (summonTimer <= 0) {
            summonTimer = 5.0;
            for (int i = 0; i < 3; i++) {
                Slim s = new Slim(new ArrayList<>(basePath), boost * 0.6);
                s.placeLike(this);
                spawned.add(s);
            }
            Effects.shockwave(x, y, 70, new Color(170, 80, 255));
            Effects.floatingText(x, y - 36, "Invocation !", new Color(200, 140, 255));
        }

        shieldTimer -= dt;
        if (shieldTimer <= 0) {
            shieldTimer = 14.0;
            shieldLeft  = 3.0;
            Effects.floatingText(x, y - 36, "Bouclier !", new Color(150, 150, 255));
        }
        if (shieldLeft > 0) shieldLeft -= dt;
        armor = shieldLeft > 0 ? 0.75 : 0.10;
    }

    @Override
    public void draw(Graphics2D g2) {
        int cx = (int) x, cy = (int) y;
        int r  = size / 2;

        if (dirAnims != null) {
            super.draw(g2); // sprite + anneau de ralentissement (pas de barre : boss)
            drawShield(g2, cx, cy, Math.max(r, spriteH / 2));
            return;
        }

        // Robe
        g2.setColor(new Color(0, 0, 0, 70));
        g2.fillOval(cx - r + 3, cy - r + 5, size, size);
        g2.setColor(hitFlash > 0 ? color.brighter() : color);
        g2.fillPolygon(new int[]{cx - r, cx, cx + r}, new int[]{cy + r, cy - r, cy + r}, 3);
        g2.setColor(new Color(40, 10, 60));
        g2.fillOval(cx - 11, cy - r - 4, 22, 22);

        // Yeux luisants
        g2.setColor(new Color(255, 60, 200));
        g2.fillOval(cx - 6, cy - r + 4, 4, 4);
        g2.fillOval(cx + 2, cy - r + 4, 4, 4);

        // Bâton + Cristal Noir
        g2.setColor(new Color(90, 60, 30));
        g2.setStroke(new BasicStroke(3f));
        g2.drawLine(cx + r - 4, cy + r, cx + r + 2, cy - r);
        g2.setColor(new Color(30, 0, 40));
        g2.fillPolygon(new int[]{cx + r + 2, cx + r - 4, cx + r + 2, cx + r + 8},
                       new int[]{cy - r - 12, cy - r - 4, cy - r + 4, cy - r - 4}, 4);
        g2.setColor(new Color(200, 80, 255));
        g2.setStroke(new BasicStroke(1f));
        g2.drawPolygon(new int[]{cx + r + 2, cx + r - 4, cx + r + 2, cx + r + 8},
                       new int[]{cy - r - 12, cy - r - 4, cy - r + 4, cy - r - 4}, 4);

        drawShield(g2, cx, cy, r);
        drawSlowRing(g2);
    }

    @Override
    protected void drawGround(Graphics2D g2) {
        // Aura pulsante
        int ar = size / 2 + 8 + (int) (Math.sin(anim * 4) * 4);
        g2.setColor(new Color(140, 40, 200, 50));
        g2.fillOval((int) x - ar, (int) y - ar, ar * 2, ar * 2);
        super.drawGround(g2);
    }

    private void drawShield(Graphics2D g2, int cx, int cy, int r) {
        if (shieldLeft <= 0) return;
        int R = r + 6;
        g2.setColor(new Color(150, 150, 255, 90));
        g2.fillOval(cx - R, cy - R, R * 2, R * 2);
        g2.setColor(new Color(200, 200, 255, 200));
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(cx - R, cy - R, R * 2, R * 2);
        g2.setStroke(new BasicStroke(1f));
    }

    public boolean isShielded() { return shieldLeft > 0; }
}
