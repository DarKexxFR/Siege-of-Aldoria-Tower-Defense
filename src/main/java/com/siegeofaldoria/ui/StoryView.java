package com.siegeofaldoria.ui;

import static com.siegeofaldoria.ui.Theme.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.GameState;
import com.siegeofaldoria.story.Chronicles;
import com.siegeofaldoria.story.Story;
import com.siegeofaldoria.story.Story.Speaker;
import com.siegeofaldoria.ui.Theme.Mat;

/** Le récit à l'écran : scènes de dialogue, répliques en bataille et Chroniques. */
class StoryView {

    private static final int W = Game.SCREEN_W, H = Game.SCREEN_H, CX = W / 2;

    private final Game game;
    private final Hits hits;
    private int tab = 0;
    private final int[] picked = new int[Chronicles.TABS.size()];

    StoryView(Game game, Hits hits) { this.game = game; this.hits = hits; }

    // ── Portraits ──────────────────────────────────────────────────────────
    private static boolean painted(Speaker s) {
        return StoryView.class.getResource("/assets/ui/portrait_" + s.name().toLowerCase() + ".png") != null;
    }

    /** Portrait d'un personnage : /assets/ui/portrait_nom.png s'il existe, sinon l'emblème de son ordre. */
    private static BufferedImage portrait(Speaker s, int w, int h) {
        String key = "portrait:" + s + w + "x" + h;
        return cached(key, w, h, g -> {
            BufferedImage img = painted(s) ? art("portrait_" + s.name().toLowerCase()) : switch (s) {
                case EDRIC     -> art("castle");
                case MAELLE    -> tower("archer", 3, w, h);
                case OSWIN     -> tower("druide", 3, w, h);
                case BERTHE    -> art("cannon_tower");
                case ISAURE    -> art("mage_tower");
                case URZAK     -> enemy("orc", 0, 0, w, h);
                case MALKARATH -> art("malkarath");
                case IGNAROS   -> art("ignaros_fly1");
                case NARRATOR  -> new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
            };
            stand(g, sharp(img, w, h), w / 2, h);
        });
    }

    /** Remplit le cadre : facteur entier (pixels réguliers) s'il l'occupe assez, sinon agrandissement adouci. */
    private static BufferedImage sharp(BufferedImage s, int w, int h) {
        s = crop(s);
        double fill = Math.min(w / (double) s.getWidth(), h / (double) s.getHeight());
        int k = (int) fill;
        return k >= 1 && k / fill > 0.85 ? zoom(s, k) : fit(zoom(s, k + 1), w, h);
    }

    static void medallion(Graphics2D g, Speaker s, int x, int y, int size) { medallion(g, s, x, y, size, false); }

    private static void medallion(Graphics2D g, Speaker s, int x, int y, int size, boolean mirror) {
        panel(g, s.foe ? Mat.CLOTH_RED : Mat.CLOTH, x, y, size, size);
        int m = painted(s) ? 4 : Math.max(6, size / 14); // un buste descend jusqu'au bord du cadre
        int in = size - 2 * m;
        // Les bustes regardent à droite : on les retourne quand le texte est à gauche
        if (mirror && painted(s)) g.drawImage(portrait(s, in, in), x + m + in, y + m, -in, in, null);
        else                      g.drawImage(portrait(s, in, in), x + m, y + m, null);
    }

    // ── Scène de dialogue ──────────────────────────────────────────────────
    void drawScene(Graphics2D g) {
        Story.Scene sc = game.getScene();
        int i = game.getSceneLine(), n = sc.lines().size();
        Story.Line l = sc.lines().get(i);
        boolean told = l.who() == Speaker.NARRATOR;

        g.setColor(new Color(10, 12, 24, told ? 190 : 130));
        g.fillRect(0, 0, W, H);
        hits.add(new Rectangle(0, 0, W, H), game::advanceScene); // cliquer n'importe où fait avancer

        panel(g, Mat.CLOTH, CX - 230, 14, 460, 54);
        title(g, 34, GOLD, sc.title(), CX, 51);

        if (told) {
            icon(g, DAWN, CX - 57, 214, 6);
            List<String> lines = wrap(g, MED, 27, l.text(), 780);
            typed(g, lines, game.getSceneLetters(), 27, IVORY, CX, 352, 38, true);
        } else {
            boolean foe = l.who().foe;
            int x = 110, y = 466, w = W - 220, h = 172, size = 200;
            int px = foe ? x + w - size - 18 : x + 18, tx = foe ? x + 30 : x + size + 46;
            drop(g, x, y, w, h, 7);
            panel(g, Mat.PARCHMENT, x, y, w, h);
            drop(g, px, y - 46, size, size, 5);
            medallion(g, l.who(), px, y - 46, size, foe);
            text(g, BOLD, 28, foe ? RED_INK : INK, l.who().label, tx, y + 40);
            text(g, TEXT, 18, INK_2, l.who().role, tx + 12 + width(g, BOLD, 28, l.who().label), y + 40);
            typed(g, wrap(g, MED, 23, l.text(), w - size - 80), game.getSceneLetters(), 23, INK, tx, y + 76, 29, false);
        }

        for (int d = 0; d < n; d++) {
            g.setColor(OUTLINE);
            g.fillRect(CX - n * 9 + d * 18, 76, 14, 14);
            g.setColor(d < i ? GOLD_D : d == i ? GOLD : new Color(0x3C465E));
            g.fillRect(CX - n * 9 + d * 18 + 2, 78, 10, 10);
        }
        if (i < n - 1) hits.button(g, Mat.STONE, 110, 662, 190, 50, "Passer", 20, "Échap", game::endScene);
        hits.button(g, Mat.GOLD, W - 300, 662, 190, 50, i < n - 1 ? "Suite" : "Continuer", 21, "Espace", game::advanceScene);
    }

    /** Texte révélé lettre à lettre ; la mise en page est celle du texte entier, rien ne bouge en cours de route. */
    private static void typed(Graphics2D g, List<String> lines, int letters, float size, Color c, int x, int y, int step, boolean center) {
        for (int i = 0; i < lines.size() && letters > 0; i++) {
            String s = lines.get(i);
            int left = center ? x - width(g, MED, size, s) / 2 : x;
            text(g, MED, size, c, s.substring(0, Math.min(letters, s.length())), left, y + i * step);
            letters -= s.length() + 1;
        }
    }

    // ── Réplique en pleine bataille ────────────────────────────────────────
    void drawBanter(Graphics2D g) {
        Story.Line l = game.getBanter();
        GameState st = game.getState();
        if (l == null || st != GameState.PLAYING && st != GameState.WAVE_COMPLETE) return;
        List<String> lines = wrap(g, MED, 18, l.text(), 440);
        int mapW = Game.TILE_SIZE * Game.MAP_COLS, w = 540, h = 74, x = (mapW - w) / 2, y = game.getActiveBoss() != null ? 54 : 6;
        panel(g, Mat.INSET, x, y, w, h);
        medallion(g, l.who(), x + 6, y + 6, h - 12);
        text(g, BOLD, 17, l.who().foe ? PINK : GOLD, l.who().label, x + 80, y + 22);
        for (int i = 0; i < lines.size(); i++) text(g, MED, 18, IVORY, lines.get(i), x + 80, y + 42 + i * 20);
    }

    // ── Chroniques ─────────────────────────────────────────────────────────
    /** Ouvre directement l'article d'un ennemi (depuis le bestiaire). */
    void openFoe(int index) {
        tab = Chronicles.TABS.indexOf(Chronicles.FOES);
        picked[tab] = index;
        game.goToChronicles();
    }

    private boolean won(int level)     { return level == 0 || game.getLevelStars(level) > 0; }
    private boolean known(Chronicles.Entry e) { return game.isLevelUnlocked(e.open()); }

    void drawChronicles(Graphics2D g) {
        for (int i = 0; i < Chronicles.TABS.size(); i++) {
            int t = i;
            hits.button(g, i == tab ? Mat.GOLD : Mat.STONE, 270 + i * 157, 100, 149, 42, Chronicles.TABS.get(i).name(), 19, null, () -> tab = t);
        }
        List<Chronicles.Entry> entries = Chronicles.TABS.get(tab).entries();
        if (!known(entries.get(picked[tab]))) picked[tab] = 0;
        boolean tight = entries.size() > 8; // longue liste : le nom seul
        int step = tight ? 504 / entries.size() : 64, h = tight ? step - 3 : 56;
        for (int i = 0; i < entries.size(); i++) {
            Chronicles.Entry e = entries.get(i);
            int k = i, x = 60, y = 160 + i * step, w = 270;
            boolean known = known(e), sel = i == picked[tab];
            panel(g, sel ? Mat.CLOTH : known ? Mat.CARD : Mat.CARD_LOCKED, x, y, w, h);
            Rectangle r = new Rectangle(x, y, w, h);
            if (known && !sel && hits.hover(r)) {
                g.setColor(new Color(255, 206, 110, 70));
                g.fillRect(x + 4, y + 4, w - 8, h - 8);
            }
            if (known) {
                text(g, BOLD, tight ? 18 : 20, sel ? GOLD : INK, e.name(), x + 16, y + (tight ? h / 2 + 6 : 25));
                if (!tight) text(g, TEXT, 16, sel ? IVORY : INK_2, e.subtitle(), x + 16, y + 44);
                hits.add(r, () -> picked[tab] = k);
            } else {
                icon(g, LOCK, x + 16, y + 16, 3);
                text(g, MED, 17, new Color(0x2B271F), "Atteignez le chapitre " + e.open(), x + 52, y + 34);
            }
        }
        drawEntry(g, entries.get(picked[tab]));
    }

    private void drawEntry(Graphics2D g, Chronicles.Entry e) {
        int x = 350, y = 160, w = 750, h = 504, pw = w - 60;
        drop(g, x, y, w, h, 5);
        panel(g, Mat.CARD, x, y, w, h);
        boolean foe = e.art().startsWith("foe:");
        String a = e.art().substring(4);
        if (e.art().startsWith("who:")) medallion(g, Speaker.valueOf(a), x + 20, y + 20, 150);
        else {
            panel(g, foe ? Mat.CLOTH_RED : Mat.CLOTH, x + 20, y + 20, 150, 150);
            stand(g, foe ? enemy(a, 0, (int) (System.nanoTime() / 140_000_000L % 8), 126, 126)
                         : cached("entry:" + a, 130, 130, q -> stand(q, sharp(art(a), 130, 130), 65, 130)), x + 95, y + 160);
        }
        text(g, TITLE, 42, INK, e.name(), x + 194, y + 84);
        text(g, MED, 20, INK_2, e.subtitle(), x + 196, y + 116);

        int ty = y + 206;
        for (Chronicles.Page p : e.pages()) {
            if (won(p.after())) {
                for (String s : wrap(g, TEXT, 20, p.text(), pw)) { text(g, TEXT, 20, INK, s, x + 30, ty); ty += 25; }
                ty += 13;
            } else {
                panel(g, Mat.PARCHMENT_DIM, x + 26, ty - 20, w - 52, 42);
                icon(g, LOCK, x + 40, ty - 12, 2);
                text(g, MED, 18, INK, "Page arrachée. Remportez le chapitre " + p.after() + " pour la retrouver.", x + 66, ty + 7);
                ty += 58;
            }
        }
        if (Chronicles.TABS.get(tab) == Chronicles.TALE) drawReplay(g, picked[tab], x + 26, y + h - 70);
    }

    private void drawReplay(Graphics2D g, int chapter, int x, int y) {
        if (chapter == 0) {
            hits.button(g, Mat.GOLD, x, y, 300, 48, "Revoir le prologue", 20, null, () -> game.playScene(Story.PROLOGUE, GameState.CHRONICLES));
            return;
        }
        hits.button(g, Mat.GOLD, x, y, 300, 48, "Revoir l'ouverture", 20, null, () -> game.playScene(Story.intro(chapter), GameState.CHRONICLES));
        if (won(chapter))
            hits.button(g, Mat.GOLD, x + 312, y, 300, 48, chapter == Game.MAX_LEVELS ? "Revoir l'épilogue" : "Revoir la conclusion", 20, null,
                        () -> game.playScene(Story.outro(chapter), GameState.CHRONICLES));
    }
}
