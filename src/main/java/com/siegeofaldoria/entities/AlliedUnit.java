package com.siegeofaldoria.entities;

import java.awt.*;
import java.util.List;

/**
 * Soldat invoqué par la Caserne. Attaque les ennemis en portée et bloque leur avancée.
 * Géré par Caserne (respawn automatique à la mort).
 */
public class AlliedUnit {

    private double x, y;
    private double hp, maxHp;
    private double damage;
    private final double attackRange;
    private double attackCooldown = 0;
    private static final double ATTACK_RATE   = 1.2;  // attaques/s
    private static final double CONTACT_DPS   = 12.0; // + 8 par « vie » que coûte l'ennemi
    private static final double REGEN_RATE    = 6.0;  // PV/s hors combat
    public  static final double BLOCK_RANGE   = 45.0; // ennemi bloqué ET prend des dégâts de contact
    private static final double CONTACT_RANGE = BLOCK_RANGE;

    private boolean alive = true;
    private final boolean fury;
    private double  swing = 0;      // animation d'attaque
    private boolean inCombat = false;

    // Sprite optionnel (planche 8×4 : bas, haut, gauche, droite) ; absent → dessin vectoriel
    private static final String SPRITE = "/assets/units/soldier_walk.png";
    private final com.siegeofaldoria.util.Animation[] anims;
    private int spriteW, spriteH;
    private int facing = 0; // Enemy.Direction.ordinal()

    public AlliedUnit(double x, double y, boolean fury, double baseDamage, double baseRange) {
        this.x           = x;
        this.y           = y;
        this.fury        = fury;
        this.attackRange = baseRange;
        this.damage      = fury ? baseDamage * 1.5 : baseDamage;
        this.maxHp       = fury ? 120 : 60;
        this.hp          = maxHp;
        com.siegeofaldoria.util.Animation.Frames[] fr =
            com.siegeofaldoria.util.DirectionalSprites.load(SPRITE, 8, 32);
        if (fr != null) {
            spriteW = fr[0].w(); spriteH = fr[0].h();
            anims = com.siegeofaldoria.util.DirectionalSprites.animations(fr, 10.0);
        } else {
            anims = null;
        }
    }

    public void update(double dt, List<Enemy> enemies) {
        if (!alive) return;

        if (attackCooldown > 0) attackCooldown -= dt;

        if (swing > 0) swing -= dt;

        // Attaque l'ennemi terrestre le plus proche en portée
        Enemy nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (Enemy e : enemies) {
            if (!e.isAlive() || !e.isGrounded()) continue;
            double dx = e.getX() - x, dy = e.getY() - y;
            double dist = Math.sqrt(dx * dx + dy * dy);
            if (dist < attackRange && dist < nearestDist) {
                nearestDist = dist;
                nearest = e;
            }
        }
        if (nearest != null) {
            double dx = nearest.getX() - x, dy = nearest.getY() - y;
            facing = Math.abs(dx) > Math.abs(dy) ? (dx < 0 ? 2 : 3) : (dy < 0 ? 1 : 0);
        }
        if (nearest != null && attackCooldown <= 0) {
            nearest.takeDamage(damage);
            attackCooldown = 1.0 / ATTACK_RATE;
            swing = 0.18;
        }

        // Dégâts de contact de l'ennemi terrestre le plus menaçant
        inCombat = false;
        double worstDps = 0;
        for (Enemy e : enemies) {
            if (!e.isAlive() || !e.isGrounded()) continue;
            double dx = e.getX() - x, dy = e.getY() - y;
            if (Math.sqrt(dx * dx + dy * dy) < CONTACT_RANGE) {
                worstDps = Math.max(worstDps, CONTACT_DPS + 8.0 * e.getLivesCost());
                inCombat = true;
            }
        }
        hp -= worstDps * dt;
        if (!inCombat && nearest == null) hp = Math.min(maxHp, hp + REGEN_RATE * dt);
        if (hp <= 0) alive = false;
        if (anims != null) {
            if (inCombat || nearest != null) anims[facing].update(dt);
            else { facing = 0; anims[facing].reset(); }
        }
    }

    public void draw(Graphics2D g2) {
        if (!alive) return;
        int cx = (int) x, cy = (int) y;

        if (anims != null) {
            java.awt.image.BufferedImage f = anims[facing].getCurrentFrame();
            if (fury) {
                g2.setColor(new Color(255, 160, 30, 60));
                g2.fillOval(cx - 16, cy - 14, 32, 30);
            }
            int lunge = swing > 0 ? (facing == 2 ? -2 : facing == 3 ? 2 : 0) : 0;
            Object prev = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            if (f.getWidth() == spriteW && f.getHeight() == spriteH)
                g2.drawImage(com.siegeofaldoria.util.Relief.outlined(f), cx - spriteW / 2 + lunge - 1, cy - spriteH / 2 - 1, null);
            else g2.drawImage(f, cx - spriteW / 2 + lunge, cy - spriteH / 2, spriteW, spriteH, null);
            if (prev != null) g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, prev);
            return;
        }

        // Corps
        Color body = fury ? new Color(255, 160, 30) : new Color(60, 140, 255);
        Color rim  = fury ? new Color(180, 90, 0)   : new Color(20, 70, 160);
        g2.setColor(rim);
        g2.fillOval(cx - 11, cy - 11, 22, 22);
        g2.setColor(body);
        g2.fillOval(cx - 9,  cy - 9,  18, 18);

        // Épée
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2f));
        if (swing > 0) {
            g2.drawLine(cx - 2, cy + 6, cx + 9, cy - 1);
            g2.drawLine(cx + 1, cy - 1, cx + 5, cy + 4);
        } else {
            g2.drawLine(cx - 4, cy + 5, cx + 4, cy - 5);
            g2.drawLine(cx - 4, cy - 2, cx + 4, cy - 2);
        }

        if (fury) {
            g2.setColor(new Color(255, 160, 30, 45));
            g2.fillOval(cx - 15, cy - 15, 30, 30);
        }
    }

    /** Ombre, dessinée avant toutes les tours et unités. */
    public void drawGround(Graphics2D g2) {
        if (!alive || anims == null) return;
        int cx = (int) x, cy = (int) y;
        java.awt.Rectangle b = com.siegeofaldoria.util.Relief.bounds(anims[0].getCurrentFrame());
        com.siegeofaldoria.util.Relief.shadow(g2, cx, cy - spriteH / 2 + b.y + b.height - 2, Math.max(14, b.width * 4 / 5));
    }

    /** Barre de vie, seulement une fois le soldat blessé ; dessinée après toutes les unités. */
    public void paintBar(Graphics2D g2) {
        if (alive && hp < maxHp) drawHpBar(g2, (int) x, (int) y - (anims != null ? spriteH / 2 + 4 : 16));
    }

    /** Ordonnée des pieds, pour l'ordre de dessin. */
    public double getFootY() { return y + (anims != null ? spriteH / 2.0 : 11); }

    private void drawHpBar(Graphics2D g2, int cx, int by) {
        int barW = 20, bx = cx - barW / 2;
        g2.setColor(new Color(0x0A0A0C));
        g2.fillRect(bx - 1, by - 1, barW + 2, 5);
        double ratio = hp / maxHp;
        Color hpC = ratio > 0.5 ? new Color(80, 200, 80)
                  : ratio > 0.25 ? new Color(220, 200, 40)
                  : new Color(220, 60, 60);
        g2.setColor(hpC);
        g2.fillRect(bx, by, (int)(barW * ratio), 3);
    }

    /** Force la mort de l'unité (ex: remplacement Fureur). */
    public void kill() { alive = false; hp = 0; }

    public boolean isAlive() { return alive; }
    public double  getX()    { return x; }
    public double  getY()    { return y; }
}
