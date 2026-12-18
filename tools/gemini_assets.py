#!/usr/bin/env python3
"""
Génère les assets graphiques de Siege of Aldoria avec Gemini.

Installation :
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
    "Pixel art 2D, style jeu tower defense médiéval-fantastique, vue de dessus légèrement inclinée (3/4), "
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
    "tower_archer": ("towers/archer.png", (144, 48),
        "Trois icônes côte à côte de même taille (niveau 1, 2, 3) d'une tour d'archers en bois vue de dessus, "
        "de plus en plus grande et ornée (bannière verte, toit pointu au niveau 3). "),
    "tower_druide": ("towers/druide.png", (144, 48),
        "Trois icônes côte à côte (niveau 1, 2, 3) d'un sanctuaire druidique vue de dessus : cercle de pierres moussues "
        "et arbre sacré lumineux vert, de plus en plus majestueux. "),
    "tower_mage": ("towers/mage.png", (144, 48),
        "Trois icônes côte à côte (niveau 1, 2, 3) d'une tour de mage en pierre blanche vue de dessus, "
        "orbe violet flottant au sommet, runes lumineuses. "),
    "tower_cannon": ("towers/cannon.png", (144, 48),
        "Trois icônes côte à côte (niveau 1, 2, 3) d'une tour à canon en pierre grise vue de dessus, "
        "canon de bronze puis double canon au niveau 3. "),
    "tower_caserne": ("towers/caserne.png", (144, 48),
        "Trois icônes côte à côte (niveau 1, 2, 3) d'une caserne fortifiée vue de dessus, créneaux, porte en bois, "
        "étendard bleu et or du royaume. "),
    "soldier": ("units/soldier_walk.png", (512, 256),
        WALK_SHEET + "Personnage : soldat de la Garde du Roi, armure bleue et or, bouclier rond, épée courte. "),
    "tiles_forest": ("tiles/forest.png", (192, 48),
        "Quatre tuiles carrées sans bordure côte à côte, raccordables : herbe, chemin de terre, arbre, eau. "
        "Thème forêt luxuriante. "),
    "tiles_desert": ("tiles/desert.png", (192, 48),
        "Quatre tuiles carrées sans bordure côte à côte, raccordables : sable doré, chemin de terre ocre, "
        "rocher de grès, oasis d'eau turquoise. "),
    "tiles_volcano": ("tiles/volcano.png", (192, 48),
        "Quatre tuiles carrées sans bordure côte à côte, raccordables : roche volcanique sombre, chemin de basalte, "
        "rocher rouge, lave en fusion. "),
}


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
    return img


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
    final = chroma_key(raw).resize(size, Image.NEAREST)
    out.parent.mkdir(parents=True, exist_ok=True)
    final.save(out)
    print(f"  ✅ {name} → {out.relative_to(ROOT)}")


def main():
    ap = argparse.ArgumentParser(description="Génère les assets du jeu avec Gemini.")
    ap.add_argument("names", nargs="*", help="assets à générer (voir --list)")
    ap.add_argument("--all", action="store_true", help="générer tous les assets")
    ap.add_argument("--list", action="store_true", help="lister les assets")
    ap.add_argument("--prompts", action="store_true", help="afficher les prompts sans appeler l'API")
    ap.add_argument("--force", action="store_true", help="écraser les fichiers existants")
    ap.add_argument("--model", default=DEFAULT_MODEL, help=f"modèle image (défaut : {DEFAULT_MODEL})")
    args = ap.parse_args()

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
