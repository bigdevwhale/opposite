"""Builds the Google Play graphics in docs/google-play/graphics from the README screenshots.

    python tools/play.py

Takes docs/screenshots/<lang>/<n>-<name>.jpg (1080 px wide renders of the demo store, see tools/shots.py) and writes
the 512 px icon, the 1024x500 feature graphics, the 1600x900 launch posts and six 1080x1920 captioned screenshots
per language. Play wants screenshots no longer than twice their width, so each screen runs off the bottom edge
under its caption. The look is the app's: the winter-evening blue with snowflakes and gold sparks, a garland across
the top, captions in Lobster in cream and gold, the screen laid on like a postcard with a gold edge. The banner and
the post are the painted house at dusk. Needs `pip install pillow`.
"""
import math
import random
import re
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
import icon as launcher  # noqa: E402  the launcher icon's shapes

OUT = ROOT / "docs/google-play/graphics"
SHOTS = ROOT / "docs/screenshots"
RES = ROOT / "app/src/main/res"
ART = ROOT / "app/src/main/assets/art"
LOBSTER = RES / "font/lobster.ttf"
NUNITO = RES / "font/nunito.ttf"

# The palette (ui/theme/Theme.kt and the festive background in ui/Kit.kt).
BLUE_TOP = (0x2E, 0x4C, 0x8C)
BLUE = (0x1C, 0x32, 0x64)
BLUE_DEEP = (0x15, 0x26, 0x4E)
INK = (0xFB, 0xEF, 0xDD)
GOLD = (0xF6, 0xC6, 0x5B)
GOLD_DEEP = (0xB8, 0x86, 0x2E)
RIBBON = (0xB3, 0x20, 0x2C)
BULBS = [(0xFF, 0x5A, 0x4A), (0xFF, 0xD2, 0x4A), (0x5A, 0xD6, 0x7A), (0x5A, 0xA8, 0xFF), (0xFF, 0x8A, 0xD8)]

NAME = "The House Opposite"
NAMES = {"en": NAME, "ru": "Дом напротив"}
LINES = {
    "en": ("An advent calendar across the yard:", "a window lights after each sunset"),
    "ru": ("Адвент-календарь через двор:", "после заката загорается окно"),
}

# The order they appear in the store and the caption: a line in cream and one in gold.
# Screens listed in BOTTOM show their lower part (the task sheet rises from the bottom).
BOTTOM = {"2-task"}
PAGES = [
    ("1-house", ("24 windows across the yard,", "one lights each evening"), ("24 окна через двор,", "каждый вечер горит новое")),
    ("2-task", ("A window lights for a small", "real deed of the day"), ("Окно зажигает маленькое", "настоящее дело дня")),
    ("3-room", ("Behind every window,", "someone's December"), ("За каждым окном –", "чей-то декабрь")),
    ("4-notebook", ("Who is the Secret Grandfather?", "Clues in the notebook"), ("Кто такой Тайный Дед?", "Улики в блокноте")),
    ("6-tree", ("An ornament for every window:", "your tree grows all month"), ("Игрушка за каждое окно:", "ёлка наряжается весь месяц")),
    ("7-gifts", ("Real presents behind windows,", "for you or someone dear"), ("Настоящие подарки за окнами –", "себе или близкому")),
]


def font(size, path=LOBSTER, weight=None):
    f = ImageFont.truetype(str(path), size)
    if weight is not None:
        try:
            f.set_variation_by_axes([weight])
        except (OSError, AttributeError):
            pass
    return f


def nunito(size, weight=700):
    return font(size, NUNITO, weight)


def fit(text, size, width, maker=font):
    while size > 20 and maker(size).getlength(text) > width:
        size -= 2
    return maker(size)


# ---- the launcher icon, drawn from the same shapes as the vector drawables -------------------------------------

def _colour(c):
    """#RRGGBB or #AARRGGBB to RGBA."""
    c = c.lstrip("#")
    if len(c) == 6:
        return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
    a, r, g, b = (int(c[i:i + 2], 16) for i in (0, 2, 4, 6))
    return (r, g, b, a)


def _subpaths(d):
    """Flattens the little path language tools/icon.py writes (M m h v H V L Q q T a z) into polygons."""
    toks = re.findall(r"[MmHhVvLlQqTtAaZz]|-?\d*\.?\d+(?:e-?\d+)?", d)
    out, pts = [], []
    x = y = sx = sy = 0.0
    cx = cy = None  # last quadratic control point, for T
    i, cmd = 0, None

    def num():
        nonlocal i
        v = float(toks[i])
        i += 1
        return v

    def quad(x0, y0, qx, qy, x1, y1):
        for k in range(1, 13):
            t = k / 12
            pts.append(((1 - t) ** 2 * x0 + 2 * (1 - t) * t * qx + t * t * x1, (1 - t) ** 2 * y0 + 2 * (1 - t) * t * qy + t * t * y1))

    while i < len(toks):
        if re.match(r"[A-Za-z]", toks[i]):
            cmd = toks[i]
            i += 1
            if cmd in "Zz":
                if pts:
                    out.append(pts)
                pts, x, y = [], sx, sy
                continue
        if cmd in "Mm":
            nx, ny = num(), num()
            x, y = (x + nx, y + ny) if cmd == "m" else (nx, ny)
            if pts:
                out.append(pts)
            pts, sx, sy = [(x, y)], x, y
            cmd = "l" if cmd == "m" else "L"
        elif cmd in "Ll":
            nx, ny = num(), num()
            x, y = (x + nx, y + ny) if cmd == "l" else (nx, ny)
            pts.append((x, y))
        elif cmd in "Hh":
            v = num()
            x = x + v if cmd == "h" else v
            pts.append((x, y))
        elif cmd in "Vv":
            v = num()
            y = y + v if cmd == "v" else v
            pts.append((x, y))
        elif cmd in "Qq":
            qx, qy, nx, ny = num(), num(), num(), num()
            if cmd == "q":
                qx, qy, nx, ny = x + qx, y + qy, x + nx, y + ny
            quad(x, y, qx, qy, nx, ny)
            cx, cy, x, y = qx, qy, nx, ny
        elif cmd in "Tt":
            nx, ny = num(), num()
            if cmd == "t":
                nx, ny = x + nx, y + ny
            qx, qy = (2 * x - cx, 2 * y - cy) if cx is not None else (x, y)
            quad(x, y, qx, qy, nx, ny)
            cx, cy, x, y = qx, qy, nx, ny
        elif cmd in "Aa":
            # only the circles the icon uses: two half arcs of radius r
            r, _, _, _, _, nx, ny = (num() for _ in range(7))
            if cmd == "a":
                nx, ny = x + nx, y + ny
            mx, my = (x + nx) / 2, (y + ny) / 2
            a0 = math.atan2(y - my, x - mx)
            for k in range(1, 25):
                a = a0 + math.pi * k / 24
                pts.append((mx + r * math.cos(a), my + r * math.sin(a)))
            x, y = nx, ny
    if pts:
        out.append(pts)
    return out


def _vector(shapes, size, view=108):
    big = size * 4
    k = big / view
    g = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    for d, c in shapes:
        layer = Image.new("RGBA", g.size, (0, 0, 0, 0))
        dr = ImageDraw.Draw(layer)
        for poly in _subpaths(d):
            if len(poly) > 2:
                dr.polygon([(px * k, py * k) for px, py in poly], fill=_colour(c))
        g.alpha_composite(layer)
    return g.resize((size, size), Image.LANCZOS)


def icon_square(size):
    """The adaptive icon flattened: the visible middle two thirds of the 108 dp layers."""
    stars = [(20, 22), (86, 18), (76, 30), (24, 44), (90, 52), (16, 70)]
    bg = [(launcher.rect(0, 0, 108, 108), launcher.SKY)]
    bg += [(f"M{x},{y}m-.8,0a.8,.8 0 1,0 1.6,0a.8,.8 0 1,0 -1.6,0", "#CCFFFFFF") for x, y in stars]
    bg.append(("M0,86 Q30,80 54,87 T108,84 V108 H0z", "#C9D4EA"))
    full = size * 108 // 72
    g = _vector(bg, full)
    g.alpha_composite(_vector(launcher.FG, full))
    o = (full - size) // 2
    return g.crop((o, o, o + size, o + size))


def icon():
    """Play wants a full square and rounds the corners itself."""
    icon_square(512).convert("RGB").save(OUT / "icon-512.png", optimize=True)


def logo(size):
    """The icon as a launcher shows it: a rounded square."""
    sq = icon_square(size)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size - 1, size - 1), size * .22, fill=255)
    sq.putalpha(mask)
    return sq


# ---- the app's evening ----------------------------------------------------------------------------------------

def evening(W, H, seed=12):
    """The background of every screen: blue lighter at the top with a warm glow, snowflakes, gold sparks."""
    g = Image.new("RGBA", (W, H))
    d = ImageDraw.Draw(g)
    stops = [(0, BLUE_TOP), (.35, (0x22, 0x3E, 0x78)), (.7, BLUE), (1, BLUE_DEEP)]
    for yy in range(H):
        t = yy / max(1, H - 1)
        for (t0, c0), (t1, c1) in zip(stops, stops[1:]):
            if t <= t1:
                u = (t - t0) / (t1 - t0)
                d.line([(0, yy), (W, yy)], fill=tuple(round(a + (b - a) * u) for a, b in zip(c0, c1)))
                break
    glow(g, W // 2, -W // 10, int(W * .9), (0xFF, 0xD8, 0x90), 40)
    r = random.Random(seed)
    for _ in range(int(W * H / 26000)):
        x, y, rad = r.random() * W, r.random() * H, 1 + r.random() * 2.4
        d.ellipse((x - rad, y - rad, x + rad, y + rad), fill=GOLD + (round(255 * (.1 + r.random() * .18)),))
    flakes = Image.new("RGBA", g.size, (0, 0, 0, 0))
    fd = ImageDraw.Draw(flakes)
    for _ in range(int(W * H / 60000)):
        x, y, rad = r.random() * W, r.random() * H, 7 + r.random() * 9
        a = round(255 * (.12 + r.random() * .12))
        for k in range(3):
            ang = k * math.pi / 3
            dx, dy = math.cos(ang) * rad, math.sin(ang) * rad
            fd.line((x - dx, y - dy, x + dx, y + dy), fill=(255, 255, 255, a), width=2)
    g.alpha_composite(flakes)
    return g


def glow(g, cx, cy, r, colour, alpha=150):
    mask = Image.new("L", g.size, 0)
    ImageDraw.Draw(mask).ellipse((cx - r, cy - r, cx + r, cy + r), fill=alpha)
    g.paste(Image.new("RGBA", g.size, colour + (255,)), (0, 0), mask.filter(ImageFilter.GaussianBlur(r / 2.5)))


def garland(g, y0=6, sag=30, n=3, per=6, bulb=12):
    """A string of coloured bulbs sagging across the top, like the app's."""
    W = g.width
    seg = W / n
    lights = Image.new("RGBA", g.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(lights)
    wire = []
    for i in range(n):
        for k in range(41):
            t = k / 40
            wire.append((i * seg + seg * t, y0 + 4 * sag * t * (1 - t)))
    d.line(wire, fill=(0x1C, 0x2A, 0x1C, 255), width=3)
    b = 0
    for i in range(n):
        for j in range(1, per + 1):
            t = j / (per + 1)
            x, y = i * seg + seg * t, y0 + 4 * sag * t * (1 - t)
            col = BULBS[b % len(BULBS)]
            b += 1
            glow(lights, int(x), int(y + bulb), bulb * 2, col, 110)
            d = ImageDraw.Draw(lights)
            d.rectangle((x - bulb * .3, y, x + bulb * .3, y + bulb * .45), fill=(0x2A, 0x2A, 0x2A, 255))
            d.ellipse((x - bulb * .5, y + bulb * .35, x + bulb * .5, y + bulb * 1.7), fill=col + (255,))
            d.ellipse((x - bulb * .25, y + bulb * .6, x - bulb * .05, y + bulb * .95), fill=(255, 255, 255, 190))
    g.alpha_composite(lights)


def rounded(im, r):
    mask = Image.new("L", im.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, im.width - 1, im.height - 1), r, fill=255)
    out = im.convert("RGBA")
    out.putalpha(mask)
    return out


def lay(g, card, x, y, r=48):
    """A screen laid on like a postcard: rounded corners, a deep shadow and a gold edge."""
    sh = Image.new("RGBA", (card.width + 160, card.height + 160), (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle((80, 100, 80 + card.width, 100 + card.height), r, fill=(4, 10, 30, 190))
    g.alpha_composite(sh.filter(ImageFilter.GaussianBlur(30)), (x - 80, y - 80))
    g.alpha_composite(rounded(card, r), (x, y))
    ImageDraw.Draw(g).rounded_rectangle((x - 3, y - 3, x + card.width + 2, y + card.height + 2), r + 3, outline=GOLD_DEEP, width=6)
    ImageDraw.Draw(g).rounded_rectangle((x - 1, y - 1, x + card.width, y + card.height), r + 1, outline=GOLD, width=2)


def star_rule(g, cx, y, half=170):
    """The gold rule under a caption, with a star in the middle."""
    d = ImageDraw.Draw(g)
    d.line((cx - half, y, cx - 36, y), fill=GOLD, width=4)
    d.line((cx + 36, y, cx + half, y), fill=GOLD, width=4)
    pts = []
    for k in range(10):
        a = -math.pi / 2 + k * math.pi / 5
        rr = 24 if k % 2 == 0 else 10
        pts.append((cx + rr * math.cos(a), y + rr * math.sin(a)))
    d.polygon(pts, fill=GOLD)


def shadow_text(d, xy, text, f, fill, anchor="mm", off=4):
    d.text((xy[0], xy[1] + off), text, font=f, fill=(6, 12, 34), anchor=anchor)
    d.text(xy, text, font=f, fill=fill, anchor=anchor)


def screenshot(src, caption, bottom=False):
    W, H = 1080, 1920
    g = evening(W, H)
    garland(g)
    d = ImageDraw.Draw(g)
    f = min((fit(c, 84, W - 110) for c in caption), key=lambda x: x.size)
    shadow_text(d, (W / 2, 128), caption[0], f, INK)
    shadow_text(d, (W / 2, 226), caption[1], f, GOLD)
    star_rule(g, W // 2, 304)
    im = Image.open(src).convert("RGB")
    w = 880
    im = im.resize((w, round(im.height * w / im.width)), Image.LANCZOS)
    top = 368
    # only the top corners show: the screen runs on past the bottom edge
    h = H - top + 60
    lay(g, im.crop((0, im.height - h, w, im.height) if bottom else (0, 0, w, h)), (W - w) // 2, top)
    return g.convert("RGB")


# ---- the banner and the post: the painted house at dusk --------------------------------------------------------

def house(W, H, size, x):
    """The evening blue with the painted house (facade_dusk) of `size` px at `x`, its left edge fading into the blue."""
    g = evening(W, H, seed=5)
    art = Image.open(ART / "facade_dusk.webp").convert("RGBA").resize((size, size), Image.LANCZOS)
    y = (H - size) // 2 + size // 14
    fade = Image.new("L", art.size, 255)
    fd = ImageDraw.Draw(fade)
    edge = size // 3
    for i in range(edge):
        t = i / edge
        fd.line([(i, 0), (i, size)], fill=round(255 * t * t * (3 - 2 * t)))
    art.putalpha(fade)
    g.alpha_composite(art, (x, y))
    return g


def shade(g, until, strength=200):
    """A dark-blue veil from the left edge, fading out smoothly by `until`, for the text."""
    mask = Image.new("L", g.size, 0)
    d = ImageDraw.Draw(mask)
    for x in range(until):
        t = max(0., (x / until - .45) / .55)
        d.line([(x, 0), (x, g.height)], fill=round(strength * (1 - t * t * (3 - 2 * t))))
    g.paste(Image.new("RGBA", g.size, BLUE_DEEP + (255,)), (0, 0), mask)


def feature(lang):
    W, H = 1024, 500
    g = house(W, H, 760, 380)
    shade(g, 620)
    garland(g, y0=2, sag=18, per=7, bulb=9)
    g.alpha_composite(logo(104), (52, 64))
    d = ImageDraw.Draw(g)
    name = NAMES[lang]
    shadow_text(d, (176, 116), name, fit(name, 64, 400), INK, anchor="lm", off=3)
    lines = LINES[lang]
    f = min((fit(t, 34, 450, lambda s: nunito(s, 700)) for t in lines), key=lambda x: x.size)
    d.line((56, 214, 210, 214), fill=GOLD, width=5)
    for i, t in enumerate(lines):
        d.text((54, 240 + i * 48), t, font=f, fill=INK if i == 0 else GOLD)
    plaque(g, 56, 370, "Advent · mystery · tree" if lang == "en" else "Адвент · загадка · ёлка", 26)
    g.convert("RGB").save(OUT / f"feature-graphic-{lang}.png", optimize=True)


def plaque(g, x, y, text, size, fill=RIBBON, deep=(0x7A, 0x12, 0x1C)):
    """A red ribbon-coloured pill with cream text."""
    d = ImageDraw.Draw(g)
    pf = nunito(size, 800)
    tw = int(pf.getlength(text))
    h = int(size * 2.1)
    d.rounded_rectangle((x, y + 6, x + tw + size * 2, y + h + 6), h // 2, fill=deep)
    d.rounded_rectangle((x, y, x + tw + size * 2, y + h), h // 2, fill=fill, outline=GOLD, width=2)
    d.text((x + size, y + h // 2), text, font=pf, fill=INK, anchor="lm")


def post(lang):
    """The launch post: the banner's look at 1600x900, with a «now on Google Play» plaque."""
    W, H = 1600, 900
    g = house(W, H, 1180, 560)
    shade(g, 980)
    garland(g, y0=4, sag=26, per=8, bulb=13)
    g.alpha_composite(logo(150), (92, 110))
    d = ImageDraw.Draw(g)
    name = NAMES[lang]
    shadow_text(d, (272, 186), name, fit(name, 100, 560), INK, anchor="lm")
    d.line((96, 330, 360, 330), fill=GOLD, width=7)
    lines = LINES[lang]
    f = min((fit(t, 50, 700, lambda s: nunito(s, 700)) for t in lines), key=lambda x: x.size)
    for i, t in enumerate(lines):
        d.text((92, 372 + i * 72), t, font=f, fill=INK if i == 0 else GOLD)
    plaque(g, 96, 640, "Now on Google Play" if lang == "en" else "Теперь в Google Play", 40)
    g.convert("RGB").save(OUT / f"post-{lang}.png", optimize=True)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    icon()
    for lang in ("en", "ru"):
        feature(lang)
        post(lang)
        folder = OUT / f"screenshots-{lang}"
        folder.mkdir(exist_ok=True)
        for i, (name, en, ru) in enumerate(PAGES, 1):
            screenshot(SHOTS / lang / f"{name}.jpg", en if lang == "en" else ru, name in BOTTOM).save(folder / f"{i}.png", optimize=True)
    print("done:", OUT)


if __name__ == "__main__":
    main()
