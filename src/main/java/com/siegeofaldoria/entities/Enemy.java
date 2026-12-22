package com.siegeofaldoria.entities;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.util.Animation;

import com.siegeofaldoria.util.Relief;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class for all enemies walking along the path.
 * Tracks movement direction so subclasses can pick the right animation row.
 */
public abstract class Enemy {

    // ── Direction ──────────────────────────────────────────────────────────
    public enum Direction { DOWN, UP, LEFT, RIGHT }
    protected Direction moveDir = Direction.RIGHT;

    // ── Position ───────────────────────────────────────────────────────────
    protected double x, y;

    // ── Path tracking ──────────────────────────────────────────────────────
    protected List<int[]> path;
    protected int     waypointIndex = 0;
    protected boolean reachedEnd    = false;
    /** Distance parcourue le long du chemin (px) — sert au ciblage des tours. */
    protected double  progress      = 0;

    // ── Stats ──────────────────────────────────────────────────────────────
    protected int    maxHp;
    protected double hp;
    protected double speed;
    protected int    goldReward;
    protected int    scoreReward;
    protected int    livesCost = 1;
    protected Color  color;
    protected String name;
    protected int    size = 28;
    protected boolean flying = false;
    protected boolean boss   = false;
    /** Fraction des dégâts ignorés (0 = aucune armure). */
    protected double armor   = 0;

    // ── Sprite statique (optionnel) ────────────────────────────────────────
    protected BufferedImage sprite  = null;
    protected int           spriteW = 0;
    protected int           spriteH = 0;
    private Rectangle       stance;

    // ── Animations directionnelles (prioritaires sur sprite statique) ──────
    // Index = Direction.ordinal() : 0=DOWN 1=UP 2=LEFT 3=RIGHT
    protected Animation[] dirAnims = null;

    // ── Status effects ─────────────────────────────────────────────────────
    protected double  slowTimer  = 0;
    protected double  slowFactor = 1.0;
    private   boolean blocked    = false;
    protected double  hitFlash   = 0;
    protected double  timeSinceHit = 99;

    // ── Invocations (boss) ────────────────────────────────────────────────
    protected final List<Enemy> spawned = new ArrayList<>();

    public Enemy(List<int[]> path) {
        this.path = path;
        if (!path.isEmpty()) {
            x = path.get(0)[0] * Game.TILE_SIZE + Game.TILE_SIZE / 2.0;
            y = path.get(0)[1] * Game.TILE_SIZE + Game.TILE_SIZE / 2.0;
            waypointIndex = 1;
        }
    }

    /**
     * Le multiplicateur de difficulté s'applique pleinement aux PV,
     * mais seulement en partie à la vitesse (sinon les ennemis deviennent injouables).
     */
    protected static double scaledSpeed(double base, double boost) {
        return base * Math.min(1.6, 1.0 + (boost - 1.0) * 0.18);
    }

    // ── Update ─────────────────────────────────────────────────────────────
    public void update(double dt) {
        if (hitFlash > 0) hitFlash -= dt;
        timeSinceHit += dt;

        // Slow tick
        if (slowTimer > 0) {
            slowTimer -= dt;
            if (slowTimer <= 0) { slowTimer = 0; slowFactor = 1.0; }
        }

        if (waypointIndex >= path.size()) { reachedEnd = true; return; }

        if (!blocked) {
            int[]  wp   = path.get(waypointIndex);
            double tx   = wp[0] * Game.TILE_SIZE + Game.TILE_SIZE / 2.0;
            double ty   = wp[1] * Game.TILE_SIZE + Game.TILE_SIZE / 2.0;
            double dx   = tx - x;
            double dy   = ty - y;
            double dist = Math.sqrt(dx * dx + dy * dy);
            double move = speed * slowFactor * dt;

            Direction newDir;
            if (Math.abs(dx) >= Math.abs(dy)) {
                newDir = (dx >= 0) ? Direction.RIGHT : Direction.LEFT;
            } else {
                newDir = (dy >= 0) ? Direction.DOWN  : Direction.UP;
            }
            if (dirAnims != null && newDir != moveDir) {
                dirAnims[newDir.ordinal()].reset();
            }
            moveDir = newDir;

            if (dist <= move) {
                x = tx; y = ty;
                progress += dist;
                waypointIndex++;
            } else {
                x += (dx / dist) * move;
                y += (dy / dist) * move;
                progress += move;
            }
        }

        if (dirAnims != null) {
            dirAnims[moveDir.ordinal()].update(blocked ? dt * 0.3 : dt);
        }
    }

    // ── Draw ───────────────────────────────────────────────────────────────
    public void draw(Graphics2D g2) {
        // Récupère la frame selon la direction
        if (dirAnims != null) {
            BufferedImage frame = dirAnims[moveDir.ordinal()].getCurrentFrame();
            if (frame != null) sprite = frame;
        }

        if (sprite != null) drawSprite(g2);
        else                drawFallback(g2);

        drawHpBar(g2);
        drawSlowRing(g2);
    }

    private void drawSprite(Graphics2D g2) {
        int px = (int) x - spriteW / 2;
        int py = (int) y - spriteH / 2;

        // Ombre portée : mesurée une seule fois, elle ne tremble pas pendant la marche
        if (stance == null) stance = Relief.bounds(sprite);
        Relief.shadow(g2, (int) x, py + stance.y + stance.height - 2, Math.max(14, stance.width * 4 / 5));

        // Sprite pixel-perfect
        Object prev = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        if (sprite.getWidth() == spriteW && sprite.getHeight() == spriteH) g2.drawImage(Relief.outlined(sprite), px - 1, py - 1, null);
        else g2.drawImage(sprite, px, py, spriteW, spriteH, null);
        if (prev != null)
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, prev);

        if (hitFlash > 0) {
            g2.setColor(new Color(255, 255, 255, 70));
            g2.fillOval(px + 2, py + 2, spriteW - 4, spriteH - 4);
        }
    }

    protected void drawFallback(Graphics2D g2) {
        int px = (int) x - size / 2;
        int py = (int) y - size / 2;
        g2.setColor(new Color(0, 0, 0, 60));
        g2.fillOval(px + 3, py + 3, size, size);
        g2.setColor(hitFlash > 0 ? color.brighter().brighter() : color);
        g2.fillOval(px, py, size, size);
        g2.setColor(color.darker());
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawOval(px, py, size, size);
        // Yeux
        g2.setColor(Color.WHITE);
        int ex = moveDir == Direction.LEFT ? -3 : moveDir == Direction.RIGHT ? 3 : 0;
        int ey = moveDir == Direction.UP ? -3 : moveDir == Direction.DOWN ? 2 : -1;
        int eo = Math.max(3, size / 6);
        g2.fillOval((int) x - eo - 2 + ex, (int) y - 2 + ey, 4, 4);
        g2.fillOval((int) x + eo - 2 + ex, (int) y - 2 + ey, 4, 4);
        g2.setColor(Color.BLACK);
        g2.fillRect((int) x - eo - 1 + ex, (int) y - 1 + ey, 2, 2);
        g2.fillRect((int) x + eo - 1 + ex, (int) y - 1 + ey, 2, 2);
    }

    protected void drawHpBar(Graphics2D g2) {
        if (boss) return; // barre dédiée en haut de l'écran
        int drawW = (sprite != null) ? spriteW : size;
        int drawH = (sprite != null) ? spriteH : size;
        int barW  = Math.max(20, drawW + 4);
        int barH  = 5;
        int bx    = (int) x - barW / 2;
        int by    = (int) y - drawH / 2 - 12;
        double ratio = Math.max(0, hp / maxHp);

        g2.setColor(new Color(40, 0, 0));
        g2.fillRect(bx, by, barW, barH);
        Color hpColor = ratio > 0.5 ? new Color(50, 200, 50)
                      : ratio > 0.25 ? new Color(220, 180, 0)
                      : new Color(200, 40, 40);
        g2.setColor(hpColor);
        g2.fillRect(bx, by, (int)(barW * ratio), barH);
        g2.setColor(new Color(0, 0, 0, 180));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(bx, by, barW, barH);
    }

    protected void drawSlowRing(Graphics2D g2) {
        if (slowTimer <= 0) return;
        int r = ((sprite != null) ? Math.max(spriteW, spriteH) : size) / 2 + 3;
        boolean rooted = slowFactor <= 0.15;
        g2.setColor(rooted ? new Color(90, 230, 60, 190) : new Color(100, 180, 255, 180));
        g2.setStroke(new BasicStroke(rooted ? 3f : 2f));
        g2.drawOval((int) x - r, (int) y - r, r * 2, r * 2);
    }

    // ── Combat ─────────────────────────────────────────────────────────────
    public void setBlocked(boolean b)  { this.blocked = b; }

    public void takeDamage(double dmg) { takeDamage(dmg, false); }

    /** @param pierce true pour les dégâts magiques, qui ignorent l'armure. */
    public void takeDamage(double dmg, boolean pierce) {
        if (hp <= 0) return;
        hp -= pierce ? dmg : dmg * (1.0 - armor);
        hitFlash = 0.08;
        timeSinceHit = 0;
    }

    public void applySlow(double factor, double dur) {
        if (boss) { factor = Math.max(factor, 0.6); dur *= 0.5; } // les boss résistent
        if (factor < slowFactor) slowFactor = factor;
        if (dur > slowTimer)     slowTimer  = dur;
    }

    /** Place l'ennemi sur le chemin à la même position qu'un autre (invocations). */
    public void placeLike(Enemy other) {
        this.x = other.x;
        this.y = other.y;
        this.waypointIndex = other.waypointIndex;
        this.progress = other.progress;
        this.moveDir = other.moveDir;
    }

    /** Récupère les ennemis invoqués depuis la dernière frame. */
    public List<Enemy> popSpawned() {
        if (spawned.isEmpty()) return Collections.emptyList();
        List<Enemy> copy = new ArrayList<>(spawned);
        spawned.clear();
        return copy;
    }

    // ── Getters ────────────────────────────────────────────────────────────
    public double    getX()           { return x; }
    public double    getY()           { return y; }
    public boolean   isAlive()        { return hp > 0; }
    public boolean   hasReachedEnd()  { return reachedEnd; }
    public int       getGoldReward()  { return goldReward; }
    public int       getScoreReward() { return scoreReward; }
    public int       getLivesCost()   { return livesCost; }
    public double    getHp()          { return hp; }
    public int       getMaxHp()       { return maxHp; }
    public String    getName()        { return name; }
    public Direction getMoveDir()     { return moveDir; }
    public double    getProgress()    { return progress; }
    public boolean   isFlying()       { return flying; }
    public boolean   isBoss()         { return boss; }
    public Color     getColor()       { return color; }
    public int       getSize()        { return sprite != null ? Math.max(spriteW, spriteH) : size; }
}
