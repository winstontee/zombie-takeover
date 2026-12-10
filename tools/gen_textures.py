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


def item_pineapple():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([4, 6, 11, 15], fill=(200, 150, 40, 255))
    for y in range(7, 15, 2):            # criss-cross rind
        for x in range(5, 11, 2):
            img.putpixel((x + (y // 2) % 2, y), (150, 100, 25, 255))
    for i, (x0, y0, x1, y1) in enumerate([(7, 1, 8, 6), (5, 2, 7, 6), (8, 2, 10, 6), (6, 0, 7, 3), (9, 0, 10, 3)]):
        d.rectangle([x0, y0, x1, y1], fill=(60 + 20 * (i % 2), 150, 50, 255))
    save(img, "item", "pineapple.png")


def item_feral_cat():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([3, 7, 12, 15], fill=(150, 120, 80, 255))           # sack
    d.line([(3, 8), (12, 8)], fill=(110, 85, 55, 255))
    d.rectangle([5, 3, 10, 7], fill=(160, 140, 120, 255))           # cat head poking out
    d.point([(5, 2), (10, 2)], fill=(160, 140, 120, 255))           # ears
    d.point([(6, 4), (9, 4)], fill=(250, 220, 40, 255))             # angry yellow eyes
    d.point([(7, 6), (8, 6)], fill=(230, 230, 230, 255))            # fangs
    save(img, "item", "feral_cat.png")


def item_frying_pan():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([(1, 14), (6, 9)], fill=(80, 50, 30, 255), width=2)     # handle
    d.ellipse([5, 2, 14, 11], fill=(55, 55, 60, 255))
    d.ellipse([7, 4, 12, 9], fill=(85, 85, 92, 255))
    save(img, "item", "frying_pan.png")


def item_antidote():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([7, 1, 8, 4], fill=(200, 220, 230, 255))           # neck
    d.rectangle([6, 0, 9, 1], fill=(150, 100, 60, 255))            # cork
    d.ellipse([3, 4, 12, 14], fill=(200, 220, 230, 255))
    d.ellipse([4, 7, 11, 13], fill=(70, 220, 210, 255))            # cyan cure
    d.point([(6, 9), (7, 8)], fill=(220, 255, 250, 255))
    save(img, "item", "antidote.png")


def item_dart():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([(3, 12), (11, 4)], fill=(190, 190, 200, 255), width=1)
    d.rectangle([9, 3, 12, 6], fill=(70, 220, 210, 255))
    d.point([(13, 2)], fill=(230, 230, 230, 255))
    d.point([(2, 12), (3, 13), (2, 13)], fill=(240, 90, 90, 255))  # fletching
    save(img, "item", "antidote_dart.png")


def feral_cat_skin():
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    fur = [(130, 115, 95), (165, 110, 60), (95, 90, 85)]
    for y in range(32):
        for x in range(64):
            c = fur[(x // 3 + y // 2 + rng.randint(0, 2)) % 3]   # scruffy patchy fur everywhere
            img.putpixel((x, y), shade(c, rng.randint(-18, 18)))
    for ex in (6, 9):                                            # wild yellow eyes on the face (5..10, 5..9)
        img.putpixel((ex, 6), (250, 220, 40, 255))
    img.putpixel((7, 8), (40, 20, 20, 255))
    img.putpixel((8, 8), (40, 20, 20, 255))
    save(img, "entity", "feral_cat.png")


def turret_skin():
    """64x64 for TurretModel: base (0,0) 48x16, post (0,16) 16x12, housing (16,16) 32x13, barrel (0,32) 20x10."""
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    noisy(img, (0, 0, 48, 16), (70, 75, 82), 8)          # dark steel base
    for x in range(0, 48, 6):                             # bolts along the rim
        img.putpixel((x + 2, 13), (40, 42, 46, 255))
    noisy(img, (0, 16, 16, 28), (120, 125, 132), 8)       # grey post
    noisy(img, (16, 16, 48, 29), (225, 230, 235), 6)      # white housing
    noisy(img, (16, 24, 48, 26), (60, 215, 210), 10)      # cyan antidote stripe
    noisy(img, (0, 32, 20, 42), (50, 52, 58), 6)          # barrel
    noisy(img, (0, 32, 4, 34), (70, 230, 220), 10)        # glowing muzzle end
    save(img, "entity", "antidote_turret.png")


def item_laser_gun():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # chunky white-and-grey body pointing top-right, red emitter at the tip, glowing coil
    d.line([(3, 12), (12, 3)], fill=(225, 228, 235, 255), width=3)
    d.line([(4, 13), (6, 11)], fill=(70, 75, 85, 255), width=2)     # grip
    d.point([(6, 8), (7, 7), (8, 6)], fill=(255, 70, 70, 255))      # coil
    d.rectangle([12, 2, 13, 3], fill=(255, 40, 40, 255))            # emitter
    d.point([(14, 1)], fill=(255, 150, 150, 255))
    save(img, "item", "laser_gun.png")


def item_pulse_smg():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([3, 6, 12, 8], fill=(55, 60, 72, 255))              # body
    d.rectangle([12, 6, 14, 7], fill=(90, 95, 110, 255))            # barrel
    d.rectangle([5, 9, 6, 12], fill=(40, 44, 52, 255))              # grip
    d.rectangle([8, 9, 9, 11], fill=(64, 224, 255, 255))            # cell magazine
    d.point([(4, 6), (6, 6), (8, 6), (10, 6)], fill=(64, 224, 255, 255))  # light strip
    save(img, "item", "pulse_smg.png")


def item_energy_cell():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([6, 4, 9, 12], fill=(60, 64, 72, 255))
    d.rectangle([7, 5, 8, 11], fill=(64, 224, 255, 255))
    d.rectangle([7, 3, 8, 3], fill=(180, 180, 190, 255))
    save(img, "item", "energy_cell.png")


def item_plasma_shotgun():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 7, 11, 9], fill=(60, 66, 58, 255))               # body
    d.rectangle([11, 6, 14, 10], fill=(80, 90, 76, 255))             # wide muzzle
    d.point([(14, 7), (14, 8), (14, 9)], fill=(124, 255, 58, 255))   # glowing vents
    d.rectangle([4, 10, 5, 13], fill=(40, 44, 38, 255))              # grip
    d.rectangle([7, 10, 9, 11], fill=(124, 255, 58, 255))            # plasma tank
    save(img, "item", "plasma_shotgun.png")


def item_railgun():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([(2, 13), (14, 1)], fill=(70, 70, 90, 255), width=2)      # twin rails
    d.line([(3, 14), (15, 2)], fill=(120, 120, 140, 255), width=1)
    d.point([(6, 9), (8, 7), (10, 5), (12, 3)], fill=(176, 96, 255, 255))  # coils
    d.rectangle([3, 12, 4, 14], fill=(40, 40, 50, 255))              # grip
    save(img, "item", "railgun.png")


def item_flamethrower():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 8, 11, 9], fill=(90, 90, 95, 255))               # pipe
    d.rectangle([3, 10, 7, 13], fill=(190, 40, 30, 255))             # fuel tank
    d.rectangle([4, 10, 6, 10], fill=(230, 90, 70, 255))
    d.point([(12, 8), (13, 7), (13, 9), (14, 8)], fill=(255, 160, 30, 255))  # pilot flame
    d.point([(14, 7)], fill=(255, 230, 90, 255))
    save(img, "item", "flamethrower.png")


def item_freeze_ray():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([3, 6, 10, 8], fill=(220, 235, 245, 255))            # body
    d.rectangle([10, 5, 12, 9], fill=(159, 232, 255, 255))           # dish
    d.point([(13, 4), (13, 7), (13, 10), (14, 7)], fill=(210, 250, 255, 255))  # frost
    d.rectangle([4, 9, 5, 12], fill=(90, 110, 130, 255))             # grip
    save(img, "item", "freeze_ray.png")


def item_baseball():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([4, 4, 11, 11], fill=(240, 238, 228, 255), outline=(190, 188, 178, 255))
    d.arc([1, 4, 8, 11], -60, 60, fill=(210, 40, 40, 255))           # stitching
    d.arc([7, 4, 14, 11], 120, 240, fill=(210, 40, 40, 255))
    save(img, "item", "baseball.png")


def item_rock():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(4, 10), (5, 6), (8, 4), (11, 5), (12, 9), (10, 12), (6, 12)], fill=(125, 122, 118, 255), outline=(85, 82, 80, 255))
    d.point([(7, 7), (9, 9)], fill=(155, 152, 148, 255))
    save(img, "item", "rock.png")


def item_tomato():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([3, 5, 12, 13], fill=(205, 45, 35, 255), outline=(150, 25, 20, 255))
    d.point([(5, 7), (6, 7)], fill=(250, 120, 100, 255))             # shine
    d.point([(7, 4), (8, 4), (6, 5), (9, 5), (8, 3)], fill=(60, 140, 40, 255))  # stalk
    d.point([(10, 11), (9, 12)], fill=(120, 90, 40, 255))            # overripe spot
    save(img, "item", "tomato.png")


def item_coconut():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([3, 3, 12, 12], fill=(110, 70, 35, 255), outline=(75, 45, 20, 255))
    d.point([(6, 6), (9, 6), (8, 8)], fill=(45, 28, 12, 255))        # the three eyes
    d.point([(4, 9), (11, 5), (6, 11)], fill=(140, 100, 60, 255))    # fibres
    save(img, "item", "coconut.png")


def item_broom():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([(13, 2), (6, 9)], fill=(150, 105, 60, 255), width=1)     # handle
    d.polygon([(6, 8), (8, 10), (4, 15), (1, 12)], fill=(215, 180, 90, 255), outline=(170, 135, 60, 255))  # bristles
    d.line([(5, 9), (7, 11)], fill=(180, 40, 40, 255))               # binding
    save(img, "item", "broom.png")


def item_minigun():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 6, 8, 10], fill=(60, 62, 70, 255))              # body
    for y, c in ((6, (150, 155, 165, 255)), (8, (120, 125, 135, 255)), (10, (150, 155, 165, 255))):
        d.line([(9, y), (15, y)], fill=c)                           # three barrels
    d.rectangle([9, 5, 10, 11], fill=(90, 92, 100, 255))            # barrel clamp
    d.ellipse([3, 10, 7, 14], fill=(64, 224, 255, 255))             # cell drum
    d.rectangle([2, 11, 3, 13], fill=(40, 42, 48, 255))             # grip
    save(img, "item", "minigun.png")


def item_rocket_launcher():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([(1, 13), (13, 1)], fill=(80, 105, 60, 255), width=4)   # olive tube, aimed top-right
    d.line([(2, 13), (13, 2)], fill=(110, 140, 80, 255), width=1)
    d.rectangle([12, 1, 14, 3], fill=(200, 50, 40, 255))            # warhead peeking out
    d.rectangle([5, 10, 6, 13], fill=(45, 45, 50, 255))             # grip
    d.point([(8, 6), (9, 5)], fill=(64, 224, 255, 255))             # cell light
    save(img, "item", "rocket_launcher.png")


def item_rocket():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([(4, 11), (10, 5)], fill=(215, 215, 220, 255), width=3)  # body
    d.rectangle([10, 4, 12, 6], fill=(210, 50, 40, 255))            # nose
    d.point([(3, 12), (2, 13), (4, 13), (2, 11)], fill=(255, 170, 40, 255))  # flame
    save(img, "item", "rocket.png")


def item_tesla_gun():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 8, 9, 10], fill=(70, 70, 80, 255))              # body
    d.rectangle([4, 11, 5, 14], fill=(45, 45, 50, 255))             # grip
    for x in range(6, 12, 2):
        d.line([(x, 5), (x, 9)], fill=(200, 120, 60, 255))          # copper coils
    d.ellipse([10, 3, 14, 7], fill=(150, 200, 255, 255))            # orb
    d.point([(12, 5)], fill=(255, 255, 255, 255))
    d.point([(14, 2), (15, 4), (13, 1)], fill=(150, 220, 255, 255)) # sparks
    save(img, "item", "tesla_gun.png")


def item_auto_shotgun():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([2, 6, 11, 9], fill=(50, 52, 58, 255))              # body
    d.rectangle([11, 6, 15, 8], fill=(85, 88, 95, 255))             # wide barrel
    d.rectangle([3, 10, 4, 13], fill=(40, 42, 48, 255))             # grip
    d.rectangle([6, 10, 9, 12], fill=(124, 255, 58, 255))           # plasma drum
    d.line([(3, 6), (10, 6)], fill=(124, 255, 58, 255))             # light strip
    save(img, "item", "auto_shotgun.png")


def main():
    skins()
    item_rifle()
    item_bullet()
    crate((150, 105, 60), (110, 75, 40), food_icon, "food_crate")
    crate((75, 90, 50), (40, 50, 28), ammo_icon, "ammo_crate")
    crate_top((150, 105, 60), "food_crate")
    crate_top((75, 90, 50), "ammo_crate")
    logo(64, os.path.join(ROOT, "logo.png"))
    # v0.3 art: generated last so earlier textures keep their exact pixels.
    item_pineapple()
    item_feral_cat()
    item_frying_pan()
    item_antidote()
    item_dart()
    feral_cat_skin()
    turret_skin()
    logo(400, os.path.join(os.path.dirname(__file__), "..", "curseforge", "logo.png"))
    # v0.3.4 art
    item_laser_gun()
    item_pulse_smg()
    item_energy_cell()
    item_plasma_shotgun()
    item_railgun()
    item_flamethrower()
    item_freeze_ray()
    item_baseball()
    item_rock()
    item_tomato()
    item_coconut()
    item_broom()
    # v0.4 Level 2 art
    item_minigun()
    item_rocket_launcher()
    item_rocket()
    item_tesla_gun()
    item_auto_shotgun()
    print("textures written")


if __name__ == "__main__":
    main()
