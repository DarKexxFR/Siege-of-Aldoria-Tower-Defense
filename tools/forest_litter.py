"""Débris du sol de la forêt (rochers moussus, fougère, cailloux, terre, rondins) → assets/tiles/forest_litterN.png.
Usage : python tools/forest_litter.py <image forest_eau de Gemini> <dossier de sortie>
Les rochers et la fougère sont découpés dans l'image des bassins ; les rondins sont dessinés."""
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
sys.path.insert(0, __import__('os').path.dirname(__import__('os').path.abspath(__file__)))
from gemini_assets import _fade
src = Image.open(sys.argv[1]).convert('RGBA')
out_dir = sys.argv[2]
SC = 0.25

def cutout(box, seed, thr=0.26):
    c = src.crop(box)
    a = np.asarray(c.convert('RGB')).astype(float) / 255
    mx, mn = a.max(2), a.min(2)
    sat = (mx - mn) / np.maximum(mx, 1e-3)
    m = ((sat < thr) & (mx > 0.18)).astype(np.uint8) * 255
    im = Image.fromarray(m).filter(ImageFilter.MaxFilter(5)).filter(ImageFilter.MinFilter(5))
    im = im.point(lambda v: 255 if v > 127 else 0)
    sx, sy = seed[0] - box[0], seed[1] - box[1]
    for dy in range(-20, 21, 5):           # plusieurs graines : un amas de rochers = plusieurs taches
        for dx in range(-30, 31, 5):
            q = (min(im.width - 1, max(0, sx + dx)), min(im.height - 1, max(0, sy + dy)))
            if im.getpixel(q) == 255: ImageDraw.floodfill(im, q, 128)
    comp = np.asarray(im) == 128
    # remplissage « convexe orthogonal » : comble la mousse et les reflets à l'intérieur du rocher
    rows = np.zeros_like(comp); cols = np.zeros_like(comp)
    for y in range(comp.shape[0]):
        xs = np.nonzero(comp[y])[0]
        if len(xs): rows[y, xs[0]:xs[-1] + 1] = True
    for x in range(comp.shape[1]):
        ys = np.nonzero(comp[:, x])[0]
        if len(ys): cols[ys[0]:ys[-1] + 1, x] = True
    filled = rows & cols
    al = Image.fromarray(filled.astype(np.uint8) * 255).filter(ImageFilter.GaussianBlur(1.0))
    c.putalpha(al)
    c = c.crop(al.point(lambda v: 255 if v > 40 else 0).getbbox())
    return c.resize((max(1, round(c.width * SC)), max(1, round(c.height * SC))), Image.LANCZOS)

def soft(box, fade=0.45):
    c = src.crop(box)
    c = c.resize((round(c.width * SC), round(c.height * SC)), Image.LANCZOS)
    return _fade(c, fade)

def log(length, moss, seed):
    """Rondin couché, dessiné à 4x puis réduit (rendu « peint » comme les décors Gemini)."""
    rnd = np.random.default_rng(seed)
    k = 4
    L, H = length * k, 10 * k
    im = Image.new('RGBA', (L + 6 * k, H + 6 * k)); d = ImageDraw.Draw(im)
    x0, y0, x1, y1 = 2 * k, 2 * k, 2 * k + L, 2 * k + H
    d.ellipse((x0 - 2 * k, y1 - 2 * k, x1 + 4 * k, y1 + 3 * k), fill=(0, 0, 0, 70))       # ombre
    d.rounded_rectangle((x0, y0, x1, y1), radius=H // 2, fill=(52, 34, 20, 255))         # contour
    tones = [(150, 106, 62), (124, 86, 50), (104, 70, 40), (84, 56, 32), (66, 44, 26)]
    for i, t in enumerate(tones):                                                        # cylindre
        ya = y0 + k + i * (H - 2 * k) // len(tones); yb = y0 + k + (i + 1) * (H - 2 * k) // len(tones)
        d.rectangle((x0 + k * 2, ya, x1 - k * 2, yb), fill=t + (255,))
    for _ in range(length // 2):                                                         # écorce
        yy = int(rnd.integers(y0 + 2 * k, y1 - 2 * k)); xa = int(rnd.integers(x0 + 2 * k, x1 - 6 * k))
        d.line((xa, yy, xa + int(rnd.integers(3, 7)) * k, yy), fill=(58, 38, 22, 255), width=k)
    if moss:
        for _ in range(length):
            xa = int(rnd.integers(x0 + 4 * k, x1 - 8 * k)); r = int(rnd.integers(1, 3)) * k
            d.ellipse((xa - r, y0 + k - r // 2, xa + r, y0 + k + r), fill=(110, 148, 46, 255) if rnd.random() < .5 else (138, 172, 62, 255))
    # bout coupé avec cernes
    ex = x1 - H // 3
    d.ellipse((ex - H // 3, y0, x1 + H // 6, y1), fill=(52, 34, 20, 255))
    for i, t in enumerate([(206, 168, 112), (170, 128, 80), (206, 168, 112), (150, 110, 66)]):
        m = (i + 1) * k
        d.ellipse((ex - H // 3 + m, y0 + m, x1 + H // 6 - m, y1 - m), fill=t + (255,))
    im = im.filter(ImageFilter.GaussianBlur(0.6))
    return im.resize((im.width // k, im.height // k), Image.LANCZOS)

items = [
    cutout((95, 155, 215, 248), (150, 190)),     # rocher moussu
    cutout((1095, 335, 1225, 425), (1150, 370)), # amas de rochers
    soft((755, 510, 885, 605)),                  # fougère
    soft((725, 255, 785, 290), 0.5),             # cailloux
    soft((695, 222, 770, 275), 0.5),             # terre retournée
    log(30, True, 1),
    log(22, False, 2),
]
sheet = Image.new('RGBA', (sum(i.width for i in items) + 8 * len(items), max(i.height for i in items)), (90, 140, 60, 255))
x = 0
for k, it in enumerate(items, 1):
    it.save(f'{out_dir}/forest_litter{k}.png')
    sheet.alpha_composite(it, (x, 0)); x += it.width + 8
    print(k, it.size)
