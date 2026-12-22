package com.siegeofaldoria.fx;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Effets visuels éphémères : textes flottants, particules, ondes de choc.
 * Toutes les méthodes sont appelées sous le verrou du jeu (thread de jeu ou EDT).
 */
public final class Effects {

    private static final List<Effect> EFFECTS = new ArrayList<>();
    private static final Random RNG = new Random();
    private static final Font TEXT_FONT = com.siegeofaldoria.ui.Theme.BOLD.deriveFont(17f);

    private Effects() {}

    // ── API ────────────────────────────────────────────────────────────────
    public static void floatingText(double x, double y, String text, Color color) {
        EFFECTS.add(new FloatingText(x, y, text, color));
    }

    public static void burst(double x, double y, Color color, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double a = RNG.nextDouble() * Math.PI * 2;
            double s = speed * (0.4 + RNG.nextDouble() * 0.8);
            EFFECTS.add(new Particle(x, y, Math.cos(a) * s, Math.sin(a) * s,
                                     color, 0.35 + RNG.nextDouble() * 0.35, 2 + RNG.nextInt(3)));
        }
    }

    public static void shockwave(double x, double y, double radius, Color color) {
        EFFECTS.add(new Shockwave(x, y, radius, color));
    }

    public static void update(double dt) {
        Iterator<Effect> it = EFFECTS.iterator();
        while (it.hasNext()) {
            Effect e = it.next();
            e.update(dt);
            if (e.life <= 0) it.remove();
        }
    }

    public static void draw(Graphics2D g2) {
        Composite prev = g2.getComposite();
        for (Effect e : EFFECTS) if (!(e instanceof Shockwave)) e.draw(g2);
        g2.setComposite(prev);
    }

    /** Ondes de choc : au sol, donc sous les tours et les unités. */
    public static void drawGround(Graphics2D g2) {
        Composite prev = g2.getComposite();
        for (Effect e : EFFECTS) if (e instanceof Shockwave) e.draw(g2);
        g2.setComposite(prev);
    }

    public static void clear() { EFFECTS.clear(); }

    // ── Implémentations ───────────────────────────────────────────────────
    private abstract static class Effect {
        double x, y, life, maxLife;
        Effect(double x, double y, double life) { this.x = x; this.y = y; this.life = life; this.maxLife = life; }
        void update(double dt) { life -= dt; }
        float alpha() { return (float) Math.max(0, Math.min(1, life / maxLife)); }
        abstract void draw(Graphics2D g2);
    }

    private static final class FloatingText extends Effect {
        final String text; final Color color;
        FloatingText(double x, double y, String text, Color color) {
            super(x, y, 0.9); this.text = text; this.color = color;
        }
        @Override void update(double dt) { super.update(dt); y -= 32 * dt; }
        @Override void draw(Graphics2D g2) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha()));
            g2.setFont(TEXT_FONT);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (int) x - fm.stringWidth(text) / 2;
            g2.setColor(Color.BLACK);
            g2.drawString(text, tx - 1, (int) y);
            g2.drawString(text, tx + 1, (int) y);
            g2.drawString(text, tx, (int) y - 1);
            g2.drawString(text, tx, (int) y + 2);
            g2.setColor(color);
            g2.drawString(text, tx, (int) y);
        }
    }

    private static final class Particle extends Effect {
        double vx, vy; final Color color; final int size;
        Particle(double x, double y, double vx, double vy, Color color, double life, int size) {
            super(x, y, life); this.vx = vx; this.vy = vy; this.color = color; this.size = size;
        }
        @Override void update(double dt) {
            super.update(dt);
            x += vx * dt; y += vy * dt;
            vx *= 0.92; vy *= 0.92;
        }
        @Override void draw(Graphics2D g2) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha()));
            g2.setColor(color);
            g2.fillOval((int) x - size / 2, (int) y - size / 2, size, size);
        }
    }

    private static final class Shockwave extends Effect {
        final double radius; final Color color;
        Shockwave(double x, double y, double radius, Color color) {
            super(x, y, 0.35); this.radius = radius; this.color = color;
        }
        @Override void draw(Graphics2D g2) {
            float a = alpha();
            int r = (int) (radius * (1.0 - a * 0.7));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a * 0.6f));
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval((int) x - r, (int) y - r, r * 2, r * 2);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a * 0.12f));
            g2.fillOval((int) x - r, (int) y - r, r * 2, r * 2);
        }
    }
}
