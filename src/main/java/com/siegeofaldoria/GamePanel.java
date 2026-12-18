package com.siegeofaldoria;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import javax.swing.JPanel;

import com.siegeofaldoria.entities.AlliedUnit;
import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.entities.Projectile;
import com.siegeofaldoria.entities.Tower;
import com.siegeofaldoria.fx.Effects;
import com.siegeofaldoria.towers.Caserne;
import com.siegeofaldoria.ui.HUD;
import com.siegeofaldoria.ui.InputHandler;
import com.siegeofaldoria.ui.TowerShop;

/**
 * Swing panel — owns rendering and wires up all UI components.
 */
public class GamePanel extends JPanel {

    private static final int POPUP_W = 225;
    private static final int BTN_H   = 22;

    private final Game         game;
    private final InputHandler input;
    private final TowerShop    shop;
    private final HUD          hud;

    private BufferedImage buffer;
    private Graphics2D    bufferG;

    public GamePanel(Game game) {
        this.game  = game;
        this.input = new InputHandler(game);
        this.shop  = new TowerShop(game, input);
        this.hud   = new HUD(game);

        setPreferredSize(new Dimension(Game.SCREEN_W, Game.SCREEN_H));
        setBackground(Color.BLACK);
        setDoubleBuffered(false);

        addMouseListener(input);
        addMouseMotionListener(input);
        addKeyListener(input);
        addMouseListener(shop);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
    }

    // ── Rendering ──────────────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        ensureBuffer();
        synchronized (game.lock) { render(); }
        g.drawImage(buffer, 0, 0, null);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        requestFocusInWindow();
    }

    private void render() {
        bufferG.setColor(Color.BLACK);
        bufferG.fillRect(0, 0, Game.SCREEN_W, Game.SCREEN_H);

        bufferG.setRenderingHint(RenderingHints.KEY_ANTIALIASING,     RenderingHints.VALUE_ANTIALIAS_ON);
        bufferG.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        GameState st = game.getState();
        game.getGameMap().setShowGateLabels(st == GameState.PREP || st == GameState.WAVE_COMPLETE);
        game.getGameMap().draw(bufferG);
        drawTowers(bufferG);
        drawAlliedUnits(bufferG);
        drawEnemies(bufferG);
        drawProjectiles(bufferG);
        Effects.draw(bufferG);
        drawLifeFlash(bufferG);
        drawBossBar(bufferG);
        shop.draw(bufferG);
        hud.draw(bufferG);
        // Au-dessus des bandeaux / voiles du HUD : on peut gérer ses tours même en pause
        drawPlacementPreview(bufferG);
        drawTowerPopup(bufferG);
    }

    private void drawLifeFlash(Graphics2D g2) {
        double f = game.getLifeFlash();
        if (f <= 0) return;
        int a = (int) Math.min(120, f / 0.6 * 120);
        int w = Game.TILE_SIZE * Game.MAP_COLS, h = Game.TILE_SIZE * Game.MAP_ROWS;
        g2.setColor(new Color(200, 0, 0, a));
        g2.setStroke(new BasicStroke(10f));
        g2.drawRect(5, 5, w - 10, h - 10);
    }

    private void drawBossBar(Graphics2D g2) {
        Enemy boss = game.getActiveBoss();
        if (boss == null) return;
        int w = Game.TILE_SIZE * Game.MAP_COLS;
        int bw = 420, bh = 14, bx = (w - bw) / 2, by = 28;
        double ratio = Math.max(0, boss.getHp() / boss.getMaxHp());

        g2.setColor(new Color(0, 0, 0, 170));
        g2.fillRoundRect(bx - 10, by - 22, bw + 20, bh + 30, 10, 10);
        g2.setFont(new Font("Serif", Font.BOLD, 15));
        FontMetrics fm = g2.getFontMetrics();
        String name = boss.getName();
        g2.setColor(new Color(255, 120, 120));
        g2.drawString(name, (w - fm.stringWidth(name)) / 2, by - 6);
        g2.setColor(new Color(60, 0, 0));
        g2.fillRect(bx, by, bw, bh);
        g2.setColor(new Color(200, 30, 50));
        g2.fillRect(bx, by, (int) (bw * ratio), bh);
        g2.setColor(new Color(255, 255, 255, 50));
        g2.fillRect(bx, by, (int) (bw * ratio), bh / 2);
        g2.setColor(new Color(255, 200, 160));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRect(bx, by, bw, bh);
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        String hp = (int) Math.ceil(boss.getHp()) + " / " + boss.getMaxHp();
        fm = g2.getFontMetrics();
        g2.setColor(Color.WHITE);
        g2.drawString(hp, (w - fm.stringWidth(hp)) / 2, by + bh - 3);
    }

    private void ensureBuffer() {
        if (buffer == null || buffer.getWidth() != Game.SCREEN_W || buffer.getHeight() != Game.SCREEN_H) {
            buffer  = new BufferedImage(Game.SCREEN_W, Game.SCREEN_H, BufferedImage.TYPE_INT_ARGB);
            bufferG = buffer.createGraphics();
        }
    }

    private void drawTowers(Graphics2D g2) {
        { // de haut en bas : une tour haute recouvre correctement celle de la rangée du dessus
            java.util.List<Tower> ts = new java.util.ArrayList<>(game.getTowers());
            ts.sort(java.util.Comparator.comparingInt(Tower::getRow));
            for (Tower t : ts) t.draw(g2);
        }
    }

    private void drawEnemies(Graphics2D g2) {
        // Terrestres d'abord, volants ensuite (ils passent au-dessus)
        for (Enemy e : game.getEnemies()) if (!e.isFlying()) e.draw(g2);
        for (Enemy e : game.getEnemies()) if (e.isFlying())  e.draw(g2);
    }

    private void drawAlliedUnits(Graphics2D g2) {
        for (AlliedUnit u : game.getAlliedUnits()) u.draw(g2);
    }

    private void drawProjectiles(Graphics2D g2) {
        for (Projectile p : game.getProjectiles()) p.draw(g2);
    }

    private void drawPlacementPreview(Graphics2D g2) {
        String type = input.getSelectedTowerType();
        if (type == null || !game.canBuild()) return;

        int col = input.getHoverCol();
        int row = input.getHoverRow();
        if (col < 0 || row < 0) return;

        Tower preview = InputHandler.createTower(type, col, row);
        if (preview == null) return;

        boolean canPlace  = game.getGameMap().isBuildable(col, row);
        boolean canAfford = game.getGold() >= preview.getCost();

        int px = col * Game.TILE_SIZE;
        int py = row * Game.TILE_SIZE;
        Color tint = (!canPlace || !canAfford)
                     ? new Color(220, 50, 50, 100)
                     : new Color(50, 220, 50, 80);
        g2.setColor(tint);
        g2.fillRect(px, py, Game.TILE_SIZE, Game.TILE_SIZE);

        if (canPlace) {
            preview.drawRangePreview(g2);
            java.awt.Composite c = g2.getComposite();
            g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, canAfford ? 0.85f : 0.4f));
            preview.draw(g2);
            g2.setComposite(c);
        }
        String reason = !canPlace ? "Emplacement impossible" : !canAfford ? "Pas assez d'or" : null;
        if (reason != null) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(reason);
            int tx = Math.max(4, Math.min(px + Game.TILE_SIZE / 2 - tw / 2, Game.TILE_SIZE * Game.MAP_COLS - tw - 4));
            int ty = py > 20 ? py - 6 : py + Game.TILE_SIZE + 14;
            g2.setColor(new Color(0, 0, 0, 170));
            g2.fillRoundRect(tx - 4, ty - 12, tw + 8, 16, 6, 6);
            g2.setColor(new Color(255, 120, 120));
            g2.drawString(reason, tx, ty);
        }
    }

    // ── Tower popup ────────────────────────────────────────────────────────
    private void drawTowerPopup(Graphics2D g2) {
        Tower t = input.getSelectedTower();
        if (t == null || !game.canBuild()) { input.setPopupBounds(null, null, null, null, null); return; }

        int mapW = Game.TILE_SIZE * Game.MAP_COLS;
        int mapH = Game.TILE_SIZE * Game.MAP_ROWS;

        // Hauteur dynamique selon les lignes affichées
        int statRows = 3 + (t.getSlowFactor() < 1.0 ? 1 : 0) + (t.getSplashRadius() > 0 ? 1 : 0)
                     + (t instanceof Caserne ? 1 : 0);
        int popupH = 66 + statRows * 18 + 12
                   + (BTN_H + 6) * 2
                   + (t.usesTargeting() ? BTN_H + 6 : 0)
                   + (t.getSpecialCost() > 0 ? 50 : 0)
                   + 22;

        int tx = (int) t.getCenterX();
        int ty = (int) t.getCenterY();
        // À côté de la tour plutôt qu'au-dessus : on garde la vue sur le chemin
        int px = tx + Game.TILE_SIZE / 2 + 10;
        if (px + POPUP_W > mapW - 4) px = tx - Game.TILE_SIZE / 2 - 10 - POPUP_W;
        px = Math.max(4, px);
        int py = Math.max(4, Math.min(ty - popupH / 2, mapH - popupH - 4));

        Color accent = t.getBaseColor();
        Color accentBright = t.getTopColor().getRed() + t.getTopColor().getGreen() + t.getTopColor().getBlue() < 200
                           ? new Color(200, 200, 200) : t.getTopColor();
        int gold = game.getGold();

        g2.setColor(new Color(0, 0, 0, 80));
        g2.fillRoundRect(px + 4, py + 4, POPUP_W, popupH, 12, 12);
        g2.setColor(new Color(22, 18, 14, 245));
        g2.fillRoundRect(px, py, POPUP_W, popupH, 12, 12);
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 200));
        g2.fillRoundRect(px, py, POPUP_W, 42, 12, 12);
        g2.fillRect(px, py + 26, POPUP_W, 16);
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 180));
        g2.setStroke(new BasicStroke(1.8f));
        g2.drawRoundRect(px, py, POPUP_W, popupH, 12, 12);

        // Nom + niveau
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(Color.BLACK);
        g2.drawString(t.getName(), px + 11, py + 18);
        g2.setColor(Color.WHITE);
        g2.drawString(t.getName(), px + 10, py + 17);
        String lvlStr = "Nv. " + t.getLevel() + " / 3";
        g2.setColor(new Color(255, 240, 160));
        g2.drawString(lvlStr, px + POPUP_W - fm.stringWidth(lvlStr) - 10, py + 17);

        // Pastilles de niveau
        for (int i = 0; i < 3; i++) {
            g2.setColor(i < t.getLevel() ? new Color(255, 215, 50) : new Color(60, 50, 35));
            g2.fillOval(px + 10 + i * 14, py + 26, 10, 10);
        }

        int y = py + 58;
        y = drawStatRow(g2, px, y, "Or disponible", String.valueOf(gold), new Color(255, 215, 0));
        drawSeparator(g2, px, y - 14, accent);

        // Stats (avec aperçu de l'amélioration)
        boolean up = t.canUpgrade();
        if (t instanceof Caserne c) {
            y = drawStatRow(g2, px, y, "Degats soldat", fmt1(t.getDamage()) + (up ? "  > " + fmt1(t.getDamage() * 1.25) : ""), accentBright);
            y = drawStatRow(g2, px, y, "Escouade", c.getAliveCount() + " / " + c.getSquadSize() + (up ? "  > " + (c.getSquadSize() + 1) : ""), accentBright);
            double next = c.getNextRespawn();
            y = drawStatRow(g2, px, y, "Renfort", next > 0 ? fmt1(next) + " s" : "Escouade complete", accentBright);
            y = drawStatRow(g2, px, y, "Note", "Ignore les volants", new Color(200, 140, 110));
        } else {
            y = drawStatRow(g2, px, y, "Degats", fmt1(t.getDamage()) + (up ? "  > " + fmt1(t.getDamage() * 1.4) : ""), accentBright);
            y = drawStatRow(g2, px, y, "Portee", (int) t.getRange() + " px" + (up ? "  > " + (int) (t.getRange() * 1.1) : ""), accentBright);
            y = drawStatRow(g2, px, y, "Cadence", fmt1(t.getFireRate()) + " /s" + (up ? "  > " + fmt1(t.getFireRate() * 1.15) : ""), accentBright);
        }
        if (t.getSlowFactor() < 1.0) {
            int pct = (int)((1.0 - t.getSlowFactor()) * 100);
            y = drawStatRow(g2, px, y, "Ralentit", "-" + pct + "%  " + fmt1(t.getSlowDuration()) + "s", new Color(100, 180, 255));
        }
        if (t.getSplashRadius() > 0) {
            y = drawStatRow(g2, px, y, "AoE rayon", (int) t.getSplashRadius() + " px", new Color(255, 150, 80));
        }
        drawSeparator(g2, px, y - 12, accent);
        y += 2;

        // Boutons
        Rectangle bUp = null, bSell, bSp = null, bTgt = null;
        if (up) {
            boolean ok = gold >= t.getUpgradeCost();
            bUp = drawButton(g2, px, y, "Ameliorer  (" + t.getUpgradeCost() + " or)", "U",
                             ok ? new Color(40, 90, 40) : new Color(70, 35, 30), ok ? new Color(150, 240, 140) : new Color(200, 110, 100));
        } else {
            drawButton(g2, px, y, "NIVEAU MAX", "", new Color(50, 45, 30), new Color(200, 180, 110));
        }
        y += BTN_H + 6;
        bSell = drawButton(g2, px, y, "Vendre  (+" + t.getSellValue() + " or)", "S",
                           new Color(80, 40, 30), new Color(240, 150, 120));
        y += BTN_H + 6;
        if (t.usesTargeting()) {
            bTgt = drawButton(g2, px, y, "Cible : " + t.getTargetMode().label, "T",
                              new Color(35, 50, 75), new Color(150, 200, 255));
            y += BTN_H + 6;
        }

        // Compétence spéciale
        if (t.getSpecialCost() > 0) {
            drawSeparator(g2, px, y - 4, accent);
            y += 10;
            if (!t.isSpecialUnlocked()) {
                boolean ok = gold >= t.getSpecialCost();
                g2.setFont(new Font("SansSerif", Font.ITALIC, 10));
                g2.setColor(new Color(150, 135, 110));
                g2.drawString(specialDescription(t), px + 10, y + 2);
                y += 8;
                bSp = drawButton(g2, px, y, "Capacite " + t.getSpecialName() + " (" + t.getSpecialCost() + " or)", "A",
                                 ok ? new Color(25, 70, 75) : new Color(70, 35, 30), ok ? new Color(130, 230, 230) : new Color(200, 110, 100));
                y += BTN_H + 10;
            } else if (t.getSpecialCooldown() > 0) {
                double remaining = t.getSpecialTimer();
                boolean ready = remaining <= 0;
                g2.setFont(new Font("SansSerif", Font.BOLD, 11));
                g2.setColor(new Color(255, 215, 80));
                g2.drawString("Capacite : " + t.getSpecialName(), px + 10, y + 2);
                String readyStr = ready ? "PRETE !" : String.format("%.1fs", remaining);
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2.setColor(ready ? new Color(80, 255, 80) : new Color(160, 140, 110));
                FontMetrics fmSp = g2.getFontMetrics();
                g2.drawString(readyStr, px + POPUP_W - fmSp.stringWidth(readyStr) - 10, y + 2);
                y += 10;
                double prog = 1.0 - remaining / t.getSpecialCooldown();
                int barW2 = POPUP_W - 20;
                g2.setColor(new Color(30, 25, 15));
                g2.fillRect(px + 10, y, barW2, 6);
                g2.setColor(ready ? new Color(80, 220, 80) : accentBright);
                g2.fillRect(px + 10, y, (int)(barW2 * Math.min(1.0, prog)), 6);
                g2.setColor(new Color(80, 60, 40));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRect(px + 10, y, barW2, 6);
                y += 30;
            } else {
                g2.setFont(new Font("SansSerif", Font.BOLD, 11));
                g2.setColor(new Color(255, 180, 50));
                g2.drawString(t.getSpecialName() + "  ACTIVE", px + 10, y + 2);
                y += 30;
            }
        }

        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2.setColor(new Color(110, 95, 75));
        String esc = "[ESC] / clic droit : fermer";
        g2.drawString(esc, px + (POPUP_W - g2.getFontMetrics().stringWidth(esc)) / 2, py + popupH - 8);

        input.setPopupBounds(new Rectangle(px, py, POPUP_W, popupH), bUp, bSell, bSp, bTgt);
    }

    private String specialDescription(Tower t) {
        return switch (t.getSpecialName()) {
            case "Rafale"       -> "5 fleches puissantes toutes les 12s";
            case "Enracinement" -> "Immobilise la zone 2.5s toutes les 16s";
            case "Nova"         -> "Ralentit TOUS les ennemis (18s)";
            case "Barrage"      -> "3 boulets geants toutes les 15s";
            case "Fureur"       -> "Soldats : PV x2, degats x1.5";
            default             -> "";
        };
    }

    private Rectangle drawButton(Graphics2D g2, int px, int y, String label, String key, Color bg, Color fg) {
        int bx = px + 10, bw = POPUP_W - 20;
        Rectangle r = new Rectangle(bx, y, bw, BTN_H);
        boolean hover = r.contains(input.getMouseX(), input.getMouseY());
        g2.setColor(hover ? bg.brighter() : bg);
        g2.fillRoundRect(bx, y, bw, BTN_H, 8, 8);
        g2.setColor(fg.darker());
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(bx, y, bw, BTN_H, 8, 8);
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.setColor(fg);
        g2.drawString(label, bx + 8, y + 15);
        if (!key.isEmpty()) {
            String k = "[" + key + "]";
            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            g2.drawString(k, bx + bw - g2.getFontMetrics().stringWidth(k) - 8, y + 15);
        }
        return r;
    }

    private int drawStatRow(Graphics2D g2, int px, int y, String label, String value, Color valueColor) {
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.setColor(new Color(150, 135, 110));
        g2.drawString(label, px + 10, y);
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.setColor(valueColor);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(value, px + POPUP_W - fm.stringWidth(value) - 10, y);
        return y + 18;
    }

    private void drawSeparator(Graphics2D g2, int px, int y, Color accent) {
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 80));
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(px + 8, y + 4, px + POPUP_W - 8, y + 4);
    }

    private String fmt1(double v) {
        return String.valueOf(Math.round(v * 10) / 10.0);
    }

    public InputHandler getInput() { return input; }
}
