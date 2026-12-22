package com.siegeofaldoria.map;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;

import com.siegeofaldoria.Game;
import com.siegeofaldoria.enemies.Dragon;
import com.siegeofaldoria.enemies.Goblin;
import com.siegeofaldoria.enemies.Ignaros;
import com.siegeofaldoria.enemies.MalKarath;
import com.siegeofaldoria.enemies.Orc;
import com.siegeofaldoria.enemies.Slim;
import com.siegeofaldoria.enemies.Troll;
import com.siegeofaldoria.entities.Enemy;

/**
 * Manages enemy waves — schedules spawns and tracks wave state.
 * Difficulty scales both with wave number and with level index.
 */
public class WaveManager {

    private final Game        game;
    private final List<List<int[]>> paths;
    private int spawnCount = 0;
    /** Rang de chaque ennemi parmi ceux de son type : deux voisins semblables n'ont jamais leur barre de vie à la même hauteur. */
    private final Map<String, Integer> placeInLine = new HashMap<>();

    private int  currentWave      = 0;
    private static final int TOTAL_WAVES = 10;
    private boolean waveInProgress = false;
    private double  spawnTimer     = 0;
    private double  spawnInterval  = 0.6;
    private final Queue<SpawnEntry> spawnQueue = new LinkedList<>();
    private int waveTotal   = 0;
    private int waveSpawned = 0;

    // Per-level base boost and per-wave step; index = level - 1
    private static final double[] BASE_BOOST  = {1.0, 1.1, 1.25, 1.40, 1.65, 2.10};
    private static final double[] BOOST_STEP  = {0.18, 0.19, 0.22, 0.18, 0.30, 0.30};
    private static final double[] INTERVAL_DEC = {0.03, 0.03, 0.035, 0.04, 0.04, 0.045};

    public WaveManager(Game game) {
        this.game = game;
        this.paths = game.getGameMap().getPaths();
    }

    // ── Update ─────────────────────────────────────────────────────────────
    public void update(double dt) {
        if (!waveInProgress) return;
        spawnTimer -= dt;
        if (spawnTimer <= 0 && !spawnQueue.isEmpty()) {
            SpawnEntry entry = spawnQueue.poll();
            spawnEnemy(entry);
            waveSpawned++;
            // Petite pause avant un boss pour l'effet dramatique
            spawnTimer = spawnQueue.peek() != null && isBossType(spawnQueue.peek().type)
                       ? spawnInterval * 4 : spawnInterval;
        }
        if (spawnQueue.isEmpty()) waveInProgress = false;
    }

    private static boolean isBossType(String type) {
        return type.equals("ignaros") || type.equals("malkarath");
    }

    private void spawnEnemy(SpawnEntry entry) {
        // Plusieurs entrées / une fourche : les ennemis alternent entre les chemins
        // (boss et dragons prennent toujours la route principale, la plus longue)
        boolean main = isBossType(entry.type) || entry.type.equals("dragon");
        // les ennemis au sol alternent entre les routes
        int route = main || paths.size() < 2 ? 0 : spawnCount++ % 2;
        int place = placeInLine.merge(entry.type, 1, Integer::sum);
        List<int[]> p = new ArrayList<>(paths.get(route));
        Enemy e = switch (entry.type) {
            case "goblin"    -> new Goblin(p, entry.boost);
            case "slim"      -> new Slim(p, entry.boost);
            case "orc"       -> new Orc(p,  entry.boost);
            case "troll"     -> new Troll(p, entry.boost);
            case "dragon"    -> new Dragon(p, entry.boost);
            case "ignaros"   -> new Ignaros(p, entry.boost);
            case "malkarath" -> new MalKarath(p, entry.boost);
            default          -> null;
        };
        if (e != null) {
            e.setPlaceInLine(place);
            game.getEnemies().add(e);
        }
    }

    // ── Wave start ─────────────────────────────────────────────────────────
    public void startNextWave() {
        if (currentWave >= TOTAL_WAVES) return;
        currentWave++;
        spawnQueue.clear();
        List<SpawnEntry> entries = buildWave(currentWave);
        spawnQueue.addAll(entries);
        waveTotal   = entries.size();
        waveSpawned = 0;
        waveInProgress = true;
        spawnTimer = 0;
        spawnInterval = intervalFor(currentWave);
    }

    private double intervalFor(int wave) {
        int idx = levelIdx();
        return Math.max(0.20, 0.6 - wave * INTERVAL_DEC[idx]);
    }

    private int levelIdx() {
        return Math.min(game.getCurrentLevel() - 1, BASE_BOOST.length - 1);
    }

    private List<SpawnEntry> buildWave(int wave) {
        List<SpawnEntry> q = new ArrayList<>();
        int lvl = game.getCurrentLevel();
        int idx = levelIdx();
        double boost = BASE_BOOST[idx] + (wave - 1) * BOOST_STEP[idx];

        switch (wave) {
            case 1  -> { enqueue(q, "slim",   4 + idx, boost); enqueue(q, "goblin", 2 + idx, boost); }
            case 2  -> { enqueue(q, "slim",   6 + idx, boost); enqueue(q, "orc",    2 + idx, boost); }
            case 3  -> { enqueue(q, "slim",   5 + idx, boost); enqueue(q, "goblin", 4 + idx, boost); enqueue(q, "orc", 3 + idx, boost); }
            case 4  -> { enqueue(q, "orc",    6 + idx, boost); enqueue(q, "troll",  1 + idx, boost); }
            case 5  -> { enqueue(q, "goblin", 5 + idx, boost); enqueue(q, "orc",    4 + idx, boost); enqueue(q, "troll", 2 + idx, boost); }
            case 6  -> { enqueue(q, "orc",    5 + idx, boost); enqueue(q, "troll",  4 + idx, boost); }
            case 7  -> { enqueue(q, "goblin", 6 + idx, boost); enqueue(q, "troll",  4 + idx, boost); enqueue(q, "dragon", 1 + idx / 2, boost); }
            case 8  -> { enqueue(q, "orc",    6 + idx, boost); enqueue(q, "troll",  3 + idx, boost); enqueue(q, "dragon", 2 + idx / 2, boost); }
            case 9  -> { enqueue(q, "orc",    5 + idx, boost); enqueue(q, "troll",  5 + idx, boost); enqueue(q, "dragon", 3 + idx / 2, boost);
                         if (lvl >= 6) enqueue(q, "ignaros", 1, BASE_BOOST[idx]); }
            case 10 -> { enqueue(q, "goblin", 8 + idx * 2, boost); enqueue(q, "orc", 6 + idx * 2, boost);
                         enqueue(q, "troll",  5 + idx, boost);     enqueue(q, "dragon", 3 + idx, boost);
                         if (lvl >= 6) enqueue(q, "malkarath", 1, BASE_BOOST[idx]); }
            default -> {}
        }
        return q;
    }

    private void enqueue(List<SpawnEntry> q, String type, int count, double boost) {
        for (int i = 0; i < count; i++) q.add(new SpawnEntry(type, boost));
    }

    /** Composition d'une vague (type → nombre), pour l'aperçu dans le HUD. */
    public Map<String, Integer> previewWave(int wave) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (wave < 1 || wave > TOTAL_WAVES) return out;
        for (SpawnEntry e : buildWave(wave)) out.merge(e.type, 1, Integer::sum);
        return out;
    }

    /** Or bonus accordé en fin de vague. */
    public int waveClearBonus() { return 20 + currentWave * 5; }

    // ── Queries ────────────────────────────────────────────────────────────
    public boolean isWaveInProgress() { return waveInProgress || !spawnQueue.isEmpty(); }
    public boolean hasMoreWaves()     { return currentWave < TOTAL_WAVES; }
    public int getCurrentWave()       { return currentWave; }
    public int getTotalWaves()        { return TOTAL_WAVES; }
    /** Fraction des ennemis de la vague déjà apparus (0..1). */
    public double getSpawnProgress()  { return waveTotal == 0 ? 0 : waveSpawned / (double) waveTotal; }
    public int getRemainingToSpawn()  { return spawnQueue.size(); }

    private record SpawnEntry(String type, double boost) {}
}
