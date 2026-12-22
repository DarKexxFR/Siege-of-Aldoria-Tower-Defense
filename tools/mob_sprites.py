"""Planches provisoires (8 × 4 cases de 64 px) des ennemis qui n'ont pas encore leur image Gemini.
Usage : python tools/mob_sprites.py [nom ...]      (sans nom : celles qui manquent)
Le chamane, le porte-bouclier et le golem partent des planches du gobelin, de l'orc et du troll ; les autres sont dessinés.
Importer une image du même nom avec gemini_assets.py --import remplace la planche provisoire."""
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/enemies"
C = 64
DOWN, UP, LEFT, RIGHT = range(4)


class Cel:
    """Une image de 64 × 64 : chaque forme reçoit une lumière en haut à gauche et une ombre en bas à droite."""

    def __init__(self):
        self.img = Image.new("RGBA", (C, C))

    def _put(self, mask, color, shade=2):
        r, g, b = color
        for dx, k in ((0, 1.0), (shade, .66), (-shade, 1.3)):
            m = mask if not dx else ImageChops.subtract(mask, ImageChops.offset(mask, -dx, -dx))
            if dx and not shade:
                continue
            self.img.paste(tuple(min(255, int(v * k)) for v in (r, g, b)) + (255,), (0, 0), m)

    def _mask(self, draw):
        m = Image.new("L", (C, C))
        draw(ImageDraw.Draw(m))
        return m

    def oval(self, cx, cy, rx, ry, color, shade=2):
        self._put(self._mask(lambda d: d.ellipse((cx - rx, cy - ry, cx + rx, cy + ry), fill=255)), color, shade)

    def poly(self, pts, color, shade=2):
        self._put(self._mask(lambda d: d.polygon(pts, fill=255)), color, shade)

    def limb(self, pts, w, color, shade=1):
        def draw(d):
            d.line(pts, fill=255, width=w, joint="curve")
            for x, y in pts:
                d.ellipse((x - w / 2 + .5, y - w / 2 + .5, x + w / 2 - .5, y + w / 2 - .5), fill=255)
        self._put(self._mask(draw), color, shade)

    def dots(self, pts, color, r=1):
        d = ImageDraw.Draw(self.img)
        for x, y in pts:
            d.rectangle((x - r + 1, y - r + 1, x + r - 1, y + r - 1), fill=color + (255,))

    def done(self, mirror=False):
        """Contour noir d'un pixel."""
        a = self.img.getchannel("A").point(lambda v: 255 if v > 110 else 0)
        out = Image.new("RGBA", (C, C))
        out.paste((14, 12, 16, 255), (0, 0), ImageChops.lighter(a, a.filter(ImageFilter.MaxFilter(3))))
        out.paste(self.img, (0, 0), a)
        return out.transpose(Image.FLIP_LEFT_RIGHT) if mirror else out


def wave(f, phase=0.0):
    return math.sin((f / 8 + phase) * 2 * math.pi)


# ── Dessinés ────────────────────────────────────────────────────────────────
def wolf(d, f):
    c, fur, dark, pale = Cel(), (122, 116, 118), (82, 77, 84), (176, 168, 158)
    if d in (LEFT, RIGHT):
        hop = round(abs(wave(f, .1)) * 3)
        y = 36 - hop
        for x, ph, col in ((22, .5, dark), (43, 0, dark), (19, .1, fur), (46, .6, fur)):   # pattes arrière-plan puis avant-plan
            s = wave(f, ph)
            c.limb([(x, y + 5), (x + s * 5, y + 12), (x + s * 9, min(57, y + 21 - max(0, wave(f, ph + .25)) * 4))], 4, col)
        c.poly([(16, y - 4), (4, y - 7 + wave(f) * 3), (2, y - 2 + wave(f) * 3), (16, y + 3)], dark)
        c.oval(31, y, 17, 8, fur)
        c.oval(43, y - 1, 9, 10, fur)
        c.poly([(18, y - 6), (28, y - 11), (44, y - 12), (46, y - 6), (30, y - 5)], dark, 1)
        for x in (25, 29, 33):                                        # côtes saillantes
            c.limb([(x, y - 2), (x - 1, y + 5)], 1, dark, 0)
        c.oval(50, y - 10, 7, 6, fur)
        c.poly([(53, y - 13), (63, y - 7), (62, y - 4), (52, y - 5)], pale, 1)
        c.poly([(45, y - 14), (45, y - 23), (51, y - 15)], dark, 1)
        c.poly([(49, y - 14), (51, y - 22), (55, y - 14)], fur, 1)
        c.dots([(53, y - 11)], (255, 206, 70), 2)
        c.dots([(62, y - 7)], (20, 16, 20), 2)
        return c.done(d == LEFT)
    y = 34 - round(abs(wave(f)) * 2)
    for x, ph in ((24, 0), (40, .5)):
        c.limb([(x, y + 8), (x, 57 - max(0, wave(f, ph)) * 6)], 5, dark)
    if d == DOWN:
        c.oval(32, y, 11, 13, fur)
        c.oval(32, y + 5, 7, 8, pale)
        for s in (-1, 1):
            c.poly([(32 + s * 4, y - 14), (32 + s * 10, y - 26), (32 + s * 11, y - 12)], dark, 1)
        c.oval(32, y - 8, 10, 9, fur)
        c.poly([(27, y - 6), (37, y - 6), (35, y + 3), (29, y + 3)], pale, 1)
        c.dots([(27, y - 9), (37, y - 9)], (255, 206, 70), 2)
        c.dots([(32, y + 2)], (20, 16, 20), 2)
    else:
        for s in (-1, 1):
            c.poly([(32 + s * 3, y - 14), (32 + s * 8, y - 25), (32 + s * 9, y - 12)], dark, 1)
        c.oval(32, y - 9, 9, 8, fur)
        c.oval(32, y + 2, 11, 14, fur)
        c.poly([(28, y - 12), (36, y - 12), (37, y + 8), (27, y + 8)], dark, 1)
        c.limb([(32, y + 9), (32 + wave(f) * 5, y + 20)], 6, dark)
    return c.done()


def scorpion(d, f):
    c, shell, dark, tip = Cel(), (196, 122, 52), (134, 74, 34), (92, 34, 40)
    sway = wave(f) * 2
    if d in (LEFT, RIGHT):
        for i, x in enumerate((22, 29, 36, 43)):
            s = wave(f, i * .25) * 3
            c.limb([(x, 44), (x + s - 3, 48), (x + s * 1.6 - 4, 57)], 3, dark)
        tail = [(16, 41), (9, 33), (8, 23), (14, 14), (24, 10 + sway / 2), (32, 13 + sway)]
        for i, (x, y) in enumerate(tail):
            c.oval(x, y, 5.5 - i * .4, 5 - i * .4, shell if i % 2 else dark, 1)
        c.poly([(31, 11 + sway), (42, 16 + sway), (33, 18 + sway)], tip, 1)
        for i, x in enumerate((20, 27, 34)):
            c.oval(x, 42, 8, 7, shell if i % 2 else (176, 104, 44))
        c.oval(42, 43, 8, 6, shell)
        c.limb([(45, 45), (52, 41 + sway / 2)], 4, dark)
        c.oval(55, 38 + sway / 2, 6, 5, shell)
        c.poly([(56, 34 + sway / 2), (63, 33 + sway), (60, 39 + sway / 2)], tip, 1)
        c.poly([(56, 41 + sway / 2), (63, 43 - sway / 2), (59, 38 + sway / 2)], dark, 1)
        c.dots([(46, 40)], (20, 12, 16), 2)
        return c.done(d == LEFT)
    for s in (-1, 1):
        for i in range(4):
            k = wave(f, i * .25 + (s > 0) * .5) * 3
            c.limb([(32 + s * 7, 34 + i * 5), (32 + s * 17, 31 + i * 6 + k), (32 + s * 22, 40 + i * 5 + k)], 3, dark)
    head = 50 if d == DOWN else 26
    for s in (-1, 1):
        y = head + (6 if d == DOWN else -8) + sway * s
        c.limb([(32 + s * 6, head), (32 + s * 14, y)], 4, dark)
        c.oval(32 + s * 16, y, 5, 5, shell)
        t = 7 if d == DOWN else -7
        c.poly([(32 + s * 13, y + t * .4), (32 + s * 11, y + t), (32 + s * 17, y + t * .6)], tip, 1)
        c.poly([(32 + s * 17, y + t * .4), (32 + s * 20, y + t), (32 + s * 21, y + t * .2)], dark, 1)
    order = range(4) if d == DOWN else range(3, -1, -1)
    for i in order:
        y = 31 + i * 6 if d == DOWN else 26 + i * 6
        c.oval(32, y, 9.5 - abs(i - 1.5), 6, shell if i % 2 else (176, 104, 44))
    base = 28 if d == DOWN else 46
    for i in range(5):
        c.oval(32 + sway * i / 3, base - i * 5, 4.5 - i * .25, 4, dark if i % 2 else shell, 1)
    c.poly([(29 + sway, base - 22), (35 + sway, base - 22), (32 + sway * 1.4, base - (13 if d == DOWN else 31))], tip, 1)
    if d == DOWN:
        c.dots([(29, 52), (35, 52)], (20, 12, 16), 2)
    return c.done()


def wisp(d, f):
    c = Cel()
    k = wave(f)
    for r, col in ((1.0, (28, 122, 132)), (.74, (60, 196, 186)), (.46, (196, 255, 232))):
        w, cy = 15 * r, 38
        tip = 20 + (1 - r) * 18 - k * 2
        pts = []
        for i in range(25):                         # goutte de flamme dont la pointe ondule
            a = i / 24 * 2 * math.pi
            x, y = math.sin(a), -math.cos(a)
            up = max(0, y * -1)
            pts.append((32 + x * w * (1 - up * .55) + up ** 2 * k * 5, cy + (y * (cy - tip) if y < 0 else y * w)))
        c.poly(pts, col, 0)
    for i, s in enumerate((-1, 1)):                 # deux mèches, comme des bois de cerf
        c.limb([(32 + s * 8, 28), (32 + s * 14, 20 + k * s), (32 + s * 13, 12 - k * s)], 3, (60, 196, 186), 0)
        c.limb([(32 + s * 13, 20), (32 + s * 19, 16 + k)], 2, (60, 196, 186), 0)
    for i in range(3):                              # étincelles
        t = (f / 8 + i / 3) % 1
        c.dots([(18 + i * 14, 58 - t * 22)], (150, 244, 214), 1 + (t < .5))
    if d != UP:
        dx = {DOWN: 0, LEFT: -5, RIGHT: 5}[d]
        for s in (-1, 1):
            c.oval(32 + dx + s * 5, 38, 2.4, 3.6, (12, 44, 56), 0)
    return c.done()


def skeleton(d, f):
    c, bone, old, rust = Cel(), (226, 216, 190), (168, 154, 128), (150, 96, 66)
    bob = round(abs(wave(f)) * 2)
    y = 4 + bob
    side = d in (LEFT, RIGHT)
    for s, ph in ((-1, 0), (1, .5)):
        k = wave(f, ph)
        if side:
            c.limb([(31, y + 34), (32 + k * 6, y + 42), (31 + k * 10, 58 - max(0, wave(f, ph + .25)) * 5)], 3, bone if s > 0 else old)
            c.limb([(31 + k * 10, 58 - max(0, wave(f, ph + .25)) * 5), (36 + k * 10, 58 - max(0, wave(f, ph + .25)) * 5)], 3, bone if s > 0 else old)
        else:
            foot = 58 - max(0, k) * 7
            c.limb([(32 + s * 4, y + 34), (32 + s * 6, y + 43), (32 + s * 6, foot)], 4, bone)
            c.limb([(32 + s * 6, foot), (32 + s * 8, foot)], 4, old)
    if side:
        k = wave(f, .5) * 5
        c.limb([(31, y + 21), (27 - k, y + 29), (31 - k, y + 35)], 3, old)
        c.limb([(31, y + 17), (30, y + 34)], 4, old)
        for i in range(4):
            c.limb([(29, y + 20 + i * 3.4), (37, y + 21 + i * 3.4)], 2, bone, 0)
        c.oval(31, y + 34, 6, 3, bone, 1)
        c.limb([(49, y + 34), (62, y + 18)], 4, rust)
        c.limb([(31, y + 20), (37 + k * .4, y + 28), (47, y + 32)], 3, bone)
        c.limb([(45, y + 29), (50, y + 36)], 2, (92, 62, 44), 0)
        c.oval(33, y + 9, 9, 8, bone)
        c.poly([(33, y + 13), (42, y + 12), (41, y + 18), (34, y + 18)], bone, 1)
        c.oval(38, y + 9, 2.6, 3, (24, 18, 26), 0)
        c.dots([(39, y + 9)], (120, 236, 190), 1)
        c.dots([(36, y + 16), (38, y + 16), (40, y + 16)], (70, 58, 54), 1)
        return c.done(d == LEFT)
    c.limb([(32, y + 17), (32, y + 34)], 4, old)
    for i in range(4):
        w = 9 - abs(i - 1)
        c.limb([(32 - w, y + 20 + i * 3.6), (32 + w, y + 20 + i * 3.6)], 2, bone, 0)
    c.oval(32, y + 35, 7, 3.4, bone, 1)
    for s in (-1, 1):
        k = wave(f, 0 if s > 0 else .5) * 3
        hand = (32 + s * 15, y + 35 + k)
        if (s < 0) == (d == DOWN):
            c.limb([(hand[0], hand[1]), (hand[0] + s * 4, hand[1] + 17)], 4, rust)
            c.limb([(hand[0] - 4, hand[1] + 2), (hand[0] + 5, hand[1])], 2, (92, 62, 44), 0)
        c.limb([(32 + s * 10, y + 20), (32 + s * 14, y + 27 + k / 2), hand], 3, bone)
    c.oval(32, y + 9, 10, 9, bone)
    if d == DOWN:
        c.poly([(27, y + 14), (37, y + 14), (36, y + 20), (28, y + 20)], bone, 1)
        for s in (-1, 1):
            c.oval(32 + s * 4, y + 9, 2.8, 3.2, (24, 18, 26), 0)
            c.dots([(32 + s * 4, y + 9)], (120, 236, 190), 1)
        c.dots([(32, y + 13)], (24, 18, 26), 1)
        c.dots([(29, y + 18), (32, y + 18), (35, y + 18)], (70, 58, 54), 1)
    else:
        c.limb([(28, y + 5), (31, y + 9), (30, y + 12)], 1, old, 0)
    return c.done()


# ── Tirés d'une planche existante ───────────────────────────────────────────
def _cell(name, d, f):
    sheet = Image.open(OUT / name).convert("RGBA")
    return sheet.crop((f * C, d * C, f * C + C, d * C + C))


def _split(img):
    a = np.asarray(img).astype(float)
    return a, a[..., 0], a[..., 1], a[..., 2], a[..., 3] > 0


def golem(d, f):
    a, r, g, b, on = _split(_cell("troll_walk.png", d, f))
    lum = (r + g + b) / 3
    core = np.asarray(Image.fromarray((on * 255).astype(np.uint8)).filter(ImageFilter.MinFilter(5))) > 0
    moss = on & (g > r + 6) & (g > b + 20)
    crack = core & (lum < 74) & ~moss
    out = np.stack([lum * .62 + 8, lum * .52 + 6, lum * .54 + 10], -1)            # basalte
    heat = np.clip(lum / 150, .35, 1)[..., None]
    out = np.where(moss[..., None], heat * np.array([255, 128, 34]), out)         # la mousse devient lave
    out = np.where(crack[..., None], np.array([255, 168, 52]) * (.72 + .28 * abs(wave(f / 2))), out)
    a[..., :3] = np.clip(out, 0, 255)
    return Image.fromarray(a.astype(np.uint8))


def shieldbearer(d, f):
    a, r, g, b, on = _split(_cell("orc3_run_with_shadow.png", d, f))
    lum = (r + g + b) / 3
    red, metal = on & (r > g * 1.5) & (r > b * 1.4), on & (abs(r - g) < 60) & (r >= g) & (g > b) & (lum > 30)
    steel = np.stack([lum * .92, lum * 1.0, lum * 1.14], -1)
    out = np.where(red[..., None], np.stack([lum * .52, lum * .5, lum * .72], -1), a[..., :3])
    out = np.where(metal[..., None], steel, out)
    a[..., :3] = np.clip(out, 0, 255)
    return Image.fromarray(a.astype(np.uint8))


def shaman(d, f):
    a, r, g, b, on = _split(_cell("goblin_walk.png", d, f))
    lum = (r + g + b) / 3
    cloth = on & (r > g * 1.12) & (lum < 130)
    skin = g > r * 1.15
    a[..., :3] = np.where(cloth[..., None], np.stack([lum * .55, lum * .95, lum * 1.15], -1), a[..., :3])
    yy, xx = np.mgrid[0:C, 0:C]
    knife = {DOWN: (xx < 20) & (yy > 44), UP: (xx > 44) & (yy > 44), LEFT: (xx < 24) & (yy > 28) & (yy < 45),
             RIGHT: (xx > 40) & (yy > 28) & (yy < 45)}[d]
    a[..., 3] = np.where(knife & ~skin, 0, a[..., 3])
    c = Cel()
    x = {DOWN: 14, UP: 50, LEFT: 17, RIGHT: 47}[d]
    c.img = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
    c.limb([(x, 14), (x, 60)], 3, (126, 84, 48))
    c.limb([(x - 4, 14), (x, 18), (x + 4, 14)], 2, (214, 204, 176), 0)
    c.oval(x, 9, 5, 5, (92, 226, 130) if f % 4 < 2 else (132, 250, 164), 1)
    c.dots([(x - 1, 7)], (232, 255, 226), 2)
    cx = {DOWN: 32, UP: 32, LEFT: 30, RIGHT: 34}[d]
    for s in (-1, 1):                                # coiffe en os
        c.limb([(cx + s * 5, 7), (cx + s * 9, 1)], 3, (222, 212, 184))
    c.limb([(cx - 8, 9), (cx + 8, 9)], 3, (158, 62, 50))
    return c.done()


MOBS = {"wolf_walk": wolf, "shaman_walk": shaman, "scorpion_walk": scorpion, "wisp_walk": wisp,
        "skeleton_walk": skeleton, "shieldbearer_walk": shieldbearer, "golem_walk": golem}


def main():
    names = sys.argv[1:] or [n for n in MOBS if not (OUT / f"{n}.png").exists()]
    for n in names:
        sheet = Image.new("RGBA", (8 * C, 4 * C))
        for d in range(4):
            for f in range(8):
                sheet.paste(MOBS[n](d, f), (f * C, d * C))
        sheet.save(OUT / f"{n}.png")
        print(f"  ✅ {n}.png")


if __name__ == "__main__":
    main()
