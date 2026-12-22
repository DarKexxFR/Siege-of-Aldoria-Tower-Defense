package com.siegeofaldoria.entities;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.util.Animation;
import com.siegeofaldoria.util.DirectionalSprites;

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

    // ── Place dans la file (affichage seulement : tirs et trajets n'en dépendent pas) ──
    private static int crowd = 0;
    private int offX, offY, barRow, side;
    private double sideways;   // 0 : barre au-dessus de la tête ; 1 : barre décalée sur le côté (file verticale)

    /** Enfoncement dans le sol (0 = debout, 1 = sous terre) et hauteur de saut en pixels : affichage seulement. */
    protected double sunk = 0;
    protected int    lift = 0;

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
        setPlaceInLine(crowd++);
    }

    /** Décale légèrement l'ennemi sur la route et alterne la hauteur de sa barre de vie avec celle de ses voisins. */
    public final void setPlaceInLine(int n) {
        offX   = (int) Math.round((n * 0.754877666 % 1.0 - 0.5) * 6);
        offY   = (int) Math.round((n * 0.618033989 % 1.0 - 0.5) * 10);
        barRow = n % 3;
        side   = n / 2 % 2 == 0 ? -1 : 1;
    }

    /** Ombre et halos, dessinés avant toutes les tours et unités. */
    public final void paintGround(Graphics2D g2) {
        int dx = boss ? 0 : offX, dy = boss ? 0 : offY;
        g2.translate(dx, dy);
        drawGround(g2);
        g2.translate(-dx, -dy);
    }

    protected void drawGround(Graphics2D g2) {
        if (sunk > 0) drawMound(g2);
        if (dirAnims != null) {
            BufferedImage frame = dirAnims[moveDir.ordinal()].getCurrentFrame();
            if (frame != null) sprite = frame;
        }
        if (sprite != null && sunk < 0.5) {
            // Mesurée une seule fois : l'ombre ne tremble pas pendant la marche
            if (stance == null) stance = Relief.bounds(sprite);
            if (flying) Relief.shadow(g2, (int) x, (int) y + spriteH / 2 - 4, spriteW / 2);
            else Relief.shadow(g2, (int) x, (int) y - spriteH / 2 + stance.y + stance.height - 2, Math.max(16, stance.width * 9 / 10));
        }
        drawSlowRing(g2);
    }

    /** Terre remuée, là où l'ennemi s'enfonce ou sort du sol. */
    private void drawMound(Graphics2D g2) {
        int w = Math.max(20, spriteW * 3 / 5), cy = (int) y + spriteH / 2 - 5;
        int jolt = (int) (y + x + progress / 5) % 2;
        g2.setColor(new Color(38, 28, 20));
        g2.fillOval((int) x - w / 2 - 1, cy - 6, w + 2, 13);
        g2.setColor(new Color(112, 84, 56));
        g2.fillOval((int) x - w / 2, cy - 5, w, 11);
        g2.setColor(new Color(152, 118, 80));
        g2.fillOval((int) x - w / 3, cy - 5 - jolt, w / 2, 6);
        g2.fillRect((int) x - w / 2 - 4, cy + 1 + jolt, 3, 3);
        g2.fillRect((int) x + w / 2 + 2, cy - 2 - jolt, 3, 3);
    }

    /** Dessine l'ennemi à sa place dans la file. */
    public final void paint(Graphics2D g2) {
        int dx = boss ? 0 : offX, dy = boss ? 0 : offY;
        g2.translate(dx, dy);
        draw(g2);
        g2.translate(-dx, -dy);
    }

    /** Barre de vie, seulement une fois l'ennemi blessé ; dessinée après toutes les unités. */
    public final void paintBar(Graphics2D g2) {
        if (boss || !isHurt() || hp <= 0 || isHidden()) return;
        // Route horizontale : trois hauteurs rapprochées, en alternance. Route verticale : à gauche ou à droite, hors du corps du précédent.
        int half = Math.round((stance != null ? stance.width : size) * 0.5f) + 2;
        int dx = offX + (int) Math.round(side * half * sideways);
        int dy = (int) Math.round((2 - barRow * 5) * (1 - sideways) + 10 * sideways) + (int) Math.round(offY * sideways);
        g2.translate(dx, dy);
        drawHpBar(g2);
        g2.translate(-dx, -dy);
    }

    /** Ordonnée des pieds, pour l'ordre de dessin. */
    public double getFootY() { return y + (boss ? 0 : offY) + (sprite != null ? spriteH : size) / 2.0; }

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
        boolean vertical = moveDir == Direction.UP || moveDir == Direction.DOWN;
        sideways = Math.max(0, Math.min(1, sideways + (vertical ? 4 : -4) * dt));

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
    }

    private void drawSprite(Graphics2D g2) {
        int px = (int) x - spriteW / 2;
        int py = (int) y - spriteH / 2 - lift;
        Shape clip = null;
        if (sunk > 0) {   // seul ce qui dépasse du sol est dessiné
            clip = g2.getClip();
            g2.clipRect(px - 4, py - 4, spriteW + 8, spriteH);
            py += (int) (spriteH * sunk);
        }

        // Sprite pixel-perfect
        Object prev = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        if (sprite.getWidth() == spriteW && sprite.getHeight() == spriteH) g2.drawImage(Relief.fighter(sprite), px - 1, py - 1, null);
        else g2.drawImage(sprite, px, py, spriteW, spriteH, null);
        if (prev != null)
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, prev);

        if (hitFlash > 0) {
            g2.drawImage(Relief.flash(sprite), px, py, spriteW, spriteH, null);
        }
        if (sunk > 0) g2.setClip(clip);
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
        if (stance == null && sprite != null) stance = Relief.bounds(sprite);
        int drawW = stance != null ? stance.width : size;
        int drawH = sprite != null ? spriteH : size;
        int barW  = Math.max(16, Math.min(34, Math.round(drawW * 0.67f)));
        int bx    = (int) x - barW / 2;
        int by    = (int) y - drawH / 2 - 8;
        double ratio = Math.max(0, hp / maxHp);

        g2.setColor(new Color(0x0A0A0C));
        g2.fillRect(bx - 1, by - 1, barW + 2, 6);
        g2.setColor(new Color(74, 14, 14));
        g2.fillRect(bx, by, barW, 4);
        Color c = ratio > 0.5 ? new Color(66, 210, 66)
                : ratio > 0.25 ? new Color(235, 190, 20)
                : new Color(225, 52, 46);
        int fill = ratio > 0 ? Math.max(1, (int) Math.round(barW * ratio)) : 0;
        g2.setColor(c);
        g2.fillRect(bx, by, fill, 4);
        g2.setColor(new Color(255, 255, 255, 80));
        g2.fillRect(bx, by, fill, 1);
    }

    protected void drawSlowRing(Graphics2D g2) {
        if (slowTimer <= 0) return;
        // Halo discret posé au sol, sous les pieds : il ne masque pas le sprite
        int w  = Math.max(22, (stance != null ? stance.width : size) + 6), h = w * 2 / 5;
        int cy = (int) y + (stance != null ? stance.y + stance.height - spriteH / 2 : size / 2) - 2;
        boolean rooted = slowFactor <= 0.15;
        Color c = rooted ? new Color(110, 225, 80) : new Color(110, 190, 255);
        g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 60));
        g2.fillOval((int) x - w / 2, cy - h / 2, w, h);
        g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 190));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawOval((int) x - w / 2, cy - h / 2, w, h);
    }

    // ── Combat ─────────────────────────────────────────────────────────────
    public void setBlocked(boolean b)  { this.blocked = b; }

    public void takeDamage(double dmg) { takeDamage(dmg, false); }

    /** @param pierce true pour les dégâts magiques, qui ignorent l'armure. */
    public void takeDamage(double dmg, boolean pierce) {
        if (hp <= 0 || isHidden()) return;
        hp -= pierce ? dmg : dmg * (1.0 - armor);
        hitFlash = 0.08;
        timeSinceHit = 0;
    }

    /** Rend des PV à un blessé ; false s'il n'en a pas besoin ou ne peut pas en recevoir. */
    public boolean heal(double amount) {
        if (hp <= 0 || hp >= maxHp || isHidden()) return false;
        hp = Math.min(maxHp, hp + amount);
        return true;
    }

    public void applySlow(double factor, double dur) {
        if (isHidden()) return;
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

    /** Avance (ou recule) l'ennemi à la distance donnée de l'entrée, le long de sa route. */
    public void placeAt(double distance) {
        double left = Math.max(0, distance);
        for (int i = 1; i < path.size(); i++) {
            int[] a = path.get(i - 1), b = path.get(i);
            double len = Math.hypot(b[0] - a[0], b[1] - a[1]) * Game.TILE_SIZE;
            if (left > len && i < path.size() - 1) { left -= len; continue; }
            double k = len == 0 ? 0 : Math.min(1, left / len);
            x = (a[0] + (b[0] - a[0]) * k + 0.5) * Game.TILE_SIZE;
            y = (a[1] + (b[1] - a[1]) * k + 0.5) * Game.TILE_SIZE;
            waypointIndex = i;
            progress = distance;
            return;
        }
    }

    /** Longueur de sa route, en pixels. */
    public double pathLength() {
        double sum = 0;
        for (int i = 1; i < path.size(); i++)
            sum += Math.hypot(path.get(i)[0] - path.get(i - 1)[0], path.get(i)[1] - path.get(i - 1)[1]);
        return sum * Game.TILE_SIZE;
    }

    /** Action sur les autres ennemis (soin…), appelée à chaque image tant qu'il est en vie. */
    public void act(double dt, List<Enemy> all) {}

    /** Ennemis laissés derrière lui en mourant. */
    public List<Enemy> onDeath() { return Collections.emptyList(); }

    /** Charge sa planche de marche 8 × 4 ; {@code height} = hauteur affichée d'une case. */
    protected void loadWalk(String sheet, int height, double fps) {
        Animation.Frames[] fr = DirectionalSprites.load("/assets/enemies/" + sheet + ".png", 8, height);
        if (fr == null) return;
        spriteW = fr[0].w();
        spriteH = fr[0].h();
        dirAnims = DirectionalSprites.animations(fr, fps);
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
    /** Sous terre : on ne peut ni le viser, ni le blesser. */
    public boolean   isHidden()       { return false; }
    /** Les soldats peuvent l'arrêter et le frapper. */
    public boolean   isGrounded()     { return !flying && !isHidden(); }
    protected boolean isHurt()        { return hp < maxHp; }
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
