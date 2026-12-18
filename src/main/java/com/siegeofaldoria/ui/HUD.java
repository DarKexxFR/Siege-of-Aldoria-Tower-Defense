package com.siegeofaldoria.ui;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.map.WaveManager;
import com.siegeofaldoria.util.AudioManager;

import java.awt.*;

/**
 * Draws the HUD bar at the bottom and all overlay screens.
 */
public class HUD {

    private final Game game;

    private static final Color BAR_BG  = new Color(20, 16, 12);
    private static final Color GOLD_C  = new Color(255, 215, 0);
    private static final Color LIFE_C  = new Color(220, 60, 60);
    private static final Color WAVE_C  = new Color(100, 200, 255);
    private static final Color SCORE_C = new Color(180, 255, 180);
    private static final Font  LABEL_F = new Font("SansSerif", Font.BOLD, 13);
    private static final Font  VALUE_F = new Font("SansSerif", Font.PLAIN, 13);

    // Campaign map level metadata
    static final String[] LEVEL_NAMES = {
        "Foret d'Aldoria", "Plaines du Roi", "Desert Brulant",
        "Marecages Sombres", "Forteresse", "Mont du Dragon"
    };
    static final String[] LEVEL_DIFFS = {
        "Facile", "Facile+", "Moyen", "Difficile", "Difficile+", "Expert"
    };
    static final String[] LEVEL_SUBTITLES = {
        "Les premieres ombres",  "La maree monte",      "Les sables rougis",
        "L'etreinte de l'oubli", "Le dernier rempart",  "L'aube ou les cendres"
    };
    // Short lore line shown in the prep banner at the start of each level
    static final String[] LEVEL_INTROS = {
        "Les esprits de la foret se sont corrompus. Les Rangers tiennent la ligne.",
        "Les plaines brulent. Chaque tour batie est une famille sauvee.",
        "Le desert cache des armees entieres. La chaleur est votre ennemie.",
        "Les eaux noires dissimulent les Trolls. Chaque placement est irreversible.",
        "La Forteresse n'a jamais ete assiege. Ce soir, tout change.",
        "Mal'Karath attend au sommet. C'est ici que tout se termine."
    };
    // Short story line shown on the victory screen per level
    static final String[] LEVEL_VICTORY_LINES = {
        "La foret tient. Mais l'armee de Mal'Karath ne fait que commencer.",
        "Les plaines sont sauvees. La horde recule — pour mieux se reformer.",
        "Le desert est libre. Les survivants marchent vers la capitale.",
        "Les marecages sont purifies. Les Druides pleurent leurs terres perdues.",
        "La Forteresse tient ! La route vers la capitale est protegee.",
        "Mal'Karath est vaincu. La Pierre de l'Aube est purifiee. Aldoria vit."
    };
    static final Color[] LEVEL_COLORS = {
        new Color(60,  130, 50),
        new Color(100, 160, 50),
        new Color(190, 130, 40),
        new Color(50,  100, 90),
        new Color(90,   90, 110),
        new Color(160,  50, 50)
    };

    public HUD(Game game) { this.game = game; }

    // ── Draw ───────────────────────────────────────────────────────────────
    public void draw(Graphics2D g2) {
        drawBottomBar(g2);
        drawOverlay(g2);
    }

    private void drawBottomBar(Graphics2D g2) {
        int barY = Game.TILE_SIZE * Game.MAP_ROWS;
        int barW = Game.TILE_SIZE * Game.MAP_COLS;
        int barH = 60;

        g2.setColor(BAR_BG);
        g2.fillRect(0, barY, barW, barH);
        g2.setColor(new Color(80, 60, 40));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(0, barY, barW, barY);

        WaveManager wm = game.getWaveManager();
        int col = 20;

        if (!game.isInSession()) {
            g2.setFont(new Font("Serif", Font.BOLD, 15));
            g2.setColor(new Color(230, 190, 80));
            g2.drawString("Siege of Aldoria", 20, barY + 26);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g2.setColor(new Color(200, 180, 130));
            g2.drawString("Etoiles : " + game.getTotalStars() + " / " + Game.MAX_LEVELS * 3
                          + "   |   Chapitres debloques : " + game.getUnlockedLevels() + " / " + Game.MAX_LEVELS, 20, barY + 46);
            g2.setColor(new Color(160, 140, 100));
            g2.setFont(new Font("SansSerif", Font.ITALIC, 11));
            String hint = getStateHint();
            g2.drawString(hint, barW - g2.getFontMetrics().stringWidth(hint) - 20, barY + 36);
            return;
        }

        drawStat(g2, "Or",  String.valueOf(game.getGold()),  GOLD_C,  col, barY + 22); col += 140;
        boolean flash = game.getLifeFlash() > 0 && ((int)(game.getLifeFlash() * 10) % 2 == 0);
        drawStat(g2, "Vies",  game.getLives() + " / " + Game.START_LIVES, flash ? Color.WHITE : LIFE_C, col, barY + 22); col += 140;
        drawStat(g2, "Vague", wm.getCurrentWave() + " / " + wm.getTotalWaves(), WAVE_C, col, barY + 22); col += 160;
        drawStat(g2, "Score", String.valueOf(game.getScore()), SCORE_C, col, barY + 22); col += 120;

        int spd = game.getGameSpeed();
        Color spdColor = spd == 1 ? new Color(180, 180, 180)
                       : spd == 2 ? new Color(255, 200, 60)
                       : new Color(255, 90, 60);
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        g2.setColor(spdColor);
        g2.drawString("x" + spd, col, barY + 24); col += 44;

        g2.setColor(new Color(160, 140, 100));
        g2.setFont(new Font("SansSerif", Font.ITALIC, 11));
        g2.drawString(getStateHint(), col, barY + 22);

        if (wm.isWaveInProgress()) {
            drawWaveProgressBar(g2, barY + 38, barW, wm.getSpawnProgress(), wm.getRemainingToSpawn());
        } else if (game.canCallEarly()) {
            g2.setColor(new Color(255, 200, 60));
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.drawString("Tous les ennemis sont sortis  |  [N] Appeler la vague " + (wm.getCurrentWave() + 1)
                          + " en avance pour de l'or bonus", 20, barY + 50);
        } else {
            g2.setColor(new Color(100, 180, 100));
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            String msg = switch (game.getState()) {
                case PREP          -> "Posez vos tours  |  ESPACE pour demarrer la vague 1";
                case PAUSED        -> "Jeu en pause  |  ESPACE pour reprendre  |  Q pour quitter le niveau";
                case WAVE_COMPLETE -> wm.hasMoreWaves()
                        ? "Vague terminee !  |  ESPACE pour la vague " + (wm.getCurrentWave() + 1)
                        : "Toutes les vagues sont terminees !";
                default -> "";
            };
            if (!msg.isEmpty()) g2.drawString(msg, 20, barY + 50);
        }
    }

    private void drawStat(Graphics2D g2, String label, String value, Color valueColor, int x, int y) {
        g2.setColor(new Color(160, 140, 110));
        g2.setFont(LABEL_F);
        g2.drawString(label + ":", x, y);
        g2.setColor(valueColor);
        g2.setFont(VALUE_F);
        g2.drawString(value, x + 10, y + 16);
    }

    private void drawWaveProgressBar(Graphics2D g2, int y, int barW, double progress, int remaining) {
        int w = barW - 160;
        g2.setColor(new Color(40, 30, 20));
        g2.fillRect(20, y + 4, w, 10);
        g2.setColor(new Color(100, 180, 255, 160));
        g2.fillRect(20, y + 4, (int)(w * Math.min(1, progress)), 10);
        g2.setColor(new Color(60, 100, 140));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(20, y + 4, w, 10);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.setColor(new Color(150, 190, 220));
        g2.drawString("Encore " + remaining + " en approche", 30 + w, y + 13);
    }

    private String getStateHint() {
        return switch (game.getState()) {
            case CAMPAIGN_MAP  -> "[CLIC] Choisir niveau  [ESC] Menu";
            case PREP          -> "[ESPACE] Demarrer  [ESC] Annuler";
            case PLAYING       -> "[ESPACE] Pause  [X] Vitesse  [M] Son";
            case PAUSED        -> "[ESPACE] Reprendre  [Q] Quitter";
            case WAVE_COMPLETE -> "[ESPACE] Prochaine vague";
            case GAME_OVER     -> "[R] Rejouer  [ESPACE] Carte";
            case VICTORY       -> "[ESPACE] Carte  [R] Rejouer";
            case SETTINGS      -> "[ESC] Retour";
            default            -> "[ESPACE] Jouer  [P] Parametres";
        };
    }

    // ── Overlays ───────────────────────────────────────────────────────────
    private void drawOverlay(Graphics2D g2) {
        switch (game.getState()) {
            case MENU          -> drawMenuOverlay(g2);
            case CAMPAIGN_MAP  -> drawCampaignMapOverlay(g2);
            case SETTINGS      -> drawSettingsOverlay(g2);
            case PREP          -> drawPrepBanner(g2);
            case PAUSED        -> drawPauseOverlay(g2);
            case GAME_OVER     -> drawGameOverOverlay(g2);
            case VICTORY       -> drawVictoryOverlay(g2);
            default            -> {}
        }
    }

    // ── Menu ───────────────────────────────────────────────────────────────
    private void drawMenuOverlay(Graphics2D g2) {
        int w = Game.TILE_SIZE * Game.MAP_COLS;
        int h = Game.TILE_SIZE * Game.MAP_ROWS;

        g2.setColor(new Color(0, 0, 0, 170));
        g2.fillRect(0, 0, w, h);

        g2.setFont(new Font("Serif", Font.BOLD, 52));
        String title = "Siege of Aldoria";
        FontMetrics fm = g2.getFontMetrics();
        int tx = (w - fm.stringWidth(title)) / 2;
        g2.setColor(new Color(80, 40, 0));
        g2.drawString(title, tx + 3, h / 2 - 40 + 3);
        g2.setColor(new Color(230, 190, 80));
        g2.drawString(title, tx, h / 2 - 40);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 18));
        String sub = "A Tower Defense Game";
        g2.setColor(new Color(180, 160, 120));
        g2.drawString(sub, (w - g2.getFontMetrics().stringWidth(sub)) / 2, h / 2 + 10);

        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        boolean started = game.getUnlockedLevels() > 1 || game.getLevelStars(1) > 0;
        String prompt = started ? "ESPACE ou clic pour continuer la campagne" : "ESPACE ou clic pour commencer la campagne";
        int blink = (int) (System.currentTimeMillis() / 600) % 2;
        g2.setColor(blink == 0 ? new Color(100, 200, 100) : new Color(140, 230, 140));
        g2.drawString(prompt, (w - g2.getFontMetrics().stringWidth(prompt)) / 2, h / 2 + 60);

        if (started) {
            int total = 0;
            for (int i = 1; i <= Game.MAX_LEVELS; i++) total += game.getLevelStars(i);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
            String prog = "Progression : chapitre " + game.getUnlockedLevels() + " / " + Game.MAX_LEVELS
                        + "   |   Etoiles : " + total + " / " + (Game.MAX_LEVELS * 3);
            g2.setColor(new Color(200, 180, 130));
            g2.drawString(prog, (w - g2.getFontMetrics().stringWidth(prog)) / 2, h / 2 + 90);
        }

        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        String opts = "[P] Parametres   |   [M] Musique on/off";
        g2.setColor(new Color(140, 120, 90));
        g2.drawString(opts, (w - g2.getFontMetrics().stringWidth(opts)) / 2, h - 40);
    }

    // ── Campaign Map ───────────────────────────────────────────────────────
    private void drawCampaignMapOverlay(Graphics2D g2) {
        int w = Game.TILE_SIZE * Game.MAP_COLS;
        int h = Game.TILE_SIZE * Game.MAP_ROWS;

        // Parchment background
        g2.setColor(new Color(12, 8, 5, 230));
        g2.fillRect(0, 0, w, h);

        // Decorative border
        g2.setColor(new Color(120, 90, 50));
        g2.setStroke(new BasicStroke(3f));
        g2.drawRect(8, 8, w - 16, h - 16);
        g2.setColor(new Color(80, 60, 35));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(12, 12, w - 24, h - 24);

        // Title
        g2.setFont(new Font("Serif", Font.BOLD, 30));
        String title = "CARTE DE CAMPAGNE";
        FontMetrics fm = g2.getFontMetrics();
        int tx = (w - fm.stringWidth(title)) / 2;
        g2.setColor(new Color(60, 45, 25));
        g2.drawString(title, tx + 2, 52);
        g2.setColor(new Color(230, 190, 80));
        g2.drawString(title, tx, 50);

        // Subtitle: progression indicator
        int unlocked = game.getUnlockedLevels();
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        String prog = "Niveaux debloques : " + unlocked + " / " + Game.MAX_LEVELS;
        g2.setColor(new Color(150, 130, 90));
        fm = g2.getFontMetrics();
        g2.drawString(prog, (w - fm.stringWidth(prog)) / 2, 72);

        // Connection lines between nodes
        g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < Game.MAX_LEVELS - 1; i++) {
            int x1 = Game.MAP_NODE_X[i];
            int y1 = Game.MAP_NODE_Y[i];
            int x2 = Game.MAP_NODE_X[i + 1];
            int y2 = Game.MAP_NODE_Y[i + 1];
            boolean nextUnlocked = game.isLevelUnlocked(i + 2);
            g2.setColor(nextUnlocked ? new Color(120, 95, 55) : new Color(55, 45, 35));
            g2.drawLine(x1, y1, x2, y2);
        }

        // Nodes
        for (int i = 0; i < Game.MAX_LEVELS; i++) {
            drawMapNode(g2, i);
        }

        // Footer hint
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        String hint = "Cliquez sur un niveau disponible pour commencer  |  [ESC] Menu principal";
        g2.setColor(new Color(120, 100, 70));
        FontMetrics fmFooter = g2.getFontMetrics();
        g2.drawString(hint, (w - fmFooter.stringWidth(hint)) / 2, h - 22);
    }

    private void drawMapNode(Graphics2D g2, int idx) {
        int cx = Game.MAP_NODE_X[idx];
        int cy = Game.MAP_NODE_Y[idx];
        int r  = Game.MAP_NODE_R;
        int level = idx + 1;

        boolean unlocked  = game.isLevelUnlocked(level);
        boolean completed = game.getLevelStars(level) > 0;
        Color accent = LEVEL_COLORS[idx];

        // Glow for available levels
        if (unlocked && !completed) {
            g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 40));
            g2.fillOval(cx - r - 10, cy - r - 10, (r + 10) * 2, (r + 10) * 2);
        }

        // Shadow
        g2.setColor(new Color(0, 0, 0, 100));
        g2.fillOval(cx - r + 3, cy - r + 4, r * 2, r * 2);

        // Node fill
        Color fillColor = unlocked
                ? (completed ? accent.brighter() : accent)
                : new Color(40, 35, 30);
        g2.setColor(fillColor);
        g2.fillOval(cx - r, cy - r, r * 2, r * 2);

        // Node border
        Color borderColor = unlocked
                ? (completed ? new Color(255, 230, 120) : accent.brighter())
                : new Color(70, 60, 50);
        g2.setColor(borderColor);
        g2.setStroke(new BasicStroke(completed ? 3f : 2f));
        g2.drawOval(cx - r, cy - r, r * 2, r * 2);

        // Inner highlight ring for completed
        if (completed) {
            g2.setColor(new Color(255, 255, 255, 40));
            g2.setStroke(new BasicStroke(4f));
            g2.drawOval(cx - r + 5, cy - r + 5, r * 2 - 10, r * 2 - 10);
        }

        // Level number
        g2.setFont(new Font("Serif", Font.BOLD, 22));
        FontMetrics fm = g2.getFontMetrics(g2.getFont());
        String numStr = String.valueOf(level);
        g2.setColor(unlocked ? Color.WHITE : new Color(80, 70, 60));
        g2.drawString(numStr, cx - fm.stringWidth(numStr) / 2, cy + fm.getAscent() / 2 - 2);

        // Lock icon for locked nodes
        if (!unlocked) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.setColor(new Color(90, 80, 70));
            String lock = "[verr.]";
            fm = g2.getFontMetrics();
            g2.drawString(lock, cx - fm.stringWidth(lock) / 2, cy + r + 15);
        }

        // Level name
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        fm = g2.getFontMetrics();
        g2.setColor(unlocked ? new Color(220, 200, 160) : new Color(80, 70, 60));
        g2.drawString(LEVEL_NAMES[idx], cx - fm.stringWidth(LEVEL_NAMES[idx]) / 2, cy - r - 22);

        // Chapter subtitle (lore)
        g2.setFont(new Font("SansSerif", Font.ITALIC, 9));
        fm = g2.getFontMetrics();
        g2.setColor(unlocked ? new Color(160, 145, 110) : new Color(65, 58, 48));
        g2.drawString("\"" + LEVEL_SUBTITLES[idx] + "\"",
                cx - fm.stringWidth("\"" + LEVEL_SUBTITLES[idx] + "\"") / 2, cy - r - 10);

        // Difficulty label
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        fm = g2.getFontMetrics();
        Color diffColor = unlocked ? getDiffColor(idx) : new Color(70, 60, 50);
        g2.setColor(diffColor);
        g2.drawString(LEVEL_DIFFS[idx], cx - fm.stringWidth(LEVEL_DIFFS[idx]) / 2, cy - r - 1);

        // Stars for completed levels
        if (completed) {
            int stars = game.getLevelStars(level);
            drawStars(g2, cx, cy + r + 14, stars);
        }

        // Best score for completed levels
        if (completed) {
            int best = game.getBestScore(level);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            fm = g2.getFontMetrics();
            String scoreStr = "Rec: " + best;
            g2.setColor(new Color(180, 255, 180));
            g2.drawString(scoreStr, cx - fm.stringWidth(scoreStr) / 2, cy + r + 34);
        }
    }

    private Color getDiffColor(int idx) {
        return switch (idx) {
            case 0, 1 -> new Color(80, 200, 80);
            case 2, 3 -> new Color(220, 160, 40);
            default   -> new Color(220, 60, 60);
        };
    }

    // ── Stars helper ───────────────────────────────────────────────────────
    private void drawStars(Graphics2D g2, int cx, int topY, int earnedStars) {
        int spacing = 18;
        int r = 7;
        int startX = cx - spacing;
        for (int i = 0; i < 3; i++) {
            int sx = startX + i * spacing;
            boolean filled = i < earnedStars;
            g2.setColor(filled ? new Color(255, 215, 0) : new Color(70, 60, 40));
            drawStarShape(g2, sx, topY + r, r, filled);
        }
    }

    private void drawStarShape(Graphics2D g2, int cx, int cy, int r, boolean filled) {
        int n = 5;
        int[] px = new int[n * 2];
        int[] py = new int[n * 2];
        for (int i = 0; i < n * 2; i++) {
            double angle = -Math.PI / 2.0 + i * Math.PI / n;
            double radius = (i % 2 == 0) ? r : r * 0.42;
            px[i] = cx + (int) Math.round(radius * Math.cos(angle));
            py[i] = cy + (int) Math.round(radius * Math.sin(angle));
        }
        if (filled) g2.fillPolygon(px, py, n * 2);
        else        g2.drawPolygon(px, py, n * 2);
    }

    // ── Prep banner ────────────────────────────────────────────────────────
    private void drawPrepBanner(Graphics2D g2) {
        int w  = Game.TILE_SIZE * Game.MAP_COLS;
        int bh = 52;
        int lv = game.getCurrentLevel();
        int idx = Math.min(lv - 1, LEVEL_NAMES.length - 1);

        g2.setColor(new Color(15, 40, 15, 220));
        g2.fillRect(0, 0, w, bh);
        g2.setColor(new Color(60, 160, 60));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(0, bh, w, bh);

        // Chapter title
        g2.setFont(new Font("Serif", Font.BOLD, 15));
        String chap = "Chapitre " + lv + "  —  " + LEVEL_NAMES[idx]
                    + "  :  \"" + LEVEL_SUBTITLES[idx] + "\"";
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(new Color(230, 190, 80));
        g2.drawString(chap, (w - fm.stringWidth(chap)) / 2, 18);

        // Lore intro line
        g2.setFont(new Font("SansSerif", Font.ITALIC, 11));
        fm = g2.getFontMetrics();
        g2.setColor(new Color(180, 220, 160));
        String intro = LEVEL_INTROS[idx] + "   |   ESPACE pour demarrer";
        g2.drawString(intro, (w - fm.stringWidth(intro)) / 2, 35);

        // Subtle instruction
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        fm = g2.getFontMetrics();
        g2.setColor(new Color(100, 150, 100));
        String hint = "Placez vos defenses avant que les vagues n'arrivent";
        g2.drawString(hint, (w - fm.stringWidth(hint)) / 2, 48);
    }

    // ── Pause ──────────────────────────────────────────────────────────────
    private void drawPauseOverlay(Graphics2D g2) {
        drawDimOverlay(g2, "PAUSE", new Color(200, 200, 255),
                       "[ESPACE] Reprendre   |   [P] Parametres   |   [Q] Quitter le niveau");
        int w = Game.TILE_SIZE * Game.MAP_COLS;
        int h = Game.TILE_SIZE * Game.MAP_ROWS;
        g2.setFont(new Font("SansSerif", Font.ITALIC, 12));
        g2.setColor(new Color(170, 160, 140));
        String tip = "Astuce : vous pouvez poser, ameliorer et vendre des tours pendant la pause.";
        g2.drawString(tip, (w - g2.getFontMetrics().stringWidth(tip)) / 2, h / 2 + 60);
    }

    // ── Game Over ──────────────────────────────────────────────────────────
    private void drawGameOverOverlay(Graphics2D g2) {
        int w = Game.TILE_SIZE * Game.MAP_COLS;
        int h = Game.TILE_SIZE * Game.MAP_ROWS;
        g2.setColor(new Color(0, 0, 0, 150));
        g2.fillRect(0, 0, w, h);

        drawCenteredTitle(g2, "GAME OVER", new Color(220, 60, 60), w, h / 2 - 30);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
        g2.setColor(new Color(200, 180, 140));
        String scoreStr = "Score : " + game.getScore() + "   |   Vague atteinte : "
                        + game.getWaveManager().getCurrentWave() + " / " + game.getWaveManager().getTotalWaves()
                        + "   |   Ennemis vaincus : " + game.getKills();
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(scoreStr, (w - fm.stringWidth(scoreStr)) / 2, h / 2 + 20);

        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        g2.setColor(new Color(150, 200, 150));
        String hint = "[R] Rejouer ce niveau   |   [ESPACE] Carte de campagne";
        fm = g2.getFontMetrics();
        g2.drawString(hint, (w - fm.stringWidth(hint)) / 2, h / 2 + 55);
    }

    // ── Settings ───────────────────────────────────────────────────────────
    private void drawSettingsOverlay(Graphics2D g2) {
        int w = Game.TILE_SIZE * Game.MAP_COLS;
        int h = Game.TILE_SIZE * Game.MAP_ROWS;

        // Fond semi-transparent
        g2.setColor(new Color(0, 0, 0, 170));
        g2.fillRect(0, 0, w, h);

        int px = Game.SET_PNL_X, py = Game.SET_PNL_Y;
        int pw = Game.SET_PNL_W, ph = Game.SET_PNL_H;

        // Panneau
        g2.setColor(new Color(22, 17, 12));
        g2.fillRoundRect(px, py, pw, ph, 18, 18);
        g2.setColor(new Color(120, 90, 50));
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawRoundRect(px, py, pw, ph, 18, 18);

        // Titre
        g2.setFont(new Font("Serif", Font.BOLD, 26));
        FontMetrics fm = g2.getFontMetrics();
        String title = "PARAMETRES";
        g2.setColor(new Color(230, 190, 80));
        g2.drawString(title, px + (pw - fm.stringWidth(title)) / 2, py + 46);

        // Séparateur
        g2.setColor(new Color(80, 60, 35));
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(px + 20, py + 60, px + pw - 20, py + 60);

        // Bouton musique
        boolean musicOn = AudioManager.isEnabled();
        int bx = Game.SET_MUS_X, by = Game.SET_MUS_Y;
        int bw = Game.SET_MUS_W, bh = Game.SET_MUS_H;

        g2.setColor(musicOn ? new Color(35, 65, 30) : new Color(60, 25, 20));
        g2.fillRoundRect(bx, by, bw, bh, 10, 10);
        g2.setColor(musicOn ? new Color(80, 180, 70) : new Color(180, 60, 50));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(bx, by, bw, bh, 10, 10);

        // Icône + label musique
        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        fm = g2.getFontMetrics();
        String musLabel = musicOn ? "♪  Musique  :  ON" : "♪  Musique  :  OFF";
        g2.setColor(musicOn ? new Color(150, 230, 130) : new Color(200, 100, 90));
        g2.drawString(musLabel, bx + (bw - fm.stringWidth(musLabel)) / 2, by + bh / 2 + 6);

        // Hint clic
        g2.setFont(new Font("SansSerif", Font.ITALIC, 10));
        fm = g2.getFontMetrics();
        g2.setColor(new Color(120, 100, 70));
        String clickHint = "Cliquez ou appuyez sur M pour basculer";
        g2.drawString(clickHint, bx + (bw - fm.stringWidth(clickHint)) / 2, by + bh + 16);

        // Bouton réinitialisation
        boolean confirm = game.isConfirmingReset();
        int sx = Game.SET_RST_X, sy = Game.SET_RST_Y;
        g2.setColor(confirm ? new Color(110, 30, 25) : new Color(45, 30, 25));
        g2.fillRoundRect(sx, sy, Game.SET_RST_W, Game.SET_RST_H, 8, 8);
        g2.setColor(new Color(170, 70, 55));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(sx, sy, Game.SET_RST_W, Game.SET_RST_H, 8, 8);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        fm = g2.getFontMetrics();
        String rst = confirm ? "Cliquez encore pour CONFIRMER" : "Reinitialiser la progression";
        g2.setColor(confirm ? new Color(255, 200, 180) : new Color(210, 130, 110));
        g2.drawString(rst, sx + (Game.SET_RST_W - fm.stringWidth(rst)) / 2, sy + Game.SET_RST_H / 2 + 5);

        // Bouton Retour
        int rx = Game.SET_BACK_X, ry = Game.SET_BACK_Y;
        int rw = Game.SET_BACK_W, rh = Game.SET_BACK_H;
        g2.setColor(new Color(45, 38, 28));
        g2.fillRoundRect(rx, ry, rw, rh, 8, 8);
        g2.setColor(new Color(120, 90, 50));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(rx, ry, rw, rh, 8, 8);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        fm = g2.getFontMetrics();
        String back = "[ESC]  Retour";
        g2.setColor(new Color(200, 175, 130));
        g2.drawString(back, rx + (rw - fm.stringWidth(back)) / 2, ry + rh / 2 + 5);
    }

    // ── Victory ────────────────────────────────────────────────────────────
    private void drawVictoryOverlay(Graphics2D g2) {
        int w = Game.TILE_SIZE * Game.MAP_COLS;
        int h = Game.TILE_SIZE * Game.MAP_ROWS;
        g2.setColor(new Color(0, 0, 0, 145));
        g2.fillRect(0, 0, w, h);

        int lv = game.getCurrentLevel();
        int stars = game.getLevelStars(lv);
        int bestScore = game.getBestScore(lv);
        boolean isLast = (lv == Game.MAX_LEVELS);

        String heading = isLast ? "CAMPAGNE TERMINEE !" : "VICTOIRE !";
        drawCenteredTitle(g2, heading, new Color(255, 215, 0), w, h / 2 - 70);

        // Level name
        String lvName = (lv <= LEVEL_NAMES.length) ? LEVEL_NAMES[lv - 1] : "Niveau " + lv;
        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        g2.setColor(new Color(200, 180, 130));
        FontMetrics fm = g2.getFontMetrics();
        String lvLabel = "Niveau " + lv + " - " + lvName;
        g2.drawString(lvLabel, (w - fm.stringWidth(lvLabel)) / 2, h / 2 - 30);

        // Stars (big)
        drawStarsLarge(g2, w / 2, h / 2 - 5, stars);

        // Score line
        g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g2.setColor(new Color(180, 255, 180));
        fm = g2.getFontMetrics();
        String scoreStr = "Score : " + game.getScore()
                + (game.getScore() >= bestScore ? "  (Record !)" : "   Meilleur : " + bestScore)
                + "   |   Vies : " + game.getLives() + " / " + Game.START_LIVES
                + "   |   Ennemis vaincus : " + game.getKills();
        g2.drawString(scoreStr, (w - fm.stringWidth(scoreStr)) / 2, h / 2 + 52);

        // Lore victory line
        int lvIdx = Math.min(lv - 1, LEVEL_VICTORY_LINES.length - 1);
        g2.setFont(new Font("SansSerif", Font.ITALIC, 12));
        g2.setColor(new Color(200, 185, 145));
        fm = g2.getFontMetrics();
        String loreLine = "\"" + LEVEL_VICTORY_LINES[lvIdx] + "\"";
        g2.drawString(loreLine, (w - fm.stringWidth(loreLine)) / 2, h / 2 + 74);

        // Gold bonus hint for next level
        if (!isLast && stars >= 2) {
            int bonus = stars >= 3 ? 50 : 25;
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.setColor(new Color(255, 215, 0));
            fm = g2.getFontMetrics();
            String bonusStr = "+" + bonus + " or de depart au prochain niveau !";
            g2.drawString(bonusStr, (w - fm.stringWidth(bonusStr)) / 2, h / 2 + 92);
        }

        // Navigation hint
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        g2.setColor(new Color(150, 200, 150));
        fm = g2.getFontMetrics();
        String nav = "[ESPACE] Carte de campagne   |   [R] Rejouer";
        g2.drawString(nav, (w - fm.stringWidth(nav)) / 2, h / 2 + 120);

        if (isLast) {
            g2.setFont(new Font("Serif", Font.ITALIC, 14));
            g2.setColor(new Color(255, 230, 160));
            fm = g2.getFontMetrics();
            String epi = "Ignaros s'envole, libere. Le Roi Edric III rebatit. Aldoria vit.";
            g2.drawString(epi, (w - fm.stringWidth(epi)) / 2, h / 2 + 148);
        }
    }

    private void drawStarsLarge(Graphics2D g2, int cx, int topY, int earnedStars) {
        int spacing = 36;
        int r = 14;
        int startX = cx - spacing;
        for (int i = 0; i < 3; i++) {
            int sx = startX + i * spacing;
            boolean filled = i < earnedStars;
            // Outer glow for earned stars
            if (filled) {
                g2.setColor(new Color(255, 215, 0, 60));
                g2.fillOval(sx - r - 4, topY - 4, (r + 4) * 2, (r + 4) * 2);
            }
            g2.setColor(filled ? new Color(255, 215, 0) : new Color(60, 55, 40));
            drawStarShape(g2, sx, topY + r, r, filled);
            if (filled) {
                g2.setColor(new Color(255, 240, 180, 120));
                drawStarShape(g2, sx - 1, topY + r - 1, r / 2, true);
            }
        }
    }

    // ── Shared helpers ─────────────────────────────────────────────────────
    private void drawCenteredTitle(Graphics2D g2, String text, Color color, int w, int y) {
        g2.setFont(new Font("Serif", Font.BOLD, 42));
        FontMetrics fm = g2.getFontMetrics();
        int x = (w - fm.stringWidth(text)) / 2;
        g2.setColor(Color.BLACK);
        g2.drawString(text, x + 2, y + 2);
        g2.setColor(color);
        g2.drawString(text, x, y);
    }

    private void drawDimOverlay(Graphics2D g2, String heading, Color headColor, String sub) {
        int w = Game.TILE_SIZE * Game.MAP_COLS;
        int h = Game.TILE_SIZE * Game.MAP_ROWS;
        g2.setColor(new Color(0, 0, 0, 140));
        g2.fillRect(0, 0, w, h);

        drawCenteredTitle(g2, heading, headColor, w, h / 2 - 20);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
        g2.setColor(new Color(200, 180, 140));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(sub, (w - fm.stringWidth(sub)) / 2, h / 2 + 30);
    }
}
