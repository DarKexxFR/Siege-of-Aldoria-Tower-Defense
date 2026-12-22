"""Génère les traces de siège de la forteresse (fortress_mark_*.png) : impacts de boulets et fissures, à plat sur les dalles."""
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/tiles"
K = 4  # dessin agrandi puis réduit
DARK, LIGHT = (38, 40, 45), (150, 153, 156)


def crack(d, rnd, x, y, angle, length, width):
    """Fissure en ligne brisée, qui s'affine et se ramifie."""
    steps = max(3, int(length / (5 * K)))
    for i in range(steps):
        angle += rnd.uniform(-.55, .55)
        nx, ny = x + math.cos(angle) * length / steps, y + math.sin(angle) * length / steps * .8
        w = max(K // 2, int(width * (1 - i / steps)))
        d.line((x + K * .8, y + K * .8, nx + K * .8, ny + K * .8), fill=LIGHT + (70,), width=w)
        d.line((x, y, nx, ny), fill=DARK + (200,), width=w)
        if rnd.random() < .35 and length > 10 * K:
            crack(d, rnd, nx, ny, angle + rnd.choice((-1, 1)) * rnd.uniform(.6, 1.1), length * .35, w * .7)
        x, y = nx, ny


def blob(rnd, cx, cy, rx, ry, n=14, rough=.22):
    return [(cx + math.cos(a) * rx * (r := rnd.uniform(1 - rough, 1 + rough)), cy + math.sin(a) * ry * r)
            for a in (2 * math.pi * i / n for i in range(n))]


def impact(seed, size):
    """Cratère de boulet : poussière sombre, dalle éclatée, cassures en étoile et éclats autour."""
    rnd = random.Random(seed)
    s = size * K
    img = Image.new("RGBA", (s, s))
    d = ImageDraw.Draw(img, "RGBA")
    c = s / 2
    for i in range(5):
        r = s * (.40 - i * .045)
        d.polygon(blob(rnd, c, c, r, r * .78), fill=(30, 31, 35, 22))
    first = rnd.uniform(0, 6.28)
    for i in range(6):
        crack(d, rnd, c, c, first + i * 1.047 + rnd.uniform(-.25, .25), s * rnd.uniform(.28, .44), K * 1.5)
    d.polygon(blob(rnd, c, c, s * .17, s * .13), fill=LIGHT + (210,))
    d.polygon(blob(rnd, c - K * .5, c - K * .5, s * .14, s * .10), fill=(58, 60, 65, 255))
    d.polygon(blob(rnd, c - K * .5, c - K, s * .085, s * .055), fill=(28, 29, 33, 255))
    for _ in range(9):
        a, r, q = rnd.uniform(0, 6.28), s * rnd.uniform(.20, .42), K * rnd.uniform(.8, 1.7)
        x, y = c + math.cos(a) * r, c + math.sin(a) * r * .8
        d.polygon(blob(rnd, x + K * .6, y + K * .7, q, q * .8, 6), fill=(30, 31, 35, 150))
        d.polygon(blob(rnd, x, y, q, q * .8, 6), fill=(132, 135, 138, 255))
    return img.resize((size, size), Image.LANCZOS)


def cracks(seed, size):
    rnd = random.Random(seed)
    s = size * K
    img = Image.new("RGBA", (s, s))
    d = ImageDraw.Draw(img, "RGBA")
    a = rnd.uniform(0, 3.14)
    for turn in (0, math.pi, rnd.uniform(1.2, 1.9)):
        crack(d, rnd, s / 2, s / 2, a + turn, s * .46, K * 1.6)
    return img.resize((size, size), Image.LANCZOS)


if __name__ == "__main__":
    for name, img in {"impact1": impact(3, 58), "impact2": impact(8, 44), "impact3": impact(21, 50),
                      "crack1": cracks(5, 64), "crack2": cracks(12, 52)}.items():
        img.save(OUT / f"fortress_mark_{name}.png")
        print(f"  ✅ fortress_mark_{name}.png")
