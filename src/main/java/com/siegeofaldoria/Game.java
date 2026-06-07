package com.siegeofaldoria;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.siegeofaldoria.entities.AlliedUnit;
import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.entities.Projectile;
import com.siegeofaldoria.entities.Tower;
import com.siegeofaldoria.map.GameMap;
import com.siegeofaldoria.map.WaveManager;
import com.siegeofaldoria.towers.Caserne;
import com.siegeofaldoria.util.AudioManager;

/**
 * Main game controller — owns the loop, state, and all entity lists.
 */
public class Game implements Runnable {

    // ── Screen / grid constants ────────────────────────────────────────────
    public static final int TILE_SIZE  = 48;
    public static final int MAP_COLS   = 20;
    public static final int MAP_ROWS   = 14;
    public static final int SIDEBAR_W  = 200;
    public static final int SCREEN_W   = TILE_SIZE * MAP_COLS + SIDEBAR_W;
    public static final int SCREEN_H   = TILE_SIZE * MAP_ROWS + 60;

    // ── Campaign map node positions (pixels inside the map area) ──────────
    public static final int   MAX_LEVELS = 6;
    public static final int[] MAP_NODE_X = {160, 320, 510, 700, 570, 360};
    public static final int[] MAP_NODE_Y = {510, 400, 480, 360, 220, 120};
    public static final int   MAP_NODE_R = 38;

    // ── Settings panel layout ─────────────────────────────────────────────
    public static final int SET_PNL_W  = 420;
    public static final int SET_PNL_H  = 260;
    public static final int SET_PNL_X  = (TILE_SIZE * MAP_COLS - SET_PNL_W) / 2;
    public static final int SET_PNL_Y  = (TILE_SIZE * MAP_ROWS - SET_PNL_H) / 2;
    public static final int SET_MUS_X  = SET_PNL_X + 60;
    public static final int SET_MUS_Y  = SET_PNL_Y + 100;
    public static final int SET_MUS_W  = 300;
    public static final int SET_MUS_H  = 54;
    public static final int SET_BACK_X = SET_PNL_X + 120;
    public static final int SET_BACK_Y = SET_PNL_Y + 190;
    public static final int SET_BACK_W = 180;
    public static final int SET_BACK_H = 40;

    private static final int TARGET_FPS = 60;
    private static final long FRAME_NS  = 1_000_000_000L / TARGET_FPS;

    // ── Core ───────────────────────────────────────────────────────────────
    private final GamePanel panel;
    private Thread gameThread;
    private volatile boolean running;

    // ── Game state ─────────────────────────────────────────────────────────
    private GameState state         = GameState.MENU;
    private GameState previousState = GameState.MENU;
    private GameMap   gameMap;
    private WaveManager waveManager;
    private int currentLevel = 1;

    private final List<Tower>      towers      = new ArrayList<>();
    private final List<Enemy>      enemies     = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<AlliedUnit> alliedUnits = new ArrayList<>();

    // ── Player stats ──────────────────────────────────────────────────────
    private int gold      = 150;
    private int lives     = 20;
    private int score     = 0;
    private int gameSpeed = 1;

    // ── Campaign progression ───────────────────────────────────────────────
    private int   unlockedLevels = 1;
    private int[] levelStars     = new int[MAX_LEVELS]; // 0 = not played
    private int[] bestScores     = new int[MAX_LEVELS];

    public Game() {
        panel = new GamePanel(this);
        newGame();
    }

    // ── Lifecycle ──────────────────────────────────────────────────────────
    public void start() {
        if (running) return;
        running = true;
        gameThread = new Thread(this, "GameLoop");
        gameThread.start();
    }

    public void stop() { running = false; }

    /** Full reset — called on first launch only; keeps no progression. */
    public void newGame() {
        towers.clear(); enemies.clear(); projectiles.clear(); alliedUnits.clear();
        gold = 150; lives = 20; score = 0; gameSpeed = 1;
        currentLevel    = 1;
        unlockedLevels  = 1;
        levelStars      = new int[MAX_LEVELS];
        bestScores      = new int[MAX_LEVELS];
        gameMap         = new GameMap(1);
        waveManager     = new WaveManager(this);
        state = GameState.MENU;
    }

    public void goToSettings() {
        previousState = state;
        state = GameState.SETTINGS;
    }

    public void backFromSettings() {
        state = previousState;
    }

    public void toggleMusic() {
        AudioManager.setEnabled(!AudioManager.isEnabled());
    }

    /** Re-enter the campaign map without wiping progression. */
    public void goToCampaignMap() {
        towers.clear(); enemies.clear(); projectiles.clear(); alliedUnits.clear();
        gameSpeed = 1;
        state = GameState.CAMPAIGN_MAP;
    }

    /** Start a fresh run of the given level (keeps campaign progression). */
    public void selectLevel(int level) {
        if (!isLevelUnlocked(level)) return;
        towers.clear(); enemies.clear(); projectiles.clear(); alliedUnits.clear();
        gameSpeed    = 1;
        lives        = 20;
        score        = 0;
        currentLevel = level;

        // Bonus gold based on stars earned on the previous level
        int bonusGold = 0;
        if (level > 1) {
            int prevStars = levelStars[level - 2];
            if (prevStars >= 3) bonusGold = 50;
            else if (prevStars >= 2) bonusGold = 25;
        }
        gold        = 150 + bonusGold;
        gameMap     = new GameMap(level);
        waveManager = new WaveManager(this);
        state = GameState.PREP;
    }

    /** Retry the current level without touching campaign data. */
    public void retryLevel() { selectLevel(currentLevel); }

    // ── Game Loop ──────────────────────────────────────────────────────────
    @Override
    public void run() {
        long lastTime = System.nanoTime();
        while (running) {
            long now   = System.nanoTime();
            long delta = now - lastTime;
            lastTime   = now;
            update(delta / 1_000_000_000.0);
            panel.repaint();
            long elapsed = System.nanoTime() - now;
            long sleep   = (FRAME_NS - elapsed) / 1_000_000;
            if (sleep > 0) try { Thread.sleep(sleep); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }

    // ── Music sync ─────────────────────────────────────────────────────────
    private void syncMusic() {
        switch (state) {
            case MENU         -> AudioManager.play("menu.mp3",         true);
            case CAMPAIGN_MAP -> AudioManager.play("campaign_map.mp3", true);
            case PREP, PLAYING, WAVE_COMPLETE, PAUSED -> {
                String track = (currentLevel >= 4) ? "battle_intense.mp3" : "battle_early.mp3";
                AudioManager.play(track, true);
            }
            case VICTORY   -> AudioManager.play("victory.mp3",   false);
            case GAME_OVER -> AudioManager.play("game_over.mp3", false);
            case SETTINGS  -> {} // garde la musique en cours
        }
    }

    // ── Update ─────────────────────────────────────────────────────────────
    private void update(double dt) {
        syncMusic();
        if (state == GameState.PLAYING) {
            double eff = dt * gameSpeed;
            waveManager.update(eff);
            applyEnemyBlocking();
            updateEnemies(eff);
            updateTowers(eff);
            updateProjectiles(eff);
            updateAlliedUnits(eff);
            checkWaveComplete();
            checkGameOver();
        }
    }

    private void applyEnemyBlocking() {
        for (Enemy e : enemies) {
            if (!e.isAlive()) continue;
            boolean blocked = false;
            for (AlliedUnit u : alliedUnits) {
                if (!u.isAlive()) continue;
                double dx = u.getX() - e.getX();
                double dy = u.getY() - e.getY();
                if (Math.sqrt(dx * dx + dy * dy) < AlliedUnit.BLOCK_RANGE) { blocked = true; break; }
            }
            e.setBlocked(blocked);
        }
    }

    private void updateEnemies(double dt) {
        Iterator<Enemy> it = enemies.iterator();
        while (it.hasNext()) {
            Enemy e = it.next();
            e.update(dt);
            if (e.hasReachedEnd())       { lives--; it.remove(); }
            else if (!e.isAlive())       { gold += e.getGoldReward(); score += e.getScoreReward(); it.remove(); }
        }
    }

    private void updateTowers(double dt) {
        for (Tower t : towers) {
            t.update(dt, enemies, projectiles);
            if (t instanceof Caserne c) alliedUnits.addAll(c.popPendingUnits());
        }
    }

    private void updateAlliedUnits(double dt) {
        Iterator<AlliedUnit> it = alliedUnits.iterator();
        while (it.hasNext()) { AlliedUnit u = it.next(); u.update(dt, enemies); if (!u.isAlive()) it.remove(); }
    }

    private void updateProjectiles(double dt) {
        Iterator<Projectile> it = projectiles.iterator();
        while (it.hasNext()) { Projectile p = it.next(); p.update(dt); if (p.isExpired()) it.remove(); }
    }

    private void checkWaveComplete() {
        if (waveManager.isWaveInProgress()) return;
        if (enemies.isEmpty()) {
            if (waveManager.hasMoreWaves()) {
                state = GameState.WAVE_COMPLETE;
            } else {
                onVictory();
                state = GameState.VICTORY;
            }
        }
    }

    private void onVictory() {
        int stars = lives >= 15 ? 3 : lives >= 8 ? 2 : 1;
        int idx   = currentLevel - 1;
        if (stars > levelStars[idx])  levelStars[idx]  = stars;
        if (score > bestScores[idx])  bestScores[idx]  = score;
        if (currentLevel < MAX_LEVELS)
            unlockedLevels = Math.max(unlockedLevels, currentLevel + 1);
    }

    private void checkGameOver() {
        if (lives <= 0) { lives = 0; state = GameState.GAME_OVER; }
    }

    // ── Public Actions ─────────────────────────────────────────────────────
    public boolean placeTower(Tower tower) {
        int cost = tower.getCost();
        if (gold < cost) return false;
        int col = tower.getCol(), row = tower.getRow();
        if (!gameMap.isBuildable(col, row)) return false;
        for (Tower t : towers) if (t.getCol() == col && t.getRow() == row) return false;
        gold -= cost;
        if (tower instanceof Caserne c) c.setPath(gameMap.getPath());
        towers.add(tower);
        gameMap.setOccupied(col, row, true);
        return true;
    }

    public void sellTower(Tower tower) {
        if (towers.remove(tower)) {
            gold += tower.getSellValue();
            gameMap.setOccupied(tower.getCol(), tower.getRow(), false);
        }
    }

    public void startNextWave() {
        if (state == GameState.PREP || state == GameState.WAVE_COMPLETE) {
            state = GameState.PLAYING;
            waveManager.startNextWave();
        }
    }

    public void cycleSpeed() { gameSpeed = (gameSpeed % 3) + 1; }

    public boolean spendGold(int amount) {
        if (gold < amount) return false;
        gold -= amount;
        return true;
    }

    public boolean buySpecial(Tower tower) {
        if (tower == null || tower.isSpecialUnlocked()) return false;
        if (tower.getSpecialCost() <= 0) return false;
        if (gold < tower.getSpecialCost()) return false;
        gold -= tower.getSpecialCost();
        tower.unlockSpecial();
        return true;
    }

    public void togglePause() {
        if (state == GameState.PLAYING)     state = GameState.PAUSED;
        else if (state == GameState.PAUSED) state = GameState.PLAYING;
    }

    // ── Getters ────────────────────────────────────────────────────────────
    public GamePanel    getPanel()        { return panel; }
    public GameState    getState()        { return state; }
    public GameMap      getGameMap()      { return gameMap; }
    public WaveManager  getWaveManager()  { return waveManager; }
    public List<Tower>      getTowers()      { return towers; }
    public List<Enemy>      getEnemies()     { return enemies; }
    public List<Projectile> getProjectiles() { return projectiles; }
    public List<AlliedUnit> getAlliedUnits()  { return alliedUnits; }
    public int  getGold()          { return gold; }
    public int  getLives()         { return lives; }
    public int  getScore()         { return score; }
    public int  getGameSpeed()     { return gameSpeed; }
    public int  getCurrentLevel()  { return currentLevel; }
    public int  getUnlockedLevels(){ return unlockedLevels; }
    public int  getLevelStars(int level)  { return levelStars[level - 1]; }
    public int  getBestScore(int level)   { return bestScores[level - 1]; }
    public boolean isLevelUnlocked(int level) { return level <= unlockedLevels; }

    public void setState(GameState s) { this.state = s; }
}
