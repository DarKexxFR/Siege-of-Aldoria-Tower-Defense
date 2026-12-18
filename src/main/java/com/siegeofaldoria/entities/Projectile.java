package com.siegeofaldoria.entities;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

import com.siegeofaldoria.fx.Effects;

/**
 * A projectile fired by a tower toward a target enemy.
 * Supports single-target and AoE-splash variants.
 */
public class Projectile {

    public enum ProjectileType { ARROW, MAGIC_BOLT, CANNONBALL, DRUID_VINES }

    private double x, y;
    private double snapTargetX, snapTargetY;
    private final Enemy  target;
    private final double speed;
    private final double damage;
    private final double splashRadius;
    private final double slowFactor;
    private final double slowDuration;
    private final ProjectileType type;

    /** For AoE: live reference to the enemy list supplied at creation. */
    private final List<Enemy> splashTargets;

    private boolean expired = false;
    private double  angle   = 0;
    private double  age     = 0;
    private final Color color;
    private final int   drawRadius;

    // ── Single-target constructor ──────────────────────────────────────────
    public Projectile(double startX, double startY, Enemy target,
                      double speed, double damage,
                      double splashRadius, double slowFactor, double slowDuration,
                      ProjectileType type) {
        this(startX, startY, target, speed, damage,
             splashRadius, slowFactor, slowDuration, type, null);
    }

    // ── AoE constructor ───────────────────────────────────────────────────
    public Projectile(double startX, double startY, Enemy target,
                      double speed, double damage,
                      double splashRadius, double slowFactor, double slowDuration,
                      ProjectileType type, List<Enemy> splashTargets) {
        this.x             = startX;
        this.y             = startY;
        this.target        = target;
        this.snapTargetX   = target.getX();
        this.snapTargetY   = target.getY();
        this.speed         = speed;
        this.damage        = damage;
        this.splashRadius  = splashRadius;
        this.slowFactor    = slowFactor;
        this.slowDuration  = slowDuration;
        this.type          = type;
        this.splashTargets = splashTargets;

        switch (type) {
            case ARROW       -> { color = new Color(200, 160, 60); drawRadius = 5; }
            case MAGIC_BOLT  -> { color = new Color(140, 80, 220); drawRadius = 7; }
            case CANNONBALL  -> { color = new Color(60, 60, 60);   drawRadius = 9; }
            case DRUID_VINES -> { color = new Color(70, 250, 130); drawRadius = 9; }
            default          -> { color = Color.WHITE;             drawRadius = 5; }
        }
    }

    // ── Update ─────────────────────────────────────────────────────────────
    public void update(double dt) {
        if (expired) return;
        age += dt;

        if (target.isAlive()) { snapTargetX = target.getX(); snapTargetY = target.getY(); }
        double tx   = target.isAlive() ? target.getX() : snapTargetX;
        double ty   = target.isAlive() ? target.getY() : snapTargetY;
        double dx   = tx - x;
        double dy   = ty - y;
        double dist = Math.sqrt(dx * dx + dy * dy);
        double move = speed * dt;

        if (dist > 0.001) angle = Math.atan2(dy, dx);
        if (dist <= move + drawRadius) {
            x = tx; y = ty;
            onHit();
        } else {
            x += (dx / dist) * move;
            y += (dy / dist) * move;
        }
    }

    private void onHit() {
        if (splashRadius > 0 && splashTargets != null) {
            hitSplash(splashTargets);
        } else {
            applyTo(target);
        }
        switch (type) {
            case CANNONBALL  -> { Effects.shockwave(x, y, splashRadius, new Color(255, 150, 60));
                                  Effects.burst(x, y, new Color(90, 80, 70), 10, 120); }
            case DRUID_VINES -> Effects.shockwave(x, y, splashRadius, new Color(90, 230, 60));
            case MAGIC_BOLT  -> Effects.burst(x, y, new Color(180, 120, 255), 6, 90);
            case ARROW       -> Effects.burst(x, y, new Color(230, 200, 120), 3, 60);
        }
        expired = true;
    }

    public void hitSplash(List<Enemy> enemies) {
        double cx = x;
        double cy = y;
        for (Enemy e : enemies) {
            double dx = e.getX() - cx;
            double dy = e.getY() - cy;
            if (Math.sqrt(dx * dx + dy * dy) <= splashRadius) applyTo(e);
        }
    }

    private void applyTo(Enemy e) {
        if (!e.isAlive()) return;
        if (e.isFlying() && type == ProjectileType.DRUID_VINES && e != target) return; // les lianes n'atteignent pas les volants
        e.takeDamage(damage, type == ProjectileType.MAGIC_BOLT);
        if (slowFactor < 1.0) e.applySlow(slowFactor, slowDuration);
    }

    // ── Draw ───────────────────────────────────────────────────────────────
    public void draw(Graphics2D g2) {
        if (expired) return;
        int ix = (int) x, iy = (int) y;
        switch (type) {
            case ARROW -> {
                double len = 12;
                int x2 = (int) (x - Math.cos(angle) * len);
                int y2 = (int) (y - Math.sin(angle) * len);
                g2.setStroke(new BasicStroke(2f));
                g2.setColor(new Color(110, 80, 40));
                g2.drawLine(ix, iy, x2, y2);
                g2.setColor(new Color(230, 230, 230));
                g2.fillOval(ix - 2, iy - 2, 4, 4);
            }
            case CANNONBALL -> {
                g2.setColor(new Color(0, 0, 0, 60));
                g2.fillOval(ix - drawRadius + 3, iy - drawRadius + 5, drawRadius * 2, drawRadius * 2);
                g2.setColor(color);
                g2.fillOval(ix - drawRadius, iy - drawRadius, drawRadius * 2, drawRadius * 2);
                g2.setColor(new Color(140, 140, 140));
                g2.fillOval(ix - drawRadius / 2, iy - drawRadius / 2, drawRadius / 2, drawRadius / 2);
            }
            case MAGIC_BOLT -> {
                int pulse = (int) (Math.sin(age * 30) * 2);
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 70));
                int gr = drawRadius + 4 + pulse;
                g2.fillOval(ix - gr, iy - gr, gr * 2, gr * 2);
                g2.setColor(color);
                g2.fillOval(ix - drawRadius, iy - drawRadius, drawRadius * 2, drawRadius * 2);
                g2.setColor(new Color(230, 210, 255));
                g2.fillOval(ix - 2, iy - 2, 4, 4);
            }
            default -> {
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 70));
                g2.fillOval(ix - drawRadius - 3, iy - drawRadius - 3,
                            (drawRadius + 3) * 2, (drawRadius + 3) * 2);
                g2.setColor(color);
                g2.fillOval(ix - drawRadius, iy - drawRadius, drawRadius * 2, drawRadius * 2);
            }
        }
    }

    // ── Getters ────────────────────────────────────────────────────────────
    public boolean isExpired()      { return expired; }
    public ProjectileType getType() { return type; }
    public double getSplashRadius() { return splashRadius; }
    public Enemy getTarget()        { return target; }
}
