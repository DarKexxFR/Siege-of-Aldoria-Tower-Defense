package com.siegeofaldoria.ui;

import static com.siegeofaldoria.ui.Theme.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Map;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.GameState;
import com.siegeofaldoria.map.WaveManager;
import com.siegeofaldoria.ui.Theme.Mat;

/**
 * Colonne de droite : or, tours à acheter et prochaine vague sur un étendard,
 * puis pause, vitesse et paramètres sur le mur.
 */
public class TowerShop {

    private static final int X      = Game.TILE_SIZE * Game.MAP_COLS;
    private static final int CARD_X = X + 18, CARD_Y = 76, CARD_W = 164, CARD_H = 70, CARD_STEP = 76;

    private record Item(String id, String name, int cost, String role, String tip) {}

    private static final Item[] ITEMS = {
        new Item("archer",  "Archer",  60,  "Tire aussi en l'air", "Tir rapide sur une seule cible, au sol ou en vol."),
        new Item("druide",  "Druide",  90,  "Ralentit un groupe",  "Ses lianes ralentissent une zone, mais ratent les volants."),
        new Item("mage",    "Mage",    100, "Contre les blindés",  "Gros dégâts magiques qui ralentissent la cible."),
        new Item("cannon",  "Canon",   130, "Dégâts de zone",      "Lent et puissant. Il dévaste les groupes."),
        new Item("caserne", "Caserne", 110, "Bloque la route",     "Ses soldats retiennent les ennemis au sol, pas les volants."),
    };

    private final Game         game;
    private final InputHandler input;
    private final Hits         hits;
    private final Tooltip      tooltip;

    public TowerShop(Game game, InputHandler input, Hits hits, Tooltip tooltip) {
        this.game = game; this.input = input; this.hits = hits; this.tooltip = tooltip;
    }

    public void draw(Graphics2D g) {
        g.drawImage(cached("sidebar", Game.SIDEBAR_W, Game.SCREEN_H, q -> {
            q.drawImage(stone(Game.SIDEBAR_W, Game.SCREEN_H, 8, 0.62), 0, 0, null);
            q.setColor(OUTLINE);
            q.fillRect(0, 0, 2, Game.SCREEN_H - 60);
            q.setColor(new Color(0, 0, 0, 90));
            q.fillRect(2, 0, 6, Game.SCREEN_H);
            banner(q, 10, 6, 180, 630, 34, false);
            rod(q, 12, 2, 176);
            icon(q, COIN, 24, 30, 4);
        }), X, 0, null);
        g.setColor(OUTLINE);
        g.fillRect(X - 2, 0, 2, Game.TILE_SIZE * Game.MAP_ROWS);

        String gold = num(game.getGold());
        text(g, BOLD, 42, OUTLINE, gold, X + 64, 62);
        text(g, BOLD, 42, GOLD, gold, X + 64, 60);

        for (int i = 0; i < ITEMS.length; i++) drawItem(g, ITEMS[i], i);
        drawNextWave(g);
        drawControls(g);
    }

    private void drawItem(Graphics2D g, Item it, int i) {
        int y = CARD_Y + i * CARD_STEP;
        Rectangle r = new Rectangle(CARD_X, y, CARD_W, CARD_H);
        boolean active = game.canBuild();
        boolean chosen = it.id.equals(input.getSelectedTowerType());
        boolean afford = game.getGold() >= it.cost;

        if (chosen) {
            panel(g, Mat.FRAME, CARD_X - 6, y - 4, CARD_W + 12, CARD_H + 8);
        }
        panel(g, afford ? Mat.PARCHMENT : Mat.PARCHMENT_DIM, CARD_X, y, CARD_W, CARD_H);
        if (active && hits.hover(r) && !chosen) {
            g.setColor(new Color(255, 255, 255, 70));
            g.fillRect(CARD_X + 4, y + 4, CARD_W - 8, CARD_H - 8);
        }
        stand(g, tower(it.id, 1, 46, 54), CARD_X + 31, y + 63);
        text(g, BOLD, 19, INK, it.name, CARD_X + 60, y + 22);
        text(g, TEXT, 13.5f, afford ? INK_2 : INK, it.role, CARD_X + 60, y + 38);
        coins(g, 19, afford ? INK : RED_INK, String.valueOf(it.cost), CARD_X + 60, y + 60);
        key(g, String.valueOf(i + 1), CARD_X + CARD_W - 6, y + 44, true);

        if (!active) return;
        hits.add(r, () -> input.setSelectedTowerType(chosen ? null : it.id));
        if (hits.hover(r)) tooltip.show(r, it.name, afford ? it.tip : it.tip + " Il manque " + (it.cost - game.getGold()) + " or.");
    }

    private void drawNextWave(Graphics2D g) {
        WaveManager wm = game.getWaveManager();
        if (!wm.hasMoreWaves()) {
            textC(g, MED, 20, GOLD, "Dernière vague", X + 100, 486);
            icon(g, DAWN, X + 62, 508, 4);
            return;
        }
        int next = wm.getCurrentWave() + 1;
        Map<String, Integer> foes = wm.previewWave(next);
        text(g, MED, 17, GOLD, "Vague " + next, CARD_X + 6, 478);
        int n = foes.size(), gap = 4, w = Math.min(52, (CARD_W + gap) / n - gap), i = 0;
        for (Map.Entry<String, Integer> e : foes.entrySet()) {
            Lore.Foe foe = Lore.foe(e.getKey());
            Rectangle r = new Rectangle(CARD_X + i++ * (w + gap), 486, w, 62);
            panel(g, Mat.CELL, r.x, r.y, r.width, r.height);
            stand(g, enemy(foe.type(), 0, 0, w - 10, 36), r.x + w / 2, r.y + 42);
            textC(g, BOLD, w < 36 ? 15 : 17, foe.lives() >= 10 ? PINK : IVORY, "×" + e.getValue(), r.x + w / 2, r.y + 57);
            if (hits.hover(r)) tooltip.show(r, foe.name(), foe.text());
        }
        icon(g, DAWN, X + 81, 560, 2);
    }

    private void drawControls(Graphics2D g) {
        GameState st = game.getState();
        boolean live = st == GameState.PLAYING || st == GameState.PAUSED;
        Rectangle p = hits.button(g, Mat.STONE, X + 12, 676, 54, 44, live ? game::togglePause : null);
        if (live) iconC(g, st == GameState.PAUSED ? PLAY : PAUSE, p, 3);
        else {
            g.setColor(new Color(0x7D879F));
            for (int dx : new int[]{18, 30}) g.fillRect(p.x + dx, p.y + 12, 6, 21);
        }
        if (hits.hover(p)) tooltip.show(p, st == GameState.PAUSED ? "Reprendre (Espace)" : "Pause (Espace)", null);

        Rectangle s = hits.button(g, Mat.STONE, X + 72, 676, 58, 44, game.canBuild() ? game::cycleSpeed : null);
        icon(g, FAST, s.x + 8, s.y + 15, 2);
        text(g, BOLD, 20, game.getGameSpeed() > 1 ? GOLD : IVORY, "×" + game.getGameSpeed(), s.x + 30, s.y + 29);
        if (hits.hover(s)) tooltip.show(s, "Vitesse du jeu (X)", null);

        Rectangle o = hits.button(g, Mat.STONE, X + 136, 676, 54, 44, game.canBuild() ? game::goToSettings : null);
        iconC(g, GEAR, o, 3);
        if (hits.hover(o)) tooltip.show(o, "Paramètres (P)", null);
    }
}
