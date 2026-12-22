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
import com.siegeofaldoria.story.Story;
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

    public static final int MAX_LEVELS = 6;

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

    // ── Récit ──────────────────────────────────────────────────────────────
    private static final double LETTERS_PER_SECOND = 65;
    private static final int TUTORIAL_BIT = 1 << 20;
    private int         seenScenes = 0;  // un bit par scène déjà vue, plus celui du tutoriel
    private boolean     tutorial;
    private Story.Scene scene;
    private int         sceneLine;
    private double      sceneTime;
    private GameState   afterScene = GameState.MENU;
    private Story.Line  banter;
    private double      banterLeft;
    private Enemy       bossSeen;
    private boolean     bossHalf;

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
        seenScenes     = d.seenScenes();
        AudioManager.setEnabled(d.music());
    }

    private void saveProgress() {
        SaveManager.save(new SaveManager.SaveData(unlockedLevels, levelStars, bestScores, AudioManager.isEnabled(), seenScenes));
    }

    /** Efface la progression de campagne (2 clics : demande puis confirmation). */
    public void requestResetProgress() {
        if (!confirmReset) { confirmReset = true; return; }
        confirmReset   = false;
        unlockedLevels = 1;
        levelStars     = new int[MAX_LEVELS];
        bestScores     = new int[MAX_LEVELS];
        seenScenes     = 0;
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

    public void goToBestiary() { if (state == GameState.MENU) state = GameState.BESTIARY; }

    public void goToChronicles() {
        if (state == GameState.MENU || state == GameState.BESTIARY) state = GameState.CHRONICLES;
    }

    /** Entre dans la campagne depuis le menu ; la première fois, joue le prologue. */
    public void openCampaign() {
        goToCampaignMap();
        playOnce(Story.PROLOGUE, GameState.CAMPAIGN_MAP);
    }

    // ── Récit ──────────────────────────────────────────────────────────────
    public void playScene(Story.Scene s, GameState next) {
        scene = s; sceneLine = 0; sceneTime = 0; afterScene = next;
        state = GameState.STORY;
    }

    private void playOnce(Story.Scene s, GameState next) {
        if ((seenScenes & 1 << s.id()) == 0) playScene(s, next);
        else state = next;
    }

    /** Affiche toute la réplique, ou passe à la suivante si elle est déjà complète. */
    public void advanceScene() {
        if (state != GameState.STORY) return;
        if (getSceneLetters() < scene.lines().get(sceneLine).text().length()) { sceneTime = 1e6; return; }
        if (sceneLine + 1 < scene.lines().size()) { sceneLine++; sceneTime = 0; }
        else endScene();
    }

    /** Termine la scène, en entier ou passée : elle ne sera plus rejouée d'elle-même. */
    public void endScene() {
        if (state != GameState.STORY) return;
        state = afterScene;
        if ((seenScenes & 1 << scene.id()) == 0) {
            seenScenes |= 1 << scene.id();
            saveProgress();
        }
    }

    /** Lance le chapitre 1 avec le tutoriel, sans repasser par les dialogues. */
    public void startTutorial() {
        selectLevel(1);
        tutorial = true;
        state = GameState.PREP;
    }

    /** Tutoriel terminé ou passé : il ne reviendra plus de lui-même. */
    public void endTutorial() {
        if (!tutorial) return;
        tutorial = false;
        seenScenes |= TUTORIAL_BIT;
        saveProgress();
    }

    public boolean isTutorial()       { return tutorial; }
    public Story.Scene getScene()     { return scene; }
    public int  getSceneLine()        { return sceneLine; }
    public int  getSceneLetters()     { return (int) Math.min(1e6, sceneTime * LETTERS_PER_SECOND); }
    /** Réplique affichée en pleine bataille, ou null. */
    public Story.Line getBanter()     { return banterLeft > 0 ? banter : null; }

    private void say(Story.Line l) {
        if (l == null) return;
        banter     = l;
        banterLeft = 3 + l.text().length() * 0.05;
    }

    private void updateBossLines() {
        Enemy b = getActiveBoss();
        if (b == null) return;
        if (b != bossSeen) { bossSeen = b; bossHalf = false; say(Story.boss(b.getName(), 0)); }
        else if (!bossHalf && b.getHp() * 2 < b.getMaxHp()) { bossHalf = true; say(Story.boss(b.getName(), 1)); }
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
        banterLeft   = 0;
        bossSeen     = null;
        currentLevel = level;
        tutorial     = level == 1 && levelStars[0] == 0 && (seenScenes & TUTORIAL_BIT) == 0;

        gold        = startingGold(level);
        gameMap     = new GameMap(level);
        waveManager = new WaveManager(this);
        playOnce(Story.intro(level), GameState.PREP);
    }

    /** Or de départ d'un niveau, bonus des étoiles du niveau précédent compris. */
    public int startingGold(int level) {
        return START_GOLD + (level - 1) * 40 + (level > 1 ? starBonus(levelStars[level - 2]) : 0);
    }

    /** Or offert au chapitre suivant selon les étoiles gagnées. */
    public static int starBonus(int stars) { return stars >= 3 ? 50 : stars == 2 ? 25 : 0; }

    /** Enchaîne sur le chapitre suivant après une victoire. */
    public void nextLevel() {
        if (currentLevel < MAX_LEVELS) selectLevel(currentLevel + 1);
        else goToCampaignMap();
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
            case STORY -> { if (isInSession()) AudioManager.play("prep.mp3", true); }
            case SETTINGS, BESTIARY, CHRONICLES -> {} // garde la musique en cours
        }
    }

    // ── Update ─────────────────────────────────────────────────────────────
    private void update(double dt) {
        syncMusic();
        if (lifeFlash > 0) lifeFlash -= dt;
        if (state == GameState.STORY) sceneTime += dt;
        if (state == GameState.PLAYING || state == GameState.WAVE_COMPLETE) banterLeft -= dt;
        if (state == GameState.PLAYING) {
            double eff = dt * gameSpeed;
            waveManager.update(eff);
            applyEnemyBlocking();
            updateEnemies(eff);
            updateTowers(eff);
            updateProjectiles(eff);
            updateAlliedUnits(eff);
            Effects.update(eff);
            updateBossLines();
            checkGameOver();
            if (state == GameState.PLAYING) checkWaveComplete();
        } else if (state != GameState.PAUSED && state != GameState.SETTINGS) {
            Effects.update(dt);
        }
    }

    private void applyEnemyBlocking() {
        for (Enemy e : enemies) {
            if (!e.isAlive()) continue;
            if (!e.isGrounded()) { e.setBlocked(false); continue; }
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
            if (e.isAlive()) e.act(dt, enemies);
            summoned.addAll(e.popSpawned());
            if (!e.isAlive()) {
                onEnemyKilled(e);
                summoned.addAll(e.onDeath());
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
            say(Story.boss(e.getName(), 2));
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
                                     "Vague terminée !  +" + bonus + " or", new Color(255, 215, 0));
                state = GameState.WAVE_COMPLETE;
            } else {
                onVictory();
                playOnce(Story.outro(currentLevel), GameState.VICTORY);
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
        GameState s = state == GameState.SETTINGS ? previousState : state == GameState.STORY ? afterScene : state;
        return s != GameState.MENU && s != GameState.CAMPAIGN_MAP && s != GameState.BESTIARY
            && s != GameState.CHRONICLES && s != GameState.SETTINGS;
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
        int bonus = earlyCallBonus();
        gold += bonus;
        Effects.floatingText(TILE_SIZE * MAP_COLS / 2.0, 80, "Vague anticipée !  +" + bonus + " or", new Color(255, 200, 60));
        launchWave();
        return true;
    }

    public int earlyCallBonus() { return 10 + enemies.size() * 3; }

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
            launchWave();
        }
    }

    private void launchWave() {
        waveManager.startNextWave();
        say(Story.banter(currentLevel, waveManager.getCurrentWave()));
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
