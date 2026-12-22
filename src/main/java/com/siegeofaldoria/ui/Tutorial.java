package com.siegeofaldoria.ui;

import static com.siegeofaldoria.ui.Theme.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.GameState;
import com.siegeofaldoria.map.GameMap;
import com.siegeofaldoria.story.Story;
import com.siegeofaldoria.story.Story.Speaker;
import com.siegeofaldoria.ui.Theme.Mat;

/**
 * Tutoriel du premier chapitre. Rien n'est bloqué : chaque étape observe la partie et avance quand le joueur
 * a fait le geste, même dans le désordre. On peut le passer à tout moment.
 */
public class Tutorial {

    private static final int T = Game.TILE_SIZE, MAP_W = T * Game.MAP_COLS, BAR_Y = T * Game.MAP_ROWS;
    /** Case conseillée : à l'intérieur du premier virage du chapitre 1. */
    private static final int COL = 5, ROW = 5;

    private static final int GOAL = 0, PICK = 1, PLACE = 2, OPEN = 3, MANAGE = 4, LAUNCH = 5, CONTROLS = 6, FIGHT = 7, REWARD = 8;

    private final Game         game;
    private final InputHandler input;
    private final Hits         hits;

    private GameMap map;   // une nouvelle carte = une nouvelle partie : on reprend au début
    private int     step;

    public Tutorial(Game game, InputHandler input, Hits hits) { this.game = game; this.input = input; this.hits = hits; }

    /** Espace pendant une étape à lire : passe à la suite au lieu de lancer la vague. */
    boolean consumeSpace() {
        if (!game.isTutorial() || game.getState() != GameState.PREP || step != GOAL && step != MANAGE) return false;
        next();
        return true;
    }

    private void next() {
        if (step == MANAGE) input.setSelectedTowerType(null); // referme la fiche
        if (step == REWARD) game.endTutorial();
        else step++;
    }

    /** Fait avancer (ou reculer) l'étape selon ce que le joueur vient de faire. */
    private void follow() {
        if (map != game.getGameMap()) { map = game.getGameMap(); step = GOAL; }
        int wave = game.getWaveManager().getCurrentWave();
        boolean built = !game.getTowers().isEmpty(), holding = input.getSelectedTowerType() != null;
        if (wave >= 2)                                                                  { game.endTutorial(); return; }
        if (wave == 1 && step < CONTROLS)                                                 step = CONTROLS;
        if (wave == 1 && step < REWARD && game.getState() == GameState.WAVE_COMPLETE)     step = REWARD;
        if (wave > 0) return;
        if (step == PICK && holding)                                                      step = PLACE;
        if (step == PLACE && !holding && !built)                                          step = PICK;
        if (step < OPEN && built)                                                         step = OPEN;
        if (step >= OPEN && !built)                                                       step = PICK;
        if (step == OPEN && input.getSelectedTower() != null)                             step = MANAGE;
        else if (step == MANAGE && input.getSelectedTower() == null)                      step = LAUNCH;
    }

    public void draw(Graphics2D g) {
        GameState st = game.getState();
        if (!game.isTutorial() || !game.canBuild() || st == GameState.PAUSED) return;
        follow();
        if (!game.isTutorial() || step == FIGHT) return;

        String title, body, button = null;
        switch (step) {
            case GOAL -> {
                title  = "Défendez la sortie";
                body   = "Ils arrivent par l'entrée et suivent la route. Chaque ennemi qui atteint la sortie vous coûte des vies. Quand il n'y en a plus, c'est perdu.";
                button = "Suite";
                target(g, 2, 2 * T - 2, 80, 70, false);
                target(g, MAP_W - 84, 11 * T - 2, 82, 70, false);
                target(g, 10, BAR_Y + 8, 100, 44, false);
            }
            case PICK -> {
                title = "Choisissez une tour";
                body  = "Mes archers coûtent 60 pièces d'or. Cliquez sur la carte Archer, à droite.";
                target(g, MAP_W + 14, 72, 172, 78, true);
            }
            case PLACE -> {
                title = "Posez-la dans le virage";
                body  = "D'ici, elle garde l'ennemi en vue plus longtemps. Cliquez sur la case en or, ou sur une autre case d'herbe. Le cercle montre sa portée.";
                target(g, COL * T, ROW * T, T, T, true);
            }
            case OPEN -> {
                title = "Ouvrez sa fiche";
                body  = "Bien visé. Maintenant, cliquez sur la tour que vous venez de poser.";
                var t = game.getTowers().get(0);
                target(g, t.getCol() * T, t.getRow() * T, T, T, true);
            }
            case MANAGE -> {
                title  = "Gérez vos tours";
                body   = "Améliorez-la, achetez sa capacité, choisissez qui elle vise en premier, ou vendez-la. Vous pourrez y revenir à tout moment.";
                button = "Suite";
            }
            case LAUNCH -> {
                title = "Lancez la première vague";
                body  = game.getGold() >= 60 ? "Il vous reste " + game.getGold() + " pièces d'or : bâtissez encore si vous voulez. Quand vous êtes prêt, lancez la vague."
                                             : "Quand vous êtes prêt, lancez la vague.";
                target(g, 632, BAR_Y + 6, 312, 46, true);
            }
            case CONTROLS -> {
                title  = "Prenez votre temps";
                body   = "Le premier bouton met en pause, et vous pouvez continuer à bâtir pendant ce temps. Le second accélère le combat.";
                button = "Compris";
                target(g, MAP_W + 8, 672, 126, 52, false);
            }
            default -> {
                title  = "Première vague repoussée";
                body   = "Chaque ennemi abattu et chaque vague repoussée rapportent de l'or. À droite, vous voyez qui arrive ensuite. À vous de jouer, Commandant.";
                button = "Terminer";
                target(g, MAP_W + 14, 460, 172, 94, false);
            }
        }
        bubble(g, title, Story.fr(body), button);
    }

    private void bubble(Graphics2D g, String title, String body, String button) {
        int x = 24, y = 510, w = 690, h = 148, size = 104;
        drop(g, x, y, w, h, 6);
        panel(g, Mat.PARCHMENT, x, y, w, h);
        hits.add(new Rectangle(x, y, w, h), null);
        StoryView.medallion(g, Speaker.MAELLE, x + 14, y + 14, size);
        text(g, BOLD, 23, INK, title, x + 134, y + 32);
        String count = Math.min(step, FIGHT) + 1 + " / 8";
        textR(g, MED, 16, INK_2, count, x + w - 18, y + 30);
        List<String> lines = wrap(g, MED, 18, body, w - 152);
        for (int i = 0; i < lines.size(); i++) text(g, MED, 18, INK, lines.get(i), x + 134, y + 55 + i * 20);
        if (step != REWARD) hits.button(g, Mat.STONE, x + 134, y + h - 46, 190, 34, "Passer le tutoriel", 17, null, game::endTutorial);
        if (button != null) hits.button(g, Mat.GOLD, x + w - 174, y + h - 46, 158, 34, button, 18, step < CONTROLS ? "Espace" : null, this::next);
    }

    /** Cadre doré qui bat autour de l'élément à regarder, avec une flèche si on attend un clic dessus. */
    private static void target(Graphics2D g, int x, int y, int w, int h, boolean arrow) {
        double t = System.nanoTime() / 1e9;
        int p = (int) Math.round(2 + 2 * Math.sin(t * 5)) / 2 * 2;
        x -= p; y -= p; w += 2 * p; h += 2 * p;
        ring(g, OUTLINE, x - 2, y - 2, w + 4, h + 4, 8);
        ring(g, GOLD, x, y, w, h, 4);
        if (!arrow) return;
        int cx = x + w / 2, top = y - 34 + (int) Math.round(4 * Math.sin(t * 5)) / 2 * 2;
        boolean side = top < 40; // pas la place au-dessus : flèche à gauche
        for (int o = 2; o >= 0; o -= 2) { // contour, puis remplissage
            g.setColor(o > 0 ? OUTLINE : GOLD);
            for (int i = 0; i < 9; i++) {
                int half = (8 - i) * 2;
                if (side) g.fillRect(x - 32 + i * 2 - o + p, y + h / 2 - half - 1 - o, 2 + 2 * o, half * 2 + 2 + 2 * o);
                else      g.fillRect(cx - half - 1 - o, top + i * 2 - o, half * 2 + 2 + 2 * o, 2 + 2 * o);
            }
        }
    }

    private static void ring(Graphics2D g, Color c, int x, int y, int w, int h, int s) {
        g.setColor(c);
        g.fillRect(x, y, w, s);
        g.fillRect(x, y + h - s, w, s);
        g.fillRect(x, y + s, s, h - 2 * s);
        g.fillRect(x + w - s, y + s, s, h - 2 * s);
    }
}
