package com.siegeofaldoria.ui;

import static com.siegeofaldoria.ui.Theme.*;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.TexturePaint;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.atomic.AtomicReferenceArray;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.GameState;
import com.siegeofaldoria.map.GameMap;
import com.siegeofaldoria.ui.Theme.Mat;
import com.siegeofaldoria.util.AudioManager;
import com.siegeofaldoria.util.SpriteManager;

/** Écrans plein cadre : menu, campagne, bestiaire, paramètres, victoire et défaite. */
public class Screens {

    private static final int W = Game.SCREEN_W, H = Game.SCREEN_H, CX = W / 2;

    // Campagne : centre des vignettes, dans l'ordre des chapitres
    private static final int[][] CARDS = {{160, 572}, {420, 524}, {690, 572}, {968, 500}, {800, 240}, {474, 236}};
    private static final int CARD_W = 196, CARD_H = 181, THUMB_H = 131;

    private final Game game;
    private final Hits hits;
    private final StoryView story;

    public Screens(Game game, Hits hits) {
        this.game = game;
        this.hits = hits;
        this.story = new StoryView(game, hits);
        // Dessiner les six cartes prend quelques secondes : on le fait à part pendant le menu
        Thread t = new Thread(() -> { for (int i = 0; i < thumbs.length(); i++) thumbs.set(i, renderThumb(i + 1)); }, "CampaignThumbs");
        t.setDaemon(true);
        t.start();
    }

    public void draw(Graphics2D g) {
        switch (game.getState()) {
            case MENU         -> drawMenu(g);
            case CAMPAIGN_MAP -> drawCampaign(g);
            case BESTIARY     -> drawBestiary(g);
            case CHRONICLES   -> {
                g.drawImage(cached("page", W, H, Screens::paintPage), 0, 0, null);
                pageHeader(g, "Chroniques");
                story.drawChronicles(g);
            }
            case STORY        -> {
                if (!game.isInSession()) drawMenuScene(g);
                story.drawScene(g);
            }
            case SETTINGS     -> drawSettings(g);
            case VICTORY      -> drawVictory(g);
            case GAME_OVER    -> drawDefeat(g);
            default           -> story.drawBanter(g);
        }
    }

    private static double seconds() { return System.nanoTime() / 1e9; }

    /** Assombrit l'écran et coupe tout ce qui est cliquable dessous. */
    private void veil(Graphics2D g, int alpha) {
        g.setColor(new Color(10, 12, 24, alpha));
        g.fillRect(0, 0, W, H);
        hits.add(new Rectangle(0, 0, W, H), null);
    }

    // ── Menu ───────────────────────────────────────────────────────────────
    private void drawMenu(Graphics2D g) {
        drawMenuScene(g);
        title(g, 118, GOLD, "Siege of Aldoria", CX, 128);

        boolean started = game.getUnlockedLevels() > 1 || game.getLevelStars(1) > 0;
        boolean finished = game.getLevelStars(Game.MAX_LEVELS) > 0;
        int x = 430, y = 188, ch = game.getUnlockedLevels();
        hits.button(g, Mat.GOLD, x, y, 300, 62, game::openCampaign);
        textC(g, BOLD, 25, INK, started ? "Continuer la campagne" : "Commencer la campagne", CX, y + 31);
        textC(g, TEXT, 16, ON_GOLD, finished ? "Campagne terminée, " + game.getTotalStars() + " étoiles sur " + Game.MAX_LEVELS * 3
                                             : "Chapitre " + ch + ", " + Lore.NAMES[ch - 1], CX, y + 51);
        hits.button(g, Mat.STONE, x,       y + 70, 147, 44, "Chroniques", 19, null, game::goToChronicles);
        hits.button(g, Mat.STONE, x + 153, y + 70, 147, 44, "Bestiaire",  19, null, game::goToBestiary);
        hits.button(g, Mat.STONE, x,       y + 120, 147, 44, "Paramètres", 19, null, game::goToSettings);
        hits.button(g, Mat.STONE, x + 153, y + 120, 147, 44, AudioManager.isEnabled() ? "Musique : oui" : "Musique : non", 19, null, game::toggleMusic);
        hits.button(g, Mat.STONE, x,       y + 170, 147, 44, "Tutoriel", 19, null, game::startTutorial);
        hits.button(g, Mat.STONE, x + 153, y + 170, 147, 44, "Quitter", 19, null, () -> System.exit(0));
    }

    private void drawMenuScene(Graphics2D g) {
        g.drawImage(cached("menu:back", W, H, Screens::paintMenuBack), 0, 0, null);
        double t = seconds();
        int flap = (int) (t / 0.28) % 2 + 1;
        g.drawImage(cached("menu:dragon" + flap, 264, 231, q -> q.drawImage(tone(zoom(art("ignaros_fly" + flap), 3), .95, .85, .9), 0, 0, null)),
                    150, 262 + (int) Math.round(Math.sin(t * 1.6) * 4) * 2, null);
        g.drawImage(cached("menu:horde", 540, 280, Screens::paintHorde), 0, H - 280, null);
    }

    private static void paintMenuBack(Graphics2D g) {
        int k = 4, sw = W / k, sh = H / k;
        BufferedImage sky = new BufferedImage(sw, sh, BufferedImage.TYPE_INT_RGB);
        int[][] ramp = {{0, 14, 20, 46}, {46, 40, 38, 88}, {86, 112, 52, 92}, {114, 196, 86, 72}, {134, 244, 164, 84}, {140, 255, 206, 120}};
        for (int y = 0; y < sh; y++) for (int x = 0; x < sw; x++) {
            double yy = Math.round((y + 5 * noise(x / 26.0, y / 5.0, 4) + ((x + y) % 2 == 0 ? 1.2 : -1.2)) / 4) * 4;
            int i = 0;
            while (i < 4 && yy > ramp[i + 1][0]) i++;
            int[] a = ramp[i], b = ramp[i + 1];
            double t = Math.max(0, Math.min(1, (yy - a[0]) / (b[0] - a[0])));
            sky.setRGB(x, y, rgb(a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, a[3] + (b[3] - a[3]) * t));
        }
        for (int i = 0; i < 70; i++) {
            int x = (int) ((hash(i, 1, 2) + 1) / 2 * (sw - 1)), y = (int) ((hash(i, 2, 2) + 1) / 2 * 50);
            if (!(x > 54 && x < 236 && y > 6 && y < 42)) sky.setRGB(x, y, i % 3 == 0 ? 0xC9CCE8 : 0x6F74A6);
        }
        // Montagnes, avec le Mont du Dragon à gauche
        for (int x = 0; x < sw; x++) {
            double vol = Math.max(0, 1 - Math.abs(x - 52) / 58.0);
            double top = 112 + 9 * noise(x / 16.0, 1, 7) + 4 * noise(x / 5.0, 2, 7) - 62 * Math.pow(vol, 1.25) - 3 * noise(x / 3.0, 9, 7) * vol;
            if (Math.abs(x - 52) < 7) top = Math.max(top, 57 + Math.abs(x - 52) * 0.2);
            for (int y = Math.max(0, (int) top); y < sh; y++) {
                int c = y - top < 2 ? 0x5B3154 : 0x3A2447;
                double lava = 52 + 3 * Math.sin(y / 6.0) + (y - 57) * 0.10;
                if (vol > 0 && Math.abs(x - lava) < (y < 70 ? 1.1 : 0.7) && y > 58 && y < 116) c = y < 72 ? 0xFFB347 : y < 92 ? 0xD8532C : 0x8C3440;
                sky.setRGB(x, y, c);
            }
            for (int y = (int) (134 + 5 * noise(x / 22.0, 4, 9) + 2 * noise(x / 6.0, 5, 9)); y < sh; y++) sky.setRGB(x, y, 0x241B33);
        }
        g.drawImage(zoom(sky, k), 0, 0, null);
        g.setPaint(new RadialGradientPaint(208, 228, 110, new float[]{0, 1}, new Color[]{new Color(255, 140, 60, 120), new Color(255, 140, 60, 0)}));
        g.fillRect(60, 90, 320, 260);

        // Sol : la vraie herbe des cartes, assombrie
        Path2D ground = new Path2D.Double();
        ground.moveTo(0, H);
        for (int x = 0; x <= W; x += 4) ground.lineTo(x, Math.round((584 + 8 * noise(x / 120.0, 3, 5) + 3 * noise(x / 18.0, 8, 5)) / 4) * 4);
        ground.lineTo(W, H);
        ground.closePath();
        BufferedImage grass = SpriteManager.load("/assets/tiles/forest_ground.png");
        if (grass != null) g.setPaint(new TexturePaint(tone(grass, .62, .55, .62), new Rectangle(0, 572, grass.getWidth(), grass.getHeight())));
        else               g.setColor(new Color(0x3C4430));
        g.fill(ground);
        g.setPaint(new GradientPaint(0, 580, new Color(20, 14, 34, 0), 0, H, new Color(14, 12, 26, 225)));
        g.fill(ground);

        shadow(g, 930, 640, 430, 26);
        stand(g, art("mage_tower"), 716, 612);
        stand(g, art("castle"), 930, 646);
        stand(g, art("cannon_tower"), 744, 668);
        stand(g, art("barracks"), 1078, 684);
    }

    private static void paintHorde(Graphics2D g) {
        g.translate(0, 280 - H);
        BufferedImage troll = tone(zoom(art("troll_walk"), 2), .80, .74, .80);
        for (int[] p : new int[][]{{70, 640}, {198, 626}, {318, 650}}) { shadow(g, p[0], p[1] - 2, 110, 20); stand(g, troll, p[0], p[1]); }
        int[][] foes = {{36, 694}, {124, 700}, {214, 690}, {300, 706}, {386, 690}};
        for (int i = 0; i < foes.length; i++) {
            shadow(g, foes[i][0], foes[i][1] - 2, 60, 14);
            // Taille native, pixels doublés
            stand(g, tone(zoom(enemy(i % 2 == 0 ? "goblin" : "orc", 3, i * 3 % 8, 64, 64), 2), .9, .85, .92), foes[i][0], foes[i][1]);
        }
        shadow(g, 448, 636, 90, 18);
        stand(g, zoom(art("malkarath"), 2), 448, 640);
    }

    // ── Page de parchemin commune ──────────────────────────────────────────
    private static void paintPage(Graphics2D g) {
        g.drawImage(stone(W, H, 21, 0.5), 0, 0, null);
        drop(g, 28, 34, W - 56, H - 56, 6);
        panel(g, Mat.PARCHMENT, 28, 34, W - 56, H - 56);
    }

    private void pageHeader(Graphics2D g, String title) {
        drop(g, 370, 12, 420, 66, 5);
        panel(g, Mat.CLOTH, 370, 12, 420, 66);
        title(g, 42, GOLD, title, CX, 57);
        hits.button(g, Mat.STONE, 48, 54, 150, 42, "Menu", 18, "Échap", () -> game.setState(GameState.MENU));
        panel(g, Mat.INSET, W - 168, 54, 120, 42);
        icon(g, STAR, W - 156, 65, 2);
        textR(g, BOLD, 20, IVORY, game.getTotalStars() + " / " + Game.MAX_LEVELS * 3, W - 62, 82);
    }

    // ── Campagne ───────────────────────────────────────────────────────────
    private final AtomicReferenceArray<BufferedImage> thumbs = new AtomicReferenceArray<>(Game.MAX_LEVELS);

    /** Miniature de la vraie carte du chapitre. */
    private static BufferedImage renderThumb(int level) {
        BufferedImage full = new BufferedImage(Game.TILE_SIZE * Game.MAP_COLS, Game.TILE_SIZE * Game.MAP_ROWS, BufferedImage.TYPE_INT_ARGB);
        Graphics2D q = full.createGraphics();
        hints(q);
        GameMap map = new GameMap(level);
        map.setShowGateLabels(false);
        map.draw(q);
        q.dispose();
        return fit(full, CARD_W - 12, THUMB_H);
    }

    private void drawCampaign(Graphics2D g) {
        g.drawImage(cached("campaign", W, H, q -> {
            paintPage(q);
            stand(q, art("portal_forest"), 110, 470);
            stand(q, fit(art("portal_desert"), 92, 92), 690, 470);
            stand(q, fit(art("castle"), 120, 110), 990, 300);
            stand(q, fit(art("portal_volcano"), 104, 104), 296, 312);
            q.drawImage(zoom(art("ignaros_fly1"), 2), 108, 150, null);
        }), 0, 0, null);

        for (int i = 0; i < CARDS.length - 1; i++) {
            g.setColor(game.isLevelUnlocked(i + 2) ? new Color(0x9A2F22) : new Color(0xB79C6B));
            int x1 = CARDS[i][0], y1 = CARDS[i][1], dx = CARDS[i + 1][0] - x1, dy = CARDS[i + 1][1] - y1;
            double len = Math.hypot(dx, dy);
            for (double s = 0; s < len; s += 18) {
                double t = s / len;
                g.fillRect((int) ((x1 + dx * t) / 2) * 2 - 5, (int) ((y1 + dy * t + Math.sin(t * Math.PI) * 14) / 2) * 2 - 3, 10, 6);
            }
        }
        for (int i = 0; i < CARDS.length; i++) drawChapterCard(g, i);
        pageHeader(g, "Carte de campagne");
    }

    private void drawChapterCard(Graphics2D g, int i) {
        int level = i + 1, stars = game.getLevelStars(level), cx = CARDS[i][0];
        int x = cx - CARD_W / 2, y = CARDS[i][1] - 80;
        boolean open = game.isLevelUnlocked(level), next = open && stars == 0;
        Rectangle r = new Rectangle(x, y, CARD_W, CARD_H);
        boolean hover = open && hits.hover(r);

        drop(g, x, y, CARD_W, CARD_H, 6);
        if (next || hover) {
            panel(g, Mat.FRAME, x - 8, y - 8, CARD_W + 16, CARD_H + 16);
        }
        panel(g, open ? Mat.CARD : Mat.CARD_LOCKED, x, y, CARD_W, CARD_H);
        BufferedImage map = thumbs.get(i);
        if (map == null) { // pas encore dessinée
            g.setColor(open ? new Color(0xD9C79C) : new Color(0x55514A));
            g.fillRect(x + 6, y + 6, CARD_W - 12, 129);
        } else {
            BufferedImage shown = open ? map : cached("locked" + i, map.getWidth(), map.getHeight(), q -> q.drawImage(grey(map, .12, .62), 0, 0, null));
            g.drawImage(shown, cx - shown.getWidth() / 2, y + 6, null);
        }

        Color ink = open ? INK : new Color(0x2B271F);
        textC(g, BOLD, 19, ink, Lore.NAMES[i], cx, y + 155);
        String line = !open ? Lore.DIFFICULTY[i]
                    : next  ? Lore.DIFFICULTY[i] + ", " + game.startingGold(level) + " or au départ"
                            : Lore.DIFFICULTY[i] + ", record " + num(game.getBestScore(level));
        textC(g, TEXT, 15, open ? INK_2 : ink, line, cx, y + 172);

        if (!open) icon(g, LOCK, cx - 16, y + 52, 4);
        if (next || hover) {
            panel(g, Mat.GOLD, cx - 66, y + 50, 132, 42);
            textC(g, BOLD, 21, INK, stars > 0 ? "Rejouer" : "Jouer", cx, y + 77);
        }
        if (stars > 0) for (int s = 0; s < 3; s++) icon(g, s < stars ? STAR : STAR_0, cx - 45 + s * 32, y - 13, 3);
        panel(g, open ? Mat.TAG : Mat.TAG_LOCKED, x - 10, y - 10, 34, 34);
        textC(g, BOLD, 22, IVORY, String.valueOf(level), x + 7, y + 14);
        if (open) hits.add(r, () -> game.selectLevel(level));
    }

    // ── Bestiaire ──────────────────────────────────────────────────────────
    private void drawBestiary(Graphics2D g) {
        g.drawImage(cached("page", W, H, Screens::paintPage), 0, 0, null);
        pageHeader(g, "Bestiaire");
        textC(g, TEXT, 16, INK_2, "Le cœur indique les vies perdues si l'ennemi passe. Cliquez sur une carte pour lire son histoire.", CX, 695);
        int frame = (int) (seconds() / 0.14) % 8;
        for (int i = 0; i < Lore.FOES.length; i++) {
            int row = i / 5, w = row < 2 ? 196 : 250, h = 185, gap = 12;
            int x = 66 + (i % 5) * (w + gap), y = 102 + row * (h + 10);
            Lore.Foe f = Lore.FOES[i];
            Rectangle r = new Rectangle(x, y, w, h);
            drop(g, x, y, w, h, 4);
            panel(g, Mat.CARD, x, y, w, h);
            panel(g, f.lives() >= 10 ? Mat.CLOTH_RED : Mat.CLOTH, x + 7, y + 7, w - 14, 98);
            if (hits.hover(r)) {
                g.setColor(new Color(255, 206, 110, 70));
                g.fillRect(x + 4, y + 4, w - 8, h - 8);
            }
            BufferedImage s = enemy(f.type(), 0, frame, w - 30, 88);
            shadow(g, x + w / 2, y + 97, Math.min(80, s.getWidth()), 10);
            stand(g, s, x + w / 2, y + 100);
            text(g, BOLD, 17, IVORY, String.valueOf(f.lives()), x + 34, y + 27);
            icon(g, HEART, x + 15, y + 14, 2);
            textC(g, BOLD, 19, INK, f.name(), x + w / 2, y + 125);
            List<String> lines = wrap(g, TEXT, 15, f.text(), w - 20);
            for (int l = 0; l < lines.size(); l++) textC(g, TEXT, 15, INK_2, lines.get(l), x + w / 2, y + 143 + l * 16);
            int k = i;
            hits.add(r, () -> story.openFoe(k));
        }
    }

    // ── Paramètres ─────────────────────────────────────────────────────────
    private static final String[][] SHORTCUTS = {
        {"Choisir une tour", "1 à 5"}, {"En poser plusieurs", "Maj + clic"}, {"Annuler, fermer", "Clic droit"},
        {"Lancer, pause", "Espace"}, {"Appeler la vague", "N"}, {"Vitesse", "X"}, {"Musique", "M"}, {"Quitter le niveau", "Q"},
    };

    private void drawSettings(Graphics2D g) {
        if (!game.isInSession()) drawMenuScene(g);
        veil(g, 150);
        int w = 700, h = 420, x = (W - w) / 2, y = 150;
        drop(g, x, y, w, h, 8);
        panel(g, Mat.PARCHMENT, x, y, w, h);
        panel(g, Mat.CLOTH, x - 14, y - 30, w + 28, 66);
        title(g, 40, GOLD, "Paramètres", CX, y + 15);

        int bx = x + 30, bw = 300;
        boolean music = AudioManager.isEnabled();
        text(g, BOLD, 21, INK, "Son", bx, y + 76);
        hits.button(g, music ? Mat.GOLD : Mat.STONE, bx, y + 88, bw, 50, music ? "Musique : oui" : "Musique : non", 21, "M", game::toggleMusic);

        boolean confirm = game.isConfirmingReset();
        text(g, BOLD, 21, INK, "Progression", bx, y + 178);
        hits.button(g, confirm ? Mat.DANGER : Mat.STONE, bx, y + 190, bw, 50,
                    confirm ? "Confirmer : tout effacer" : "Effacer la progression", 19, null, game::requestResetProgress);
        List<String> note = wrap(g, TEXT, 16, confirm ? "Chapitres, étoiles et records seront perdus. Cliquez encore pour confirmer."
                                                      : "Vos étoiles et vos records sont enregistrés automatiquement.", bw);
        for (int i = 0; i < note.size(); i++) text(g, confirm ? MED : TEXT, 16, confirm ? RED_INK : INK_2, note.get(i), bx, y + 262 + i * 19);

        hits.button(g, Mat.GOLD, bx, y + h - 78, bw, 50, "Retour", 21, "Échap", game::backFromSettings);

        int rx = x + 370, rr = x + w - 30;
        g.setColor(new Color(0xCDB483));
        g.fillRect(x + 349, y + 58, 2, h - 86);
        text(g, BOLD, 21, INK, "Raccourcis", rx, y + 76);
        for (int i = 0; i < SHORTCUTS.length; i++) {
            int ly = y + 106 + i * 37;
            text(g, TEXT, 18, INK, SHORTCUTS[i][0], rx, ly);
            key(g, SHORTCUTS[i][1], rr, ly - 15, true);
        }
    }

    // ── Fin de partie ──────────────────────────────────────────────────────
    private void drawVictory(Graphics2D g) {
        int level = game.getCurrentLevel(), stars = game.getLevelStars(level);
        boolean last = level == Game.MAX_LEVELS;
        veil(g, 170);
        glow(g, new Color(255, 206, 110));
        banner(g, 400, 8, 360, 622, 44, false);
        rod(g, 390, 2, 380);
        icon(g, DAWN, CX - 57, 34, 6);
        title(g, 82, GOLD, "Victoire", CX, 202);
        textC(g, MED, 21, IVORY, last ? "La campagne est terminée" : Lore.NAMES[level - 1], CX, 236);
        icon(g, stars > 0 ? STAR : STAR_0, CX - 150, 268, 8);
        icon(g, stars > 1 ? STAR : STAR_0, CX - 36, 256, 8);
        icon(g, stars > 2 ? STAR : STAR_0, CX + 78, 268, 8);
        endStats(g, new String[][]{{String.valueOf(game.getLives()), game.getLives() > 1 ? "vies" : "vie"},
                                   {num(game.getScore()), "score"}, {String.valueOf(game.getKills()), "ennemis"}});

        int bonus = last ? 0 : Game.starBonus(stars);
        if (bonus > 0) {
            String s = "+" + bonus + " or au prochain chapitre";
            int tw = 32 + width(g, MED, 18, s);
            icon(g, COIN, CX - tw / 2, 448, 3);
            text(g, MED, 18, GOLD, s, CX - tw / 2 + 32, 466);
        } else if (!last) textC(g, MED, 17, GOLD, "8 vies sauvées donnent un bonus d'or", CX, 466);
        String record = game.getScore() >= game.getBestScore(level) ? "Nouveau record !" : "Record : " + num(game.getBestScore(level));
        textC(g, MED, 17, IVORY, record, CX, 492);
        paragraph(g, Lore.VICTORIES[level - 1], 522);

        stand(g, art("keep"), 274, 606);
        stand(g, art("mage_tower"), 872, 606);
        BufferedImage sheet = SpriteManager.load("/assets/units/soldier_walk.png");
        if (sheet != null) for (int i = 0; i < 3; i++) {
            int f = i;
            BufferedImage k = cached("knight" + i, 128, 128, q -> {
                BufferedImage s = zoom(crop(sheet.getSubimage(f * 128 % 512, 0, 64, 64)), 2);
                q.drawImage(s, (128 - s.getWidth()) / 2, 128 - s.getHeight(), null);
            });
            stand(g, k, 208 + i * 66, 630);
            stand(g, k, 806 + i * 66, 630);
        }

        if (last) {
            hits.button(g, Mat.GOLD,  352, 652, 306, 56, "Carte de campagne", 23, "Espace", game::goToCampaignMap);
            hits.button(g, Mat.STONE, 666, 652, 142, 56, "Rejouer", 20, "R", game::retryLevel);
        } else {
            hits.button(g, Mat.STONE, 226, 652, 144, 56, "Carte", 20, "Échap", game::goToCampaignMap);
            hits.button(g, Mat.GOLD,  378, 652, 404, 56, "Chapitre suivant", 23, "Espace", game::nextLevel);
            hits.button(g, Mat.STONE, 790, 652, 144, 56, "Rejouer", 20, "R", game::retryLevel);
        }
    }

    private void drawDefeat(Graphics2D g) {
        int level = game.getCurrentLevel();
        veil(g, 185);
        glow(g, new Color(200, 60, 40));
        banner(g, 400, 8, 360, 560, 44, true);
        rod(g, 390, 2, 380);
        BufferedImage dragon = cached("defeat:dragon", 264, 231, q -> q.drawImage(zoom(art("ignaros_fly1"), 3), 0, 0, null));
        g.drawImage(dragon, 100, 90, null);
        title(g, 82, new Color(0xFFD0A8), "Défaite", CX, 118);
        textC(g, MED, 21, IVORY, Lore.NAMES[level - 1], CX, 152);
        stand(g, cached("defeat:gate", 190, 176, q -> stand(q, grey(fit(art("castle"), 190, 176), .35, .55), 95, 176)), CX, 348);
        endStats(g, new String[][]{{game.getWaveManager().getCurrentWave() + " / " + game.getWaveManager().getTotalWaves(), "vague"},
                                   {num(game.getScore()), "score"}, {String.valueOf(game.getKills()), "ennemis"}});
        paragraph(g, Lore.DEFEATS[level - 1], 464);

        BufferedImage troll = cached("defeat:troll", 144, 142, q -> q.drawImage(zoom(art("troll_walk"), 2), 0, 0, null));
        BufferedImage back  = cached("defeat:troll2", 144, 142, q -> q.drawImage(zoom(art("troll_walk"), 2), 144, 0, -144, 142, null));
        stand(g, troll, 190, 600); stand(g, troll, 310, 628);
        stand(g, back, 970, 600);
        stand(g, cached("defeat:boss", 216, 246, q -> q.drawImage(zoom(art("malkarath"), 3), 0, 0, null)), 880, 628);

        hits.button(g, Mat.GOLD,  352, 640, 240, 56, "Rejouer", 23, "R", game::retryLevel);
        hits.button(g, Mat.STONE, 600, 640, 208, 56, "Carte", 20, "Espace", game::goToCampaignMap);
    }

    private static void glow(Graphics2D g, Color c) {
        g.drawImage(cached("glow" + c.getRGB(), 840, 660, q -> {
            q.setPaint(new RadialGradientPaint(420, 240, 420, new float[]{0, 1},
                       new Color[]{new Color(c.getRed(), c.getGreen(), c.getBlue(), 110), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
            q.fillRect(0, 0, 840, 660);
        }), CX - 420, 0, null);
    }

    private static void endStats(Graphics2D g, String[][] stats) {
        panel(g, Mat.INSET, 428, 366, 304, 68);
        for (int i = 0; i < 3; i++) {
            int cx = 428 + 304 * (2 * i + 1) / 6;
            textC(g, BOLD, 27, IVORY, stats[i][0], cx, 398);
            textC(g, TEXT, 16, MUTED, stats[i][1], cx, 419);
        }
    }

    private static void paragraph(Graphics2D g, String s, int y) {
        List<String> lines = wrap(g, TEXT, 17, s, 270);
        for (int i = 0; i < lines.size(); i++) textC(g, TEXT, 17, IVORY, lines.get(i), CX, y + i * 20);
    }
}
