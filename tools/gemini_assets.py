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

CLEAN = (
    "Le personnage tient entièrement dans sa case, sans toucher ni dépasser les cases voisines, avec un espace vide autour. "
    "Contours nets et opaques : aucun halo flou, aucune fumée, aucune particule détachée. "
    "Aucune teinte rose, violette ou magenta sur le personnage. "
)

# nom -> (chemin dans assets/, taille finale (w, h), prompt)
CATALOG = {
    "goblin_walk": ("enemies/goblin_walk.png", (512, 256),
        WALK_SHEET + "Personnage : petit gobelin vert maigre aux grandes oreilles pointues, haillons bruns, "
        "dague rouillée à la main, air sournois. "),
    "troll_walk": ("enemies/troll_walk.png", (512, 256),
        WALK_SHEET + "Personnage : énorme troll de pierre gris-brun, peau rocheuse avec mousse, défenses blanches, "
        "massue de pierre, démarche lourde. "),
    "wolf_walk": ("enemies/wolf_walk.png", (512, 256),
        WALK_SHEET + "Personnage : loup gris efflanqué et affamé, côtes visibles, pelage hirsute gris-brun, ventre plus clair, yeux jaunes, oreilles dressées, langue pendante, quatre pattes en course allongée, sans collier, sans cavalier. " + CLEAN),
    "shaman_walk": ("enemies/shaman_walk.png", (512, 256),
        WALK_SHEET + "Personnage : vieux chamane gobelin à la peau verte, voûté, coiffe d'os et de cornes, robe rapiécée bleu canard, colliers d'os, long bâton de bois mort surmonté d'un petit cristal vert ; il tient toujours le bâton de la même main. " + CLEAN),
    "scorpion_walk": ("enemies/scorpion_walk.png", (512, 256),
        WALK_SHEET + "Personnage : scorpion géant des sables, carapace ocre et brun orangé, deux grosses pinces en avant, queue recourbée au-dessus du dos avec un dard rouge sombre, huit pattes qui bougent en alternance. " + CLEAN),
    "wisp_walk": ("enemies/wisp_walk.png", (512, 256),
        WALK_SHEET.replace("marche", "flottement") + "Personnage : feu follet, âme d'un druide : flamme flottante bleu-vert au cœur presque blanc, deux yeux sombres et tristes, bois de cerf faits de la même flamme, sans jambes ni bras ; la flamme ondule d'une image à l'autre. " + CLEAN),
    "skeleton_walk": ("enemies/skeleton_walk.png", (512, 256),
        WALK_SHEET + "Personnage : squelette guerrier aux os ivoire salis de terre, orbites noires avec une petite lueur verte, casque de fer fendu, lambeaux de cape brune, épée rouillée à la main, aucun bouclier. " + CLEAN),
    "shieldbearer_walk": ("enemies/shieldbearer_walk.png", (512, 256),
        WALK_SHEET + "Personnage : orc massif à la peau verte en armure lourde de fer sombre, casque à cornes courtes, défenses, épée courte à la main, SANS AUCUN BOUCLIER, l'autre bras replié devant le torse. " + CLEAN),
    "golem_walk": ("enemies/golem_walk.png", (512, 256),
        WALK_SHEET + "Personnage : golem trapu de basalte gris très sombre, bras énormes qui touchent presque le sol, petite tête enfoncée dans les épaules, fissures de lave orange vif sur tout le corps, yeux de braise, démarche lourde. " + CLEAN),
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
}

# Portraits des dialogues, dans l'ordre de la planche (noms : story/Story.java, enum Speaker)
PORTRAITS = ("edric", "maelle", "oswin", "berthe", "isaure", "urzak")
CATALOG["portraits"] = ("ui/portrait_edric.png", (0, 0),
    "Planche de 3 colonnes × 2 lignes de portraits en buste (tête et épaules), de face légèrement tournés vers la droite, "
    "même taille et même cadrage, bien séparés les uns des autres, dans cet ordre exact. "
    "Ligne 1 : un roi d'une quarantaine d'années, barbe courte, cernes, couronne d'or simple, cape bleue et or ; "
    "une capitaine des rangers, cheveux tressés, capuche verte, arc dans le dos, regard dur ; "
    "un vieux druide, longue barbe grise mêlée de feuilles, bois de cerf, robe brune et verte. "
    "Ligne 2 : une ingénieure robuste, lunettes de protection sur le front, visage noirci de poudre, tablier de cuir, sourire en coin ; "
    "une archiviste mage, cheveux gris argent en chignon, robe bleu nuit, livre serré contre elle ; "
    "un vieux chef orc à la peau verte, défense cassée, épaulières de fer usées, regard fatigué. "
    "Ce sont des bustes, pas des personnages en pied. Aucun vêtement ni accessoire rose, violet ou magenta. ")

# ── Cartes : un « pack » par thème ─────────────────────────────────────────
# Style des planches de carte : opaques, vue de dessus, sans magenta (sauf les portes).
MAP_STYLE = (
    " Image au format paysage. Pixel art 2D, style jeu tower defense médiéval-fantastique, vue de dessus "
    "légèrement inclinée, contours sombres nets, palette limitée et saturée, éclairage venant du haut à gauche. "
    "Tuiles OPAQUES qui remplissent toute leur case, SANS fond magenta, sans texte, sans cadre, sans quadrillage visible."
)
MAP_THEMES = {
    # thème: (niveaux, sol, chemin, décor, eau, variantes de sol, bassins, portail d'entrée, porte de sortie)
    "forest": ("1-2", "herbe verte luxuriante", "chemin de terre battue bordé d'herbe", "un arbre feuillu",
               "eau d'étang claire", "fleurs, cailloux, souche, champignons",
               "un étang aux berges herbeuses, un ruisseau vertical",
               "une arche de pierres runiques envahie de racines avec un vortex vert",
               "une porte fortifiée en pierre grise avec tourelles et bannières bleues"),
    "desert": ("3", "sable doré ondulé", "piste de terre ocre dans le sable", "un rocher de grès",
               "eau turquoise d'oasis", "ossements, ruines de colonnes, cactus, buissons secs",
               "une oasis entourée de palmiers, un oued vertical",
               "un portail de grès gravé de hiéroglyphes avec un vortex doré",
               "une porte fortifiée en grès avec tourelles et bannières bleues"),
    "swamp": ("4", "boue et herbes de marais sombres", "chemin de planches et de terre détrempée",
              "un arbre mort tordu couvert de mousse", "eau de marais verdâtre",
              "nénuphars fanés, champignons phosphorescents, souches pourries, ossements",
              "une mare boueuse aux roseaux, un bras de marais vertical",
              "une arche de racines noires suintantes avec un vortex vert poison",
              "une porte de bois et de pierre moussue avec tourelles et bannières bleues"),
    "fortress": ("5", "dalles de pierre grise d'une cour de forteresse", "route pavée de gros pavés gris",
                 "un tas de gravats et de boulets", "eau sombre de douves",
                 "dalles fissurées, boulets de canon, armes brisées, débris de remparts",
                 "un bassin de douves aux bords maçonnés, une rigole d'eau verticale",
                 "une brèche dans un rempart effondré avec un vortex violet",
                 "la grande porte de la forteresse royale avec herse, tourelles et bannières bleues"),
    "volcano": ("6", "roche volcanique sombre et fissurée", "chemin pavé de basalte avec bordures",
                "un arbre mort calciné", "lave en fusion", "fissures de lave, crânes, ruines, souche calcinée",
                "un cratère rocheux rempli de lave, une crevasse de magma verticale",
                "une arche de basalte ornée de crânes avec un vortex de lave",
                "une porte fortifiée en pierre grise avec tourelles et bannières bleues"),
}
POOL_NAMES = {t: ("volcano_lave" if t == "volcano" else f"{t}_eau") for t in MAP_THEMES}
for theme, (lv, sol, road, deco, eau, var, pools, entry, exit_) in MAP_THEMES.items():
    th = f"Thème : carte du niveau {lv}. "
    CATALOG[f"tiles_{theme}"] = (f"tiles/{theme}_ground.png", (0, 0),
        "Quatre carrés côte à côte, chacun rempli entièrement d'une seule texture unie, sans bord ni virage "
        f"(le jeu dessine lui-même les angles) : {sol} ; {road.split(' bord')[0]} ; {deco} posé sur ce sol ; {eau}. " + th)
    CATALOG[f"{theme}_road"] = (f"tiles/{theme}_road.png", (576, 96),
        "Planche de 3 colonnes × 2 lignes de tuiles carrées, le chemin occupe le centre de chaque tuile sur 40 % "
        "de sa largeur et touche les bords en leur milieu : ligne 1 : horizontal (gauche-droite), vertical (haut-bas), "
        "virage haut→droite ; ligne 2 : virage haut→gauche, virage bas→droite, virage bas→gauche. "
        f"Chemin : {road} ; autour : {sol}. " + th)
    CATALOG[f"{theme}_sol"] = (f"tiles/{theme}_groundvar.png", (816, 204),
        f"Planche de 2 × 2 carrés du même sol ({sol}), raccordables, chacun avec quelques détails discrets et "
        f"dispersés : {var}. " + th)
    CATALOG[POOL_NAMES[theme]] = (f"tiles/{theme}_pool1.png", (0, 0),
        f"Deux carrés côte à côte, entourés de sol ({sol}) : à gauche {pools.split(', ')[0]}, "
        f"à droite {pools.split(', ')[1]}. " + th)
    CATALOG[f"{theme}_portes"] = (f"tiles/{theme}_gate_entry.png", (0, 0),
        f"Deux sprites côte à côte : à gauche {entry} (portail d'entrée des ennemis), à droite {exit_} "
        "(sortie, le royaume à défendre). " + th)

MAP_SHEETS = {n for n in CATALOG if n.startswith("tiles_") or n.endswith(("_road", "_sol")) or n in POOL_NAMES.values()}


CATALOG["swamp_objets"] = ("tiles/swamp_obj_dead_tree.png", (0, 0),
    "Planche de 8 colonnes × 5 lignes de petits décors de marais, un seul objet par case, tous à la même échelle, "
    "bien séparés les uns des autres, sans cadre ni grille visible. "
    "Ligne 1 : souche creuse, tronc couché, tronc brisé à champignons, souche à grosses racines, souche moussue, "
    "tas de rondins, tronc couché dans l'eau, arbre mort moussu. "
    "Ligne 2 : champignons bleus lumineux, champignons rouges, champignons verts, tronc à polypores, champignons violets, "
    "champignon géant, petits champignons lumineux, second tronc à polypores. "
    "Ligne 3 : crâne, crâne à cornes, crâne de cerf, cage thoracique, os épars, tas d'os, crâne sur un pieu, mâchoire. "
    "Ligne 4 : tonneau, barque, clôture brisée, panneau de bois, totem, caisse, pieux d'amarrage, ponton cassé. "
    "Ligne 5 : roseaux, rocher à racines, nénuphars, ronces, lanterne sur potence, croix d'os, jarre brisée, flaque. ")


CATALOG["fortress_objets"] = ("tiles/fortress_obj_tent.png", (0, 0),
    "Planche de 8 colonnes × 5 lignes de petits décors de château assiégé, un seul objet par case, tous à la même échelle, "
    "bien séparés les uns des autres, sans cadre ni grille visible. "
    "Ligne 1 : gravats, mur en ruine, colonne, obélisque, pieux croisés, sacs de sable, pile de blocs, statue de chevalier. "
    "Ligne 2 : boulets empilés, canon, roue brisée, bélier, tonneau à corde, tonneau, caisse ferrée, charrette. "
    "Ligne 3 : râtelier d'armes, épée dans la pierre, boucliers bleus, lances croisées, mannequin de paille, casque et cuirasse, "
    "arbalète, enclume. "
    "Ligne 4 : bannière bleue, drapeau déchiré, brasero, torche sur pied, lanterne sur potence, cloche, panneau d'affichage, puits. "
    "Ligne 5 : tente rayée, table à cartes, banc, seau, fût couché, grille d'égout, boulet à chaîne, caisse de munitions. ")


CATALOG["forest_objets"] = ("tiles/forest_obj_tent.png", (0, 0),
    "Planche de 8 colonnes × 5 lignes de petits décors de forêt, un seul objet par case, tous à la même échelle, "
    "bien séparés les uns des autres, sans cadre ni grille visible. "
    "Ligne 1 : souche, tronc couché, arbre brisé, buisson fleuri, rocher moussu, tas de rondins, champignons bruns, fougère. "
    "Ligne 2 : feu de camp éteint, banc en rondin, tonneau, caisse, charrette, panneau, séchoir de chasse, tente de toile. "
    "Ligne 3 : clôture, pieux croisés, piège à mâchoires, cailloux et fronde, sacs de grain, cible, râtelier d'arcs, ronces. "
    "Ligne 4 : pierre gravée, statue brisée, arche en ruine, autel, lanterne, puits, totem hibou et ours, jarre fêlée. "
    "Ligne 5 : crâne de cerf, fagot, petit pont, souche creuse, amanites, herbes fleuries, brouette, ruche sur une branche. ")
CATALOG["desert_objets"] = ("tiles/desert_obj_tent.png", (0, 0),
    "Planche de 8 colonnes × 5 lignes de petits décors de désert, un seul objet par case, tous à la même échelle, "
    "bien séparés les uns des autres, sans cadre ni grille visible. "
    "Ligne 1 : cactus, cactus boule, buisson sec, palmier, rocher rouge, cairn, dune avec un os, arbre mort. "
    "Ligne 2 : colonne brisée, bloc sculpté, arche, obélisque, sarcophage, statue de chacal, jarre cassée, ruines. "
    "Ligne 3 : tente rayée, tapis et ballots, amphore, panier de dattes, caisse, tonneau, feu de camp éteint, clôture. "
    "Ligne 4 : sacs de sable, pieux croisés, cible, râtelier d'armes, boucliers, lance plantée, tas de pierres, crâne à cornes. "
    "Ligne 5 : crâne, cage thoracique, os croisés, mâchoire, puits couvert, panneau, jarre, ossements enfouis. ")
CATALOG["volcano_objets"] = ("tiles/volcano_prop1.png", (0, 0),
    "Planche de 8 colonnes × 5 lignes de petits décors de volcan, un seul objet par case, tous à la même échelle, "
    "bien séparés les uns des autres, sans cadre ni grille visible. "
    "Ligne 1 : souche calcinée, tronc couché, arbre mort, rocher fissuré de lave, éboulis, cristaux noirs, petit volcan, trou de lave. "
    "Ligne 2 : crâne noirci, crâne à cornes, tas de crânes, cage thoracique, crâne sur une pique, squelette, mâchoire, os croisés. "
    "Ligne 3 : pieux de fer, mur en ruine, pilier au crâne, grille, râtelier d'armes, enclume, boucliers, boulets. "
    "Ligne 4 : brasero, torche, lanterne, autel aux crânes, gargouille, cloche, tonneau, puits de lave. "
    "Ligne 5 : caisse, fût, table à cartes, boulet à chaîne, épée dans la roche, panneau, tente, jarres brisées. ")


def full_prompt(name):
    """Prompt complet : style « sprite sur magenta » ou style « tuiles de carte opaques »."""
    prompt = CATALOG[name][2]
    if name == "portraits":
        return prompt + STYLE.replace("vue de trois-quarts, posée au sol légèrement inclinée (3/4), ", "")
    return prompt + (MAP_STYLE if name in MAP_SHEETS else STYLE)


def size_label(size):
    return f"{size[0]}×{size[1]} px" if size[0] else "taille libre"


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


def _tileable(img, shift=(0.5, 0.5)):
    """Rend une texture raccordable : les bords reprennent le centre de l'image décalée (d'une demi-taille par défaut)."""
    from PIL import Image, ImageChops
    w, h = img.size
    shifted = ImageChops.offset(img, int(w * shift[0]), int(h * shift[1]))
    mask = Image.new("L", (w, h))
    mp = mask.load()
    for y in range(h):
        wy = 1 - abs(2 * y / (h - 1) - 1)
        for x in range(w):
            m = min(1 - abs(2 * x / (w - 1) - 1), wy) * 2.5
            m = max(0.0, min(1.0, m))
            mp[x, y] = int(255 * m * m * (3 - 2 * m))
    return Image.composite(img, shifted, mask)


# Agrandissement du sol principal, quand ses motifs seraient plus petits que ceux de la planche <thème>_sol
GROUND_ZOOM = {"volcano": 1.6, "swamp": 1.6}


# Thèmes dallés : le sol est un quadrillage de dalles, ramenées à la taille d'une case du jeu (48 px)
SLAB_THEMES = {"fortress"}
CELL = 48


def _slabs(img, n):
    """Découpe un dallage régulier en dalles de n px : {(ligne, colonne): image}."""
    return {(r, c): img.crop((c * n, r * n, (c + 1) * n, (r + 1) * n))
            for r in range(img.height // n) for c in range(img.width // n)}


def _drop_specks(mask, smallest):
    """Efface d'un masque noir et blanc les taches de moins de smallest pixels."""
    from PIL import ImageDraw
    px = mask.load()
    for y in range(mask.height):
        for x in range(mask.width):
            if px[x, y] != 255:
                continue
            before = mask.histogram()[128]
            ImageDraw.floodfill(mask, (x, y), 128)
            size = mask.histogram()[128] - before
            ImageDraw.floodfill(mask, (x, y), 64 if size >= smallest else 0)
            px = mask.load()
    return mask.point(lambda v: 255 if v == 64 else 0)


def _cutout(img, bare, box=None, threshold=16, smallest=60):
    """Détoure ce qui dépasse d'un fond connu : garde les pixels qui diffèrent de la même image sans objet."""
    from PIL import Image, ImageChops, ImageFilter
    box = box or (0, 0, *img.size)
    img, bare = img.convert("RGB").crop(box), bare.convert("RGB").crop(box)
    r, g, b = ImageChops.difference(img, bare).split()
    m = ImageChops.lighter(ImageChops.lighter(r, g), b).point(lambda v: 255 if v > threshold else 0)
    m = m.filter(ImageFilter.MedianFilter(5))                                       # joints et grain du sol
    m = _drop_specks(m, smallest)
    m = m.filter(ImageFilter.MaxFilter(9)).filter(ImageFilter.MinFilter(9))        # trous dans l'objet
    out = img.convert("RGBA")
    out.putalpha(m)
    return out.crop(m.getbbox())


def process_slab_tiles(raw, theme):
    """Comme process_tiles, pour un thème dallé : sol de 4 × 4 dalles et décor détouré (le sol nu sert de fond connu)."""
    from PIL import Image
    raw = raw.convert("RGBA")
    n = raw.height
    raw = raw.resize((4 * n, n), Image.LANCZOS)
    tiles_dir = ASSETS / "tiles"
    ground = raw.crop((0, 0, n, n))
    court = _tone(_soften(ground), 1, COURT_GAINS).convert("RGB")
    court.resize((4 * CELL, 4 * CELL), Image.LANCZOS).save(tiles_dir / f"{theme}_ground.png")
    for name, i in (("path", 1), ("water", 3)):
        t = _tileable(raw.crop((i * n + n // 50, n // 50, (i + 1) * n - n // 50, n - n // 50)))
        t.resize((2 * CELL, 2 * CELL), Image.LANCZOS).save(tiles_dir / f"{theme}_{name}.png")
    deco = _cutout(raw.crop((2 * n, 0, 3 * n, n)), ground)
    deco.thumbnail((96, 96), Image.LANCZOS)
    square = Image.new("RGBA", (96, 96))
    square.paste(deco, ((96 - deco.width) // 2, 96 - deco.height))   # pied en bas de la case
    square.save(tiles_dir / f"{theme}_deco.png")
    return tiles_dir / f"{theme}_ground.png"


def process_tiles(raw, theme):
    """4 carrés (sol, chemin, décor, eau) → <thème>_ground/_path/_deco/_water.png.
    Sol, chemin et eau deviennent des textures raccordables à l'échelle commune (40 %)."""
    from PIL import Image
    if theme in SLAB_THEMES:
        return process_slab_tiles(raw, theme)
    raw = raw.convert("RGBA").resize((1024, 256), Image.LANCZOS)
    tiles_dir = ASSETS / "tiles"

    def tex(box, zoom=1.0):
        t = _tileable(raw.crop(box))
        return t.resize((round(t.width * 0.4 * zoom), round(t.height * 0.4 * zoom)), Image.LANCZOS)

    tex((18, 18, 238, 238), GROUND_ZOOM.get(theme, 1.0)).save(tiles_dir / f"{theme}_ground.png")
    tex((276, 30, 492, 226)).save(tiles_dir / f"{theme}_path.png")
    tex((786, 18, 1006, 238)).save(tiles_dir / f"{theme}_water.png")
    _fade(raw.crop((532, 10, 748, 226)).resize((96, 96), Image.LANCZOS), 0.3).save(tiles_dir / f"{theme}_deco.png")
    return tiles_dir / f"{theme}_ground.png"


def _trim_separators(cell, limit=0.04, light=200):
    """Retire les traits blancs que Gemini dessine parfois entre les cases d'une planche."""
    from PIL import Image
    g = cell.convert("L")
    w, h = cell.size

    def border(line):
        n = max(3, int(len(line) * limit))
        hits = [i for i in range(n) if line[i] > light]
        return hits[-1] + 3 if hits else 0   # + 2 px de transition floue
    col = g.resize((w, 1), Image.BOX).load()
    row = g.resize((1, h), Image.BOX).load()
    xs, ys = [col[x, 0] for x in range(w)], [row[0, y] for y in range(h)]
    return cell.crop((border(xs), border(ys), w - border(xs[::-1]), h - border(ys[::-1])))


def _cells(raw, cols, rows):
    w, h = raw.size
    return [_trim_separators(raw.crop((c * w // cols, r * h // rows, (c + 1) * w // cols, (r + 1) * h // rows)))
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


def _clean_margins(cell, axis):
    """Tuile droite : si un des deux côtés du chemin est « sale » (bout d'un autre chemin, encoche d'herbe…),
    on le remplace par le miroir du côté propre, pour éviter l'effet « fermeture éclair » case après case."""
    from PIL import ImageOps
    a, b = _band(cell, axis)
    w, h = cell.size
    n = h if axis == 0 else w
    px = cell.convert("RGB").load()

    def roughness(lo, hi):
        # variation de couleur le long du chemin, dans la marge [lo, hi)
        if hi - lo < 2:
            return 0
        tot = 0
        for i in range(lo, hi):
            line = [px[j, i] if axis == 0 else px[i, j] for j in range(0, (w if axis == 0 else h), 6)]
            m = [sum(p[k] for p in line) / len(line) for k in range(3)]
            tot += sum(sum(abs(p[k] - m[k]) for k in range(3)) for p in line) / len(line)
        return tot / (hi - lo)

    r1, r2 = roughness(0, a), roughness(b + 1, n)
    if max(r1, r2) < 1.35 * min(r1, r2) or min(a, n - b - 1) < 4:
        return cell
    flipped = ImageOps.flip(cell) if axis == 0 else ImageOps.mirror(cell)
    out = cell.copy()
    mid = (a + b) // 2
    if r1 > r2:   # côté haut/gauche sale → on y recopie le bas/droite en miroir
        box = (0, 0, w, mid) if axis == 0 else (0, 0, mid, h)
    else:
        box = (0, mid, w, h) if axis == 0 else (mid, 0, w, h)
    out.paste(flipped.crop(box), box[:2])
    return out


def _tileable_axis(img, axis):
    """Raccord sans couture dans le sens du chemin uniquement (0 : horizontal, 1 : vertical)."""
    from PIL import Image, ImageChops
    w, h = img.size
    shifted = ImageChops.offset(img, w // 2 if axis == 0 else 0, h // 2 if axis == 1 else 0)
    mask = Image.new("L", (w, h))
    mp = mask.load()
    n = w if axis == 0 else h
    for y in range(h):
        for x in range(w):
            t = (x if axis == 0 else y) / (n - 1)
            m = max(0.0, min(1.0, (1 - abs(2 * t - 1)) * 3.0))
            mp[x, y] = int(255 * m * m * (3 - 2 * m))
    return Image.composite(img, shifted, mask)


# Largeur de la route (bordures comprises) quand le sol est trop proche d'elle pour la mesurer, en fractions de la case
ROAD_BAND = {"fortress": (0.253, 0.752)}


def _tone(img, gamma, gains, sat=1.0):
    """Retouche d'une planche : gamma < 1 éclaircit les tons moyens, un gain par canal (chaud / froid), saturation."""
    from PIL import Image, ImageEnhance
    img = img.convert("RGBA")
    a = img.getchannel("A")
    rgb = ImageEnhance.Color(img.convert("RGB")).enhance(sat)
    bands = [c.point([min(255, round(255 * k * (v / 255) ** gamma)) for v in range(256)]) for c, k in zip(rgb.split(), gains)]
    return Image.merge("RGBA", bands + [a])


def _soften(img, dark=0.62, light=0.8):
    """Baisse le contraste d'un sol autour de son ton moyen : dark règle les joints sombres, light les arêtes claires."""
    from PIL import Image, ImageStat
    img = img.convert("RGB")
    return Image.merge("RGB", [c.point([round(m + (v - m) * (dark if v < m else light)) for v in range(256)])
                               for c, m in zip(img.split(), ImageStat.Stat(img).median)])


# Contraste sol / chemin : (gamma, gains rouge-vert-bleu, saturation) par planche
TONES = {
    "tiles_swamp": (0.95, (1.04, 1.05, 1.07), .72), "swamp_eau": (0.95, (1.04, 1.05, 1.07), .72),   # boue sombre et terne
    "swamp_road": (0.85, (1.34, 1.25, 1.10), .88),                                             # planches claires et chaudes
    "volcano_road": (1.0, (1.15, 1.15, 1.15), 1.0),                                            # pavé détaché de la roche
    "fortress_road": (1.10, (1.27, 1.19, 1.03), .9),                                           # pavé clair et chaud
}
COURT_GAINS = (.76, .78, .83)      # dalles de la cour, plus sombres et plus froides que la route
# Part de la case occupée par la route, bordures comprises
ROAD_FILL = {"swamp": 0.80}
# Routes pavées à bordure de pierre : embranchements joints le long d'un rang de pavés, avec une borne aux angles
STONE_ROADS = {"volcano", "fortress"}


def process_road(raw, band=None, fill=0.64, stone=False):
    """3×2 tuiles de chemin → 6 cases de 96 px, recadrées au centre (le chemin y fait ~70 % de la case).
    Les tuiles droites sont recalées sur la largeur réelle de leur chemin pour se raccorder aux virages."""
    from PIL import Image
    out = Image.new("RGBA", (576, 96))
    halves = []
    for i, c in enumerate(_cells(raw.convert("RGBA"), 3, 2)):
        w, h = c.size
        box = [int(w * 0.21), int(h * 0.21), int(w * 0.79), int(h * 0.79)]
        if i in (0, 1):
            if band:
                a, b = (v * (h if i == 0 else w) for v in band)
            else:
                c = _clean_margins(c, 0 if i == 0 else 1)
                a, b = _band(c, 0 if i == 0 else 1)
            half = (b - a) / fill / 2
            halves.append(half / (h if i == 0 else w))
            mid = (a + b) / 2
            if i == 0: box[1], box[3] = int(max(0, mid - half)), int(min(h, mid + half))
            else:      box[0], box[2] = int(max(0, mid - half)), int(min(w, mid + half))
        else:
            # Virages au même cadrage que les droites, pour que les bordures se rejoignent
            k = min(0.5, sum(halves) / len(halves))
            box = [int(w * (0.5 - k)), int(h * (0.5 - k)), int(w * (0.5 + k)), int(h * (0.5 + k))]
        tile = c.crop(tuple(box)).resize((96, 96), Image.LANCZOS)
        if i in (0, 1):
            tile = _tileable_axis(tile, 0 if i == 0 else 1)
        if i >= 2:
            tile = _orient_corner(tile, {2: "NE", 3: "NW", 4: "SE", 5: "SW"}[i])
        out.paste(tile, (i * 96, 0))
    return add_junctions(out, stone)


def _band_classes(tile, axis):
    """Profil en travers d'une tuile droite : 0 sol, 1 bordure, 2 chemin (axis 0 = horizontale)."""
    import numpy as np
    a = np.asarray(tile.convert("RGB")).astype(float)
    if axis == 1:
        a = a.transpose(1, 0, 2)
    n = a.shape[0]
    prof = a.mean(axis=1)
    pg = np.concatenate([prof[: n // 16], prof[-n // 16:]]).mean(0)
    spread = np.linalg.norm(prof[int(n * .4):int(n * .6)].mean(0) - pg)
    ground = np.linalg.norm(prof - pg, axis=1) < max(6.0, 0.35 * spread)
    # bord extérieur : premier rang hors sol (3 de suite) depuis chaque côté
    lo = next((i for i in range(n - 3) if not ground[i:i + 3].any()), int(n * .18))
    hi = next((i for i in range(n - 1, 2, -1) if not ground[i - 2:i + 1].any()), int(n * .82))
    lo, hi = min(lo, int(n * .3)), max(hi, int(n * .7))
    bw = max(3, n // 10)
    cls = np.zeros(n, dtype=int)
    cls[lo:hi + 1] = 1
    cls[lo + bw:hi - bw + 1] = 2
    return cls


def _curbs(tile, axis):
    """Les deux bordures de pierre d'une tuile droite, en (début, fin) : les rangs les plus clairs de chaque côté du pavé."""
    import numpy as np
    a = np.asarray(tile.convert("L")).astype(float)
    prof = a.mean(axis=1 if axis == 0 else 0)
    n = len(prof)
    level = (np.median(prof[int(n * .35):int(n * .65)]) + max(prof[: n // 2].max(), prof[n // 2:].max())) / 2
    out = []
    for lo, hi in ((n // 12, n * 2 // 5), (n * 3 // 5, n - n // 12)):
        rows = [i for i in range(lo, hi) if prof[i] > level]
        out.append((min(rows), max(rows) + 1) if rows else None)
    return out


def _corner_stone(size, color):
    """Borne d'angle : une pierre de bordure carrée, arête claire en haut à gauche, joint sombre en bas à droite."""
    from PIL import Image, ImageDraw

    def shade(k):
        return tuple(min(255, int(v * k)) for v in color) + (255,)
    img = Image.new("RGBA", size, shade(.74))
    d = ImageDraw.Draw(img)
    w, h = size
    d.rectangle((0, 0, w - 2, h - 2), fill=shade(1.10))
    d.rectangle((1, 1, w - 2, h - 2), fill=shade(1.0))
    return img


def _stone_junction(hor, ver, main, arms):
    """Embranchement pavé, à bords francs. main : axe de la route ; arms : côtés ouverts (0 = gauche ou haut, 1 = droite ou bas).
    Les rangs de pavés des deux routes s'emboîtent joint contre joint ; la bordure du bras s'arrête à la borne d'angle."""
    import numpy as np
    from PIL import Image
    if main == "h":     # même construction, axes échangés
        t = _stone_junction(ver.swapaxes(0, 1), hor.swapaxes(0, 1), "v", arms)
        return Image.fromarray(np.asarray(t).swapaxes(0, 1))
    c = hor.shape[0]
    (top, bottom), (left, right) = _curbs(Image.fromarray(hor), 0), _curbs(Image.fromarray(ver), 1)
    t = ver.copy()
    shade = c // 24     # ombre portée le long des bordures
    inner = slice(top[1] + 2, bottom[0] - 2)
    # Même teinte de pavé dans les deux sens
    def tint(a):
        return np.median(a[..., :3].reshape(-1, 3).astype(float), axis=0)
    arm = hor.astype(float)
    arm[top[1]:bottom[0], :, :3] *= tint(ver[:, left[1] + 2:right[0] - 2]) / tint(hor[inner])
    arm = np.clip(arm, 0, 255).astype(np.uint8)
    # Rangs de pavés de la route, séparés par leurs joints sombres
    grey = ver[..., :3].astype(float).mean(2)
    rows_l = grey[:, left[1] + 3:right[0] - 3].mean(1)
    joints = [y for y in range(top[1] + 1, bottom[0] - 1) if rows_l[y] == rows_l[max(0, y - 2):y + 3].min() and rows_l[y] < np.median(rows_l)]
    courses = list(zip([top[1]] + joints, joints + [bottom[0]]))
    gap = c // 24       # l'ombre de la bordure effacée ne compte pas comme un joint
    for side in arms:
        edge = right[0] - 1 if side else left[1]
        for n, (y0, y1) in enumerate(courses):
            # Le rang s'arrête sur un joint entre deux pavés ; un rang sur deux entre un peu plus loin dans la route
            depth = c // 7 if n % 2 else c // 14
            near = range(edge - gap - depth, edge - gap) if side else range(edge + gap + 1, edge + gap + depth + 1)
            col = grey[y0 + 1:y1, :].mean(0) if y1 - y0 > 1 else grey[y0]
            cut = min(near, key=lambda x: col[x])
            line = slice(cut + 1, c) if side else slice(0, cut)
            t[y0:y1, line] = arm[y0:y1, line]
            t[y0:y1, cut, :3] = np.minimum(t[y0:y1, cut, :3], (tint(ver[:, left[1] + 2:right[0] - 2]) * .55).astype(np.uint8))
        curb = slice(right[1], c) if side else slice(0, left[0])
        for rows in (slice(top[0] - shade, top[1]), slice(bottom[0], bottom[1] + shade)):
            t[rows, curb] = hor[rows, curb]
        # L'ombre de la bordure du bras s'arrête à la borne d'angle
        road = slice(edge - gap - c // 7, edge + 1) if side else slice(edge, edge + gap + c // 7 + 1)
        for y in (top[1], top[1] + 1):
            t[y, road] = ver[y, road]
    img = Image.fromarray(t)
    color = np.median(hor[top[0] + 1:top[1] - 1, :, :3].reshape(-1, 3), axis=0)
    for side in arms:
        u = right if side else left
        for v in (top, bottom):
            img.paste(_corner_stone((u[1] - u[0], v[1] - v[0]), color), (u[0], v[0]))
    return img


def add_junctions(sheet, stone=False):
    """Ajoute 5 tuiles composées à partir des deux droites : T (N-S-E, N-S-O, E-O-N, E-O-S) et croix.
    Le pavé du bras efface la bordure intérieure de la route principale ; les deux bordures se rejoignent aux angles."""
    import numpy as np
    from PIL import Image, ImageFilter
    c = sheet.height
    sheet = sheet.crop((0, 0, 6 * c, c))
    hor = np.asarray(sheet.crop((0, 0, c, c)).convert("RGBA"))
    ver = np.asarray(sheet.crop((c, 0, 2 * c, c)).convert("RGBA"))
    ch, cv = _band_classes(Image.fromarray(hor), 0), _band_classes(Image.fromarray(ver), 1)
    ys, xs = np.mgrid[0:c, 0:c]
    out = Image.new("RGBA", (11 * c, c))
    out.paste(sheet, (0, 0))
    if stone:
        for k, (main, arms) in enumerate((("v", (1,)), ("v", (0,)), ("h", (0,)), ("h", (1,)), ("v", (0, 1)))):
            out.paste(_stone_junction(hor, ver, main, arms), ((6 + k) * c, 0))
        return out
    half = c // 2
    everywhere = np.ones((c, c), dtype=bool)
    for k, (main, arm) in enumerate((("v", xs >= half), ("v", xs < half), ("h", ys < half), ("h", ys >= half),
                                     ("v", everywhere))):
        if main == "v":
            base, other, kb, ko, pos, prof = ver, hor, cv[xs], np.where(arm, ch[ys], 0), xs, cv
        else:
            base, other, kb, ko, pos, prof = hor, ver, ch[ys], np.where(arm, cv[xs], 0), ys, ch
        # Le pavé du bras avance de quelques pixels dans la route, pour couvrir aussi l'ombre de la bordure effacée
        paved = np.flatnonzero(prof == 2)
        reach = c // 16
        inside = (pos > paved[0] + reach) & (pos < paved[-1] - reach)
        d = (ko == 2) & ~inside | (ko == 1) & (kb == 0)
        m = Image.fromarray((d * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(c / 90))
        wgt = np.asarray(m).astype(float)[..., None] / 255
        t = base * (1 - wgt) + other * wgt
        out.paste(Image.fromarray(t.astype(np.uint8)), ((6 + k) * c, 0))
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


def _whole_objects_crop(cell):
    """Carré pris dans une case plus large que haute, là où ses bords coupent le moins d'objets."""
    from PIL import Image, ImageFilter
    sq = min(cell.size)
    if cell.width <= sq:
        return cell.crop((0, 0, sq, sq))
    detail = cell.convert("L").filter(ImageFilter.FIND_EDGES).crop((2, 2, cell.width - 2, cell.height - 2))
    row = detail.resize((cell.width, 1), Image.BOX).load()
    cols = [row[x, 0] for x in range(cell.width)]

    def cut(x):
        # Détail près des bords, là où la texture est fondue pour se raccorder
        return sum(cols[x:x + sq // 6]) + sum(cols[x + sq - sq // 6:x + sq])
    x = min(range(0, cell.width - sq + 1, 4), key=cut)
    return cell.crop((x, 0, x + sq, sq))


def _plain_shift(img, n=32):
    """Décalage pour _tileable qui amène sur les bords les zones les plus nues, pour ne pas y couper un objet."""
    from PIL import Image, ImageFilter, ImageStat
    g = img.convert("L")
    mid = ImageStat.Stat(g).median[0]
    # Un objet se repère à ses contours et à sa clarté, éloignée de celle du sol
    tone = g.filter(ImageFilter.GaussianBlur(img.width / 100)).point(lambda v: min(255, 3 * abs(v - mid)))
    small = Image.blend(tone, g.filter(ImageFilter.FIND_EDGES), 0.3).resize((n, n), Image.BOX).load()
    edge = [(x, y) for x in range(n) for y in range(n) if min(x, y, n - 1 - x, n - 1 - y) < n // 6]
    best = min(((dx, dy) for dx in range(n // 4, 3 * n // 4 + 1) for dy in range(n // 4, 3 * n // 4 + 1)),
               key=lambda d: sum(small[(x - d[0]) % n, (y - d[1]) % n] ** 2 for x, y in edge))
    return best[0] / n, best[1] / n


def _match_tone(img, ref, strength=0.7):
    """Rapproche la couleur moyenne d'une texture de celle du sol, pour que les plaques ne se voient pas."""
    from PIL import Image, ImageStat
    have, want = (ImageStat.Stat(i.convert("RGB")).median for i in (img, ref))
    bands = list(img.convert("RGB").split())
    for k in range(3):
        gain = 1 + strength * (want[k] / max(1, have[k]) - 1)
        bands[k] = bands[k].point(lambda v, g=gain: min(255, int(v * g)))
    return Image.merge("RGB", bands).convert("RGBA")


# Planches <thème>_sol découpées objet par objet (<thème>_decal1.png, 2…) au lieu de textures répétées :
# (gauche, haut, droite, bas) en fractions de la planche, puis échelle. Le jeu pose chaque objet entier, loin de la route.
# À revoir si la planche est refaite avec une autre disposition.
# Planche d'objets <thème>_objets (8 × 5) : case (ligne, colonne) → usage dans le jeu, puis échelle.
# obstacle : posé sur les cases bloquées ; float : posé sur l'eau ; prop : simple détail au sol
OBJECTS = {"volcano": {
    "obstacle": (.42, [(0, 5), (0, 2), (2, 1), (0, 3), (3, 4), (0, 6), (2, 2), (0, 1), (3, 3), (3, 7), (0, 0), (0, 4)]),
    "prop":     (.27, [(3, 0), (1, 1), (2, 4), (1, 0), (4, 4), (0, 7), (1, 2), (3, 5), (2, 7), (1, 4), (3, 2), (4, 2),
                       (2, 0), (1, 5), (4, 6), (2, 5), (1, 3), (3, 1), (4, 3), (2, 6), (4, 0), (1, 6), (4, 7), (2, 3),
                       (4, 5), (1, 7), (3, 6), (4, 1)]),
}}
# Thèmes composés à la main (scènes de GameMap) : nom → (case, échelle), 1.0 = taille d'une structure (0,42 de la planche)
# Petits objets 0.55 à 0.70, structures 0.85 à 1.10
BASE_SCALE = .42
NAMED_OBJECTS = {"desert": {
    "tent": ((2, 0), 1.15), "campfire": ((2, 6), .68), "rug": ((2, 1), .85), "amphora": ((2, 2), .68), "dates": ((2, 3), .66),
    "crate": ((2, 4), .62), "jar": ((4, 6), .55), "palm": ((0, 3), 1.05),
    "anubis": ((1, 5), 1.05), "obelisk": ((1, 3), 1.15), "column": ((1, 0), .90), "arch": ((1, 2), 1.10),
    "ruins": ((1, 7), .95), "broken_vase": ((1, 6), .58),
    "cactus": ((0, 0), 1.05), "barrel_cactus": ((0, 1), .68), "tumbleweed": ((0, 2), .60), "mesa": ((0, 4), 1.05), "cairn": ((0, 5), .80),
    "dead_tree": ((0, 7), 1.05), "horned_skull": ((3, 7), .72), "ribs": ((4, 1), .85), "bones": ((4, 2), .55), "buried": ((4, 7), .75),
}, "forest": {
    "tent": ((1, 7), 1.10), "campfire": ((1, 0), .68), "bench": ((1, 1), .68), "logs": ((0, 5), .72),
    "sacks": ((2, 4), .62), "barrel": ((1, 2), .58), "target": ((2, 5), .70), "bow_rack": ((2, 6), .70),
    "well": ((3, 5), .95), "cart": ((1, 4), .88), "arch": ((3, 2), 1.10), "standing_stone": ((3, 0), .90),
    "rock": ((0, 4), .85), "bush": ((0, 3), .70), "fern": ((0, 7), .60), "stump": ((0, 0), .80), "trunk": ((0, 1), .90),
    "beehive": ((4, 7), .95), "mushrooms": ((0, 6), .50), "toadstools": ((4, 4), .50),
}, "swamp": {
    "dead_tree": ((0, 7), 1.10), "broken_trunk": ((0, 2), 1.05), "root_stump": ((0, 3), .90), "stump": ((0, 0), .85),
    "mossy_stump": ((0, 4), .85), "brambles": ((4, 3), .88), "rock": ((4, 1), .95), "logs": ((0, 5), .90),
    "hollow_log": ((0, 1), .88), "boat": ((3, 1), 1.10), "dock": ((3, 7), .95),
    "ribs": ((2, 3), .70), "horned_skull": ((2, 1), .62), "bones": ((2, 4), .60), "skull_pike": ((2, 6), .62),
    "lantern": ((4, 4), .70), "lily": ((4, 2), .70), "reeds": ((4, 0), .68), "glow": ((1, 6), .55),
}, "fortress": {
    "tent": ((4, 0), 1.10), "cannon": ((1, 1), .95), "well": ((3, 7), .95), "statue": ((0, 7), 1.00),
    "ruined_wall": ((0, 1), 1.05), "blocks": ((0, 6), .85), "rubble": ((0, 0), .85),
    "table": ((4, 1), .68), "bench": ((4, 2), .62), "bucket": ((4, 3), .55), "crate": ((1, 6), .62), "barrel": ((1, 5), .60),
    "balls": ((1, 0), .60), "sandbags": ((0, 5), .70), "ammo": ((4, 7), .62), "wheel": ((1, 2), .60),
    "anvil": ((2, 7), .60), "rack": ((2, 0), .70), "shields": ((2, 2), .58), "torn_flag": ((3, 1), .70), "polearms": ((2, 3), .66), "debris": ((0, 0), .45),
}}
OBJECT_TONES = {"swamp": (1.0, (.90, .98, .96), .85)}         # bois moins rouges
MUTED = {("swamp", "glow"): (1.1, (.72, .80, .80), .55)}     # lueur ternie, pour rester dans la palette du marais
PROP_LEVELS = {"volcano": (0.85, (1.2, 1.2, 1.2))}    # objets sombres sur roche sombre : voir _tone


def unmix_magenta(img, sand=False):
    """Soustrait le fond magenta de chaque pixel : ombres et halos lumineux gardent leur couleur et leur transparence.
    sand : les socles de sable, dont le jaune masque une partie du magenta mêlé à leur bord."""
    import numpy as np
    from PIL import Image, ImageFilter
    a = np.asarray(img.convert("RGB")).astype(float)
    k = np.clip(np.minimum(a[..., 0], a[..., 2]) - a[..., 1], 0, 255)     # part de magenta
    use = k > 6
    if sand:
        back = Image.fromarray(((k > 150) * 255).astype("uint8"))
        edge = np.asarray(back.filter(ImageFilter.MaxFilter(11))) > 0
        mixed = np.clip((a[..., 2] - a[..., 1] + 70) / 325 * 255, 0, 255)    # sable pur : bleu ≈ vert - 70
        k = np.where(edge & (a[..., 0] > 170) & (mixed > 12), np.maximum(k, mixed), k)
        use |= edge & (k > 12)
    alpha = np.where(k > 200, 0, np.where(use, 1 - k / 255, 1.0))
    rgb = (a - (1 - alpha[..., None]) * np.array([255, 0, 255])) / np.maximum(alpha, .02)[..., None]
    # La compression fait baver le fond sur les pièces fines (cordes, bois) : on y plafonne le rouge en excès
    back = Image.fromarray(((k > 150) * 255).astype("uint8"))
    bled = (np.asarray(back.filter(ImageFilter.MaxFilter(13))) > 0) & (a[..., 2] > a[..., 1] - 14) & (a[..., 0] < 200)
    rgb[..., 0] = np.where(bled, np.minimum(rgb[..., 0], rgb[..., 1] * 1.45 + 8), rgb[..., 0])
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), alpha * 255]).astype("uint8"), "RGBA")


def _warm_sand(img):
    """Ramène à l'ocre les grains de sable restés roses au bord des socles ; les os, presque blancs, ne changent pas."""
    import numpy as np
    from PIL import Image
    a = np.asarray(img).astype(float)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    pink = (r > 150) & (g < r * .88) & (b > g * .76)
    a[..., 1] = np.where(pink, np.maximum(g, r * .76), g)
    a[..., 2] = np.where(pink, a[..., 1] * .70, b)
    return Image.fromarray(a.astype(np.uint8))


def process_objects(raw, theme):
    """Planche 8 × 5 d'objets sur magenta → {nom du fichier après <thème>_ : sprite détouré, à l'échelle du jeu}."""
    from PIL import Image
    w, h = raw.width / 8, raw.height / 5
    k = 168 / w     # échelles données pour une planche de 1344 px de large
    out = {}
    if theme in NAMED_OBJECTS:
        wanted = [(f"obj_{n}", cell, BASE_SCALE * scale, MUTED.get((theme, n), OBJECT_TONES.get(theme))) for n, (cell, scale) in NAMED_OBJECTS[theme].items()]
    else:
        wanted = [(f"{kind}{i}", cell, scale, PROP_LEVELS.get(theme) if kind == "prop" else None)
                  for kind, (scale, cells) in OBJECTS[theme].items() for i, cell in enumerate(cells, 1)]
    for name, (row, col), scale, tone in wanted:
        c = raw.crop((round(col * w), round(row * h), round((col + 1) * w), round((row + 1) * h)))
        c = unmix_magenta(c, theme == "desert")
        if theme == "desert":
            c = _warm_sand(c)
        if tone:
            c = _tone(c, *tone)
        c = c.crop(c.getchannel("A").point(lambda v: 255 if v > 40 else 0).getbbox())
        # Réduction en alpha prémultiplié : pas de liseré sombre
        size = (max(1, round(c.width * scale * k)), max(1, round(c.height * scale * k)))
        out[name] = c.convert("RGBa").resize(size, Image.LANCZOS).convert("RGBA")
    return out


DECALS = {"desert": [], "swamp": [], "volcano": [
    ((.717, .562, .972, .836), .29),                                       # souche calcinée
    ((.060, .040, .390, .390), .40), ((.250, .060, .497, .400), .40),      # fissures de lave
    ((.024, .544, .208, .752), .36), ((.276, .549, .469, .752), .36),      # ruines
    ((.024, .787, .234, .968), .36), ((.312, .782, .486, .972), .36),
    ((.531, .032, .722, .218), .29), ((.767, .058, .965, .264), .29),      # ossements
    ((.538, .289, .705, .468), .29), ((.807, .303, .964, .454), .29),
    ((.564, .579, .703, .694), .32), ((.538, .787, .694, .926), .32),      # branches
]}


# Objets peints sur la planche de sol d'un thème dallé (px sur 1152 × 864, soit 8 × 6 dalles de 144 px) :
# leurs dalles sont écartées, les objets viennent de <thème>_objets
SLAB_SKIP = {"fortress": [(900, 470, 1152, 650), (588, 680, 838, 850), (838, 40, 1125, 275), (350, 668, 505, 795),
                          (88, 515, 240, 622), (45, 700, 278, 812), (372, 505, 522, 600)]}


def process_slab_ground(raw, theme, ground=None):
    """Planche de sol d'un thème dallé → bande de dalles nues de 48 px, au ton de la cour."""
    from PIL import Image
    raw = _soften(raw.convert("RGB").resize((1152, 864), Image.LANCZOS))
    if ground is not None:
        raw = _match_tone(raw, ground, 1.0).convert("RGB")
    n = 144
    clean = [v for (r, c), v in _slabs(raw, n).items()
             if not any(b[0] < (c + 1) * n and b[2] > c * n and b[1] < (r + 1) * n and b[3] > r * n for b in SLAB_SKIP[theme])]
    strip = Image.new("RGB", (len(clean) * CELL, CELL))
    for i, v in enumerate(clean):
        strip.paste(v.resize((CELL, CELL), Image.LANCZOS), (i * CELL, 0))
    return strip


def process_decals(raw, theme, ground=None):
    """Découpe les objets d'une planche de sol ; leurs bords se fondent dans le sol, rien n'est tranché."""
    from PIL import Image
    raw = raw.convert("RGBA")
    if ground is not None:
        raw = _match_tone(raw, ground)
    outs = []
    for (x0, y0, x1, y1), scale in DECALS[theme]:
        w, h = x1 - x0, y1 - y0
        # Marge autour de l'objet : c'est elle qui porte le fondu
        box = (max(0, x0 - w * .1) * raw.width, max(0, y0 - h * .1) * raw.height,
               min(1, x1 + w * .1) * raw.width, min(1, y1 + h * .1) * raw.height)
        img = raw.crop(tuple(int(v) for v in box))
        img = img.resize((round(img.width * scale), round(img.height * scale)), Image.LANCZOS)
        outs.append(_fade(img, 0.38))
    return outs


def process_groundvar(raw, ground=None):
    """2×2 variantes de sol → 4 textures raccordables à l'échelle et au ton du sol principal."""
    from PIL import Image
    cells = _cells(raw.convert("RGBA"), 2, 2)
    side = 204
    out = Image.new("RGBA", (side * 4, side))
    for i, c in enumerate(cells):
        c = _whole_objects_crop(c).resize((510, 510), Image.LANCZOS)
        if ground is not None:
            c = _match_tone(c, ground)
        out.paste(_tileable(c, _plain_shift(c)).resize((side, side), Image.LANCZOS), (i * side, 0))
    return out


def _close_crevasse(img, start=0.42, tip=0.70):
    """Referme une crevasse de lave verticale : à chaque bout, les deux parois se rapprochent jusqu'à se toucher.
    start et tip : distances au centre (0 à 1) où la lave commence à se resserrer et où elle disparaît."""
    import numpy as np
    from PIL import Image
    a = np.asarray(img.convert("RGB")).astype(float)
    h, w, _ = a.shape
    lava = (a[..., 0] > 150) & (a[..., 0] - a[..., 2] > 110)
    mid, half = np.full(h, w / 2.0), np.zeros(h)
    for y in range(h):
        xs = np.flatnonzero(lava[y])
        xs = xs[abs(xs - w / 2) < w * 0.25]          # la coulée, pas les veines autour
        if len(xs):
            lo, hi = np.percentile(xs, [2, 98])
            mid[y], half[y] = (lo + hi) / 2, (hi - lo) / 2 + w * 0.045   # + les parois éclairées
    k = np.ones(15) / 15
    mid, half = (np.convolve(np.pad(v, 7, mode="edge"), k, mode="valid") for v in (mid, half))
    out = a.copy()
    x = np.arange(w)
    for y in range(h):
        t = (abs(2 * y / (h - 1) - 1) - start) / (tip - start)
        shut = half[y] * np.clip(t, 0, 1) ** 1.5
        d = x - mid[y]
        src = np.clip(x + np.where(d < 0, -shut, shut), 0, w - 1)
        i = np.minimum(src.astype(int), w - 2)
        f = (src - i)[:, None]
        out[y] = a[y, i] * (1 - f) + a[y, i + 1] * f
    return Image.fromarray(out.astype(np.uint8)).convert("RGBA")


MARSH_THEMES = {"swamp"}


def process_marsh(cell, height=277):
    """Grand marécage tiré d'une mare : son milieu est replié en miroir pour l'élargir de moitié sans l'étirer."""
    from PIL import Image, ImageOps
    w, h = cell.size
    img = cell.convert("RGBA").crop((int(w * .08), int(h * .1), int(w * .92), int(h * .92)))
    w, h = img.size
    a, b = int(w * .53), int(w * .80)      # plis : une zone d'eau calme, puis une touffe de roseaux
    out = Image.new("RGBA", (w + 2 * (b - a), h))
    out.paste(img.crop((0, 0, b, h)), (0, 0))
    out.paste(ImageOps.mirror(img.crop((a, 0, b, h))), (b, 0))
    out.paste(img.crop((a, 0, w, h)), (2 * b - a, 0))
    return _fade(out.resize((round(out.width * height / h), height), Image.LANCZOS), 0.16)


def process_stone_pools(raw):
    """Bassin maçonné et canal → le bassin détouré à ses angles arrondis (le jeu l'étire par tranches,
    sans déformer la margelle) et un tronçon de canal qui se répète."""
    from PIL import Image, ImageDraw
    w, h = raw.size
    basin = raw.convert("RGBA").crop((int(w * .0945), int(h * .152), int(w * .406), int(h * .846)))
    m = Image.new("L", (basin.width * 4, basin.height * 4))
    ImageDraw.Draw(m).rounded_rectangle((0, 0, m.width - 1, m.height - 1), int(basin.width * .245 * 4), fill=255)
    basin.putalpha(m.resize(basin.size, Image.LANCZOS))
    canal = raw.convert("RGBA").crop((int(w * .667), 0, int(w * .833), h))
    k = 96 / basin.width
    return (basin.resize((96, round(basin.height * k)), Image.LANCZOS),
            _tileable_axis(canal.resize((88, round(canal.height * 88 / canal.width)), Image.LANCZOS), 1))


def process_pools(raw, lava=False):
    """2 bassins (cratère, crevasse) → 2 sprites aux bords fondus. Une crevasse de lave est refermée à ses deux bouts."""
    from PIL import Image
    a, b = _cells(raw.convert("RGBA"), 2, 1)
    w, h = a.size
    crater = _fade(a.crop((int(w * .08), int(h * .1), int(w * .92), int(h * .92))).resize((160, 156), Image.LANCZOS), 0.22)
    w, h = b.size
    crev = b.crop((int(w * .2), int(h * .12), int(w * .86), int(h * .88)))
    if lava:
        crev = _close_crevasse(crev)
    crev = _fade(crev.resize((132, 160), Image.LANCZOS), 0.22)
    return crater, crev


def _fill_holes(cut, original):
    """Rend opaques les trous entourés par le sprite : seul le fond relié aux bords de l'image est retiré."""
    from PIL import Image, ImageDraw
    m = Image.new("L", (cut.width + 2, cut.height + 2), 0)
    m.paste(cut.getchannel("A").point(lambda v: 255 if v > 110 else 0), (1, 1))
    ImageDraw.floodfill(m, (0, 0), 128)
    outside = m.crop((1, 1, 1 + cut.width, 1 + cut.height))
    out = original.convert("RGBA")
    px, keep, op = cut.load(), outside.load(), out.load()
    for y in range(cut.height):
        for x in range(cut.width):
            r, g, b, _ = op[x, y]
            pure = min(r, b) - g > 130            # vrai fond magenta enfermé
            op[x, y] = px[x, y] if keep[x, y] != 0 or pure else (r, g, b, 255)
            if keep[x, y] == 128:
                op[x, y] = (0, 0, 0, 0)
    return out


def process_gates(raw, clear_corner=True, no_pink=False):
    """2 portes sur fond magenta → 2 sprites détourés de 128 px de haut. no_pink : aucun rose voulu dans l'image."""
    from PIL import Image, ImageChops
    w, h = raw.size
    outs = []
    for i, half in enumerate((raw.crop((0, 0, w // 2, h)), raw.crop((w // 2, 0, w, h)))):
        g = chroma_key(half)
        if i == 0:
            g = _fill_holes(g, half)      # reflets roses du portail pris pour du fond
        if no_pink:
            r, v, b, a = g.split()        # brume mêlée au fond magenta
            pink = ImageChops.subtract(ImageChops.darker(r, b), v).point(lambda t: 0 if t > 14 else 255)
            g.putalpha(ImageChops.darker(a, pink))
        g = crop_to_content(g, clear_corner)
        g = g.resize((round(g.width * 128 / g.height), 128), Image.LANCZOS)
        g.putalpha(g.getchannel("A").point(lambda v: 255 if v > 110 else 0))
        outs.append(remove_fringe(g))
    return outs


def remove_fringe(img, reach=2):
    """Retire la teinte magenta des pixels proches du détourage (cheveux, cordes…), sans toucher à l'intérieur."""
    from PIL import Image, ImageFilter
    alpha = Image.new("L", (img.width + 2 * reach, img.height + 2 * reach), 0)
    alpha.paste(img.getchannel("A"), (reach, reach))
    inner = alpha.filter(ImageFilter.MinFilter(2 * reach + 1)).crop((reach, reach, reach + img.width, reach + img.height))
    px, ip = img.load(), inner.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            tint = min(r, b) - g
            if a and not ip[x, y] and tint > 0 and r > 0.8 * b:   # un violet franc n'est pas un reste de fond
                px[x, y] = (r - tint, g, b - tint, a)
    return img


# Sprites dont le violet ou le rouge sombre fait partie du dessin : seul leur bord est nettoyé
PURPLE_SPRITES = {"malkarath", "mage", "mage_tower"}
RED_SPRITES = {"dragon_fly", "ignaros", "ignaros_fly1", "ignaros_fly2"}
SPRITE_FILES = [f"enemies/{n}.png" for n in ("goblin_walk", "troll_walk", "dragon_fly", "ignaros", "malkarath", "wolf_walk", "shaman_walk",
                                                  "scorpion_walk", "wisp_walk", "skeleton_walk", "shieldbearer_walk", "golem_walk")] + \
    [f"towers/{n}.png" for n in ("archer", "druide", "mage", "cannon", "caserne")] + ["units/soldier_walk.png"] + \
    [f"ui/{n}.png" for n in ("troll_walk", "ignaros_fly1", "ignaros_fly2", "malkarath", "mage_tower", "cannon_tower", "barracks",
                             "keep", "castle", "portal_forest", "portal_desert")]


def despill(img, name, reach=3):
    """Retire le liseré pourpre laissé par le fond magenta : là où rouge et bleu dominent tous deux le vert, l'excès est ôté.
    Les contours redeviennent noirs. Un second passage ne change plus rien."""
    import numpy as np
    from PIL import Image, ImageFilter
    a = np.asarray(img.convert("RGBA")).astype(float)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    spill = np.clip(np.minimum(r, b) - g, 0, None)
    solid = Image.new("L", (img.width + 2 * reach, img.height + 2 * reach), 0)
    solid.paste(img.convert("RGBA").getchannel("A").point(lambda v: 255 if v > 110 else 0), (reach, reach))
    core = np.asarray(solid.filter(ImageFilter.MinFilter(2 * reach + 1)))[reach:-reach, reach:-reach] > 0
    if name in PURPLE_SPRITES:
        use = ~core & (r > .8 * b) & (r + g + b < 330)      # contour sombre seulement : la robe et les runes restent violettes
    elif name in RED_SPRITES:
        use = ~core & (r < 1.9 * b)                         # les écailles cramoisies ne bougent pas
    else:
        use = np.ones_like(core)
    a[..., 0] = np.where(use, r - spill, r)
    a[..., 2] = np.where(use, b - spill, b)
    return Image.fromarray(a.astype(np.uint8))


def despill_all():
    from PIL import Image
    for rel in SPRITE_FILES:
        out = ASSETS / rel
        despill(Image.open(out), out.stem).save(out)
        print(f"  ✅ {rel}")


def process_portraits(raw, clear_corner=True):
    """3×2 bustes sur fond magenta → 6 portraits détourés de 192 px au plus (taille du cadre des dialogues)."""
    from PIL import Image
    sheet = repack_grid(crop_to_content(chroma_key(raw), clear_corner), 3, 2, (3 * 196, 2 * 196))
    if sheet is None:
        sys.exit("Portraits illisibles : il faut 6 bustes bien séparés sur fond magenta.")
    sheet.putalpha(sheet.getchannel("A").point(lambda v: 255 if v > 110 else 0))
    remove_fringe(sheet)
    return [crop_to_content(sheet.crop((c * 196, r * 196, (c + 1) * 196, (r + 1) * 196)), False) for r in range(2) for c in range(3)]


def process(raw, name, clear_corner=True):
    """Image brute → asset final transparent, à la taille exacte attendue par le jeu."""
    from PIL import Image
    rel, size, _ = CATALOG[name]
    tiles_dir = ASSETS / "tiles"
    tiles_dir.mkdir(parents=True, exist_ok=True)
    if name in TONES:
        raw = _tone(raw, *TONES[name])
    if name.endswith("_road"):
        theme = name[:-len("_road")]
        process_road(raw, ROAD_BAND.get(theme), ROAD_FILL.get(theme, 0.64), theme in STONE_ROADS).save(ASSETS / rel)
        return ASSETS / rel
    if name.endswith("_sol"):
        from PIL import Image
        ground = tiles_dir / f"{name[:-len('_sol')]}_ground.png"
        ground = Image.open(ground) if ground.exists() else None
        theme = name[:-len("_sol")]
        if theme in DECALS or theme in SLAB_THEMES:
            for old in tiles_dir.glob(f"{theme}_decal*.png"):
                old.unlink()
            (ASSETS / rel).unlink(missing_ok=True)
            if theme in SLAB_THEMES:
                process_slab_ground(raw, theme, ground).save(ASSETS / rel)
                return ASSETS / rel
            objects = process_decals(raw, theme, ground)
            for i, d in enumerate(objects, 1):
                d.save(tiles_dir / f"{theme}_decal{i}.png")
            return tiles_dir / f"{theme}_decal1.png"
        process_groundvar(raw, ground).save(ASSETS / rel)
        return ASSETS / rel
    if name in POOL_NAMES.values():
        theme = rel.split("/")[1].split("_")[0]
        a, b = process_stone_pools(raw) if theme in SLAB_THEMES else process_pools(raw, theme == "volcano")
        a.save(tiles_dir / f"{theme}_pool1.png")
        if theme in MARSH_THEMES:
            # Un grand marécage à la place du cours d'eau, qui n'avait ni source ni embouchure
            process_marsh(_cells(raw.convert("RGBA"), 2, 1)[0]).save(tiles_dir / f"{theme}_marsh.png")
            (tiles_dir / f"{theme}_pool2.png").unlink(missing_ok=True)
        else:
            b.save(tiles_dir / f"{theme}_pool2.png")
        return tiles_dir / f"{theme}_pool1.png"
    if name.endswith("_objets"):
        theme = name[:-len("_objets")]
        for kind in ("obstacle", "float", "prop", "obj_"):
            for old in tiles_dir.glob(f"{theme}_{kind}*.png"):
                old.unlink()
        for file, img in process_objects(raw, theme).items():
            img.save(tiles_dir / f"{theme}_{file}.png")
        return ASSETS / rel
    if name.endswith("_portes"):
        theme = name.split("_")[0]
        entry, exit_ = process_gates(raw, clear_corner, no_pink=name == "swamp_portes")
        entry.save(tiles_dir / f"{theme}_gate_entry.png")
        exit_.save(tiles_dir / f"{theme}_gate_exit.png")
        return tiles_dir / f"{theme}_gate_entry.png"
    if name == "portraits":
        for who, img in zip(PORTRAITS, process_portraits(raw, clear_corner)):
            img.save(ASSETS / "ui" / f"portrait_{who}.png")
        return ASSETS / rel
    if name.startswith("tiles_"):
        return process_tiles(raw, name[len("tiles_"):])
    # Planches d'ennemis et de tours
    img = crop_to_content(chroma_key(raw), clear_corner)
    packed = repack_grid(img, *GRIDS[name], size) if name in GRIDS else None
    if name in GRIDS and packed is None:
        print(f"  ⚠  {name} : grille {GRIDS[name][0]}x{GRIDS[name][1]} non détectée, image simplement redimensionnée")
    img = packed if packed is not None else img.resize(size, Image.LANCZOS)
    # Pixels semi-transparents résiduels : tout ou rien, pour un rendu pixel art propre
    img.putalpha(img.getchannel("A").point(lambda a: 255 if a > 110 else 0))
    out = ASSETS / rel
    out.parent.mkdir(parents=True, exist_ok=True)
    despill(img, out.stem).save(out)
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
    text = full_prompt(name)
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
        lines += [f"## {n}", f"Fichier : `assets/{rel}` — {size_label(size)}", "", "```", full_prompt(n), "```", ""]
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
    full = full_prompt(name) + (f" Format final visé : {size[0]}x{size[1]} pixels." if size[0] else "")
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
    ap.add_argument("--despill", action="store_true", help="retirer le liseré magenta des sprites déjà en place")
    ap.add_argument("--write-prompts", action="store_true", help="écrire tools/PROMPTS_GEMINI.md")
    ap.add_argument("--force", action="store_true", help="écraser les fichiers existants")
    ap.add_argument("--model", default=DEFAULT_MODEL, help=f"modèle image (défaut : {DEFAULT_MODEL})")
    args = ap.parse_args()

    if args.despill:
        return despill_all()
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
            print(f"  {n:15s} {size_label(size):13s} → assets/{rel}")
        return
    if args.prompts:
        for n in names or CATALOG:
            rel, size, prompt = CATALOG[n]
            print(f"=== {n}  ({size_label(size)} → assets/{rel}) ===\n{full_prompt(n)}\n")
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
