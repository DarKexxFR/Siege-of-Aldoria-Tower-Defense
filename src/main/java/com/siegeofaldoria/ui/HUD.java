package com.siegeofaldoria.ui;

import static com.siegeofaldoria.ui.Theme.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.GameState;
import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.map.WaveManager;
import com.siegeofaldoria.ui.Theme.Mat;

/** Ce qui entoure la carte pendant une partie : rempart du bas, annonce de chapitre, pause et barre de boss. */
public class HUD {

    private static final int MAP_W = Game.TILE_SIZE * Game.MAP_COLS;
    private static final int BAR_Y = Game.TILE_SIZE * Game.MAP_ROWS;
    private static final int BTN_X = 632, BTN_Y = BAR_Y + 6, BTN_W = 312, BTN_H = 46;

    private final Game         game;
    private final InputHandler input;
    private final Hits         hits;

    public HUD(Game game, InputHandler input, Hits hits) { this.game = game; this.input = input; this.hits = hits; }

    public void draw(Graphics2D g) {
        drawBottomBar(g);
        drawBossBar(g);
        boolean busy = input.getSelectedTower() != null || input.getSelectedTowerType() != null;
        if (game.getState() == GameState.PREP && game.getTowers().isEmpty() && !busy && !game.isTutorial()) drawChapterScroll(g);
        if (game.getState() == GameState.PAUSED) drawPause(g, busy);
    }

    // ── Rempart du bas ─────────────────────────────────────────────────────
    private void drawBottomBar(Graphics2D g) {
        g.drawImage(cached("rampart", MAP_W, 68, q -> {
            q.drawImage(stone(MAP_W, 60, 3, 0.62), 0, 8, null);
            for (int x = 0; x < MAP_W; x += 40) {
                q.setColor(OUTLINE);
                q.fillRect(x, 0, 26, 10);
                q.drawImage(stone(24, 10, x, 0.80).getSubimage(0, 0, 22, 8), x + 2, 2, null);
            }
            q.setColor(new Color(0, 0, 0, 110));
            q.fillRect(0, 8, MAP_W, 4);
            panel(q, Mat.INSET, 12, 18, 96, 40);
            panel(q, Mat.INSET, 116, 18, 352, 40);
            panel(q, Mat.INSET, 476, 18, 148, 40);
            icon(q, HEART, 22, 29, 3);
            text(q, TEXT, 17, MUTED, "Score", 488, 44);
        }), 0, BAR_Y - 8, null);

        WaveManager wm = game.getWaveManager();
        boolean flash = game.getLifeFlash() > 0 && (int) (game.getLifeFlash() * 10) % 2 == 0;
        Color lives = flash ? RED : game.getLives() <= 5 ? new Color(0xFF8A70) : IVORY;
        text(g, BOLD, 28, lives, String.valueOf(game.getLives()), 52, BAR_Y + 39);
        textR(g, BOLD, 22, IVORY, num(game.getScore()), 612, BAR_Y + 38);

        // Une case par vague : passées en or, en cours en rouge
        int cur = wm.getCurrentWave();
        boolean fighting = cur > 0 && (wm.isWaveInProgress() || !game.getEnemies().isEmpty());
        text(g, MED, 21, IVORY, cur == 0 ? "Vagues" : "Vague " + cur, 128, BAR_Y + 37);
        for (int i = 1; i <= wm.getTotalWaves(); i++) {
            int x = 190 + i * 24;
            boolean now = i == cur && fighting, done = i < cur || i == cur && !fighting;
            g.setColor(OUTLINE);
            g.fillRect(x, BAR_Y + 20, 20, 20);
            g.setColor(done ? GOLD : now ? RED : new Color(0x2C3447));
            g.fillRect(x + 2, BAR_Y + 22, 16, 16);
            g.setColor(done ? GOLD_L : now ? new Color(0xFF8A70) : new Color(0x3C465E));
            g.fillRect(x + 2, BAR_Y + 22, 16, 2);
            textC(g, BOLD, 14, done ? INK : now ? IVORY : MUTED, String.valueOf(i), x + 10, BAR_Y + 35);
        }
        drawAction(g, wm);
    }

    /** Emplacement de droite : l'action utile du moment, sinon l'avancée de la vague. */
    private void drawAction(Graphics2D g, WaveManager wm) {
        int next = wm.getCurrentWave() + 1;
        switch (game.getState()) {
            case PREP, WAVE_COMPLETE ->
                hits.button(g, Mat.GOLD, BTN_X, BTN_Y, BTN_W, BTN_H, "Lancer la vague " + next, 21, "Espace", game::startNextWave);
            case PAUSED ->
                hits.button(g, Mat.GOLD, BTN_X, BTN_Y, BTN_W, BTN_H, "Reprendre", 21, "Espace", game::togglePause);
            case PLAYING -> {
                if (game.canCallEarly()) {
                    hits.button(g, Mat.GOLD, BTN_X, BTN_Y, BTN_W, BTN_H, game::callNextWaveEarly);
                    String s = "Appeler la vague " + next;
                    text(g, BOLD, 21, INK, s, BTN_X + 16, BTN_Y + 29);
                    coins(g, 18, ON_GOLD, "+" + game.earlyCallBonus(), BTN_X + 30 + width(g, BOLD, 21, s), BTN_Y + 29);
                    key(g, "N", BTN_X + BTN_W - 12, BTN_Y + 13, true);
                    return;
                }
                panel(g, Mat.INSET, BTN_X, BAR_Y + 10, BTN_W, 40);
                int left = game.getEnemies().size();
                if (!wm.isWaveInProgress()) {
                    textC(g, MED, 18, IVORY, left + (left > 1 ? " ennemis restants" : " ennemi restant"), BTN_X + BTN_W / 2, BAR_Y + 36);
                    return;
                }
                text(g, MED, 17, IVORY, "Encore " + wm.getRemainingToSpawn() + " en approche", BTN_X + 14, BAR_Y + 36);
                int bx = BTN_X + 176, bw = BTN_W - 190;
                g.setColor(OUTLINE);
                g.fillRect(bx, BAR_Y + 24, bw, 14);
                g.setColor(RED);
                g.fillRect(bx + 2, BAR_Y + 26, (int) ((bw - 4) * Math.min(1, wm.getSpawnProgress())) / 2 * 2, 10);
            }
            default -> {}
        }
    }

    // ── Annonce de chapitre (disparaît dès qu'on commence à construire) ────
    private void drawChapterScroll(Graphics2D g) {
        int i = Math.min(game.getCurrentLevel(), Lore.NAMES.length) - 1;
        int w = 620, x = (MAP_W - w) / 2, y = 14;
        drop(g, x + 14, y + 40, w - 28, 104, 6);
        panel(g, Mat.PARCHMENT, x + 14, y + 40, w - 28, 104);
        panel(g, Mat.CLOTH, x, y, w, 50);
        title(g, 32, GOLD, "Chapitre " + (i + 1) + " : " + Lore.NAMES[i], MAP_W / 2, y + 35);
        textC(g, BOLD, 19, INK, Lore.SUBTITLES[i], MAP_W / 2, y + 74);
        textC(g, TEXT, 17, INK_2, Lore.INTROS[i], MAP_W / 2, y + 97);
        textC(g, MED, 17, INK, "Choisissez une tour à droite, puis cliquez sur la carte.", MAP_W / 2, y + 126);
    }

    // ── Pause ──────────────────────────────────────────────────────────────
    /** On peut construire en pause : l'étendard s'efface dès qu'une tour est choisie ou ouverte. */
    private void drawPause(Graphics2D g, boolean busy) {
        g.setColor(new Color(10, 12, 24, busy ? 50 : 110));
        g.fillRect(0, 0, MAP_W, BAR_Y);
        if (busy) return;
        int w = 300, x = (MAP_W - w) / 2;
        banner(g, x, 6, w, 344, 30, false);
        rod(g, x - 8, 2, w + 16);
        hits.add(new Rectangle(x, 0, w, 344), null);
        title(g, 58, GOLD, "Pause", MAP_W / 2, 74);
        hits.button(g, Mat.GOLD,  x + 24, 96,  w - 48, 46, "Reprendre", 20, "Espace", game::togglePause);
        hits.button(g, Mat.STONE, x + 24, 148, w - 48, 44, "Paramètres", 18, "P", game::goToSettings);
        hits.button(g, Mat.STONE, x + 24, 198, w - 48, 44, "Quitter le niveau", 18, "Q", input::quitLevel);
        textC(g, TEXT, 16, IVORY, "Vous pouvez construire", MAP_W / 2, 270);
        textC(g, TEXT, 16, IVORY, "et améliorer pendant la pause.", MAP_W / 2, 290);
    }

    // ── Boss ───────────────────────────────────────────────────────────────
    private void drawBossBar(Graphics2D g) {
        Enemy boss = game.getActiveBoss();
        if (boss == null || game.getState() == GameState.PAUSED) return;
        int w = 460, x = (MAP_W - w) / 2, y = 0, bw = w - 32;
        panel(g, Mat.STONE, x, y, w, 48);
        title(g, 24, PINK, boss.getName(), MAP_W / 2, y + 21);
        g.setColor(OUTLINE);
        g.fillRect(x + 16, y + 26, bw, 16);
        int fill = (int) ((bw - 4) * Math.max(0, boss.getHp() / boss.getMaxHp())) / 2 * 2;
        g.setColor(RED);
        g.fillRect(x + 18, y + 28, fill, 12);
        g.setColor(new Color(0xFF8A70));
        g.fillRect(x + 18, y + 28, fill, 2);
        textC(g, BOLD, 14, Color.WHITE, num((int) Math.ceil(boss.getHp())) + " / " + num(boss.getMaxHp()), MAP_W / 2, y + 39);
    }
}
