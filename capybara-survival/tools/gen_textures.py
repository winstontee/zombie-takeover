#!/usr/bin/env python3
"""Generates every texture Capybara Survival ships: entity skins, the mod logo and the CurseForge logo.

Run from capybara-survival/:  python3 tools/gen_textures.py
Deterministic (fixed seed), so re-running produces identical files.

Each skin is painted box by box from the UV table below. Keep those tables in step with the models in
src/main/java/com/capybarasurvival/client/ (texOffs u,v and box size w,h,d).
"""
import os
import random
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "src", "main", "resources")
ENTITY = os.path.join(RES, "assets", "capybarasurvival", "textures", "entity")
rng = random.Random(20261213)

# --- UV tables: name -> (u, v, w, h, d) -------------------------------------------------------
CAPYBARA = {  # CapybaraModel, 64x64
    "body": (0, 0, 10, 8, 16),
    "head": (0, 24, 7, 7, 9),
    "ear": (32, 24, 2, 1, 1),
    "leg": (40, 24, 3, 4, 3),
}
BIG_CAT = {  # BigCatModel, 64x64
    "body": (0, 0, 8, 8, 18),
    "head": (0, 26, 7, 7, 6),
    "muzzle": (26, 26, 4, 3, 2),
    "ear": (38, 26, 2, 2, 1),
    "leg": (0, 40, 3, 7, 3),
    "tail": (12, 40, 2, 2, 12),
}
CAIMAN = {  # CaimanModel, 64x64
    "body": (0, 0, 10, 4, 18),
    "head": (0, 22, 6, 3, 10),
    "eye": (0, 35, 2, 1, 2),
    "jaw": (32, 22, 5, 1, 9),
    "tail": (0, 38, 6, 3, 10),
    "tail_tip": (32, 38, 3, 2, 10),
    "leg": (0, 51, 3, 2, 3),
}
ANACONDA = {  # AnacondaModel, 64x32
    "head": (0, 0, 5, 4, 5),
    "seg": (0, 10, 4, 4, 6),
    "seg_mid": (20, 10, 3, 3, 6),
    "seg_tip": (38, 10, 2, 2, 6),
}


def faces(u, v, w, h, d):
    """Pixel rectangles (x0, y0, x1, y1), end-exclusive, of each face of a box in Minecraft's box UV layout."""
    return {
        "top": (u + d, v, u + d + w, v + d),
        "bottom": (u + d + w, v, u + d + 2 * w, v + d),
        "right": (u, v + d, u + d, v + d + h),
        "front": (u + d, v + d, u + d + w, v + d + h),
        "left": (u + d + w, v + d, u + 2 * d + w, v + d + h),
        "back": (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
    }


def shade(c, amt):
    return tuple(max(0, min(255, v + amt)) for v in c[:3]) + (255,)


def fill(img, rect, color, spread=8):
    x0, y0, x1, y1 = rect
    for y in range(y0, y1):
        for x in range(x0, x1):
            img.putpixel((x, y), shade(color, rng.randint(-spread, spread)))


def paint_box(img, box, side, top=None, bottom=None, spread=8):
    """Paint every face: sides in `side`, the top darker (or `top`), the belly lighter (or `bottom`)."""
    f = faces(*box)
    for name in ("right", "front", "left", "back"):
        fill(img, f[name], side, spread)
    fill(img, f["top"], top or shade(side, -14), spread)
    fill(img, f["bottom"], bottom or shade(side, 18), spread)
    return f


def put(img, x, y, color):
    w, h = img.size
    if 0 <= x < w and 0 <= y < h:
        img.putpixel((x, y), color + (255,) if len(color) == 3 else color)


def side_rows(f, rows_from_bottom, color, img):
    """Overwrite the bottom `rows_from_bottom` rows of every side face (a belly line)."""
    for name in ("right", "front", "left", "back"):
        x0, y0, x1, y1 = f[name]
        fill(img, (x0, max(y0, y1 - rows_from_bottom), x1, y1), color, 6)


def spots(img, rect, n, draw_spot, margin=0):
    x0, y0, x1, y1 = rect
    for _ in range(n):
        if x1 - x0 <= 2 * margin or y1 - y0 <= 2 * margin:
            return
        draw_spot(img, rng.randint(x0 + margin, x1 - 1 - margin), rng.randint(y0 + margin, y1 - 1 - margin), rect)


def clipped(rect, x, y):
    x0, y0, x1, y1 = rect
    return x0 <= x < x1 and y0 <= y < y1


# --- capybara ----------------------------------------------------------------------------------
def capybara(fur):
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    dark = shade(fur, -40)
    f = paint_box(img, CAPYBARA["body"], fur, spread=10)
    side_rows(f, 2, shade(fur, 14), img)
    # coarse guard hairs: short darker streaks along the back and flanks
    for name in ("top", "right", "left"):
        x0, y0, x1, y1 = f[name]
        for _ in range((x1 - x0) * (y1 - y0) // 8):
            x, y = rng.randint(x0, x1 - 1), rng.randint(y0, y1 - 2)
            put(img, x, y, shade(fur, -22)[:3])
            put(img, x, y + 1, shade(fur, -16)[:3])
    h = paint_box(img, CAPYBARA["head"], shade(fur, -4), spread=7)
    x0, y0, x1, y1 = h["front"]           # 7x7 face: blunt square muzzle, eyes high and wide-set
    fill(img, (x0 + 1, y1 - 3, x1 - 1, y1), shade(fur, -30), 4)   # dark muzzle
    put(img, x0 + 2, y1 - 2, (28, 18, 12))                         # nostrils
    put(img, x1 - 3, y1 - 2, (28, 18, 12))
    for sx in ("right", "left"):                                    # eyes sit on the sides of the head, near the top
        a0, b0, a1, b1 = h[sx]
        ex = a1 - 3 if sx == "right" else a0 + 2
        put(img, ex, b0 + 2, (20, 14, 10))
        put(img, ex, b0 + 1, shade(fur, -28)[:3])
        # muzzle runs down the front third of each side
        mx0, mx1 = (a0, a0 + 3) if sx == "right" else (a1 - 3, a1)
        fill(img, (mx0, b1 - 2, mx1, b1), shade(fur, -26), 4)
    paint_box(img, CAPYBARA["ear"], dark, spread=4)
    paint_box(img, CAPYBARA["leg"], shade(fur, -22), bottom=(40, 28, 20), spread=6)
    return img


# --- big cats ----------------------------------------------------------------------------------
def rosette(color_ring, color_centre):
    def draw(img, x, y, rect):
        for dx, dy in ((-1, -1), (0, -1), (1, -1), (-1, 0), (1, 0), (-1, 1), (0, 1), (1, 1)):
            if clipped(rect, x + dx, y + dy) and rng.random() < 0.85:
                put(img, x + dx, y + dy, color_ring)
        if clipped(rect, x, y):
            put(img, x, y, color_centre)
    return draw


def dot(color):
    def draw(img, x, y, rect):
        put(img, x, y, color)
        if rng.random() < 0.5 and clipped(rect, x + 1, y):
            put(img, x + 1, y, color)
    return draw


def cat_face(img, f, coat, nose):
    x0, y0, x1, y1 = f["front"]          # 7x7
    put(img, x0 + 1, y0 + 2, (230, 200, 60))   # amber eyes with black pupils
    put(img, x0 + 2, y0 + 2, (15, 12, 8))
    put(img, x1 - 3, y0 + 2, (15, 12, 8))
    put(img, x1 - 2, y0 + 2, (230, 200, 60))
    put(img, x0 + 3, y0 + 4, shade(coat, -40)[:3])  # stripe down the brow
    fill(img, (x0 + 1, y1 - 2, x1 - 1, y1), shade(coat, 30), 6)


def big_cat(coat, belly, pattern):
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    f = paint_box(img, BIG_CAT["body"], coat, bottom=belly, spread=8)
    side_rows(f, 2, belly, img)
    h = paint_box(img, BIG_CAT["head"], coat, spread=6)
    m = paint_box(img, BIG_CAT["muzzle"], shade(belly, -10), top=coat, spread=5)
    mx0, my0, mx1, my1 = m["front"]
    put(img, mx0 + 1, my0, (60, 30, 30))        # nose
    put(img, mx0 + 2, my0, (60, 30, 30))
    cat_face(img, h, coat, (60, 30, 30))
    e = paint_box(img, BIG_CAT["ear"], coat, spread=4)
    fill(img, e["back"], (30, 26, 20), 3)       # dark ear backs
    paint_box(img, BIG_CAT["leg"], coat, bottom=shade(coat, -30), spread=6)
    t = paint_box(img, BIG_CAT["tail"], coat, spread=6)
    for name in ("right", "left", "top", "bottom"):   # dark tail tip (far end = last columns/rows of the long faces)
        x0, y0, x1, y1 = t[name]
        if name in ("top", "bottom"):
            fill(img, (x0, y1 - 2, x1, y1), (30, 26, 20), 3)
        elif name == "right":
            fill(img, (x0, y0, x0 + 2, y1), (30, 26, 20), 3)
        else:
            fill(img, (x1 - 2, y0, x1, y1), (30, 26, 20), 3)
    fill(img, t["back"], (30, 26, 20), 3)
    if pattern:
        for box_name in ("body", "head", "leg", "tail"):
            ff = faces(*BIG_CAT[box_name])
            for name in ("top", "right", "left", "back", "front") if box_name == "body" else ("top", "right", "left"):
                x0, y0, x1, y1 = ff[name]
                area = (x1 - x0) * (y1 - y0)
                if box_name == "body":
                    spots(img, ff[name], max(1, area // 14), rosette((25, 20, 14), shade(coat, -25)[:3]), margin=1)
                else:
                    spots(img, ff[name], max(1, area // 9), dot((25, 20, 14)))
    return img


# --- caiman ------------------------------------------------------------------------------------
def scutes(img, rect, base):
    """Rows of raised dark plates with lighter seams."""
    x0, y0, x1, y1 = rect
    for y in range(y0, y1):
        for x in range(x0, x1):
            seam = (y - y0) % 3 == 2 or (x - x0 + ((y - y0) // 3) % 2) % 3 == 2
            put(img, x, y, shade(base, (6 if seam else -26) + rng.randint(-5, 5))[:3])


def caiman():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    olive, belly = (79, 90, 46), (190, 182, 128)
    f = paint_box(img, CAIMAN["body"], olive, bottom=belly)
    scutes(img, f["top"], olive)
    for name in ("right", "left"):
        x0, y0, x1, y1 = f[name]
        scutes(img, (x0, y0, x1, y0 + 2), olive)
        fill(img, (x0, y1 - 1, x1, y1), shade(belly, -20), 6)
    h = paint_box(img, CAIMAN["head"], olive, bottom=belly)
    scutes(img, h["top"], shade(olive, 6))
    for name in ("right", "left"):                 # upper teeth along the bottom edge of the snout sides
        x0, y0, x1, y1 = h[name]
        for x in range(x0, x1, 2):
            put(img, x, y1 - 1, (235, 230, 205))
    x0, y0, x1, y1 = h["front"]
    put(img, x0 + 1, y0, (30, 30, 20))             # nostrils on the snout tip
    put(img, x1 - 2, y0, (30, 30, 20))
    j = paint_box(img, CAIMAN["jaw"], shade(olive, 8), top=(150, 60, 60), bottom=belly)   # pink mouth inside
    for name in ("right", "left"):
        x0, y0, x1, y1 = j[name]
        for x in range(x0 + 1, x1, 2):
            put(img, x, y0, (235, 230, 205))
    e = paint_box(img, CAIMAN["eye"], shade(olive, 10))
    for name in ("front", "right", "left"):
        x0, y0, x1, y1 = e[name]
        put(img, x0, y0, (215, 190, 40))           # yellow eye, slit pupil next to it
        if x1 - x0 > 1:
            put(img, x0 + 1, y0, (15, 15, 10))
    for name in ("tail", "tail_tip"):
        t = paint_box(img, CAIMAN[name], olive, bottom=belly)
        scutes(img, t["top"], olive)
        for side in ("right", "left"):
            x0, y0, x1, y1 = t[side]
            for x in range(x0, x1, 3):              # dark crossbands down the tail
                fill(img, (x, y0, x + 1, y1), shade(olive, -30), 4)
    paint_box(img, CAIMAN["leg"], shade(olive, -8), bottom=shade(olive, -30))
    return img


# --- anaconda ----------------------------------------------------------------------------------
def blotch(img, x, y, rect):
    """A black oval with an ochre centre: the anaconda's side spots."""
    for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1), (-1, -1), (1, 1), (1, -1), (-1, 1)):
        if clipped(rect, x + dx, y + dy) and (abs(dx) + abs(dy) < 2 or rng.random() < 0.5):
            put(img, x + dx, y + dy, (14, 16, 8))
    if clipped(rect, x, y):
        put(img, x, y, (150, 120, 40))


def anaconda():
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    green, belly = (75, 107, 42), (196, 186, 104)
    h = paint_box(img, ANACONDA["head"], green, bottom=belly)
    x0, y0, x1, y1 = h["front"]
    put(img, x0 + 1, y0 + 1, (200, 170, 40))
    put(img, x1 - 2, y0 + 1, (200, 170, 40))
    put(img, x0 + 2, y1 - 1, (20, 15, 10))         # mouth line
    for name in ("right", "left"):                  # dark stripe behind the eye
        a0, b0, a1, b1 = h[name]
        fill(img, (a0, b0 + 1, a1, b0 + 2), (20, 22, 12), 3)
    spots(img, h["top"], 2, dot((14, 16, 8)))
    for name in ("seg", "seg_mid", "seg_tip"):
        f = paint_box(img, ANACONDA[name], green, bottom=belly)
        for face in ("top",):
            x0, y0, x1, y1 = f[face]
            for _ in range(max(1, (x1 - x0) * (y1 - y0) // 6)):   # paired round spots on the back
                x, y = rng.randint(x0, x1 - 1), rng.randint(y0, y1 - 1)
                put(img, x, y, (14, 16, 8))
        for face in ("right", "left"):
            spots(img, f[face], max(1, (f[face][2] - f[face][0]) // 3), blotch)
    return img


# --- logo --------------------------------------------------------------------------------------
def logo(size, path):
    """A capybara chin-deep in a river at dusk, watched by a jaguar's eyes from the reeds."""
    s = size / 64
    img = Image.new("RGBA", (size, size), (0, 0, 0, 255))
    d = ImageDraw.Draw(img)
    for y in range(64):                             # dusk sky
        t = y / 40
        c = (int(250 - 90 * t), int(170 - 60 * t), int(90 + 30 * t), 255)
        d.rectangle([0, y * s, size, (y + 1) * s], fill=c)
    jungle = random.Random(5)
    for x in range(0, 64, 2):                       # tree line
        top = 16 + jungle.randint(0, 8)
        d.rectangle([x * s, top * s, (x + 2) * s, 40 * s], fill=(28 + jungle.randint(0, 12), 58 + jungle.randint(0, 16), 30, 255))
    for i in range(7):                              # reeds
        x = 4 + i * 9 + jungle.randint(0, 3)
        d.rectangle([x * s, 30 * s, (x + 1) * s, 42 * s], fill=(70, 110, 40, 255))
    d.rectangle([47 * s, 26 * s, 49 * s, 27 * s], fill=(240, 210, 60, 255))   # jaguar eyes in the dark
    d.rectangle([52 * s, 26 * s, 54 * s, 27 * s], fill=(240, 210, 60, 255))
    d.rectangle([0, 40 * s, size, size], fill=(40, 90, 110, 255))             # river
    for y in range(42, 64, 3):
        x = jungle.randint(0, 56)
        d.rectangle([x * s, y * s, (x + 6) * s, (y + 0.5) * s], fill=(80, 140, 160, 255))
    fur, dark = (150, 102, 62), (100, 66, 40)
    d.rectangle([12 * s, 34 * s, 40 * s, 41 * s], fill=fur + (255,))        # back above the water
    d.rectangle([30 * s, 27 * s, 46 * s, 41 * s], fill=fur + (255,))        # blunt head
    d.rectangle([41 * s, 33 * s, 46 * s, 41 * s], fill=dark + (255,))       # muzzle
    d.rectangle([32 * s, 25 * s, 34 * s, 27 * s], fill=dark + (255,))       # ear
    d.rectangle([37 * s, 30 * s, 38 * s, 31 * s], fill=(20, 14, 10, 255))  # eye
    d.rectangle([44 * s, 34 * s, 45 * s, 35 * s], fill=(20, 14, 10, 255))  # nostril
    d.rectangle([10 * s, 41 * s, 48 * s, 42 * s], fill=(60, 120, 140, 255))  # ripple where the body meets the water
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    return path


def save(img, name):
    os.makedirs(ENTITY, exist_ok=True)
    path = os.path.join(ENTITY, name + ".png")
    img.save(path)
    return path


def main():
    written = [
        save(capybara((150, 102, 62)), "capybara"),
        save(capybara((172, 124, 74)), "capybara_player"),   # a shade lighter so you can tell players from the herd
        save(big_cat((217, 164, 65), (236, 222, 190), pattern=True), "jaguar"),
        save(big_cat((193, 154, 107), (237, 224, 200), pattern=False), "puma"),
        save(caiman(), "caiman"),
        save(anaconda(), "anaconda"),
        logo(64, os.path.join(RES, "logo.png")),
        logo(400, os.path.join(HERE, "..", "curseforge", "logo.png")),
    ]
    for p in written:
        print(os.path.relpath(p, os.path.join(HERE, "..")))


if __name__ == "__main__":
    main()
