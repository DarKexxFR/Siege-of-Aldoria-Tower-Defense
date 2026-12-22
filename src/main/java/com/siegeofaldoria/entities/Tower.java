package com.siegeofaldoria.entities;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.entities.Projectile.ProjectileType;
import com.siegeofaldoria.util.Relief;
import com.siegeofaldoria.util.TowerArt;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Base class for all towers.
 */
public abstract class Tower {

    // ── Grid position ──────────────────────────────────────────────────────
    protected int col, row;

    // ── Stats ──────────────────────────────────────────────────────────────
    protected double range;       // pixels
    protected double damage;
    protected double fireRate;    // shots per second
    protected double projectileSpeed;
    protected double splashRadius;
    protected double slowFactor;
    protected double slowDuration;
    protected int    cost;
    protected int    level = 1;
    protected String name;
    protected Color  baseColor;
    protected Color  topColor;
    protected ProjectileType projType;

    // ── Internal ───────────────────────────────────────────────────────────
    protected double fireCooldown = 0;
    protected boolean selected = false;
    protected double  recoil   = 0;

    // ── Targeting ──────────────────────────────────────────────────────────
    public enum TargetMode {
        FIRST("Premier"), LAST("Dernier"), STRONGEST("Plus fort"), CLOSEST("Plus proche");
        public final String label;
        TargetMode(String label) { this.label = label; }
        public TargetMode next() { return values()[(ordinal() + 1) % values().length]; }
    }
    protected TargetMode targetMode = TargetMode.FIRST;

    // ── Special ability ────────────────────────────────────────────────────
    protected double  specialCooldown    = 0;   // 0 = pas de timer (passif)
    protected double  specialTimer       = 0;
    protected double  specialFlash       = 0;
    protected String  specialName        = "";
    protected double  specialFlashRadius = 70;
    protected boolean specialUnlocked    = false;
    protected int     specialCost        = 0;

    public Tower(int col, int row) {
        this.col = col;
        this.row = row;
    }

    // ── Update ─────────────────────────────────────────────────────────────
    public void update(double dt, List<Enemy> enemies, List<Projectile> projectiles) {
        if (fireCooldown > 0) fireCooldown -= dt;
        if (recoil > 0) recoil -= dt;

        if (fireRate > 0 && fireCooldown <= 0) {
            Enemy target = acquireTarget(enemies);
            if (target != null) {
                shoot(target, enemies, projectiles);
                fireCooldown = 1.0 / fireRate;
                recoil = 0.12;
            }
        }

        if (specialCooldown > 0 && specialUnlocked) {
            if (specialFlash > 0) specialFlash -= dt;
            if (specialTimer > 0) {
                specialTimer -= dt;
            } else {
                boolean hasEnemies = false;
                for (Enemy e : enemies) { if (e.isAlive()) { hasEnemies = true; break; } }
                if (hasEnemies) {
                    triggerSpecial(enemies, projectiles);
                    specialTimer = specialCooldown;
                    specialFlash = 0.5;
                }
            }
        }
    }

    protected void triggerSpecial(List<Enemy> enemies, List<Projectile> projectiles) {}

    protected Enemy acquireTarget(List<Enemy> enemies) {
        double cx = getCenterX();
        double cy = getCenterY();
        Enemy best = null;
        double bestScore = 0;

        for (Enemy e : enemies) {
            if (!e.isAlive() || e.isHidden() || !canTarget(e)) continue;
            double dx = e.getX() - cx;
            double dy = e.getY() - cy;
            double d2 = dx * dx + dy * dy;
            if (d2 > range * range) continue;
            double score = switch (targetMode) {
                case FIRST     -> e.getProgress();
                case LAST      -> -e.getProgress();
                case STRONGEST -> e.getHp();
                case CLOSEST   -> -d2;
            };
            if (best == null || score > bestScore) { best = e; bestScore = score; }
        }
        return best;
    }

    /** Certaines tours ne peuvent pas viser certains ennemis (ex : volants). */
    protected boolean canTarget(Enemy e) { return true; }

    protected void shoot(Enemy target, List<Enemy> enemies, List<Projectile> projectiles) {
        Projectile p = new Projectile(
            getCenterX(), getCenterY(), target,
            projectileSpeed, damage,
            splashRadius, slowFactor, slowDuration,
            projType
        );
        projectiles.add(p);
    }

    // ── Sprites (optionnels) ───────────────────────────────────────────────
    /** Planche 3×1 (niveaux 1, 2, 3), p. ex. /assets/towers/archer.png ; absente → dessin vectoriel. */
    protected String spritePath = null;
    private static final Map<String, BufferedImage[]> SPRITES = new HashMap<>();

    private static BufferedImage[] loadSprites(String path) {
        return SPRITES.computeIfAbsent(path, p -> {
            try (var in = Tower.class.getResourceAsStream(p)) {
                if (in == null) return new BufferedImage[0];
                BufferedImage sheet = javax.imageio.ImageIO.read(in);
                if (p.endsWith("archer.png")) sheet = TowerArt.royalCloth(sheet); // bannières vertes → bleu royal
                int w = sheet.getWidth() / 3;
                BufferedImage[] f = new BufferedImage[3];
                for (int i = 0; i < 3; i++) f[i] = sheet.getSubimage(i * w, 0, w, sheet.getHeight());
                return f;
            } catch (Exception e) {
                return new BufferedImage[0];
            }
        });
    }

    /** Sprite d'un niveau (1-3) pour les icônes de l'interface, ou null. */
    public static BufferedImage spriteFor(String path, int level) {
        BufferedImage[] f = loadSprites(path);
        return f.length < 3 ? null : f[Math.max(1, Math.min(level, 3)) - 1];
    }

    /** Dessine le sprite du niveau courant ; false si aucun sprite n'est disponible. */
    protected boolean hasSprite() { return spritePath != null && loadSprites(spritePath).length >= 3; }

    /** Fanion royal planté sur le socle ; inutile pour une tour qui porte déjà des bannières. */
    protected boolean fliesPennant() { return true; }

    protected boolean drawSprite(Graphics2D g2, int px, int py, int ts) {
        if (spritePath == null) return false;
        BufferedImage[] f = loadSprites(spritePath);
        if (f.length < 3) return false;
        BufferedImage img = f[Math.min(level, 3) - 1];
        TowerArt.Art art = TowerArt.of(img, level, fliesPennant());
        g2.drawImage(art.img(), px + ts / 2 - art.ax(), py + ts - 1 - art.ay() + (recoil > 0 ? 1 : 0), null);
        return true;
    }

    // ── Draw ───────────────────────────────────────────────────────────────
    public void draw(Graphics2D g2) {
        int px = col * Game.TILE_SIZE;
        int py = row * Game.TILE_SIZE;
        int ts = Game.TILE_SIZE;

        if (!drawSprite(g2, px, py, ts)) drawBody(g2, px, py, ts);
    }

    private void drawSpecialWave(Graphics2D g2) {
        int cx = (int) getCenterX(), cy = (int) getCenterY();
        float ft = 1.0f - (float) (specialFlash / 0.5);
        int r = 22 + (int) (ft * specialFlashRadius);
        int alpha = Math.max(0, Math.min(255, (int) ((specialFlash / 0.5) * 210)));
        g2.setColor(new Color(topColor.getRed(), topColor.getGreen(), topColor.getBlue(), alpha));
        g2.setStroke(new BasicStroke(3f));
        g2.drawOval(cx - r, cy - r, r * 2, r * 2);
        if (r > 35) {
            g2.setColor(new Color(255, 255, 255, alpha / 3));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(cx - r + 12, cy - r + 12, (r - 12) * 2, (r - 12) * 2);
        }
    }

    /** Ombre et onde du coup spécial, sous toutes les tours et unités. */
    public void drawGround(Graphics2D g2) {
        if (hasSprite()) Relief.shadow(g2, col * Game.TILE_SIZE + Game.TILE_SIZE / 2, (row + 1) * Game.TILE_SIZE - 3, 48);
        if (specialFlash > 0 && specialCooldown > 0 && specialUnlocked) drawSpecialWave(g2);
    }

    /** Niveau, portée et recharge : dessinés après toutes les tours et unités, pour rester visibles. */
    public void drawMarks(Graphics2D g2) {
        drawOverlay(g2, col * Game.TILE_SIZE, row * Game.TILE_SIZE, Game.TILE_SIZE);
    }

    /** Pastilles d'or sur le devant du socle, une par amélioration. */
    protected void drawPips(Graphics2D g2, int px, int py, int ts) {
        for (int i = 0; i < level - 1; i++) {
            int x = px + ts / 2 - (level - 1) * 4 + i * 8 + 1, y = py + ts - 8;
            g2.setColor(new Color(0x0A0C12));
            g2.fillRect(x - 1, y - 1, 8, 7);
            g2.setColor(new Color(0xFFD65A));
            g2.fillRect(x, y, 6, 5);
            g2.setColor(new Color(0xFFF2B8));
            g2.fillRect(x + 1, y + 1, 2, 2);
        }
    }

    private void drawBody(Graphics2D g2, int px, int py, int ts) {
        // Base platform
        g2.setColor(new Color(100, 80, 50));
        g2.fillRoundRect(px + 4, py + 4, ts - 8, ts - 8, 8, 8);

        // Tower body
        g2.setColor(baseColor);
        g2.fillRoundRect(px + 8, py + 8, ts - 16, ts - 16, 6, 6);

        // Tower top (léger « pulse » au tir)
        int pulse = recoil > 0 ? 2 : 0;
        g2.setColor(recoil > 0 ? topColor.brighter() : topColor);
        g2.fillOval(px + 14 - pulse, py + 14 - pulse, ts - 28 + pulse * 2, ts - 28 + pulse * 2);

        // Border
        g2.setColor(baseColor.darker());
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(px + 8, py + 8, ts - 16, ts - 16, 6, 6);
    }

    private void drawOverlay(Graphics2D g2, int px, int py, int ts) {
        drawPips(g2, px, py, ts);

        // Selection ring
        if (selected) {
            drawRange(g2);
        }

        if (specialCooldown > 0 && specialUnlocked) {
            int cx = (int) getCenterX();
            int cy = (int) getCenterY();

            // Barre de recharge sous la tour
            int bx  = col * Game.TILE_SIZE + 4;
            int by  = row * Game.TILE_SIZE + Game.TILE_SIZE - 5;
            int barW = Game.TILE_SIZE - 8;
            double prog = 1.0 - Math.max(0, specialTimer) / specialCooldown;
            g2.setColor(new Color(20, 20, 20, 200));
            g2.fillRect(bx, by, barW, 4);
            Color barCol = specialTimer <= 0 ? new Color(80, 255, 80) : topColor;
            g2.setColor(barCol);
            g2.fillRect(bx, by, (int)(barW * Math.min(1.0, prog)), 4);
        }
    }

    /** Draw range circle when hovering during placement. */
    public void drawRangePreview(Graphics2D g2) {
        drawRange(g2);
    }

    /** Cercle de portée doré, lisible sur tous les décors. */
    private void drawRange(Graphics2D g2) {
        int x = (int) (getCenterX() - range), y = (int) (getCenterY() - range), d = (int) (range * 2);
        g2.setColor(new Color(255, 229, 154, 26));
        g2.fillOval(x, y, d, d);
        g2.setStroke(new BasicStroke(4f));
        g2.setColor(new Color(13, 15, 22, 120));
        g2.drawOval(x, y, d, d);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{10, 6}, 0));
        g2.setColor(new Color(0xFFE59A));
        g2.drawOval(x, y, d, d);
    }

    // ── Upgrade ────────────────────────────────────────────────────────────
    public boolean canUpgrade()  { return level < 3; }
    public int getUpgradeCost()  { return cost; }         // same as build cost per level

    public void upgrade() {
        if (!canUpgrade()) return;
        level++;
        damage   *= 1.4;
        range    *= 1.1;
        fireRate *= 1.15;
    }

    public void unlockSpecial() {
        specialUnlocked = true;
        if (specialCooldown > 0) specialTimer = specialCooldown;
    }

    // ── Helpers ────────────────────────────────────────────────────────────
    public double getCenterX() { return col * Game.TILE_SIZE + Game.TILE_SIZE / 2.0; }
    public double getCenterY() { return row * Game.TILE_SIZE + Game.TILE_SIZE / 2.0; }

    // ── Getters / Setters ──────────────────────────────────────────────────
    public int    getCol()          { return col; }
    public int    getRow()          { return row; }
    public int    getCost()         { return cost; }
    public int    getSellValue()    { return (int)(cost * 0.6 * level); }
    public double getRange()        { return range; }
    public double getDamage()       { return damage; }
    public double getFireRate()     { return fireRate; }
    public double getSplashRadius() { return splashRadius; }
    public double getSlowFactor()   { return slowFactor; }
    public double getSlowDuration() { return slowDuration; }
    public Color  getBaseColor()    { return baseColor; }
    public Color  getTopColor()     { return topColor; }
    public int    getLevel()        { return level; }
    public String getName()         { return name; }
    public boolean isSelected()     { return selected; }
    public void setSelected(boolean s) { this.selected = s; }
    public TargetMode getTargetMode()  { return targetMode; }
    public void cycleTargetMode()      { targetMode = targetMode.next(); }
    /** false pour les tours sans tir (Caserne) : pas de mode de ciblage. */
    public boolean usesTargeting()     { return fireRate > 0; }

    public double  getSpecialCooldown()  { return specialCooldown; }
    public double  getSpecialTimer()     { return Math.max(0, specialTimer); }
    public String  getSpecialName()      { return specialName; }
    public boolean isSpecialUnlocked()   { return specialUnlocked; }
    public int     getSpecialCost()      { return specialCost; }
}
