package com.siegeofaldoria.ui;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.GameState;
import com.siegeofaldoria.entities.Tower;
import com.siegeofaldoria.towers.ArcherTower;
import com.siegeofaldoria.towers.CannonTower;
import com.siegeofaldoria.towers.Caserne;
import com.siegeofaldoria.towers.DruideTower;
import com.siegeofaldoria.towers.MageTower;

/**
 * Handles all mouse and keyboard input for the game.
 */
public class InputHandler implements MouseListener, MouseMotionListener, KeyListener {

    private final Game game;

    private int    hoverCol          = -1;
    private int    hoverRow          = -1;
    private String selectedTowerType = null;
    private Tower  selectedTower     = null;

    public InputHandler(Game game) { this.game = game; }

    // ── Mouse ──────────────────────────────────────────────────────────────
    @Override
    public void mouseClicked(MouseEvent e) {
        int mx = e.getX();
        int my = e.getY();

        if (game.getState() == GameState.CAMPAIGN_MAP) {
            handleCampaignMapClick(mx, my);
            return;
        }

        if (game.getState() == GameState.SETTINGS) {
            handleSettingsClick(mx, my);
            return;
        }

        if (mx >= Game.TILE_SIZE * Game.MAP_COLS) return; // sidebar
        if (my >= Game.TILE_SIZE * Game.MAP_ROWS) return; // HUD bar

        int col = mx / Game.TILE_SIZE;
        int row = my / Game.TILE_SIZE;

        if (e.getButton() == MouseEvent.BUTTON1) {
            handleLeftClick(col, row);
        } else if (e.getButton() == MouseEvent.BUTTON3) {
            handleRightClick();
        }
    }

    private void handleSettingsClick(int mx, int my) {
        // Bouton musique
        if (mx >= Game.SET_MUS_X && mx <= Game.SET_MUS_X + Game.SET_MUS_W
                && my >= Game.SET_MUS_Y && my <= Game.SET_MUS_Y + Game.SET_MUS_H) {
            game.toggleMusic();
            return;
        }
        // Bouton retour
        if (mx >= Game.SET_BACK_X && mx <= Game.SET_BACK_X + Game.SET_BACK_W
                && my >= Game.SET_BACK_Y && my <= Game.SET_BACK_Y + Game.SET_BACK_H) {
            game.backFromSettings();
        }
    }

    private void handleCampaignMapClick(int mx, int my) {
        for (int i = 0; i < Game.MAX_LEVELS; i++) {
            int nx = Game.MAP_NODE_X[i];
            int ny = Game.MAP_NODE_Y[i];
            int r  = Game.MAP_NODE_R;
            int dx = mx - nx;
            int dy = my - ny;
            if (dx * dx + dy * dy <= r * r) {
                if (game.isLevelUnlocked(i + 1)) {
                    game.selectLevel(i + 1);
                }
                return;
            }
        }
    }

    private void handleLeftClick(int col, int row) {
        if (selectedTowerType != null) {
            Tower t = createTower(selectedTowerType, col, row);
            if (t != null && game.placeTower(t)) {
                selectedTowerType = null;
            }
        } else {
            deselectAll();
            for (Tower t : game.getTowers()) {
                if (t.getCol() == col && t.getRow() == row) {
                    t.setSelected(true);
                    selectedTower = t;
                    break;
                }
            }
        }
    }

    private void handleRightClick() {
        selectedTowerType = null;
        deselectAll();
    }

    private void deselectAll() {
        if (selectedTower != null) selectedTower.setSelected(false);
        selectedTower = null;
    }

    private Tower createTower(String type, int col, int row) {
        return switch (type) {
            case "archer"  -> new ArcherTower(col, row);
            case "druide"  -> new DruideTower(col, row);
            case "mage"    -> new MageTower(col, row);
            case "cannon"  -> new CannonTower(col, row);
            case "caserne" -> new Caserne(col, row);
            default        -> null;
        };
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        int mx = e.getX(), my = e.getY();
        if (mx < Game.TILE_SIZE * Game.MAP_COLS && my < Game.TILE_SIZE * Game.MAP_ROWS) {
            hoverCol = mx / Game.TILE_SIZE;
            hoverRow = my / Game.TILE_SIZE;
        } else {
            hoverCol = -1;
            hoverRow = -1;
        }
    }

    // ── Keyboard ───────────────────────────────────────────────────────────
    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_SPACE -> {
                switch (game.getState()) {
                    case MENU            -> game.goToCampaignMap();
                    case PLAYING, PAUSED -> game.togglePause();
                    case PREP, WAVE_COMPLETE -> game.startNextWave();
                    case VICTORY, GAME_OVER  -> game.goToCampaignMap();
                    default -> {}
                }
            }
            case KeyEvent.VK_1 -> selectedTowerType = "archer";
            case KeyEvent.VK_2 -> selectedTowerType = "druide";
            case KeyEvent.VK_3 -> selectedTowerType = "mage";
            case KeyEvent.VK_4 -> selectedTowerType = "cannon";
            case KeyEvent.VK_5 -> selectedTowerType = "caserne";
            case KeyEvent.VK_ESCAPE -> {
                switch (game.getState()) {
                    case SETTINGS     -> game.backFromSettings();
                    case CAMPAIGN_MAP -> game.setState(GameState.MENU);
                    default           -> { selectedTowerType = null; deselectAll(); }
                }
            }
            case KeyEvent.VK_P -> {
                if (game.getState() != GameState.PLAYING && game.getState() != GameState.PAUSED
                        && game.getState() != GameState.MENU
                        && game.getState() != GameState.CAMPAIGN_MAP) break;
                game.goToSettings();
            }
            case KeyEvent.VK_M -> game.toggleMusic();
            case KeyEvent.VK_S -> {
                if (selectedTower != null) {
                    game.sellTower(selectedTower);
                    selectedTower = null;
                }
            }
            case KeyEvent.VK_U -> {
                if (selectedTower != null && selectedTower.canUpgrade()) {
                    if (game.getGold() >= selectedTower.getUpgradeCost()) {
                        game.spendGold(selectedTower.getUpgradeCost());
                        selectedTower.upgrade();
                    }
                }
            }
            case KeyEvent.VK_A -> { if (selectedTower != null) game.buySpecial(selectedTower); }
            case KeyEvent.VK_X -> { if (game.getState() == GameState.PLAYING) game.cycleSpeed(); }
            case KeyEvent.VK_R -> {
                switch (game.getState()) {
                    case GAME_OVER -> game.retryLevel();
                    case VICTORY   -> game.goToCampaignMap();
                    default -> {}
                }
            }
        }
    }

    // ── Unused interface methods ───────────────────────────────────────────
    @Override public void mousePressed(MouseEvent e)  {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e)  {}
    @Override public void mouseExited(MouseEvent e)   {}
    @Override public void mouseDragged(MouseEvent e)  {}
    @Override public void keyReleased(KeyEvent e)     {}
    @Override public void keyTyped(KeyEvent e)        {}

    // ── Getters ────────────────────────────────────────────────────────────
    public int    getHoverCol()          { return hoverCol; }
    public int    getHoverRow()          { return hoverRow; }
    public String getSelectedTowerType() { return selectedTowerType; }
    public Tower  getSelectedTower()     { return selectedTower; }
    public void   setSelectedTowerType(String t) { selectedTowerType = t; deselectAll(); }
}
