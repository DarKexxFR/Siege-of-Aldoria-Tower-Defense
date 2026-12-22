package com.siegeofaldoria.enemies;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.fx.Effects;

/**
 * Orc porte-bouclier — son bouclier encaisse flèches, boulets, lianes et épées jusqu'à ce qu'il casse.
 * La magie passe à travers. Le bouclier est dessiné par le jeu, par-dessus la planche de l'orc.
 */
public class ShieldBearer extends Enemy {

    private static final Color STEEL = new Color(150, 170, 200);

    private final double shieldMax;
    private double shield;

    public ShieldBearer(List<int[]> path, double boost) {
        super(path);
        name        = "Porte-bouclier";
        maxHp       = (int) (190 * boost);
        hp          = maxHp;
        shieldMax   = 170 * boost;
        shield      = shieldMax;
        speed       = scaledSpeed(60, boost);
        goldReward  = 24;
        scoreReward = 34;
        armor       = 0.10;
        color       = new Color(70, 110, 90);
        size        = 30;
        loadWalk("shieldbearer_walk", 46, 9.0);
    }

    @Override
    public void takeDamage(double dmg, boolean pierce) {
        if (pierce || shield <= 0 || hp <= 0) { super.takeDamage(dmg, pierce); return; }
        shield -= dmg;
        hitFlash = 0.08;
        timeSinceHit = 0;
        if (shield <= 0) {
            Effects.burst(x, y, STEEL, 12, 130);
            Effects.floatingText(x, y - 20, "Bouclier brisé !", new Color(200, 216, 240));
        }
    }

    @Override protected boolean isHurt() { return super.isHurt() || shield < shieldMax; }

    @Override
    public void draw(Graphics2D g2) {
        if (shield <= 0) { super.draw(g2); return; }
        int cx = (int) x, cy = (int) y + 6;
        if (moveDir == Direction.UP) { drawShield(g2, cx - 13, cy, 14); super.draw(g2); return; }
        super.draw(g2);
        switch (moveDir) {
            case LEFT  -> drawShield(g2, cx - 7, cy, 9);
            case RIGHT -> drawShield(g2, cx + 7, cy, 9);
            default    -> drawShield(g2, cx + 7, cy, 14);
        }
    }

    /** Pavois de fer, plus étroit de profil. */
    private void drawShield(Graphics2D g2, int cx, int cy, int w) {
        paintShield(g2, cx, cy, w, shield < shieldMax * 0.5);
    }

    /** Le pavois seul, aussi utilisé pour l'icône de l'interface. */
    public static void paintShield(Graphics2D g2, int cx, int cy, int w, boolean cracked) {
        int h = w > 10 ? 18 : 16, l = cx - w / 2, t = cy - h / 2;
        plate(g2, l - 1, t - 1, w + 2, h + 2, new Color(12, 12, 18));
        plate(g2, l, t, w, h, new Color(92, 104, 130));
        g2.setColor(new Color(172, 186, 212));
        g2.fillRect(l + 1, t + 1, w - 2, 2);
        g2.fillRect(l + 1, t + 1, 2, h - 7);
        g2.setColor(new Color(150, 46, 40));
        g2.fillRect(cx - 1, t + 4, 2, h - 8);
        if (w > 10) g2.fillRect(l + 3, t + 6, w - 6, 2);
        if (cracked) {
            g2.setColor(new Color(20, 20, 28));
            g2.drawLine(l + 2, t + 4, cx + 1, t + 9);
            g2.drawLine(cx + 1, t + 9, l + w - 3, t + 11);
        }
    }

    private static void plate(Graphics2D g2, int x, int y, int w, int h, Color c) {
        g2.setColor(c);
        g2.fillRect(x, y, w, h - 4);
        g2.fillPolygon(new int[]{x, x + w, x + w / 2 + 1, x + w / 2}, new int[]{y + h - 4, y + h - 4, y + h, y + h}, 4);
    }

    @Override
    protected void drawHpBar(Graphics2D g2) {
        super.drawHpBar(g2);
        if (shield <= 0) return;
        int w = 26, bx = (int) x - w / 2, by = (int) y - spriteH / 2 - 11; // liseré d'acier posé sur la barre de vie
        g2.setColor(new Color(0x0A0A0C));
        g2.fillRect(bx - 1, by - 1, w + 2, 4);
        g2.setColor(STEEL.brighter());
        g2.fillRect(bx, by, Math.max(1, (int) (w * shield / shieldMax)), 2);
    }
}
