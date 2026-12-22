package com.siegeofaldoria.ui;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;

import com.siegeofaldoria.Game;

/** Infobulle dessinée en dernier, à côté de l'élément survolé. */
public class Tooltip {

    private static final int TEXT_W = 230;

    private Rectangle anchor;
    private String title, body;

    public void clear() { anchor = null; }

    public void show(Rectangle anchor, String title, String body) {
        this.anchor = anchor; this.title = title; this.body = body;
    }

    public void draw(Graphics2D g) {
        if (anchor == null) return;
        List<String> lines = body == null ? List.of() : Theme.wrap(g, Theme.TEXT, 16, body, TEXT_W);
        int w = Theme.width(g, Theme.BOLD, 18, title);
        for (String l : lines) w = Math.max(w, Theme.width(g, Theme.TEXT, 16, l));
        w += 28;
        int h = 36 + lines.size() * 20;
        // À gauche de la colonne de droite, sinon au-dessus
        boolean side = anchor.x >= Game.TILE_SIZE * Game.MAP_COLS && anchor.y < Game.TILE_SIZE * Game.MAP_ROWS;
        int x = side ? Math.min(anchor.x, Game.TILE_SIZE * Game.MAP_COLS + 18) - w - 12 : anchor.x + anchor.width / 2 - w / 2;
        int y = side ? anchor.y + (anchor.height - h) / 2 : anchor.y - h - 6;
        x = Math.max(4, Math.min(x, Game.SCREEN_W - w - 4));
        Theme.panel(g, Theme.Mat.INSET, x, y, w, h);
        Theme.text(g, Theme.BOLD, 18, Theme.GOLD, title, x + 14, y + 24);
        for (int i = 0; i < lines.size(); i++) Theme.text(g, Theme.TEXT, 16, Theme.IVORY, lines.get(i), x + 14, y + 44 + i * 20);
    }
}
