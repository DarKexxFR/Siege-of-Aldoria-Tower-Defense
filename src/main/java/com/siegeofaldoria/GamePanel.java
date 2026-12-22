package com.siegeofaldoria;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import javax.swing.JPanel;

import com.siegeofaldoria.entities.AlliedUnit;
import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.entities.Projectile;
import com.siegeofaldoria.entities.Tower;
import com.siegeofaldoria.fx.Effects;
import com.siegeofaldoria.ui.HUD;
import com.siegeofaldoria.ui.Hits;
import com.siegeofaldoria.ui.InputHandler;
import com.siegeofaldoria.ui.Screens;
import com.siegeofaldoria.ui.Theme;
import com.siegeofaldoria.ui.Tooltip;
import com.siegeofaldoria.ui.TowerPopup;
import com.siegeofaldoria.ui.TowerShop;
import com.siegeofaldoria.ui.Tutorial;

/**
 * Swing panel — owns rendering and wires up all UI components.
 */
public class GamePanel extends JPanel {

    private final Game         game;
    private final InputHandler input;
    private final TowerShop    shop;
    private final HUD          hud;
    private final TowerPopup   popup;
    private final Screens      screens;
    private final Tutorial     tutorial;
    private final Hits         hits;
    private final Tooltip      tooltip = new Tooltip();

    private BufferedImage buffer;
    private Graphics2D    bufferG;

    public GamePanel(Game game) {
        this.game  = game;
        this.hits  = new Hits(game);
        this.input = new InputHandler(game, hits);
        this.shop  = new TowerShop(game, input, hits, tooltip);
        this.hud   = new HUD(game, input, hits);
        this.popup = new TowerPopup(game, input, hits);
        this.screens = new Screens(game, hits);
        this.tutorial = new Tutorial(game, input, hits);
        input.setTutorial(tutorial);

        setPreferredSize(new Dimension(Game.SCREEN_W, Game.SCREEN_H));
        setBackground(Color.BLACK);
        setDoubleBuffered(false);

        addMouseListener(input);
        addMouseMotionListener(input);
        addKeyListener(input);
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

        Theme.hints(bufferG);
        hits.begin();
        tooltip.clear();
        if (game.isInSession()) renderSession(bufferG);
        screens.draw(bufferG);
        tooltip.draw(bufferG);
    }

    private void renderSession(Graphics2D g2) {
        GameState st = game.getState();
        game.getGameMap().setShowGateLabels(st == GameState.PREP || st == GameState.WAVE_COMPLETE);
        game.getGameMap().draw(g2);
        drawField(g2);
        drawProjectiles(g2);
        Effects.draw(g2);
        drawLifeFlash(g2);
        shop.draw(g2);
        hud.draw(g2);
        // Au-dessus des bandeaux du HUD : on peut gérer ses tours même en pause
        drawPlacementPreview(g2);
        popup.draw(g2);
        tutorial.draw(g2);
        if (!game.canBuild()) tooltip.clear();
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

    private void ensureBuffer() {
        if (buffer == null || buffer.getWidth() != Game.SCREEN_W || buffer.getHeight() != Game.SCREEN_H) {
            buffer  = new BufferedImage(Game.SCREEN_W, Game.SCREEN_H, BufferedImage.TYPE_INT_ARGB);
            bufferG = buffer.createGraphics();
        }
    }

    /** Tours et unités au sol, du fond vers l'avant : une tour haute passe devant la route qui la longe par le haut. */
    private void drawField(Graphics2D g2) {
        record Piece(double footY, java.util.function.Consumer<Graphics2D> draw) {}
        java.util.List<Piece> pieces = new java.util.ArrayList<>();
        for (Tower t : game.getTowers()) pieces.add(new Piece((t.getRow() + 1) * Game.TILE_SIZE - 6, t::draw));
        for (AlliedUnit u : game.getAlliedUnits()) pieces.add(new Piece(u.getFootY(), u::draw));
        for (Enemy e : game.getEnemies()) if (!e.isFlying()) pieces.add(new Piece(e.getFootY(), e::paint));
        pieces.sort(java.util.Comparator.comparingDouble(Piece::footY));

        // 1. Au sol : ombres, halos et ondes de choc, toujours sous les sprites
        for (Tower t : game.getTowers()) t.drawGround(g2);
        for (AlliedUnit u : game.getAlliedUnits()) u.drawGround(g2);
        for (Enemy e : game.getEnemies()) e.paintGround(g2);
        Effects.drawGround(g2);
        // 2. Tours et unités mêlées, triées par la position de leurs pieds ; les volants au-dessus
        for (Piece p : pieces) p.draw().accept(g2);
        for (Enemy e : game.getEnemies()) if (e.isFlying()) e.paint(g2);

        // Repères par-dessus tout le monde
        for (Tower t : game.getTowers()) t.drawMarks(g2);
        for (AlliedUnit u : game.getAlliedUnits()) u.paintBar(g2);
        for (Enemy e : game.getEnemies()) e.paintBar(g2);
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
            preview.drawGround(g2);
            preview.draw(g2);
            g2.setComposite(c);
        }
        String reason = !canPlace ? "Emplacement impossible" : !canAfford ? "Pas assez d'or" : null;
        if (reason != null) {
            int tw = Theme.width(g2, Theme.BOLD, 16, reason) + 24;
            int tx = Math.max(4, Math.min(px + Game.TILE_SIZE / 2 - tw / 2, Game.TILE_SIZE * Game.MAP_COLS - tw - 4));
            int ty = py > 34 ? py - 34 : py + Game.TILE_SIZE + 6;
            Theme.panel(g2, Theme.Mat.INSET, tx, ty, tw, 28);
            Theme.text(g2, Theme.BOLD, 16, Theme.PINK, reason, tx + 12, ty + 19);
        }
    }

    public InputHandler getInput() { return input; }
}
