package com.siegeofaldoria.ui;

import java.awt.Rectangle;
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
 * Every handler runs under {@link Game#lock} so it never races the game loop.
 */
public class InputHandler implements MouseListener, MouseMotionListener, KeyListener {

    private final Game game;

    private int    hoverCol          = -1;
    private int    hoverRow          = -1;
    private int    mouseX            = -1;
    private int    mouseY            = -1;
    private String selectedTowerType = null;
    private Tower  selectedTower     = null;

    // Zones cliquables de la fiche de tour (mises à jour à chaque rendu)
    private Rectangle popupBounds = null;
    private Rectangle btnUpgrade  = null;
    private Rectangle btnSell     = null;
    private Rectangle btnSpecial  = null;
    private Rectangle btnTarget   = null;

    public InputHandler(Game game) { this.game = game; }

    // ── Mouse ──────────────────────────────────────────────────────────────
    @Override
    public void mousePressed(MouseEvent e) {
        e.getComponent().requestFocusInWindow();
        synchronized (game.lock) { handlePress(e); }
    }

    private void handlePress(MouseEvent e) {
        int mx = e.getX();
        int my = e.getY();

        switch (game.getState()) {
            case MENU          -> { game.goToCampaignMap(); return; }
            case CAMPAIGN_MAP  -> { handleCampaignMapClick(mx, my); return; }
            case SETTINGS      -> { handleSettingsClick(mx, my); return; }
            default            -> {}
        }

        if (mx >= Game.TILE_SIZE * Game.MAP_COLS) return; // sidebar (géré par TowerShop)
        if (my >= Game.TILE_SIZE * Game.MAP_ROWS) return; // HUD bar
        if (!game.canBuild()) return;

        if (e.getButton() == MouseEvent.BUTTON3) {
            handleRightClick();
            return;
        }
        if (e.getButton() != MouseEvent.BUTTON1) return;

        // Fiche de tour ouverte : ses boutons sont prioritaires
        if (selectedTower != null && popupBounds != null && popupBounds.contains(mx, my)) {
            if      (hit(btnUpgrade, mx, my)) game.upgradeTower(selectedTower);
            else if (hit(btnSell, mx, my))    { game.sellTower(selectedTower); selectedTower = null; }
            else if (hit(btnSpecial, mx, my)) game.buySpecial(selectedTower);
            else if (hit(btnTarget, mx, my))  selectedTower.cycleTargetMode();
            return;
        }

        handleLeftClick(mx / Game.TILE_SIZE, my / Game.TILE_SIZE, e.isShiftDown());
    }

    private static boolean hit(Rectangle r, int x, int y) { return r != null && r.contains(x, y); }

    private void handleSettingsClick(int mx, int my) {
        if (mx >= Game.SET_MUS_X && mx <= Game.SET_MUS_X + Game.SET_MUS_W
                && my >= Game.SET_MUS_Y && my <= Game.SET_MUS_Y + Game.SET_MUS_H) {
            game.toggleMusic();
            return;
        }
        if (mx >= Game.SET_RST_X && mx <= Game.SET_RST_X + Game.SET_RST_W
                && my >= Game.SET_RST_Y && my <= Game.SET_RST_Y + Game.SET_RST_H) {
            game.requestResetProgress();
            return;
        }
        if (mx >= Game.SET_BACK_X && mx <= Game.SET_BACK_X + Game.SET_BACK_W
                && my >= Game.SET_BACK_Y && my <= Game.SET_BACK_Y + Game.SET_BACK_H) {
            game.backFromSettings();
        }
    }

    private void handleCampaignMapClick(int mx, int my) {
        for (int i = 0; i < Game.MAX_LEVELS; i++) {
            int dx = mx - Game.MAP_NODE_X[i];
            int dy = my - Game.MAP_NODE_Y[i];
            int r  = Game.MAP_NODE_R;
            if (dx * dx + dy * dy <= r * r) {
                if (game.isLevelUnlocked(i + 1)) {
                    clearSelection();
                    game.selectLevel(i + 1);
                }
                return;
            }
        }
    }

    private void handleLeftClick(int col, int row, boolean keepType) {
        Tower existing = null;
        for (Tower t : game.getTowers()) if (t.getCol() == col && t.getRow() == row) existing = t;
        if (selectedTowerType != null && existing != null) selectedTowerType = null; // clic sur une tour : on la sélectionne

        if (selectedTowerType != null) {
            Tower t = createTower(selectedTowerType, col, row);
            if (t != null && game.placeTower(t)) {
                // Maj+clic : garde le type sélectionné pour poser plusieurs tours
                if (!keepType || game.getGold() < t.getCost()) selectedTowerType = null;
            }
        } else {
            deselectAll();
            if (existing != null) {
                existing.setSelected(true);
                selectedTower = existing;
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

    private void clearSelection() {
        selectedTowerType = null;
        deselectAll();
        setPopupBounds(null, null, null, null, null);
    }

    public static Tower createTower(String type, int col, int row) {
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
        mouseX = mx; mouseY = my;
        if (mx < Game.TILE_SIZE * Game.MAP_COLS && my < Game.TILE_SIZE * Game.MAP_ROWS) {
            hoverCol = mx / Game.TILE_SIZE;
            hoverRow = my / Game.TILE_SIZE;
        } else {
            hoverCol = -1;
            hoverRow = -1;
        }
    }

    @Override public void mouseDragged(MouseEvent e) { mouseMoved(e); }
    @Override public void mouseExited(MouseEvent e)  { hoverCol = -1; hoverRow = -1; mouseX = -1; mouseY = -1; }

    // ── Keyboard ───────────────────────────────────────────────────────────
    @Override
    public void keyPressed(KeyEvent e) {
        synchronized (game.lock) { handleKey(e); }
    }

    private void handleKey(KeyEvent e) {
        GameState st = game.getState();
        boolean inGame = game.canBuild();
        switch (e.getKeyCode()) {
            case KeyEvent.VK_SPACE, KeyEvent.VK_ENTER -> {
                switch (st) {
                    case MENU                -> game.goToCampaignMap();
                    case PLAYING, PAUSED     -> game.togglePause();
                    case PREP, WAVE_COMPLETE -> game.startNextWave();
                    case VICTORY, GAME_OVER  -> { clearSelection(); game.goToCampaignMap(); }
                    default -> {}
                }
            }
            case KeyEvent.VK_1 -> { if (inGame) setSelectedTowerType("archer"); }
            case KeyEvent.VK_2 -> { if (inGame) setSelectedTowerType("druide"); }
            case KeyEvent.VK_3 -> { if (inGame) setSelectedTowerType("mage"); }
            case KeyEvent.VK_4 -> { if (inGame) setSelectedTowerType("cannon"); }
            case KeyEvent.VK_5 -> { if (inGame) setSelectedTowerType("caserne"); }
            case KeyEvent.VK_ESCAPE -> {
                switch (st) {
                    case SETTINGS     -> game.backFromSettings();
                    case CAMPAIGN_MAP -> game.setState(GameState.MENU);
                    default -> {
                        if (selectedTowerType == null && selectedTower == null && st == GameState.PLAYING)
                            game.togglePause();
                        else { selectedTowerType = null; deselectAll(); }
                    }
                }
            }
            case KeyEvent.VK_P -> {
                if (st == GameState.PLAYING || st == GameState.PAUSED || st == GameState.MENU
                        || st == GameState.CAMPAIGN_MAP || st == GameState.PREP || st == GameState.WAVE_COMPLETE)
                    game.goToSettings();
            }
            case KeyEvent.VK_M -> game.toggleMusic();
            case KeyEvent.VK_S -> {
                if (selectedTower != null) {
                    game.sellTower(selectedTower);
                    selectedTower = null;
                }
            }
            case KeyEvent.VK_U -> game.upgradeTower(selectedTower);
            case KeyEvent.VK_A -> { if (selectedTower != null) game.buySpecial(selectedTower); }
            case KeyEvent.VK_T -> { if (selectedTower != null && selectedTower.usesTargeting()) selectedTower.cycleTargetMode(); }
            case KeyEvent.VK_N -> game.callNextWaveEarly();
            case KeyEvent.VK_X -> { if (st == GameState.PLAYING) game.cycleSpeed(); }
            case KeyEvent.VK_Q -> {
                if (st == GameState.PAUSED || st == GameState.PREP || st == GameState.WAVE_COMPLETE) {
                    clearSelection();
                    game.abandonLevel();
                }
            }
            case KeyEvent.VK_R -> {
                if (st == GameState.GAME_OVER || st == GameState.VICTORY) {
                    clearSelection();
                    game.retryLevel();
                }
            }
            default -> {}
        }
    }

    // ── Unused interface methods ───────────────────────────────────────────
    @Override public void mouseClicked(MouseEvent e)  {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e)  {}
    @Override public void keyReleased(KeyEvent e)     {}
    @Override public void keyTyped(KeyEvent e)        {}

    // ── Getters / setters ──────────────────────────────────────────────────
    public int    getHoverCol()          { return hoverCol; }
    public int    getHoverRow()          { return hoverRow; }
    public int    getMouseX()            { return mouseX; }
    public int    getMouseY()            { return mouseY; }
    public String getSelectedTowerType() { return selectedTowerType; }
    public Tower  getSelectedTower()     {
        // Une tour vendue ou un niveau quitté ne doit plus être « sélectionné »
        if (selectedTower != null && !game.getTowers().contains(selectedTower)) selectedTower = null;
        return selectedTower;
    }
    public void   setSelectedTowerType(String t) { selectedTowerType = t; deselectAll(); }

    public void setPopupBounds(Rectangle popup, Rectangle upgrade, Rectangle sell,
                               Rectangle special, Rectangle target) {
        popupBounds = popup; btnUpgrade = upgrade; btnSell = sell; btnSpecial = special; btnTarget = target;
    }
}
