package com.siegeofaldoria;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import java.awt.Color;

import com.siegeofaldoria.entities.AlliedUnit;
import com.siegeofaldoria.entities.Enemy;
import com.siegeofaldoria.entities.Projectile;
import com.siegeofaldoria.entities.Tower;
import com.siegeofaldoria.map.GameMap;
import com.siegeofaldoria.map.WaveManager;
import com.siegeofaldoria.fx.Effects;
import com.siegeofaldoria.towers.Caserne;
import com.siegeofaldoria.util.AudioManager;
import com.siegeofaldoria.util.SaveManager;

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
    public static final int[] MAP_NODE_Y = {530, 420, 500, 380, 260, 170};
    public static final int   MAP_NODE_R = 38;

    // ── Settings panel layout ─────────────────────────────────────────────
    public static final int SET_PNL_W  = 420;
    public static final int SET_PNL_H  = 320;
    public static final int SET_PNL_X  = (TILE_SIZE * MAP_COLS - SET_PNL_W) / 2;
    public static final int SET_PNL_Y  = (TILE_SIZE * MAP_ROWS - SET_PNL_H) / 2;
    public static final int SET_MUS_X  = SET_PNL_X + 60;
    public static final int SET_MUS_Y  = SET_PNL_Y + 100;
    public static final int SET_MUS_W  = 300;
    public static final int SET_MUS_H  = 54;
    public static final int SET_RST_X  = SET_PNL_X + 60;
    public static final int SET_RST_Y  = SET_PNL_Y + 185;
    public static final int SET_RST_W  = 300;
    public static final int SET_RST_H  = 40;
    public static final int SET_BACK_X = SET_PNL_X + 120;
    public static final int SET_BACK_Y = SET_PNL_Y + 255;
    public static final int SET_BACK_W = 180;
    public static final int SET_BACK_H = 40;

    public static final int START_LIVES = 20;
    public static final int START_GOLD  = 150;

    private static final int TARGET_FPS = 60;
    private static final long FRAME_NS  = 1_000_000_000L / TARGET_FPS;

    // ── Core ───────────────────────────────────────────────────────────────
    private final GamePanel panel;
    private Thread gameThread;
    private volatile boolean running;
    /** Verrou partagé : boucle de jeu, rendu et entrées n'accèdent jamais aux listes en même temps. */
    public final Object lock = new Object();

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
    private int kills     = 0;
    private int leaked    = 0;
    private double lifeFlash = 0;
    private boolean confirmReset = false;

    // ── Campaign progression ───────────────────────────────────────────────
    private int   unlockedLevels = 1;
    private int[] levelStars     = new int[MAX_LEVELS]; // 0 = not played
    private int[] bestScores     = new int[MAX_LEVELS];

    public Game() {
        panel = new GamePanel(this);
        newGame();
        loadProgress();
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
        gold = START_GOLD; lives = START_LIVES; score = 0; gameSpeed = 1;
        kills = 0; leaked = 0;
        Effects.clear();
        currentLevel    = 1;
        unlockedLevels  = 1;
        levelStars      = new int[MAX_LEVELS];
        bestScores      = new int[MAX_LEVELS];
        gameMap         = new GameMap(1);
        waveManager     = new WaveManager(this);
        state = GameState.MENU;
    }

    // ── Sauvegarde ─────────────────────────────────────────────────────────
    private void loadProgress() {
        SaveManager.SaveData d = SaveManager.load(MAX_LEVELS);
        unlockedLevels = d.unlockedLevels();
        levelStars     = d.stars();
        bestScores     = d.bestScores();
        AudioManager.setEnabled(d.music());
    }

    private void saveProgress() {
        SaveManager.save(new SaveManager.SaveData(unlockedLevels, levelStars, bestScores, AudioManager.isEnabled()));
    }

    /** Efface la progression de campagne (2 clics : demande puis confirmation). */
    public void requestResetProgress() {
        if (!confirmReset) { confirmReset = true; return; }
        confirmReset   = false;
        unlockedLevels = 1;
        levelStars     = new int[MAX_LEVELS];
        bestScores     = new int[MAX_LEVELS];
        saveProgress();
    }

    public boolean isConfirmingReset() { return confirmReset; }

    public void goToSettings() {
        if (state == GameState.SETTINGS) return;
        if (state == GameState.PLAYING) state = GameState.PAUSED;
        previousState = state;
        confirmReset  = false;
        state = GameState.SETTINGS;
    }

    public void backFromSettings() {
        confirmReset = false;
        state = previousState;
    }

    public void toggleMusic() {
        AudioManager.setEnabled(!AudioManager.isEnabled());
        saveProgress();
    }

    /** Re-enter the campaign map without wiping progression. */
    public void goToCampaignMap() {
        towers.clear(); enemies.clear(); projectiles.clear(); alliedUnits.clear();
        Effects.clear();
        gameSpeed = 1;
        state = GameState.CAMPAIGN_MAP;
    }

    /** Start a fresh run of the given level (keeps campaign progression). */
    public void selectLevel(int level) {
        if (!isLevelUnlocked(level)) return;
        towers.clear(); enemies.clear(); projectiles.clear(); alliedUnits.clear();
        Effects.clear();
        gameSpeed    = 1;
        lives        = START_LIVES;
        score        = 0;
        kills        = 0;
        leaked       = 0;
        lifeFlash    = 0;
        currentLevel = level;

        // Bonus gold based on stars earned on the previous level
        int bonusGold = 0;
        if (level > 1) {
            int prevStars = levelStars[level - 2];
            if (prevStars >= 3) bonusGold = 50;
            else if (prevStars >= 2) bonusGold = 25;
        }
        gold        = START_GOLD + (level - 1) * 40 + bonusGold;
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
            double dt = Math.min(0.1, delta / 1_000_000_000.0); // évite les sauts après un gel
            synchronized (lock) { update(dt); }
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
            case PREP -> AudioManager.play("prep.mp3", true);
            case PLAYING, WAVE_COMPLETE, PAUSED -> {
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
        if (lifeFlash > 0) lifeFlash -= dt;
        if (state == GameState.PLAYING) {
            double eff = dt * gameSpeed;
            waveManager.update(eff);
            applyEnemyBlocking();
            updateEnemies(eff);
            updateTowers(eff);
            updateProjectiles(eff);
            updateAlliedUnits(eff);
            Effects.update(eff);
            checkGameOver();
            if (state == GameState.PLAYING) checkWaveComplete();
        } else if (state != GameState.PAUSED && state != GameState.SETTINGS) {
            Effects.update(dt);
        }
    }

    private void applyEnemyBlocking() {
        for (Enemy e : enemies) {
            if (!e.isAlive()) continue;
            if (e.isFlying()) { e.setBlocked(false); continue; }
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
        List<Enemy> summoned = new ArrayList<>();
        Iterator<Enemy> it = enemies.iterator();
        while (it.hasNext()) {
            Enemy e = it.next();
            e.update(dt);
            summoned.addAll(e.popSpawned());
            if (!e.isAlive()) {
                onEnemyKilled(e);
                it.remove();
            } else if (e.hasReachedEnd()) {
                lives -= e.getLivesCost();
                leaked++;
                lifeFlash = 0.6;
                Effects.floatingText(e.getX() - 20, e.getY(), "-" + e.getLivesCost() + " vie" + (e.getLivesCost() > 1 ? "s" : ""),
                                     new Color(255, 80, 80));
                it.remove();
            }
        }
        enemies.addAll(summoned);
    }

    private void onEnemyKilled(Enemy e) {
        gold  += e.getGoldReward();
        score += e.getScoreReward();
        kills++;
        Effects.burst(e.getX(), e.getY(), e.getColor(), e.isBoss() ? 40 : 10, e.isBoss() ? 220 : 110);
        Effects.floatingText(e.getX(), e.getY() - 14, "+" + e.getGoldReward(), new Color(255, 215, 0));
        if (e.isBoss()) {
            Effects.shockwave(e.getX(), e.getY(), 160, new Color(255, 230, 120));
            Effects.floatingText(e.getX(), e.getY() - 40, e.getName() + " est vaincu !", new Color(255, 240, 160));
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
                int bonus = waveManager.waveClearBonus();
                gold += bonus;
                Effects.floatingText(TILE_SIZE * MAP_COLS / 2.0, TILE_SIZE * MAP_ROWS / 2.0,
                                     "Vague terminee !  +" + bonus + " or", new Color(255, 215, 0));
                state = GameState.WAVE_COMPLETE;
            } else {
                onVictory();
                state = GameState.VICTORY;
            }
        }
    }

    /** Étoiles obtenues selon les vies restantes. */
    public int computeStars() { return lives >= 15 ? 3 : lives >= 8 ? 2 : 1; }

    private void onVictory() {
        int stars = computeStars();
        int idx   = currentLevel - 1;
        if (stars > levelStars[idx])  levelStars[idx]  = stars;
        if (score > bestScores[idx])  bestScores[idx]  = score;
        if (currentLevel < MAX_LEVELS)
            unlockedLevels = Math.max(unlockedLevels, currentLevel + 1);
        saveProgress();
    }

    private void checkGameOver() {
        if (lives <= 0) { lives = 0; state = GameState.GAME_OVER; }
    }

    // ── Public Actions ─────────────────────────────────────────────────────
    /** Les tours ne peuvent être posées / gérées que pendant une partie. */
    public boolean canBuild() {
        return state == GameState.PREP || state == GameState.PLAYING
            || state == GameState.WAVE_COMPLETE || state == GameState.PAUSED;
    }

    /** Une partie est chargée (jeu, fin de partie ou paramètres ouverts depuis le jeu). */
    public boolean isInSession() {
        GameState s = state == GameState.SETTINGS ? previousState : state;
        return s != GameState.MENU && s != GameState.CAMPAIGN_MAP && s != GameState.SETTINGS;
    }

    public int getTotalStars() {
        int t = 0;
        for (int s : levelStars) t += s;
        return t;
    }

    public boolean placeTower(Tower tower) {
        if (!canBuild()) return false;
        int cost = tower.getCost();
        if (gold < cost) return false;
        int col = tower.getCol(), row = tower.getRow();
        if (!gameMap.isBuildable(col, row)) return false;
        for (Tower t : towers) if (t.getCol() == col && t.getRow() == row) return false;
        gold -= cost;
        if (tower instanceof Caserne c) c.setPath(gameMap.getAllPathTiles());
        towers.add(tower);
        gameMap.setOccupied(col, row, true);
        return true;
    }

    public void sellTower(Tower tower) {
        if (!canBuild()) return;
        if (towers.remove(tower)) {
            gold += tower.getSellValue();
            gameMap.setOccupied(tower.getCol(), tower.getRow(), false);
            tower.setSelected(false);
            if (tower instanceof Caserne c) c.disband();
            Effects.floatingText(tower.getCenterX(), tower.getCenterY() - 10, "+" + tower.getSellValue(), new Color(255, 215, 0));
            Effects.burst(tower.getCenterX(), tower.getCenterY(), new Color(140, 110, 70), 12, 90);
        }
    }

    public boolean upgradeTower(Tower tower) {
        if (!canBuild() || tower == null || !tower.canUpgrade()) return false;
        if (!spendGold(tower.getUpgradeCost())) return false;
        tower.upgrade();
        Effects.shockwave(tower.getCenterX(), tower.getCenterY(), 40, new Color(255, 230, 100));
        Effects.floatingText(tower.getCenterX(), tower.getCenterY() - 18, "Niveau " + tower.getLevel() + " !", new Color(255, 240, 150));
        return true;
    }

    /**
     * Appelle la vague suivante avant que la précédente soit nettoyée.
     * Récompense : or bonus proportionnel aux ennemis encore en vie.
     */
    public boolean callNextWaveEarly() {
        if (state != GameState.PLAYING) return false;
        if (waveManager.isWaveInProgress() || !waveManager.hasMoreWaves() || enemies.isEmpty()) return false;
        int bonus = 10 + enemies.size() * 3;
        gold += bonus;
        Effects.floatingText(TILE_SIZE * MAP_COLS / 2.0, 80, "Vague anticipee !  +" + bonus + " or", new Color(255, 200, 60));
        waveManager.startNextWave();
        return true;
    }

    public boolean canCallEarly() {
        return state == GameState.PLAYING && !waveManager.isWaveInProgress()
            && waveManager.hasMoreWaves() && !enemies.isEmpty();
    }

    /** Abandonne la partie en cours et retourne à la carte. */
    public void abandonLevel() {
        if (state == GameState.PAUSED || state == GameState.PREP || state == GameState.WAVE_COMPLETE)
            goToCampaignMap();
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
        if (!canBuild() || tower == null || tower.isSpecialUnlocked()) return false;
        if (tower.getSpecialCost() <= 0) return false;
        if (gold < tower.getSpecialCost()) return false;
        gold -= tower.getSpecialCost();
        tower.unlockSpecial();
        Effects.shockwave(tower.getCenterX(), tower.getCenterY(), 60, tower.getTopColor());
        Effects.floatingText(tower.getCenterX(), tower.getCenterY() - 18, tower.getSpecialName() + " !", new Color(120, 230, 230));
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
    public int  getKills()         { return kills; }
    public int  getLeaked()        { return leaked; }
    public double getLifeFlash()   { return lifeFlash; }
    /** Boss actuellement sur le terrain (ou null). */
    public Enemy getActiveBoss() {
        for (Enemy e : enemies) if (e.isBoss() && e.isAlive()) return e;
        return null;
    }
    public int  getCurrentLevel()  { return currentLevel; }
    public int  getUnlockedLevels(){ return unlockedLevels; }
    public int  getLevelStars(int level)  { return levelStars[level - 1]; }
    public int  getBestScore(int level)   { return bestScores[level - 1]; }
    public boolean isLevelUnlocked(int level) { return level <= unlockedLevels; }

    public void setState(GameState s) { this.state = s; }
}
