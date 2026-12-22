package com.siegeofaldoria.ui;

import static com.siegeofaldoria.ui.Theme.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.entities.Tower;
import com.siegeofaldoria.towers.Caserne;
import com.siegeofaldoria.ui.Theme.Mat;

/** Fiche de la tour sélectionnée : état, effet de l'amélioration et actions. */
public class TowerPopup {

    private static final int W = 262, HEAD = 76, ROW = 26, BTN = 44;

    private record Row(String label, String now, String next) {}

    private final Game         game;
    private final InputHandler input;
    private final Hits         hits;

    public TowerPopup(Game game, InputHandler input, Hits hits) { this.game = game; this.input = input; this.hits = hits; }

    public void draw(Graphics2D g) {
        Tower t = input.getSelectedTower();
        if (t == null || !game.canBuild()) return;

        List<Row> rows = stats(t);
        boolean special = t.getSpecialCost() > 0;
        int h = HEAD + 10 + rows.size() * ROW + 8 + BTN + 6 + (special ? specialHeight(t) + 6 : 0) + BTN + 14;

        // À côté de la tour plutôt qu'au-dessus : on garde la vue sur le chemin
        int mapW = Game.TILE_SIZE * Game.MAP_COLS, mapH = Game.TILE_SIZE * Game.MAP_ROWS;
        int x = (int) t.getCenterX() + 34;
        if (x + W > mapW - 6) x = (int) t.getCenterX() - 34 - W;
        x = Math.max(6, x);
        int y = Math.max(6, Math.min((int) t.getCenterY() - h / 2, mapH - h - 14));

        drop(g, x, y, W, h, 6);
        panel(g, Mat.PARCHMENT, x, y, W, h);
        panel(g, Mat.CLOTH, x, y, W, HEAD);
        hits.add(new Rectangle(x, y, W, h), null);

        // En-tête
        stand(g, tower(spriteId(t), t.getLevel(), 66, 66), x + 42, y + 71);
        text(g, TITLE, 28, OUTLINE, t.getName(), x + 82, y + 36);
        text(g, TITLE, 28, IVORY, t.getName(), x + 82, y + 34);
        for (int i = 0; i < 3; i++) {
            int bx = x + 84 + i * 22;
            boolean on = i < t.getLevel();
            g.setColor(OUTLINE);             g.fillRect(bx, y + 44, 18, 18);
            g.setColor(on ? GOLD : BLUE_D);  g.fillRect(bx + 2, y + 46, 14, 14);
            if (on) { g.setColor(GOLD_L);    g.fillRect(bx + 2, y + 46, 14, 2); }
        }
        text(g, MED, 16, IVORY, "Niveau " + t.getLevel(), x + 156, y + 59);

        // Statistiques
        int cy = y + HEAD + 26;
        for (int i = 0; i < rows.size(); i++, cy += ROW) {
            Row r = rows.get(i);
            text(g, TEXT, 17, INK_2, r.label, x + 16, cy);
            textR(g, BOLD, 18, INK, r.now, r.next == null ? x + W - 16 : x + W - 86, cy);
            if (r.next != null) {
                icon(g, ARROW, x + W - 78, cy - 11, 2);
                textR(g, BOLD, 18, GREEN, r.next, x + W - 16, cy);
            }
            if (i < rows.size() - 1) { g.setColor(new Color(0xCDB483)); g.fillRect(x + 16, cy + 7, W - 32, 2); }
        }
        cy = y + HEAD + 10 + rows.size() * ROW + 8;

        // Améliorer
        int gold = game.getGold();
        if (t.canUpgrade()) {
            boolean ok = gold >= t.getUpgradeCost();
            hits.button(g, ok ? Mat.GOLD : Mat.GOLD_OFF, x + 12, cy, W - 24, BTN, ok ? () -> game.upgradeTower(t) : null);
            text(g, BOLD, 20, INK, "Améliorer", x + 26, cy + 28);
            coins(g, 20, ok ? INK : RED_INK, String.valueOf(t.getUpgradeCost()), x + 124, cy + 28);
            key(g, "U", x + W - 22, cy + 12, true);
        } else {
            panel(g, Mat.PARCHMENT_DIM, x + 12, cy, W - 24, BTN);
            textC(g, BOLD, 19, INK, "Niveau maximum", x + W / 2, cy + 28);
        }
        cy += BTN + 6;

        if (special) { drawSpecial(g, t, x, cy, gold); cy += specialHeight(t) + 6; }

        // Ciblage et vente
        int half = (W - 30) / 2;
        boolean aims = t.usesTargeting();
        if (aims) {
            hits.button(g, Mat.STONE, x + 12, cy, half, BTN, t::cycleTargetMode);
            String mode = t.getTargetMode().label.toLowerCase();
            text(g, TEXT, 13, MUTED, "Vise (T)", x + 22, cy + 18);
            text(g, MED, 16, IVORY, mode, x + 22, cy + 34);
        }
        int sx = aims ? x + 18 + half : x + 12, sw = aims ? half : W - 24;
        hits.button(g, Mat.STONE, sx, cy, sw, BTN, input::sellSelected);
        text(g, TEXT, 13, MUTED, "Vendre (S)", sx + 10, cy + 18);
        text(g, MED, 16, PINK, "+" + t.getSellValue() + " or", sx + 10, cy + 34);
    }

    /** Dégâts : arrondis dès 10, une décimale en dessous. */
    private static String power(double v) { return dec(v >= 10 ? Math.round(v) : v); }

    private static String spriteId(Tower t) {
        return t.getClass().getSimpleName().replace("Tower", "").toLowerCase();
    }

    private List<Row> stats(Tower t) {
        List<Row> rows = new ArrayList<>();
        boolean up = t.canUpgrade();
        if (t instanceof Caserne c) {
            rows.add(new Row("Dégâts", power(t.getDamage()), up ? power(t.getDamage() * 1.25) : null));
            rows.add(new Row("Soldats", c.getAliveCount() + " sur " + c.getSquadSize(), up ? String.valueOf(c.getSquadSize() + 1) : null));
            double next = c.getNextRespawn();
            rows.add(new Row("Renfort", c.getAliveCount() >= c.getSquadSize() ? "au complet" : next > 0.05 ? "dans " + dec(next) + " s" : "en route", null));
            return rows;
        }
        rows.add(new Row("Dégâts", power(t.getDamage()), up ? power(t.getDamage() * 1.4) : null));
        rows.add(new Row("Portée", String.valueOf((int) t.getRange()), up ? String.valueOf((int) (t.getRange() * 1.1)) : null));
        rows.add(new Row("Cadence", dec(t.getFireRate()) + " /s", up ? dec(t.getFireRate() * 1.15) + " /s" : null));
        if (t.getSlowFactor() < 1.0)
            rows.add(new Row("Ralentit", (int) Math.round((1 - t.getSlowFactor()) * 100) + " % · " + dec(t.getSlowDuration()) + " s", null));
        if (t.getSplashRadius() > 0)
            rows.add(new Row("Rayon de zone", String.valueOf((int) t.getSplashRadius()), null));
        return rows;
    }

    // ── Capacité spéciale ──────────────────────────────────────────────────
    private static int specialHeight(Tower t) { return t.isSpecialUnlocked() ? 40 : 20 + BTN; }

    private void drawSpecial(Graphics2D g, Tower t, int x, int y, int gold) {
        if (!t.isSpecialUnlocked()) {
            boolean ok = gold >= t.getSpecialCost();
            text(g, TEXT, 15, INK_2, describe(t.getSpecialName()), x + 16, y + 13);
            y += 20;
            hits.button(g, Mat.STONE, x + 12, y, W - 24, BTN, ok ? () -> game.buySpecial(t) : null);
            text(g, MED, 18, ok ? IVORY : MUTED, t.getSpecialName(), x + 26, y + 28);
            coins(g, 18, ok ? IVORY : PINK, String.valueOf(t.getSpecialCost()), x + W - 104, y + 28);
            key(g, "A", x + W - 22, y + 12, false);
            return;
        }
        text(g, BOLD, 17, INK, t.getSpecialName(), x + 16, y + 15);
        if (t.getSpecialCooldown() <= 0) {
            textR(g, BOLD, 17, GREEN, "active", x + W - 16, y + 15);
            text(g, TEXT, 15, INK_2, describe(t.getSpecialName()), x + 16, y + 33);
            return;
        }
        double left = t.getSpecialTimer();
        textR(g, BOLD, 17, left <= 0 ? GREEN : INK_2, left <= 0 ? "prête" : dec(left) + " s", x + W - 16, y + 15);
        int bw = W - 32;
        g.setColor(OUTLINE);
        g.fillRect(x + 16, y + 22, bw, 12);
        g.setColor(left <= 0 ? GREEN : GOLD);
        g.fillRect(x + 18, y + 24, (int) ((bw - 4) * Math.min(1, 1 - left / t.getSpecialCooldown())) / 2 * 2, 8);
    }

    private static String describe(String special) {
        return switch (special) {
            case "Rafale"       -> "5 flèches puissantes, toutes les 12 s";
            case "Enracinement" -> "Fige la zone 2,5 s, toutes les 16 s";
            case "Nova"         -> "Ralentit tout, toutes les 18 s";
            case "Barrage"      -> "3 boulets géants, toutes les 15 s";
            case "Fureur"       -> "Soldats : vie × 2, dégâts × 1,5";
            default             -> "";
        };
    }
}
