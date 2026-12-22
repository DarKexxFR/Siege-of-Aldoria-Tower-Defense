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
import com.siegeofaldoria.enemies.Golem;
import com.siegeofaldoria.enemies.Ignaros;
import com.siegeofaldoria.enemies.MalKarath;
import com.siegeofaldoria.enemies.Orc;
import com.siegeofaldoria.enemies.Scorpion;
import com.siegeofaldoria.enemies.Shaman;
import com.siegeofaldoria.enemies.ShieldBearer;
import com.siegeofaldoria.enemies.Skeleton;
import com.siegeofaldoria.enemies.Slim;
import com.siegeofaldoria.enemies.Troll;
import com.siegeofaldoria.enemies.Wisp;
import com.siegeofaldoria.enemies.Wolf;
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

    /** Composition des vagues : une ligne par vague, un tableau par chapitre. Cinq types au plus, pour l'aperçu. */
    private static final String[][] WAVES = {
        {
            "slim4 goblin2",
            "slim6 orc2",
            "slim5 goblin4 orc3",
            "orc6 troll1",
            "wolf4 goblin2 orc4 troll2",
            "orc5 troll4",
            "goblin3 wolf4 troll4 dragon1",
            "orc6 troll3 dragon2",
            "wolf4 orc4 troll5 dragon3",
            "goblin5 wolf4 orc6 troll5 dragon3",
        },
        {
            "slim5 goblin3",
            "slim7 orc3",
            "slim6 goblin2 wolf3 orc4",
            "orc7 troll2",
            "goblin6 orc4 shaman2 troll3",
            "orc6 shaman1 troll5",
            "goblin3 wolf4 troll5 dragon1",
            "orc6 shaman2 troll4 dragon2",
            "wolf4 orc4 troll6 dragon3",
            "goblin10 orc7 shaman2 troll6 dragon4",
        },
        {
            "slim6 goblin4",
            "slim8 orc4",
            "slim7 goblin3 wolf4 orc4",
            "orc4 scorpion4 troll3",
            "goblin7 orc5 shaman1 troll4",
            "orc4 scorpion3 troll6",
            "wolf5 goblin4 troll6 dragon2",
            "orc5 scorpion3 troll5 dragon3",
            "orc4 scorpion3 troll7 dragon4",
            "goblin12 orc6 scorpion4 troll7 dragon5",
        },
        {
            "slim7 goblin5",
            "slim9 orc5",
            "slim6 wisp3 goblin4 orc5",
            "orc5 scorpion4 troll4",
            "skeleton6 goblin5 orc4 troll5",
            "orc5 skeleton5 troll7",
            "wisp5 goblin4 troll7 dragon2",
            "orc7 shaman2 troll6 dragon3",
            "wisp4 orc6 troll8 dragon4",
            "skeleton10 wisp6 orc8 troll8 dragon6",
        },
        {
            "slim8 goblin6",
            "slim10 orc6",
            "slim9 wolf5 goblin3 orc7",
            "shield5 orc6 troll5",
            "goblin8 orc5 shaman2 troll6",
            "shield5 orc6 troll8",
            "wolf6 goblin4 troll8 dragon3",
            "shield5 orc6 shaman2 troll7 dragon4",
            "skeleton6 orc6 troll9 dragon5",
            "goblin14 shield7 orc8 troll9 dragon7",
        },
        {
            "slim9 goblin7",
            "slim11 orc7",
            "skeleton5 slim8 goblin5 orc6",
            "golem3 orc8 troll4",
            "wisp5 scorpion4 orc6 troll6",
            "golem3 orc8 troll7",
            "wolf6 goblin4 golem2 troll8 dragon3",
            "skeleton6 shield3 orc4 troll8 dragon4",
            "golem2 orc8 troll8 dragon5 ignaros1",
            "skeleton12 shield4 troll9 dragon8 malkarath1",
        },
    };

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
            case "wolf"      -> new Wolf(p, entry.boost);
            case "shaman"    -> new Shaman(p, entry.boost);
            case "scorpion"  -> new Scorpion(p, entry.boost);
            case "wisp"      -> new Wisp(p, entry.boost);
            // Points de sortie étalés entre 10 et 38 % de la route
            case "skeleton"  -> new Skeleton(p, entry.boost, 0.10 + place * 0.618033989 % 1.0 * 0.28);
            case "shield"    -> new ShieldBearer(p, entry.boost);
            case "golem"     -> new Golem(p, entry.boost);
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
        int idx = levelIdx();
        double boost = BASE_BOOST[idx] + (wave - 1) * BOOST_STEP[idx];

        for (String group : WAVES[idx][wave - 1].split(" ")) {
            String type = group.replaceAll("\\d", "");
            enqueue(q, type, Integer.parseInt(group.substring(type.length())), isBossType(type) ? BASE_BOOST[idx] : boost);
        }
        // Les chamanes se glissent au milieu de ceux qu'ils soignent
        List<SpawnEntry> healers = new ArrayList<>(q);
        healers.removeIf(e -> !e.type.equals("shaman"));
        q.removeAll(healers);
        for (int k = 0; k < healers.size(); k++) q.add((k + 1) * q.size() / (healers.size() + 1), healers.get(k));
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
