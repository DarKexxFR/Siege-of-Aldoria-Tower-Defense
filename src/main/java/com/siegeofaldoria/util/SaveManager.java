package com.siegeofaldoria.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Sauvegarde de la progression de campagne et des paramètres
 * dans ~/.siegeofaldoria/save.properties.
 */
public final class SaveManager {

    private static final Path DIR  = Paths.get(System.getProperty("user.home"), ".siegeofaldoria");
    private static final Path FILE = DIR.resolve("save.properties");

    private SaveManager() {}

    public record SaveData(int unlockedLevels, int[] stars, int[] bestScores, boolean music, int seenScenes) {}

    public static SaveData load(int maxLevels) {
        int[] stars = new int[maxLevels];
        int[] best  = new int[maxLevels];
        if (!Files.exists(FILE)) return new SaveData(1, stars, best, true, 0);
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("[SaveManager] Lecture impossible : " + e.getMessage());
            return new SaveData(1, stars, best, true, 0);
        }
        int unlocked = clamp(parse(p.getProperty("unlocked"), 1), 1, maxLevels);
        for (int i = 0; i < maxLevels; i++) {
            stars[i] = clamp(parse(p.getProperty("stars." + (i + 1)), 0), 0, 3);
            best[i]  = Math.max(0, parse(p.getProperty("best." + (i + 1)), 0));
        }
        boolean music = !"false".equals(p.getProperty("music"));
        return new SaveData(unlocked, stars, best, music, parse(p.getProperty("scenes"), 0));
    }

    public static void save(SaveData d) {
        Properties p = new Properties();
        p.setProperty("unlocked", String.valueOf(d.unlockedLevels()));
        for (int i = 0; i < d.stars().length; i++) {
            p.setProperty("stars." + (i + 1), String.valueOf(d.stars()[i]));
            p.setProperty("best."  + (i + 1), String.valueOf(d.bestScores()[i]));
        }
        p.setProperty("music", String.valueOf(d.music()));
        p.setProperty("scenes", String.valueOf(d.seenScenes()));
        try {
            Files.createDirectories(DIR);
            try (OutputStream out = Files.newOutputStream(FILE)) {
                p.store(out, "Siege of Aldoria - progression");
            }
        } catch (IOException e) {
            System.err.println("[SaveManager] Sauvegarde impossible : " + e.getMessage());
        }
    }

    private static int parse(String s, int def) {
        if (s == null) return def;
        try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return def; }
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
