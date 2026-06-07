package com.siegeofaldoria.util;

import javazoom.jl.player.Player;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Gère la musique de fond via JLayer (MP3).
 * Un seul thread de lecture à la fois — aucun chevauchement possible.
 */
public final class AudioManager {

    // Chaque appel à play() incrémente ce compteur.
    // Le thread vérifie qu'il est toujours "le dernier lancé" avant de boucler.
    private static final AtomicInteger epoch = new AtomicInteger(0);

    private static volatile Player currentPlayer;
    private static volatile String currentTrack = "";
    private static volatile boolean enabled     = true;

    private AudioManager() {}

    public static void play(String filename, boolean loop) {
        if (!enabled) return;
        if (filename.equals(currentTrack)) return;

        int myEpoch = epoch.incrementAndGet(); // invalide tout thread précédent
        currentTrack = filename;

        // Ferme le lecteur en cours (débloque p.play() dans l'ancien thread)
        Player old = currentPlayer;
        if (old != null) old.close();

        Thread t = new Thread(() -> {
            do {
                if (epoch.get() != myEpoch) break; // un play() plus récent a pris la main
                try (InputStream is = AudioManager.class
                        .getResourceAsStream("/assets/music/" + filename)) {
                    if (is == null) break;
                    if (epoch.get() != myEpoch) break;
                    Player p = new Player(is);
                    currentPlayer = p;
                    p.play(); // bloquant jusqu'à fin du morceau ou p.close()
                } catch (javazoom.jl.decoder.JavaLayerException ignored) {
                    break;
                } catch (Exception ignored) {
                    break;
                }
            } while (loop && epoch.get() == myEpoch);
        }, "AudioThread-" + myEpoch);

        t.setDaemon(true);
        t.start();
    }

    public static void stop() {
        epoch.incrementAndGet(); // invalide le thread en cours
        currentTrack = "";
        Player p = currentPlayer;
        if (p != null) { p.close(); currentPlayer = null; }
    }

    public static void setEnabled(boolean on) { enabled = on; if (!on) stop(); }
    public static boolean isEnabled()         { return enabled; }
}
