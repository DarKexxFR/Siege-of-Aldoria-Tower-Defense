#!/usr/bin/env python3
r"""
Génère les assets graphiques de Siege of Aldoria avec Gemini.

━━ Avec l'abonnement Gemini (site / appli, sans clé API) — Windows ━━
    pip install pillow
    python tools\gemini_assets.py --copy goblin_walk      # copie le prompt dans le presse-papiers
      → colle-le dans gemini.google.com, télécharge l'image,
        renomme-la goblin_walk.png (ou .jpg/.webp) dans un dossier, ex. Téléchargements
    python tools\gemini_assets.py --import "%USERPROFILE%\Downloads"
      → détoure, recadre, redimensionne et place les images dans le jeu
    (ou double-clic sur tools\assets.bat qui fait tout ça avec un menu)

━━ Avec une clé API (optionnel) ━━
    pip install google-genai pillow
    export GEMINI_API_KEY="ta_cle"          # https://aistudio.google.com/apikey

Utilisation :
    python tools/gemini_assets.py --list              # liste les assets disponibles
    python tools/gemini_assets.py --prompts           # affiche les prompts (à copier dans gemini.google.com)
    python tools/gemini_assets.py goblin_walk         # génère un asset
    python tools/gemini_assets.py --all               # génère tout
    python tools/gemini_assets.py --all --force       # régénère même si le fichier existe

Chaque image est demandée sur fond magenta (#FF00FF), puis le script :
  1. rend ce fond transparent,
  2. redimensionne l'image à la grille exacte attendue par le jeu,
  3. l'enregistre dans src/main/resources/assets/... (le jeu la charge automatiquement).
Une copie brute est gardée dans tools/raw/ pour comparer.
"""
import argparse
import io
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src" / "main" / "resources" / "assets"
RAW = Path(__file__).resolve().parent / "raw"
DEFAULT_MODEL = os.environ.get("GEMINI_IMAGE_MODEL", "gemini-2.5-flash-image")

STYLE = (
    "Image au format paysage. Pixel art 2D, style jeu tower defense médiéval-fantastique, vue de trois-quarts, posée au sol légèrement inclinée (3/4), "
    "contours sombres nets, palette limitée et saturée, éclairage venant du haut à gauche. "
    "FOND UNI MAGENTA PUR (#FF00FF) partout derrière les personnages, sans dégradé, sans ombre portée sur le fond, "
    "sans texte, sans cadre, sans quadrillage visible."
)

WALK_SHEET = (
    "Planche de sprites (sprite sheet) en grille régulière de 8 colonnes et 4 lignes, chaque case de même taille, "
    "le personnage centré et de même taille dans chaque case. "
    "Ligne 1 : cycle de marche de 8 images vers le BAS (face caméra). "
    "Ligne 2 : cycle de marche vers le HAUT (de dos). "
    "Ligne 3 : cycle de marche vers la GAUCHE (profil). "
    "Ligne 4 : cycle de marche vers la DROITE (profil). "
)

# nom -> (chemin dans assets/, taille finale (w, h), prompt)
CATALOG = {
    "goblin_walk": ("enemies/goblin_walk.png", (512, 256),
        WALK_SHEET + "Personnage : petit gobelin vert maigre aux grandes oreilles pointues, haillons bruns, "
        "dague rouillée à la main, air sournois. "),
    "troll_walk": ("enemies/troll_walk.png", (512, 256),
        WALK_SHEET + "Personnage : énorme troll de pierre gris-brun, peau rocheuse avec mousse, défenses blanches, "
        "massue de pierre, démarche lourde. "),
    "dragon_fly": ("enemies/dragon_fly.png", (512, 256),
        WALK_SHEET.replace("marche", "vol") + "Personnage : dragon rouge corrompu aux yeux rouge sang, "
        "grandes ailes membraneuses qui battent, vu de dessus. "),
    "ignaros": ("enemies/ignaros.png", (512, 256),
        WALK_SHEET.replace("marche", "vol") + "Personnage : Ignaros, dragon ancestral gigantesque, écailles cramoisies "
        "veinées de lave, cornes noires, aura de braises. Boss imposant. "),
    "malkarath": ("enemies/malkarath.png", (512, 256),
        WALK_SHEET + "Personnage : Mal'Karath, sorcier banni en robe violet sombre à capuche, yeux magenta luisants, "
        "bâton surmonté d'un cristal noir pulsant, aura violette. Boss final. "),
    "tower_archer": ("towers/archer.png", (288, 128),
        "Trois icônes côte à côte de même taille (niveau 1, 2, 3) d'une tour d'archers en bois vue de trois-quarts, posée au sol, "
        "de plus en plus grande et ornée (bannière verte, toit pointu au niveau 3). "),
    "tower_druide": ("towers/druide.png", (288, 128),
        "Trois icônes côte à côte (niveau 1, 2, 3) d'un sanctuaire druidique vue de trois-quarts, posée au sol : cercle de pierres moussues "
        "et arbre sacré lumineux vert, de plus en plus majestueux. "),
    "tower_mage": ("towers/mage.png", (288, 128),
        "Trois icônes côte à côte (niveau 1, 2, 3) d'une tour de mage en pierre blanche vue de trois-quarts, posée au sol, "
        "orbe violet flottant au sommet, runes lumineuses. "),
    "tower_cannon": ("towers/cannon.png", (288, 128),
        "Trois icônes côte à côte (niveau 1, 2, 3) d'une tour à canon en pierre grise vue de trois-quarts, posée au sol, "
        "canon de bronze puis double canon au niveau 3. "),
    "tower_caserne": ("towers/caserne.png", (288, 128),
        "Trois icônes côte à côte (niveau 1, 2, 3) d'une caserne fortifiée vue de trois-quarts, posée au sol, créneaux, porte en bois, "
        "étendard bleu et or du royaume. "),
    "soldier": ("units/soldier_walk.png", (512, 256),
        WALK_SHEET + "Personnage : soldat de la Garde du Roi, armure bleue et or, bouclier rond, épée courte. "),
    "tiles_forest": ("tiles/forest.png", (384, 96),
        "Quatre carrés côte à côte, chacun rempli entièrement d'une texture unie sans bord ni virage (le jeu dessine lui-même les angles), pas de fond magenta : herbe, chemin de terre, arbre, eau. "
        "Thème forêt luxuriante. "),
    "tiles_desert": ("tiles/desert.png", (384, 96),
        "Quatre carrés côte à côte, chacun rempli entièrement d'une texture unie sans bord ni virage (le jeu dessine lui-même les angles), pas de fond magenta : sable doré, chemin de terre ocre, "
        "rocher de grès, oasis d'eau turquoise. "),
    "tiles_volcano": ("tiles/volcano.png", (384, 96),
        "Quatre carrés côte à côte, chacun rempli entièrement d'une texture unie sans bord ni virage (le jeu dessine lui-même les angles), pas de fond magenta : roche volcanique sombre, chemin de basalte, "
        "rocher rouge, lave en fusion. "),
}

# Planches de carte « pack complet » : chemin auto-raccordé, variantes de sol, bassins, portes.
ROAD = ("Planche de 3 colonnes × 2 lignes de tuiles carrées opaques (sans fond magenta), vue de dessus, "
        "le chemin occupe le centre de chaque tuile sur 40 % de sa largeur et touche les bords au milieu : "
        "ligne 1 : horizontal (gauche-droite), vertical (haut-bas), virage haut→droite ; "
        "ligne 2 : virage haut→gauche, virage bas→droite, virage bas→gauche. ")
SOL = ("Planche de 2 × 2 carrés opaques (sans fond magenta) du même sol, vue de dessus, chacun avec quelques "
       "détails discrets et dispersés (variantes de sol), raccordables. ")
for theme, road, sol in (
        ("forest", "chemin de terre battue bordé d'herbe", "herbe : fleurs, cailloux, souche, champignons"),
        ("desert", "piste de terre ocre dans le sable", "sable : buissons secs, cailloux, ossements, poterie brisée"),
        ("volcano", "chemin pavé de basalte avec bordures", "roche volcanique : fissures de lave, crânes, ruines, souche calcinée")):
    CATALOG[f"{theme}_road"] = (f"tiles/{theme}_road.png", (576, 96), ROAD + f"Thème : {road}. ")
    CATALOG[f"{theme}_sol"] = (f"tiles/{theme}_groundvar.png", (816, 204), SOL + f"Thème : {sol}. ")
POOLS = {"forest": ("forest_eau", "un étang aux berges herbeuses, un ruisseau vertical"),
         "desert": ("desert_eau", "une oasis entourée de palmiers, un oued vertical"),
         "volcano": ("volcano_lave", "un cratère rocheux rempli de lave, une crevasse de magma verticale")}
for theme, (name, what) in POOLS.items():
    CATALOG[name] = (f"tiles/{theme}_pool1.png", (0, 0),
        f"Deux carrés opaques côte à côte (sans fond magenta), vue de dessus, entourés de sol : {what}. ")
    CATALOG[f"{theme}_portes"] = (f"tiles/{theme}_gate_entry.png", (0, 0),
        "Deux sprites côte à côte sur fond magenta : à gauche le portail d'entrée des ennemis (arche et vortex), "
        f"à droite la porte fortifiée du royaume (tourelles, herse, bannières bleues). Thème {theme}. ")


def chroma_key(img, tol=90):
    """Rend transparent tout pixel proche du magenta #FF00FF."""
    img = img.convert("RGBA")
    px = img.load()
    w, h = img.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if abs(r - 255) + g + abs(b - 255) < tol or (r > 180 and b > 180 and g < 90):
                px[x, y] = (0, 0, 0, 0)
            elif r > g + 40 and b > g + 40 and abs(r - b) < 60:
                # liseré rosé d'anticrénelage : on le ramène vers une teinte neutre
                m = (r + b) // 2
                px[x, y] = (min(r, g + (m - g) // 3), g, min(b, g + (m - g) // 3), a)
    return img


def crop_to_content(img, clear_corner=True):
    """Efface le filigrane Gemini (coin bas-droit) puis recadre sur le contenu non transparent."""
    if clear_corner:
        w, h = img.size
        cw, ch = int(w * 0.09), int(h * 0.09)
        px = img.load()
        # On n'efface que si rien ne déborde du coin : un sprite qui touche le bord du coin n'est pas un filigrane
        touches = any(px[w - cw, y][3] for y in range(h - ch, h)) or any(px[x, h - ch][3] for x in range(w - cw, w))
        for y in range(h - ch, h) if not touches else ():
            for x in range(w - cw, w):
                px[x, y] = (0, 0, 0, 0)
    box = img.getbbox()
    return img.crop(box) if box else img


# Grille (colonnes, lignes) des assets découpés en cases : les sprites y sont recentrés un par un
GRIDS = {n: (8, 4) for n, (rel, _, _) in CATALOG.items() if rel.endswith(("_walk.png", "_fly.png"))
         or n in ("ignaros", "malkarath")}
GRIDS.update({n: (3, 1) for n in CATALOG if n.startswith("tower_")})


def _runs(profile, min_gap):
    """Segments [début, fin) où profile > 0, en fusionnant les trous plus petits que min_gap."""
    runs, start, gap = [], None, 0
    for i, v in enumerate(profile):
        if v:
            if start is None:
                start = i
            gap = 0
        elif start is not None:
            gap += 1
            if gap >= min_gap:
                runs.append([start, i - gap + 1])
                start, gap = None, 0
    if start is not None:
        runs.append([start, len(profile) - gap])
    return runs


def _fit_runs(runs, n):
    """Réduit à n segments en fusionnant les plus proches (bouts d'épée, gouttes isolées…)."""
    runs = [list(r) for r in runs]
    while len(runs) > n:
        i = min(range(len(runs) - 1), key=lambda k: runs[k + 1][0] - runs[k][1])
        runs[i][1] = runs[i + 1][1]
        del runs[i + 1]
    return runs if len(runs) == n else None


def _split_even(profile, n):
    """Secours quand des sprites se touchent : coupe au creux le plus proche de chaque frontière régulière."""
    nz = [i for i, v in enumerate(profile) if v]
    if not nz:
        return None
    a, b = nz[0], nz[-1] + 1
    step = (b - a) / n
    cuts = [a]
    for k in range(1, n):
        target = int(a + k * step)
        lo, hi = max(cuts[-1] + 1, int(target - step * 0.3)), min(b - 1, int(target + step * 0.3))
        cuts.append(min(range(lo, hi + 1), key=lambda i: (profile[i], abs(i - target))))
    cuts.append(b)
    return [[cuts[i], cuts[i + 1]] for i in range(n)]


def _segments(profile, n, min_gap):
    return _fit_runs(_runs(profile, min_gap), n) or _split_even(profile, n)


def repack_grid(img, cols, rows, size):
    """Découpe chaque sprite et le replace centré (aligné en bas) dans une grille régulière."""
    from PIL import Image
    alpha = img.getchannel("A")
    w, h = img.size
    ap = alpha.load()
    row_prof = [sum(1 for x in range(w) if ap[x, y]) for y in range(h)]
    row_runs = _segments(row_prof, rows, max(2, h // 60))
    if not row_runs:
        return None
    cells = []
    for (y0, y1) in row_runs:
        col_prof = [sum(1 for y in range(y0, y1) if ap[x, y]) for x in range(w)]
        col_runs = _segments(col_prof, cols, max(2, w // 150))
        if not col_runs:
            return None
        for (x0, x1) in col_runs:
            sub = img.crop((x0, y0, x1, y1))
            box = sub.getbbox()
            cells.append(sub.crop(box) if box else sub)
    cw, ch = size[0] // cols, size[1] // rows
    # Même échelle pour toutes les cases (le personnage garde sa taille d'une image à l'autre)
    maxw = max(c.width for c in cells)
    maxh = max(c.height for c in cells)
    scale = min((cw - 4) / maxw, (ch - 4) / maxh)
    out = Image.new("RGBA", size, (0, 0, 0, 0))
    for i, c in enumerate(cells):
        cx, cy = (i % cols) * cw, (i // cols) * ch
        sc = c.resize((max(1, round(c.width * scale)), max(1, round(c.height * scale))), Image.LANCZOS)
        out.alpha_composite(sc, (cx + (cw - sc.width) // 2, cy + ch - 2 - sc.height))
    return out


def _tileable(img):
    """Rend une texture raccordable : les bords reprennent le centre de l'image décalée d'une demi-taille."""
    from PIL import Image, ImageChops
    w, h = img.size
    shifted = ImageChops.offset(img, w // 2, h // 2)
    mask = Image.new("L", (w, h))
    mp = mask.load()
    for y in range(h):
        wy = 1 - abs(2 * y / (h - 1) - 1)
        for x in range(w):
            m = min(1 - abs(2 * x / (w - 1) - 1), wy) * 2.5
            m = max(0.0, min(1.0, m))
            mp[x, y] = int(255 * m * m * (3 - 2 * m))
    return Image.composite(img, shifted, mask)


def process_tiles(raw, size):
    """Planche de 4 tuiles (sol, chemin, décor, eau) → 4 cases carrées ; sol, chemin et eau raccordables."""
    from PIL import Image
    raw = raw.convert("RGBA").resize((1024, 256), Image.LANCZOS)
    cell = size[1]
    out = Image.new("RGBA", size, (0, 0, 0, 0))

    def square(i, side, cy=0.5, dx=0):
        cx = i * 256 + 128 + dx
        y0 = int(256 * cy - side / 2)
        return raw.crop((cx - side // 2, y0, cx + side // 2, y0 + side))

    textures = {0: square(0, 220), 1: square(1, 88, 0.52), 3: square(3, 220)}
    for i, t in textures.items():
        out.alpha_composite(_tileable(t.resize((192, 192), Image.LANCZOS)).resize((cell, cell), Image.LANCZOS), (i * cell, 0))
    # Décor (arbre, rocher…) : bords fondus en cercle pour se poser sur le sol
    deco = square(2, 216, 0.48, 6).resize((cell, cell), Image.LANCZOS)
    a = Image.new("L", (cell, cell))
    ap = a.load()
    for y in range(cell):
        for x in range(cell):
            d = ((x - cell / 2) ** 2 + (y - cell / 2) ** 2) ** 0.5 / (cell / 2)
            ap[x, y] = int(255 * max(0.0, min(1.0, (1.0 - d) / 0.3)))
    deco.putalpha(a)
    out.alpha_composite(deco, (2 * cell, 0))
    return out


def _cells(raw, cols, rows):
    w, h = raw.size
    return [raw.crop((c * w // cols, r * h // rows, (c + 1) * w // cols, (r + 1) * h // rows))
            for r in range(rows) for c in range(cols)]


def _fade(img, fade=0.3, ellipse=True):
    """Bords fondus en ellipse pour poser un élément opaque sur le sol."""
    from PIL import Image
    w, h = img.size
    m = Image.new("L", (w, h))
    mp = m.load()
    for y in range(h):
        for x in range(w):
            d = (((x - w / 2) / (w / 2)) ** 2 + ((y - h / 2) / (h / 2)) ** 2) ** 0.5
            mp[x, y] = int(255 * max(0.0, min(1.0, (1 - d) / fade)))
    img = img.convert("RGBA")
    img.putalpha(m)
    return img


def _band(cell, axis):
    """Étendue (début, fin) du chemin dans une tuile droite : écart de couleur au sol pris dans un coin."""
    w, h = cell.size
    px = cell.convert("RGB").load()
    ref = [sum(px[x, y][k] for x in range(8) for y in range(8)) / 64 for k in range(3)]
    n = h if axis == 0 else w
    prof = []
    for i in range(n):
        pts = [px[j, i] for j in range(0, w, 4)] if axis == 0 else [px[i, j] for j in range(0, h, 4)]
        prof.append(sum(sum(abs(p[k] - ref[k]) for k in range(3)) for p in pts) / len(pts))
    lo, hi = min(prof), max(prof)
    on = [i for i, v in enumerate(prof) if v > lo + (hi - lo) * 0.5]
    return (on[0], on[-1]) if on else (int(n * .3), int(n * .7))


def process_road(raw):
    """3×2 tuiles de chemin → 6 cases de 96 px, recadrées au centre (le chemin y fait ~70 % de la case).
    Les tuiles droites sont recalées sur la largeur réelle de leur chemin pour se raccorder aux virages."""
    from PIL import Image
    out = Image.new("RGBA", (576, 96))
    for i, c in enumerate(_cells(raw.convert("RGBA"), 3, 2)):
        w, h = c.size
        box = [int(w * 0.21), int(h * 0.21), int(w * 0.79), int(h * 0.79)]
        if i in (0, 1):
            a, b = _band(c, 0 if i == 0 else 1)
            half = (b - a) / 0.64 / 2
            mid = (a + b) / 2
            if i == 0: box[1], box[3] = int(max(0, mid - half)), int(min(h, mid + half))
            else:      box[0], box[2] = int(max(0, mid - half)), int(min(w, mid + half))
        tile = c.crop(tuple(box)).resize((96, 96), Image.LANCZOS)
        if i >= 2:
            tile = _orient_corner(tile, {2: "NE", 3: "NW", 4: "SE", 5: "SW"}[i])
        out.paste(tile, (i * 96, 0))
    return out


def _corner_edges(tile):
    """Les deux bords (N, S, E, O) touchés par le chemin d'une tuile de virage."""
    px = tile.convert("RGB").load()
    w, h = tile.size

    def mean(pts):
        return [sum(px[x, y][k] for x, y in pts) / len(pts) for k in range(3)]

    q = max(4, w // 10)
    ref = mean([(x, y) for x0, y0 in ((0, 0), (w - q, 0), (0, h - q), (w - q, h - q))
                for x in range(x0, x0 + q) for y in range(y0, y0 + q)])
    mid = range(w // 3, 2 * w // 3)
    edges = {"N": [(x, 1) for x in mid], "S": [(x, h - 2) for x in mid],
             "W": [(1, y) for y in mid], "E": [(w - 2, y) for y in mid]}
    dist = {k: sum(abs(a - b) for a, b in zip(mean(v), ref)) for k, v in edges.items()}
    vert = "N" if dist["N"] > dist["S"] else "S"
    hor = "E" if dist["E"] > dist["W"] else "W"
    return vert + hor


def _orient_corner(tile, want):
    """Retourne une tuile de virage mal orientée par Gemini (miroir horizontal et/ou vertical)."""
    from PIL import ImageOps
    got = _corner_edges(tile)
    if got[0] != want[0]:
        tile = ImageOps.flip(tile)
    if got[1] != want[1]:
        tile = ImageOps.mirror(tile)
    return tile


def process_groundvar(raw):
    """2×2 variantes de sol → 4 textures raccordables à l'échelle des autres textures."""
    from PIL import Image
    cells = _cells(raw.convert("RGBA"), 2, 2)
    side = 204
    out = Image.new("RGBA", (side * 4, side))
    for i, c in enumerate(cells):
        sq = min(c.size)
        c = c.crop((0, 0, sq, sq)).resize((510, 510), Image.LANCZOS)
        out.paste(_tileable(c).resize((side, side), Image.LANCZOS), (i * side, 0))
    return out


def process_pools(raw):
    """2 bassins (cratère, crevasse) → 2 sprites aux bords fondus."""
    from PIL import Image
    a, b = _cells(raw.convert("RGBA"), 2, 1)
    w, h = a.size
    crater = _fade(a.crop((int(w * .08), int(h * .1), int(w * .92), int(h * .92))).resize((160, 156), Image.LANCZOS), 0.35)
    w, h = b.size
    crev = _fade(b.crop((int(w * .2), int(h * .12), int(w * .86), int(h * .88))).resize((132, 160), Image.LANCZOS), 0.35)
    return crater, crev


def process_gates(raw, clear_corner=True):
    """2 portes sur fond magenta → 2 sprites détourés de 128 px de haut."""
    from PIL import Image
    w, h = raw.size
    outs = []
    for half in (raw.crop((0, 0, w // 2, h)), raw.crop((w // 2, 0, w, h))):
        g = crop_to_content(chroma_key(half), clear_corner)
        g = g.resize((round(g.width * 128 / g.height), 128), Image.LANCZOS)
        g.putalpha(g.getchannel("A").point(lambda v: 255 if v > 110 else 0))
        outs.append(g)
    return outs


def process(raw, name, clear_corner=True):
    """Image brute → asset final transparent, à la taille exacte attendue par le jeu."""
    from PIL import Image
    rel, size, _ = CATALOG[name]
    tiles_dir = ASSETS / "tiles"
    tiles_dir.mkdir(parents=True, exist_ok=True)
    if name.endswith("_road"):
        process_road(raw).save(ASSETS / rel)
        return ASSETS / rel
    if name.endswith("_sol"):
        process_groundvar(raw).save(ASSETS / rel)
        return ASSETS / rel
    if name in {n for n, _ in POOLS.values()}:
        theme = rel.split("/")[1].split("_")[0]
        a, b = process_pools(raw)
        a.save(tiles_dir / f"{theme}_pool1.png")
        b.save(tiles_dir / f"{theme}_pool2.png")
        return tiles_dir / f"{theme}_pool1.png"
    if name.endswith("_portes"):
        theme = name.split("_")[0]
        entry, exit_ = process_gates(raw, clear_corner)
        entry.save(tiles_dir / f"{theme}_gate_entry.png")
        exit_.save(tiles_dir / f"{theme}_gate_exit.png")
        return tiles_dir / f"{theme}_gate_entry.png"
    if name.startswith("tiles_"):
        out = ASSETS / rel
        out.parent.mkdir(parents=True, exist_ok=True)
        process_tiles(raw, size).save(out)
        return out
    img = crop_to_content(chroma_key(raw), clear_corner)
    packed = repack_grid(img, *GRIDS[name], size) if name in GRIDS else None
    if name in GRIDS and packed is None:
        print(f"  ⚠  {name} : grille {GRIDS[name][0]}x{GRIDS[name][1]} non détectée, image simplement redimensionnée")
    img = packed if packed is not None else img.resize(size, Image.LANCZOS)
    # Pixels semi-transparents résiduels : tout ou rien, pour un rendu pixel art propre
    img.putalpha(img.getchannel("A").point(lambda a: 255 if a > 110 else 0))
    out = ASSETS / rel
    out.parent.mkdir(parents=True, exist_ok=True)
    img.save(out)
    return out


def import_folder(folder, clear_corner=True):
    from PIL import Image
    folder = Path(folder).expanduser()
    if not folder.is_dir():
        sys.exit(f"Dossier introuvable : {folder}")
    files = [f for f in folder.iterdir() if f.suffix.lower() in (".png", ".jpg", ".jpeg", ".webp")]
    done = 0
    for name in CATALOG:
        # le plus récent des fichiers dont le nom contient le nom de l'asset
        matches = sorted((f for f in files if name in f.stem.lower()), key=lambda f: f.stat().st_mtime)
        if not matches:
            continue
        src = matches[-1]
        out = process(Image.open(src), name, clear_corner)
        print(f"  ✅ {src.name} → {out.relative_to(ROOT)}")
        done += 1
    if not done:
        print("  Aucune image trouvée. Renomme tes images avec le nom de l'asset, ex. goblin_walk.png")
        print("  Noms possibles : " + ", ".join(CATALOG))
    else:
        print(f"\n{done} asset(s) importé(s). Reconstruis le jeu : build.bat (Windows) ou bash build.sh")


def copy_prompt(name):
    rel, size, prompt = CATALOG[name]
    text = prompt + STYLE
    try:
        import subprocess
        if sys.platform.startswith("win"):
            subprocess.run("clip", input=text.encode("utf-16-le"), check=True, shell=True)
        elif sys.platform == "darwin":
            subprocess.run("pbcopy", input=text.encode(), check=True)
        else:
            subprocess.run(["xclip", "-selection", "clipboard"], input=text.encode(), check=True)
        print(f"📋 Prompt « {name} » copié. Colle-le dans https://gemini.google.com (Ctrl+V)")
        print(f"   Puis télécharge l'image et nomme-la {name}.png")
    except Exception:
        print(text)


def write_prompts_file():
    lines = ["# Prompts Gemini — Siege of Aldoria", "",
             "Colle un prompt dans gemini.google.com, télécharge l'image et nomme-la `<nom>.png`,",
             "puis lance `python tools/gemini_assets.py --import <dossier>` (ou `tools/assets.bat`).", ""]
    for n, (rel, size, prompt) in CATALOG.items():
        lines += [f"## {n}", f"Fichier : `assets/{rel}` — {size[0]}×{size[1]} px", "", "```", prompt + STYLE, "```", ""]
    out = Path(__file__).resolve().parent / "PROMPTS_GEMINI.md"
    out.write_text("\n".join(lines), encoding="utf-8")
    print(f"  ✅ {out.relative_to(ROOT)}")


def generate(client, model, name, force=False):
    from PIL import Image
    from google.genai import types

    rel, size, prompt = CATALOG[name]
    out = ASSETS / rel
    if out.exists() and not force:
        print(f"  ⏭  {name} existe déjà ({out.relative_to(ROOT)}) — --force pour régénérer")
        return
    full = prompt + STYLE + f" Format final visé : {size[0]}x{size[1]} pixels."
    print(f"  🎨 {name} … ({model})")
    resp = client.models.generate_content(
        model=model, contents=full,
        config=types.GenerateContentConfig(response_modalities=["IMAGE", "TEXT"]))

    data = None
    for cand in resp.candidates or []:
        for part in (cand.content.parts if cand.content else []) or []:
            if getattr(part, "inline_data", None) and part.inline_data.data:
                data = part.inline_data.data
                break
        if data:
            break
    if not data:
        text = getattr(resp, "text", "") or ""
        print(f"  ❌ {name} : aucune image renvoyée. {text[:200]}")
        return

    RAW.mkdir(parents=True, exist_ok=True)
    raw = Image.open(io.BytesIO(data))
    raw.save(RAW / f"{name}.png")
    out = process(raw, name, clear_corner=False)
    print(f"  ✅ {name} → {out.relative_to(ROOT)}")


def main():
    ap = argparse.ArgumentParser(description="Génère les assets du jeu avec Gemini.")
    ap.add_argument("names", nargs="*", help="assets à générer (voir --list)")
    ap.add_argument("--all", action="store_true", help="générer tous les assets")
    ap.add_argument("--list", action="store_true", help="lister les assets")
    ap.add_argument("--prompts", action="store_true", help="afficher les prompts sans appeler l'API")
    ap.add_argument("--copy", metavar="NOM", help="copier le prompt d'un asset dans le presse-papiers")
    ap.add_argument("--import", dest="import_dir", metavar="DOSSIER",
                    help="importer les images téléchargées depuis Gemini (nommées comme l'asset)")
    ap.add_argument("--keep-corner", action="store_true",
                    help="ne pas effacer le coin bas-droit (filigrane Gemini) à l'import")
    ap.add_argument("--write-prompts", action="store_true", help="écrire tools/PROMPTS_GEMINI.md")
    ap.add_argument("--force", action="store_true", help="écraser les fichiers existants")
    ap.add_argument("--model", default=DEFAULT_MODEL, help=f"modèle image (défaut : {DEFAULT_MODEL})")
    args = ap.parse_args()

    if args.write_prompts:
        return write_prompts_file()
    if args.import_dir:
        try:
            import PIL  # noqa: F401
        except ImportError:
            sys.exit("Installe Pillow : pip install pillow")
        return import_folder(args.import_dir, not args.keep_corner)
    if args.copy:
        if args.copy not in CATALOG:
            sys.exit(f"Asset inconnu : {args.copy} — voir --list")
        return copy_prompt(args.copy)

    names = list(CATALOG) if args.all else args.names
    unknown = [n for n in names if n not in CATALOG]
    if unknown:
        sys.exit(f"Asset(s) inconnu(s) : {', '.join(unknown)} — voir --list")

    if args.list or (not names and not args.prompts):
        for n, (rel, size, _) in CATALOG.items():
            print(f"  {n:15s} {size[0]}x{size[1]:<4d} → assets/{rel}")
        return
    if args.prompts:
        for n in names or CATALOG:
            rel, size, prompt = CATALOG[n]
            print(f"=== {n}  ({size[0]}x{size[1]} → assets/{rel}) ===\n{prompt}{STYLE}\n")
        return

    key = os.environ.get("GEMINI_API_KEY") or os.environ.get("GOOGLE_API_KEY")
    if not key:
        sys.exit("Définis GEMINI_API_KEY (clé gratuite sur https://aistudio.google.com/apikey)")
    try:
        from google import genai
    except ImportError:
        sys.exit("pip install google-genai pillow")
    client = genai.Client(api_key=key)
    for n in names:
        try:
            generate(client, args.model, n, args.force)
        except Exception as e:  # on continue avec les autres assets
            print(f"  ❌ {n} : {e}")
    print("\nRelance ensuite : bash build.sh  (les sprites sont intégrés au JAR)")


if __name__ == "__main__":
    main()
