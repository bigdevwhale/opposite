"""Writes the launcher icon from the painting tools/icon_art.webp — the house at dusk with one warm window.

python tools/icon.py

The painting is the full 108 dp adaptive-icon layer (the house sits inside the 66 dp safe circle), cut into
mipmap-*/ic_launcher_foreground.webp; the background layer is the plain dusk blue under it. The monochrome
(themed) icon and the notification icon stay vector shapes in the 108×108 space. Needs `pip install pillow`.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
DRAW = ROOT / "app/src/main/res/drawable"
RES = ROOT / "app/src/main/res"
MIP = RES / "mipmap-anydpi-v26"
ART = ROOT / "tools/icon_art.webp"
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

SKY = "#0F1A33"
HOUSE = "#3B4A6E"
DARK = "#16203B"
FRAME = "#E8E8EE"
WARM = "#FFCB6B"
WARM_D = "#F29B3B"
SNOW = "#EEF3FA"


def rect(x, y, w, h):
    return f"M{x},{y}h{w}v{h}h{-w}z"


def window(x, y, lit):
    shapes = [(rect(x - 1, y - 1, 12, 14), FRAME)]
    if lit:
        shapes += [(rect(x, y, 10, 12), WARM), (rect(x, y + 7, 10, 5), WARM_D), (f"M{x},{y}h3q-1,6 1,12h-4z M{x + 10},{y}h-3q1,6 -1,12h4z", "#C8483C")]
    else:
        shapes += [(rect(x, y, 10, 12), DARK)]
    shapes += [(rect(x + 4.6, y, .8, 12) + rect(x, y + 4, 10, .8), FRAME)]
    return shapes


FG = [(rect(30, 32, 48, 50), HOUSE), (rect(28, 29, 52, 4), SNOW)]
for row, y in enumerate([38, 54, 70]):
    for col, x in enumerate([35, 49, 63]):
        if row == 2 and col == 1:
            FG.append((rect(x, y, 10, 12), DARK))
            continue
        FG += window(x, y, row == 1 and col == 1)
FG.append(("M54,47 m-7,0 a7,7 0 1,0 14,0 a7,7 0 1,0 -14,0", "#33FFCB6B"))


def vector(shapes, w=108):
    paths = "\n".join(f'    <path android:fillColor="{c}" android:pathData="{d}" />' for d, c in shapes)
    return f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{w}dp" android:height="{w}dp" android:viewportWidth="{w}" android:viewportHeight="{w}">
{paths}
</vector>
'''


def main():
    DRAW.mkdir(parents=True, exist_ok=True)
    MIP.mkdir(parents=True, exist_ok=True)
    art = Image.open(ART).convert("RGB")
    for name, k in DENSITIES.items():
        d = RES / f"mipmap-{name}"
        d.mkdir(exist_ok=True)
        side = round(108 * k)
        art.resize((side, side), Image.LANCZOS).save(d / "ic_launcher_foreground.webp", quality=90, method=6)
    for old in ("ic_launcher_background.xml", "ic_launcher_foreground.xml"):
        (DRAW / old).unlink(missing_ok=True)
    mono = [(rect(30, 32, 48, 50), "#FFFFFFFF")]
    (DRAW / "ic_launcher_monochrome.xml").write_text(vector(mono + [(rect(49, 54, 10, 12), "#FF000000")]), encoding="utf-8")
    notify = [(rect(4, 3, 16, 18) + "M6,5v6.2h5.2V5z M12.8,5v6.2H18V5z M6,12.8V19h5.2v-6.2z M12.8,12.8V19H18v-6.2z", "#FFFFFFFF")]
    (DRAW / "ic_notify.xml").write_text(vector([("M4,3h16v18h-16z M11.2,3v18h1.6V3z M4,11.2h16v1.6H4z", "#FFFFFFFF")], 24).replace('android:fillColor="#FFFFFFFF"', 'android:fillColor="#FFFFFFFF" android:fillType="evenOdd"'), encoding="utf-8")
    (MIP / "ic_launcher.xml").write_text('''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
''', encoding="utf-8")
    (RES / "values/ic_launcher_background.xml").write_text('''<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#1F3470</color>
</resources>
''', encoding="utf-8")
    print("icon written")


if __name__ == "__main__":
    main()
