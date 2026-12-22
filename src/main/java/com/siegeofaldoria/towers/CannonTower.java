package com.siegeofaldoria.towers;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.entities.Projectile;
import com.siegeofaldoria.entities.Projectile.ProjectileType;
import com.siegeofaldoria.entities.Tower;

/**
 * Cannon Tower — slow fire rate but deals AoE splash damage.
 * Cost: 130 gold | Range: 176px | Damage: 70 | Rate: 0.5/s | Splash: 64px
 */
public class CannonTower extends Tower {

    public CannonTower(int col, int row) {
        super(col, row);
        name            = "Tour de canon";
        spritePath      = "/assets/towers/cannon.png";
        cost            = 130;
        range           = 176;
        damage          = 70;
        fireRate        = 0.5;
        projectileSpeed = 500;
        splashRadius    = 64;
        slowFactor      = 1.0;
        slowDuration    = 0;
        projType        = ProjectileType.CANNONBALL;
        baseColor       = new Color(80, 80, 80);
        topColor        = new Color(50, 50, 50);
        specialCooldown    = 15.0;
        specialName        = "Barrage";
        specialFlashRadius = 90;
        specialCost        = 70;
    }

    @Override
    protected void triggerSpecial(List<Enemy> enemies, List<Projectile> projectiles) {
        int count = 0;
        for (Enemy e : enemies) {
            if (!e.isAlive() || e.isHidden()) continue;
            double dx = e.getX() - getCenterX();
            double dy = e.getY() - getCenterY();
            if (Math.sqrt(dx * dx + dy * dy) > range * 1.3) continue;
            projectiles.add(new Projectile(
                getCenterX(), getCenterY(), e,
                projectileSpeed, damage * 2.0,
                splashRadius * 1.5, 1.0, 0, projType, enemies
            ));
            if (++count >= 3) break;
        }
    }

    @Override
    protected void shoot(Enemy target, List<Enemy> enemies, List<Projectile> projectiles) {
        Projectile p = new Projectile(
            getCenterX(), getCenterY(), target,
            projectileSpeed, damage,
            splashRadius, slowFactor, slowDuration,
            projType, enemies          // pass live enemy list for AoE splash
        );
        projectiles.add(p);
    }

    @Override
    public void draw(Graphics2D g2) {
        super.draw(g2);
        if (hasSprite()) return;
        // Extra barrel detail
        int cx = (int) getCenterX();
        int cy = (int) getCenterY();
        g2.setColor(new Color(40, 40, 40));
        g2.setStroke(new BasicStroke(4f));
        g2.drawLine(cx - 6, cy, cx + 10, cy);
    }
}
