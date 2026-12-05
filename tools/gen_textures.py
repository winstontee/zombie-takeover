#!/usr/bin/env python3
"""Generates every texture the mod ships: 64x64 player-layout skins, 16x16 item/block art, and logos.

Run from the repo root:  python3 tools/gen_textures.py
Deterministic (fixed seed), so re-running produces identical files.
"""
import os
import random
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
TEX = os.path.join(ROOT, "assets", "zombietakeover", "textures")
rng = random.Random(1234)


def shade(c, amt):
    return tuple(max(0, min(255, v + amt)) for v in c[:3]) + (255,)


def noisy(img, box, color, spread=10):
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        for x in range(x0, x1):
            img.putpixel((x, y), shade(color, rng.randint(-spread, spread)))


# --- 64x64 player skin layout (outer layer left transparent) -------------------------------
HEAD = (0, 0, 32, 16)
BODY = (16, 16, 40, 32)
R_ARM = (40, 16, 56, 32)
L_ARM = (32, 48, 48, 64)
R_LEG = (0, 16, 16, 32)
L_LEG = (16, 48, 32, 64)
FACE = (8, 8)  # front of head, 8x8


def limb_rows(img, box, top_color, bottom_color, split):
    """Fill a limb region; rows below `split` (relative to the 12-tall sides) use bottom_color."""
    x0, y0, x1, y1 = box
    noisy(img, (x0, y0, x1, y0 + 4), top_color)               # top/bottom caps
    side_y = y0 + 4
    noisy(img, (x0, side_y, x1, side_y + split), top_color)
    noisy(img, (x0, side_y + split, x1, y1), bottom_color)


def skin(shirt, pants, skin_c, hair, eyes, shoes=(40, 30, 25), mouth=None, sleeve=4, helmet=None, vest=None,
         torn=False, blood=False):
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    noisy(img, HEAD, skin_c, 6)
    # hair: top of head and the top rows of every head side
    noisy(img, (8, 0, 16, 8), hair, 8)
    for sx in (0, 8, 16, 24):
        noisy(img, (sx, 8, sx + 8, 10), hair, 8)
    noisy(img, (24, 8, 32, 14), hair, 8)  # back of head
    if helmet:
        noisy(img, (8, 0, 16, 8), helmet, 6)
        for sx in (0, 8, 16, 24):
            noisy(img, (sx, 8, sx + 8, 11), helmet, 6)
    fx, fy = FACE
    for ex in (fx + 1, fx + 5):
        img.putpixel((ex, fy + 4), (255, 255, 255, 255))
        img.putpixel((ex + 1, fy + 4), eyes + (255,))
    if mouth:
        for mx in range(fx + 3, fx + 5):
            img.putpixel((mx, fy + 6), mouth + (255,))
    # body
    noisy(img, BODY, shirt)
    if vest:
        noisy(img, (20, 20, 28, 30), vest, 6)
        noisy(img, (32, 20, 40, 30), vest, 6)
    # arms: sleeve then skin
    limb_rows(img, R_ARM, shirt, skin_c, sleeve)
    limb_rows(img, L_ARM, shirt, skin_c, sleeve)
    # legs: pants then shoes
    limb_rows(img, R_LEG, pants, shoes, 10)
    limb_rows(img, L_LEG, pants, shoes, 10)
    if torn:
        for _ in range(28):
            x, y = rng.randint(16, 39), rng.randint(20, 31)
            img.putpixel((x, y), shade(skin_c, rng.randint(-15, 5)))
        for _ in range(16):
            box = rng.choice([R_LEG, L_LEG])
            x, y = rng.randint(box[0], box[2] - 1), rng.randint(box[1] + 4, box[3] - 3)
            img.putpixel((x, y), shade(skin_c, -10))
    if blood:
        for _ in range(14):
            x, y = rng.randint(20, 27), rng.randint(20, 31)
            img.putpixel((x, y), (120 + rng.randint(-20, 20), 10, 10, 255))
        img.putpixel((fx + 3, fy + 7), (130, 10, 10, 255))
    return img


def save(img, *parts):
    path = os.path.join(TEX, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def skins():
    civ = [
        dict(shirt=(52, 101, 164), pants=(45, 45, 70), skin_c=(224, 178, 140), hair=(70, 45, 25), eyes=(60, 90, 150)),
        dict(shirt=(178, 50, 50), pants=(95, 70, 45), skin_c=(150, 100, 70), hair=(25, 20, 18), eyes=(70, 45, 25)),
        dict(shirt=(70, 140, 70), pants=(90, 90, 95), skin_c=(240, 200, 170), hair=(200, 160, 60), eyes=(60, 120, 60)),
    ]
    for i, c in enumerate(civ):
        save(skin(**c, mouth=(150, 80, 70)), "entity", f"civilian_{i}.png")
    save(skin(shirt=(30, 43, 68), pants=(25, 32, 48), skin_c=(205, 160, 120), hair=(40, 30, 20), eyes=(50, 50, 50),
              shoes=(15, 15, 15), helmet=(75, 93, 42), vest=(55, 70, 35), sleeve=12, mouth=(120, 70, 60)),
         "entity", "guard.png")
    save(skin(shirt=(60, 80, 120), pants=(50, 50, 70), skin_c=(93, 138, 58), hair=(40, 55, 30), eyes=(20, 20, 20),
              mouth=(40, 25, 20), torn=True, blood=True),
         "entity", "zombie.png")
    save(skin(shirt=(90, 30, 110), pants=(35, 25, 45), skin_c=(80, 130, 50), hair=(30, 45, 20), eyes=(230, 20, 20),
              mouth=(40, 10, 10), torn=True, blood=True),
         "entity", "zombie_player.png")


def item_rifle():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # diagonal rifle: stock bottom-left, barrel top-right
    d.line([(2, 13), (13, 2)], fill=(60, 60, 64, 255), width=2)
    d.line([(2, 14), (6, 10)], fill=(110, 70, 35, 255), width=3)   # stock
    d.point([(9, 8), (10, 8), (8, 9)], fill=(40, 40, 44, 255))      # trigger guard
    d.point([(14, 1)], fill=(150, 150, 155, 255))
    save(img, "item", "rifle.png")


def item_bullet():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([7, 6, 9, 11], fill=(200, 150, 50, 255))
    d.rectangle([7, 4, 9, 5], fill=(170, 110, 60, 255))
    d.point([(8, 3)], fill=(170, 110, 60, 255))
    save(img, "item", "bullet.png")


def crate(base, band, icon, name):
    img = Image.new("RGBA", (16, 16), base + (255,))
    for y in range(16):
        for x in range(16):
            c = base
            if x in (0, 15) or y in (0, 15):
                c = shade(base, -45)[:3]
            elif y % 5 == 0:
                c = shade(base, -25)[:3]
            img.putpixel((x, y), shade(c, rng.randint(-8, 8)))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 6, 13, 9], fill=band + (255,))
    icon(d)
    save(img, "block", name + ".png")


def food_icon(d):
    d.ellipse([6, 5, 10, 10], fill=(200, 30, 30, 255))
    d.point([(8, 4)], fill=(60, 140, 40, 255))


def ammo_icon(d):
    for x in (5, 8, 11):
        d.rectangle([x - 1, 5, x, 10], fill=(210, 170, 60, 255))
        d.point([(x - 1, 4), (x, 4)], fill=(170, 110, 60, 255))


def crate_top(base, name):
    img = Image.new("RGBA", (16, 16), base + (255,))
    for y in range(16):
        for x in range(16):
            c = shade(base, -45)[:3] if x in (0, 15) or y in (0, 15) else base
            if x == y or x == 15 - y:
                c = shade(base, -30)[:3]
            img.putpixel((x, y), shade(c, rng.randint(-8, 8)))
    save(img, "block", name + "_top.png")


def logo(size, path):
    img = Image.new("RGBA", (size, size), (20, 26, 20, 255))
    d = ImageDraw.Draw(img)
    s = size / 64
    # city skyline
    xs = 0
    sky = random.Random(7)
    while xs < 64:
        w = sky.randint(5, 10)
        h = sky.randint(14, 34)
        d.rectangle([xs * s, (64 - h) * s, (xs + w - 1) * s, 64 * s], fill=(45, 52, 60, 255))
        for wy in range(64 - h + 3, 62, 4):
            for wx in range(xs + 1, xs + w - 2, 3):
                if sky.random() < 0.45:
                    d.rectangle([wx * s, wy * s, (wx + 1) * s, (wy + 1) * s], fill=(230, 200, 90, 255))
        xs += w + 1
    # zombie head front, big, centred
    head = skin(shirt=(90, 30, 110), pants=(35, 25, 45), skin_c=(80, 130, 50), hair=(30, 45, 20), eyes=(230, 20, 20),
                mouth=(40, 10, 10), torn=False)
    face = head.crop((8, 8, 16, 16)).resize((int(32 * s), int(32 * s)), Image.NEAREST)
    img.alpha_composite(face, (int(16 * s), int(6 * s)))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def main():
    skins()
    item_rifle()
    item_bullet()
    crate((150, 105, 60), (110, 75, 40), food_icon, "food_crate")
    crate((75, 90, 50), (40, 50, 28), ammo_icon, "ammo_crate")
    crate_top((150, 105, 60), "food_crate")
    crate_top((75, 90, 50), "ammo_crate")
    logo(64, os.path.join(ROOT, "logo.png"))
    logo(400, os.path.join(os.path.dirname(__file__), "..", "curseforge", "logo.png"))
    print("textures written")


if __name__ == "__main__":
    main()
