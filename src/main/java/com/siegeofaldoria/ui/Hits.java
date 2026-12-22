package com.siegeofaldoria.ui;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.GameState;
import com.siegeofaldoria.ui.Theme.Mat;

/**
 * Zones cliquables déclarées pendant le rendu : ce qui est dessiné et ce qui réagit au clic
 * viennent du même code et ne peuvent pas se décaler. La dernière zone déclarée est au-dessus.
 */
public class Hits {

    private record Zone(Rectangle r, Runnable action) {}

    private final Game game;
    private final List<Zone> zones = new ArrayList<>();
    private GameState shownState;
    private int mouseX = -1, mouseY = -1;

    public Hits(Game game) { this.game = game; }

    /** À appeler au début de chaque rendu. */
    public void begin() {
        zones.clear();
        shownState = game.getState();
    }

    public void setMouse(int x, int y) { mouseX = x; mouseY = y; }

    public boolean hover(Rectangle r) { return r.contains(mouseX, mouseY); }

    /** Déclare une zone ; action null = la zone absorbe le clic (fond de panneau). */
    public void add(Rectangle r, Runnable action) { zones.add(new Zone(r, action)); }

    /** true si le clic est tombé sur l'interface (et ne doit donc pas atteindre la carte). */
    public boolean click(int x, int y) {
        if (shownState != game.getState()) return true; // écran affiché périmé : on ignore ce clic
        Zone z = at(x, y);
        if (z == null) return false;
        if (z.action != null) z.action.run();
        return true;
    }

    public boolean covers(int x, int y)     { return at(x, y) != null; }
    public boolean actionable(int x, int y) { Zone z = at(x, y); return z != null && z.action != null; }

    private Zone at(int x, int y) {
        for (int i = zones.size() - 1; i >= 0; i--) if (zones.get(i).r.contains(x, y)) return zones.get(i);
        return null;
    }

    // ── Boutons ────────────────────────────────────────────────────────────
    /** Fond de bouton + zone de clic ; le contenu est dessiné par l'appelant. */
    public Rectangle button(Graphics2D g, Mat m, int x, int y, int w, int h, Runnable action) {
        Rectangle r = new Rectangle(x, y, w, h);
        Theme.panel(g, m, x, y, w, h);
        if (action != null && hover(r)) {
            g.setColor(new java.awt.Color(255, 255, 255, 46));
            g.fillRect(x + 4, y + 4, w - 8, h - 8);
        }
        add(r, action);
        return r;
    }

    /** Bouton à libellé centré, avec sa touche à droite si elle existe. */
    public void button(Graphics2D g, Mat m, int x, int y, int w, int h, String label, float size, String key, Runnable action) {
        button(g, m, x, y, w, h, action);
        boolean gold = m == Mat.GOLD || m == Mat.GOLD_OFF;
        java.awt.Color c = gold ? Theme.INK : m == Mat.DANGER ? java.awt.Color.WHITE : Theme.IVORY;
        java.awt.Font f = gold ? Theme.BOLD : Theme.MED;
        int base = y + h / 2 + Math.round(size * 0.31f);
        if (key == null) Theme.textC(g, f, size, c, label, x + w / 2, base);
        else {
            Theme.text(g, f, size, c, label, x + 16, base);
            Theme.key(g, key, x + w - 12, y + h / 2 - 10, gold);
        }
    }
}
