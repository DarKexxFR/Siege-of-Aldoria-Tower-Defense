package com.siegeofaldoria.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.Map;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.map.WaveManager;

/**
 * Sidebar panel showing purchasable towers, the next wave preview and key hints.
 */
public class TowerShop implements MouseListener {

    private static final int ITEM_H  = 62;
    private static final int ITEM_GAP = 4;
    private static final int TOP     = 42;
    private static final int PADDING = 10;

    private final Game         game;
    private final InputHandler input;
    private final int          sidebarX;

    private static final ShopItem[] ITEMS = {
        new ShopItem("archer",  "Archer",   60,  "Rapide · Cible unique",
                     "Vise aussi les volants.",
                     new Color(130, 100, 50),  new Color(200, 170, 80)),
        new ShopItem("druide",  "Druide",   90,  "Lianes · Ralentit AoE",
                     "Les lianes ratent les volants.",
                     new Color(70, 250, 130),  new Color(90, 230, 20)),
        new ShopItem("mage",    "Mage",    100,  "Magie · Ralentit",
                     "Ideal contre les blindes.",
                     new Color(70, 50, 130),   new Color(140, 100, 220)),
        new ShopItem("cannon",  "Canon",   130,  "AoE · Lent, puissant",
                     "Devaste les groupes.",
                     new Color(80, 80, 80),    new Color(50, 50, 50)),
        new ShopItem("caserne", "Caserne", 110,  "Soldats · Bloque",
                     "Inutile contre les volants.",
                     new Color(110, 80, 40),   new Color(180, 140, 70)),
    };

    public TowerShop(Game game, InputHandler input) {
        this.game     = game;
        this.input    = input;
        this.sidebarX = Game.TILE_SIZE * Game.MAP_COLS;
    }

    private static int itemY(int i) { return TOP + i * (ITEM_H + ITEM_GAP); }

    // ── Draw ───────────────────────────────────────────────────────────────
    public void draw(Graphics2D g2) {
        int x = sidebarX;
        int w = Game.SIDEBAR_W;
        int h = Game.SCREEN_H;

        // Background
        g2.setColor(new Color(30, 25, 20));
        g2.fillRect(x, 0, w, h);
        g2.setColor(new Color(80, 60, 40));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(x, 0, x, h);

        if (!game.isInSession()) { drawBestiary(g2, x, w); return; }

        // Title
        g2.setColor(new Color(230, 190, 100));
        g2.setFont(new Font("Serif", Font.BOLD, 16));
        g2.drawString("Tours", x + PADDING, 26);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.setColor(new Color(255, 215, 0));
        String gold = "Or : " + game.getGold();
        g2.drawString(gold, x + w - PADDING - g2.getFontMetrics().stringWidth(gold), 26);
        g2.setColor(new Color(80, 60, 40));
        g2.drawLine(x + PADDING, 34, x + w - PADDING, 34);

        int hovered = hoveredItem();
        for (int i = 0; i < ITEMS.length; i++) drawItem(g2, ITEMS[i], i, x, itemY(i), i == hovered);

        int y = itemY(ITEMS.length) + 6;
        y = drawWavePreview(g2, x, y);
        drawHints(g2, x, Math.max(y + 8, h - 112));
    }

    private void drawItem(Graphics2D g2, ShopItem item, int index, int x, int y, boolean hovered) {
        int w  = Game.SIDEBAR_W - PADDING * 2;
        boolean isSelected = item.id.equals(input.getSelectedTowerType());
        boolean canAfford  = game.getGold() >= item.cost;

        Color bg = isSelected ? new Color(80, 65, 30)
                 : hovered    ? new Color(58, 48, 34)
                 : canAfford  ? new Color(45, 38, 28)
                              : new Color(35, 30, 25);
        g2.setColor(bg);
        g2.fillRoundRect(x + PADDING, y, w, ITEM_H, 8, 8);

        if (isSelected || hovered) {
            g2.setColor(isSelected ? new Color(220, 180, 60) : new Color(120, 95, 55));
            g2.setStroke(new BasicStroke(isSelected ? 2f : 1f));
            g2.drawRoundRect(x + PADDING, y, w, ITEM_H, 8, 8);
        }

        // Tower icon (sprite du niveau 1 s'il existe, sinon pastille de couleur)
        java.awt.image.BufferedImage icon =
            com.siegeofaldoria.entities.Tower.spriteFor("/assets/towers/" + item.id + ".png", 1);
        if (icon != null) {
            int ih = 50, iw = ih * icon.getWidth() / icon.getHeight();
            Object prev = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(icon, x + PADDING + 21 - iw / 2, y + 2, iw, ih, null);
            if (prev != null) g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, prev);
        } else {
            g2.setColor(item.baseColor);
            g2.fillRoundRect(x + PADDING + 6, y + 8, 30, 30, 6, 6);
            g2.setColor(item.topColor);
            g2.fillOval(x + PADDING + 11, y + 13, 20, 20);
        }

        // Hotkey badge
        g2.setColor(new Color(20, 16, 12));
        g2.fillRoundRect(x + PADDING + 4, y + ITEM_H - 18, 16, 14, 4, 4);
        g2.setColor(new Color(200, 180, 130));
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.drawString(String.valueOf(index + 1), x + PADDING + 9, y + ITEM_H - 7);

        // Name + cost
        g2.setColor(canAfford ? new Color(230, 210, 160) : new Color(120, 100, 80));
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.drawString(item.name, x + PADDING + 42, y + 17);
        g2.setColor(canAfford ? new Color(255, 215, 0) : new Color(160, 80, 80));
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        String cost = item.cost + " or";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(cost, x + PADDING + w - fm.stringWidth(cost) - 6, y + 17);

        // Description
        g2.setColor(new Color(160, 140, 110));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2.drawString(item.description, x + PADDING + 42, y + 33);
        g2.setColor(new Color(125, 110, 85));
        g2.setFont(new Font("SansSerif", Font.ITALIC, 9));
        g2.drawString(item.tip, x + PADDING + 42, y + 48);
    }

    private static final String[][] BESTIARY = {
        {"Slime",      "Rapide, fragile. 1 vie."},
        {"Gobelin",    "Tres rapide. 1 vie."},
        {"Orc",        "Resistant, armure 10%. 1 vie."},
        {"Troll",      "Armure 20%, se regenere. 2 vies."},
        {"Dragon",     "VOLANT : ignore les soldats. 3 vies."},
        {"Ignaros",    "Boss volant, accesses de rage."},
        {"Mal'Karath", "Boss final : invoque, se protege."},
    };
    private static final Color[] BESTIARY_COLORS = {
        new Color(50, 125, 230), new Color(120, 200, 70), new Color(60, 160, 60), new Color(130, 100, 60),
        new Color(200, 50, 30), new Color(150, 20, 40), new Color(110, 40, 150),
    };

    private void drawBestiary(Graphics2D g2, int x, int w) {
        g2.setColor(new Color(230, 190, 100));
        g2.setFont(new Font("Serif", Font.BOLD, 16));
        g2.drawString("Bestiaire", x + PADDING, 26);
        g2.setColor(new Color(80, 60, 40));
        g2.drawLine(x + PADDING, 34, x + w - PADDING, 34);
        int y = 56;
        for (int i = 0; i < BESTIARY.length; i++) {
            g2.setColor(BESTIARY_COLORS[i]);
            g2.fillOval(x + PADDING, y - 11, 14, 14);
            g2.setColor(new Color(225, 205, 160));
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.drawString(BESTIARY[i][0], x + PADDING + 22, y);
            g2.setColor(new Color(160, 140, 110));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            g2.drawString(BESTIARY[i][1], x + PADDING + 4, y + 15);
            y += 40;
        }
        y += 6;
        g2.setColor(new Color(80, 60, 40));
        g2.drawLine(x + PADDING, y - 14, x + w - PADDING, y - 14);
        g2.setColor(new Color(230, 190, 100));
        g2.setFont(new Font("Serif", Font.BOLD, 14));
        g2.drawString("Campagne", x + PADDING, y + 4);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.setColor(new Color(200, 180, 130));
        g2.drawString("Chapitres : " + game.getUnlockedLevels() + " / " + Game.MAX_LEVELS, x + PADDING, y + 24);
        g2.setColor(new Color(255, 215, 0));
        g2.drawString("Etoiles : " + game.getTotalStars() + " / " + Game.MAX_LEVELS * 3, x + PADDING, y + 40);
        g2.setColor(new Color(140, 120, 90));
        g2.setFont(new Font("SansSerif", Font.ITALIC, 10));
        String[] tips = {
            "2-3 etoiles = or bonus au",
            "chapitre suivant.",
            "Progression sauvegardee",
            "automatiquement.",
        };
        int ty = y + 64;
        for (String t : tips) { g2.drawString(t, x + PADDING, ty); ty += 13; }
    }

    private int drawWavePreview(Graphics2D g2, int x, int y) {
        WaveManager wm = game.getWaveManager();
        if (!game.canBuild() || !wm.hasMoreWaves()) return y;

        int next = wm.getCurrentWave() + 1;
        Map<String, Integer> preview = wm.previewWave(next);
        int w = Game.SIDEBAR_W - PADDING * 2;
        int boxH = 26 + preview.size() * 15 + (game.canCallEarly() ? 16 : 0);

        g2.setColor(new Color(22, 18, 14));
        g2.fillRoundRect(x + PADDING, y, w, boxH, 8, 8);
        g2.setColor(new Color(70, 55, 35));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(x + PADDING, y, w, boxH, 8, 8);

        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.setColor(new Color(100, 200, 255));
        g2.drawString("Prochaine vague : " + next, x + PADDING + 8, y + 16);

        int ly = y + 31;
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (Map.Entry<String, Integer> e : preview.entrySet()) {
            boolean bossLine = e.getKey().equals("ignaros") || e.getKey().equals("malkarath");
            g2.setColor(bossLine ? new Color(255, 90, 90) : new Color(190, 175, 140));
            String label = WaveManager.DISPLAY_NAMES.getOrDefault(e.getKey(), e.getKey());
            g2.drawString(label, x + PADDING + 12, ly);
            String n = "x" + e.getValue();
            g2.drawString(n, x + PADDING + w - g2.getFontMetrics().stringWidth(n) - 10, ly);
            ly += 15;
        }
        if (game.canCallEarly()) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2.setColor(new Color(255, 200, 60));
            g2.drawString("[N] Appeler en avance (bonus)", x + PADDING + 8, ly);
        }
        return y + boxH;
    }

    private void drawHints(Graphics2D g2, int x, int y) {
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        String[] lines = {
            "[1]-[5] choisir  [Maj+clic] en serie",
            "[Clic droit]/[ESC] annuler",
            "[U] ameliorer  [S] vendre",
            "[A] capacite  [T] ciblage",
            "[X] vitesse  [N] vague anticipee",
            "[ESPACE] pause  [P] parametres",
            "[Q] quitter (en pause)",
        };
        // Encadré sombre ; touches en doré, descriptions en clair
        int bw = Game.SIDEBAR_W - PADDING * 2;
        g2.setColor(new Color(10, 10, 14, 235));
        g2.fillRoundRect(x + PADDING, y - 13, bw, lines.length * 14 + 8, 8, 8);
        g2.setColor(new Color(90, 70, 45));
        g2.drawRoundRect(x + PADDING, y - 13, bw, lines.length * 14 + 8, 8, 8);
        FontMetrics fm = g2.getFontMetrics();
        for (String l : lines) {
            int cx = x + PADDING + 7;
            for (String part : l.split("(?=\\[)|(?<=\\])")) {
                g2.setColor(part.startsWith("[") ? new Color(255, 205, 90) : new Color(0xB8, 0xB8, 0xC0));
                g2.drawString(part, cx, y);
                cx += fm.stringWidth(part);
            }
            y += 14;
        }
    }

    private int hoveredItem() {
        int mx = input.getMouseX(), my = input.getMouseY();
        if (mx < sidebarX + PADDING || mx > sidebarX + Game.SIDEBAR_W - PADDING) return -1;
        for (int i = 0; i < ITEMS.length; i++)
            if (my >= itemY(i) && my <= itemY(i) + ITEM_H) return i;
        return -1;
    }

    // ── Mouse (shop clicks) ────────────────────────────────────────────────
    @Override
    public void mousePressed(MouseEvent e) {
        synchronized (game.lock) {
            if (e.getX() < sidebarX || !game.canBuild()) return;
            int idx = hoveredItemAt(e.getX(), e.getY());
            if (idx < 0) return;
            String id = ITEMS[idx].id;
            input.setSelectedTowerType(id.equals(input.getSelectedTowerType()) ? null : id);
        }
    }

    private int hoveredItemAt(int mx, int my) {
        if (mx < sidebarX + PADDING || mx > sidebarX + Game.SIDEBAR_W - PADDING) return -1;
        for (int i = 0; i < ITEMS.length; i++)
            if (my >= itemY(i) && my <= itemY(i) + ITEM_H) return i;
        return -1;
    }

    @Override public void mouseClicked(MouseEvent e)  {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e)  {}
    @Override public void mouseExited(MouseEvent e)   {}

    // ── Inner record ──────────────────────────────────────────────────────
    private record ShopItem(String id, String name, int cost, String description, String tip,
                            Color baseColor, Color topColor) {}
}
