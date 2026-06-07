package com.siegeofaldoria.map;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.enemies.Dragon;
import com.siegeofaldoria.enemies.Goblin;
import com.siegeofaldoria.enemies.Orc;
import com.siegeofaldoria.enemies.Slim;
import com.siegeofaldoria.enemies.Troll;

/**
 * Manages enemy waves — schedules spawns and tracks wave state.
 * Difficulty scales both with wave number and with level index.
 */
public class WaveManager {

    private final Game        game;
    private final List<int[]> path;

    private int  currentWave      = 0;
    private static final int TOTAL_WAVES = 10;
    private boolean waveInProgress = false;
    private double  spawnTimer     = 0;
    private double  spawnInterval  = 0.6;
    private Queue<SpawnEntry> spawnQueue = new LinkedList<>();

    // Per-level base boost and per-wave step; index = level - 1
    private static final double[] BASE_BOOST  = {1.0, 1.1, 1.25, 1.45, 1.70, 2.10};
    private static final double[] BOOST_STEP  = {0.18, 0.19, 0.21, 0.23, 0.26, 0.30};
    private static final double[] INTERVAL_DEC = {0.03, 0.03, 0.035, 0.04, 0.04, 0.045};

    public WaveManager(Game game) {
        this.game = game;
        this.path = game.getGameMap().getPath();
    }

    // ── Update ─────────────────────────────────────────────────────────────
    public void update(double dt) {
        if (!waveInProgress) return;
        spawnTimer -= dt;
        if (spawnTimer <= 0 && !spawnQueue.isEmpty()) {
            spawnEnemy(spawnQueue.poll());
            spawnTimer = spawnInterval;
        }
        if (spawnQueue.isEmpty()) waveInProgress = false;
    }

    private void spawnEnemy(SpawnEntry entry) {
        List<int[]> p = new ArrayList<>(path);
        switch (entry.type) {
            case "goblin" -> game.getEnemies().add(new Goblin(p, entry.boost));
            case "slim"   -> game.getEnemies().add(new Slim(p, entry.boost));
            case "orc"    -> game.getEnemies().add(new Orc(p,  entry.boost));
            case "troll"  -> game.getEnemies().add(new Troll(p, entry.boost));
            case "dragon" -> game.getEnemies().add(new Dragon(p, entry.boost));
        }
    }

    // ── Wave start ─────────────────────────────────────────────────────────
    public void startNextWave() {
        if (currentWave >= TOTAL_WAVES) return;
        currentWave++;
        spawnQueue.clear();
        buildWave(currentWave);
        waveInProgress = true;
        spawnTimer = 0;
    }

    private void buildWave(int wave) {
        int lvl = game.getCurrentLevel();
        int idx = Math.min(lvl - 1, BASE_BOOST.length - 1);
        double boost = BASE_BOOST[idx] + (wave - 1) * BOOST_STEP[idx];
        spawnInterval = Math.max(0.20, 0.6 - wave * INTERVAL_DEC[idx]);

        switch (wave) {
            case 1  -> { enqueue("slim",   4 + idx,      boost); enqueue("goblin", 2 + idx,      boost); }
            case 2  -> { enqueue("slim",   6 + idx,      boost); enqueue("orc",    2 + idx,      boost); }
            case 3  -> { enqueue("slim",   5 + idx,      boost); enqueue("goblin", 4 + idx, boost); enqueue("orc", 3 + idx, boost); }
            case 4  -> { enqueue("orc",    6 + idx,      boost); enqueue("troll",  1 + idx,      boost); }
            case 5  -> { enqueue("goblin", 5 + idx,      boost); enqueue("orc",    4 + idx, boost); enqueue("troll", 2 + idx, boost); }
            case 6  -> { enqueue("orc",    5 + idx,      boost); enqueue("troll",  4 + idx,      boost); }
            case 7  -> { enqueue("goblin", 6 + idx,      boost); enqueue("troll",  4 + idx, boost); enqueue("dragon", 1 + idx / 2, boost); }
            case 8  -> { enqueue("orc",    6 + idx,      boost); enqueue("troll",  3 + idx, boost); enqueue("dragon", 2 + idx / 2, boost); }
            case 9  -> { enqueue("orc",    5 + idx,      boost); enqueue("troll",  5 + idx, boost); enqueue("dragon", 3 + idx / 2, boost); }
            case 10 -> { enqueue("goblin", 8 + idx * 2,  boost); enqueue("orc",    6 + idx * 2, boost);
                         enqueue("troll",  5 + idx,      boost); enqueue("dragon", 3 + idx,     boost); }
        }
    }

    private void enqueue(String type, int count, double boost) {
        for (int i = 0; i < count; i++) spawnQueue.add(new SpawnEntry(type, boost));
    }

    // ── Queries ────────────────────────────────────────────────────────────
    public boolean isWaveInProgress() { return waveInProgress || !spawnQueue.isEmpty(); }
    public boolean hasMoreWaves()     { return currentWave < TOTAL_WAVES; }
    public int getCurrentWave()       { return currentWave; }
    public int getTotalWaves()        { return TOTAL_WAVES; }

    private record SpawnEntry(String type, double boost) {}
}
