#!/usr/bin/env python3
"""Builds the 3D gun models: one shared palette texture and, per gun, a cuboid item model (<gun>_3d.json) plus a
separate-transforms model (<gun>.json) that keeps the 2D sprite in the inventory.

Each gun is a list of boxes in its own units: x runs from the stock to the muzzle, y up, z across (centred). The
'anchor' is where the hand holds the gun (top of the grip); it is moved to the model centre (8, 8, 8) so display
rotations turn the gun about the hand. All art is original. Run from the repo root: python3 tools/gen_gun_models.py
"""
import json, os, random
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'zombietakeover')
MODELS = os.path.join(ROOT, 'models', 'item')
TEXTURES = os.path.join(ROOT, 'textures', 'item')

# name: (rgb, noise, glows)
MATERIALS = {
    'black': ((38, 38, 42), 5, False), 'gunmetal': ((68, 71, 78), 6, False), 'steel': ((128, 132, 140), 7, False),
    'wood': ((112, 72, 40), 9, False), 'wood_dark': ((82, 52, 30), 8, False), 'polymer': ((52, 56, 50), 5, False),
    'tan': ((150, 128, 92), 7, False), 'olive': ((78, 88, 54), 7, False), 'white': ((214, 217, 222), 5, False),
    'ice': ((168, 220, 250), 6, False), 'copper': ((186, 108, 58), 9, False), 'yellow': ((214, 176, 40), 6, False),
    'lens': ((36, 66, 104), 4, False), 'rubber': ((28, 28, 28), 3, False), 'red': ((160, 38, 34), 6, False),
    'orange': ((206, 106, 30), 7, False), 'brass': ((196, 160, 70), 8, False),
    'red_glow': ((255, 70, 60), 10, True), 'cyan_glow': ((70, 230, 255), 10, True), 'green_glow': ((130, 255, 80), 10, True),
    'purple_glow': ((190, 110, 255), 10, True), 'orange_glow': ((255, 160, 50), 10, True), 'blue_glow': ((130, 205, 255), 10, True),
}
NAMES = list(MATERIALS)
CELL = 8          # pixels per material cell
GRID = 8          # cells per row
TEX = CELL * GRID  # 64 px


def palette():
    rng = random.Random(7)
    img = Image.new('RGBA', (TEX, TEX), (0, 0, 0, 0))
    for i, name in enumerate(NAMES):
        (r, g, b), noise, glow = MATERIALS[name]
        cx, cy = (i % GRID) * CELL, (i // GRID) * CELL
        for y in range(CELL):
            for x in range(CELL):
                n = rng.randint(-noise, noise)
                shade = 8 if y == 0 else (-6 if y == CELL - 1 else 0)  # light top edge, dark bottom edge
                if glow:
                    shade += 14 if 2 <= x <= 5 and 2 <= y <= 5 else 0
                img.putpixel((cx + x, cy + y), tuple(max(0, min(255, c + n + shade)) for c in (r, g, b)) + (255,))
    img.save(os.path.join(TEXTURES, 'gun_palette.png'))


def uv(material):
    i = NAMES.index(material)
    u0, v0 = (i % GRID) * CELL * 16 / TEX, (i // GRID) * CELL * 16 / TEX
    s = CELL * 16 / TEX
    return [u0 + 0.25, v0 + 0.25, u0 + s - 0.25, v0 + s - 0.25]


def B(x0, x1, y0, y1, w, mat, z=0.0, rot=None):
    """A box from x0..x1, y0..y1, w wide (centred on z)."""
    return dict(f=[x0, y0, z - w / 2], t=[x1, y1, z + w / 2], m=mat, rot=rot)


# ------------------------------------------------------------------ the guns (x: stock -> muzzle)
GUNS = {
    'rifle': dict(anchor=(9, 6), boxes=[
        B(0, 7, 3.5, 7, 2.2, 'wood'), B(0, 1, 3, 7.5, 2.4, 'rubber'),             # stock + butt pad
        B(6, 15, 5, 8.5, 2.0, 'gunmetal'), B(7, 14, 8.5, 9, 1.4, 'black'),        # receiver + top rail
        B(14, 21, 5, 7, 2.2, 'wood_dark'),                                         # handguard
        B(15, 27, 6.6, 7.6, 1.0, 'black'), B(26, 27.5, 6.3, 7.9, 1.3, 'gunmetal'),  # barrel + muzzle
        B(25, 26, 7.6, 9, 0.6, 'black'),                                           # front sight
        B(8, 10, 1.5, 5, 1.6, 'black', rot=('z', -22.5, (9, 5))),                  # pistol grip
        B(11, 13.5, 1, 5, 1.6, 'gunmetal', rot=('z', 22.5, (12, 5))),              # magazine
        B(9, 16, 9.5, 11, 1.6, 'black'), B(15.5, 16.5, 9.3, 11.2, 1.8, 'lens'),    # scope + lens
        B(10.5, 11.5, 9, 9.5, 0.8, 'black'), B(13.5, 14.5, 9, 9.5, 0.8, 'black'),  # scope mounts
        B(12.5, 13.5, 6.4, 7.4, 2.3, 'brass'),                                     # ejection port
    ]),
    'pulse_smg': dict(anchor=(7, 6), boxes=[
        B(0, 4, 5.5, 7.5, 1.4, 'polymer'), B(0, 1, 4, 8, 1.6, 'black'),           # folding stock
        B(3, 14, 5, 9, 2.4, 'polymer'), B(4, 13, 9, 9.6, 1.4, 'black'),
        B(4, 13, 6.5, 7.2, 2.6, 'cyan_glow'),                                      # glow strip
        B(14, 19, 6.3, 7.7, 1.2, 'black'), B(18.5, 19.5, 6, 8, 1.6, 'cyan_glow'),  # barrel + emitter
        B(6, 8, 1.5, 5, 1.6, 'black', rot=('z', -22.5, (7, 5))),
        B(9, 11, -1, 5, 1.6, 'gunmetal'), B(9.3, 10.7, -0.5, 0.5, 1.8, 'cyan_glow'),  # long cell magazine
        B(11, 13, 9.6, 10.6, 1.0, 'black'),
    ]),
    'laser_gun': dict(anchor=(8, 6), boxes=[
        B(0, 6, 4.5, 7.5, 1.8, 'white'), B(5, 16, 5, 9, 2.6, 'white'),
        B(5, 16, 6.8, 7.4, 2.8, 'red_glow'), B(6, 15, 9, 9.8, 1.6, 'gunmetal'),
        B(16, 21, 6, 8, 2.0, 'gunmetal'), B(21, 22.5, 5.7, 8.3, 2.4, 'red_glow'),  # emitter
        B(17, 18, 5.4, 8.6, 2.4, 'black'), B(19, 20, 5.4, 8.6, 2.4, 'black'),      # cooling rings
        B(7, 9, 1.5, 5, 1.6, 'gunmetal', rot=('z', -22.5, (8, 5))),
        B(10, 12, 2.5, 5, 1.6, 'red'),
    ]),
    'plasma_shotgun': dict(anchor=(8, 6), boxes=[
        B(0, 6, 4, 7.5, 2.4, 'polymer'), B(5, 15, 5, 9.5, 3.0, 'gunmetal'),
        B(15, 25, 6.5, 9, 2.4, 'black'), B(24.5, 26, 6.2, 9.3, 2.8, 'green_glow'),  # wide barrel
        B(15, 22, 5, 6.5, 2.6, 'polymer'),                                         # pump
        B(7, 9, 1.5, 5, 1.8, 'black', rot=('z', -22.5, (8, 5))),
        B(6, 14, 9.5, 10.2, 1.0, 'green_glow'), B(10, 13, 2.5, 5, 2.4, 'green_glow'),
    ]),
    'railgun': dict(anchor=(8, 6), boxes=[
        B(0, 6, 4, 8, 2.2, 'gunmetal'), B(5, 15, 4.5, 10, 3.2, 'black'),
        B(15, 31, 8.2, 9.2, 0.8, 'steel', z=-1.0), B(15, 31, 8.2, 9.2, 0.8, 'steel', z=1.0),  # twin rails
        B(15, 31, 5.5, 6.5, 0.8, 'steel', z=-1.0), B(15, 31, 5.5, 6.5, 0.8, 'steel', z=1.0),
        B(15, 30, 6.8, 7.9, 0.9, 'purple_glow'),                                   # charge between rails
        B(14, 15, 4.5, 10, 3.4, 'purple_glow'), B(30, 31, 5, 9.7, 3.0, 'gunmetal'),
        B(7, 9, 1.5, 4.5, 1.8, 'black', rot=('z', -22.5, (8, 4.5))),
        B(9, 14, 10, 11.5, 1.6, 'black'), B(13.5, 14.2, 9.8, 11.7, 1.8, 'lens'),
    ]),
    'flamethrower': dict(anchor=(8, 6), boxes=[
        B(0, 5, 4.5, 7.5, 2.0, 'olive'), B(4, 14, 5, 8.5, 2.6, 'olive'),
        B(5, 13, 0.5, 4.5, 3.6, 'red'), B(5.5, 12.5, 0, 0.5, 3.0, 'steel'),        # fuel tank
        B(14, 24, 6.2, 7.8, 1.4, 'steel'), B(23.5, 25, 5.8, 8.2, 2.0, 'black'),     # nozzle
        B(24.6, 25.4, 8.2, 9, 0.8, 'orange_glow'),                                  # pilot light
        B(16, 21, 5.6, 6.4, 1.8, 'gunmetal'),
        B(7, 9, 1.5, 5, 1.8, 'black', rot=('z', -22.5, (8, 5))),
    ]),
    'freeze_ray': dict(anchor=(8, 6), boxes=[
        B(0, 5, 4.5, 7.5, 1.8, 'white'), B(4, 15, 5, 9, 2.6, 'white'),
        B(5, 14, 6.6, 7.4, 2.8, 'cyan_glow'),
        B(15, 19, 6, 8, 1.8, 'steel'), B(19, 23, 5, 9, 3.4, 'ice'), B(23, 24, 5.5, 8.5, 2.8, 'cyan_glow'),  # bulb
        B(16, 17, 4, 10, 0.6, 'ice'), B(17.5, 18.5, 4, 10, 0.6, 'ice'),             # fins
        B(7, 9, 1.5, 5, 1.6, 'steel', rot=('z', -22.5, (8, 5))),
    ]),
    'minigun': dict(anchor=(6, 5), boxes=[
        B(0, 12, 3.5, 10.5, 5.0, 'gunmetal'), B(1, 11, 10.5, 11.5, 2.0, 'black'),
        B(2, 10, 11.5, 13, 0.8, 'black'), B(2, 3, 10.5, 13, 0.8, 'black'), B(9, 10, 10.5, 13, 0.8, 'black'),  # carry handle
        B(12, 14, 4, 10, 4.6, 'black'),                                             # barrel clamp
        B(14, 28, 8, 9, 1.0, 'steel', z=0), B(14, 28, 5, 6, 1.0, 'steel', z=0),     # six barrels
        B(14, 28, 7.2, 8.2, 1.0, 'steel', z=-1.6), B(14, 28, 5.8, 6.8, 1.0, 'steel', z=-1.6),
        B(14, 28, 7.2, 8.2, 1.0, 'steel', z=1.6), B(14, 28, 5.8, 6.8, 1.0, 'steel', z=1.6),
        B(22, 23, 4.2, 9.8, 4.6, 'black'), B(27, 28.5, 4.2, 9.8, 4.6, 'gunmetal'),
        B(3, 10, -1, 3.5, 4.0, 'olive'), B(4, 9, 0, 3.5, 4.2, 'yellow'),            # ammo box
        B(5, 7, 1, 3.5, 1.6, 'black', rot=('z', -22.5, (6, 3.5))),
    ]),
    'rocket_launcher': dict(anchor=(10, 5), boxes=[
        B(0, 28, 5, 10, 4.4, 'olive'), B(-0.5, 1, 4.6, 10.4, 4.8, 'black'), B(27, 28.5, 4.6, 10.4, 4.8, 'black'),
        B(26.5, 27.5, 6, 9, 2.6, 'red'),                                            # rocket tip in the tube
        B(9, 11, 1.5, 5, 1.8, 'black', rot=('z', -22.5, (10, 5))), B(15, 17, 2, 5, 1.6, 'black'),
        B(12, 16, 10, 11.5, 1.2, 'black'), B(15.5, 16.2, 9.8, 11.7, 1.4, 'lens'),   # sight
        B(5, 7, 4.4, 10.6, 4.6, 'tan'), B(20, 22, 4.4, 10.6, 4.6, 'tan'),            # bands
    ]),
    'tesla_gun': dict(anchor=(8, 6), boxes=[
        B(0, 5, 4.5, 7.5, 1.8, 'wood_dark'), B(4, 14, 5, 9, 2.6, 'brass'),
        B(14, 22, 6.5, 7.5, 1.0, 'copper'),
        B(15, 16, 5, 9, 3.2, 'copper'), B(17, 18, 5, 9, 3.2, 'copper'), B(19, 20, 5, 9, 3.2, 'copper'),  # coils
        B(22, 25, 5.5, 8.5, 3.0, 'blue_glow'),                                      # orb
        B(9, 12, 9, 11, 1.8, 'blue_glow'), B(8.5, 12.5, 11, 11.5, 2.0, 'brass'),
        B(7, 9, 1.5, 5, 1.6, 'wood_dark', rot=('z', -22.5, (8, 5))),
    ]),
    'auto_shotgun': dict(anchor=(8, 6), boxes=[
        B(0, 6, 4, 7.5, 2.4, 'black'), B(5, 15, 5, 9, 2.8, 'black'), B(6, 14, 9, 9.6, 1.4, 'gunmetal'),
        B(15, 25, 6.8, 8.6, 1.6, 'gunmetal'), B(15, 23, 5, 6.6, 2.4, 'polymer'),
        B(24.5, 26, 6.4, 9, 2.0, 'orange_glow'),
        B(7, 9, 1.5, 5, 1.8, 'polymer', rot=('z', -22.5, (8, 5))),
        B(9.5, 14.5, 0, 5, 3.4, 'gunmetal'), B(10.5, 13.5, 0.5, 4.5, 3.6, 'orange'),  # drum magazine
    ]),
}

FACES = ['north', 'south', 'east', 'west', 'up', 'down']

# Tuned against screenshots (tools/screenshot.sh); the model's x axis is the barrel.
DISPLAY = {
    'thirdperson_righthand': {'rotation': [0, -90, 0], 'translation': [0, 2, 1], 'scale': [0.85, 0.85, 0.85]},
    'thirdperson_lefthand': {'rotation': [0, 90, 0], 'translation': [0, 2, 1], 'scale': [0.85, 0.85, 0.85]},
    'firstperson_righthand': {'rotation': [0, 90, 0], 'translation': [-1, 4, 1], 'scale': [0.7, 0.7, 0.7]},
    'firstperson_lefthand': {'rotation': [0, -90, 0], 'translation': [1, 4, 1], 'scale': [0.7, 0.7, 0.7]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 8, 0], 'scale': [0.8, 0.8, 0.8]},
}


# Bulky guns would fill the screen at the usual first-person size.
FIRST_PERSON_SCALE = {'minigun': 0.5, 'rocket_launcher': 0.5}


def display_for(gun):
    d = json.loads(json.dumps(DISPLAY))
    s = FIRST_PERSON_SCALE.get(gun)
    if s:
        for k in ('firstperson_righthand', 'firstperson_lefthand'):
            d[k]['scale'] = [s, s, s]
    return d


def element(box, dx, dy):
    f = [box['f'][0] + dx, box['f'][1] + dy, box['f'][2] + 8]
    t = [box['t'][0] + dx, box['t'][1] + dy, box['t'][2] + 8]
    for v in f + t:
        assert -16 <= v <= 32, (box, v)
    e = {'from': [round(v, 3) for v in f], 'to': [round(v, 3) for v in t],
         'faces': {face: {'uv': uv(box['m']), 'texture': '#gun'} for face in FACES}}
    if MATERIALS[box['m']][2]:
        e['neoforge_data'] = {'block_light': 15, 'sky_light': 15, 'ambient_occlusion': False}
    if box['rot']:
        axis, angle, (ox, oy) = box['rot']
        e['rotation'] = {'angle': angle, 'axis': axis, 'origin': [ox + dx, oy + dy, 8]}
    return e


def main():
    os.makedirs(MODELS, exist_ok=True)
    palette()
    for gun, spec in GUNS.items():
        ax, ay = spec['anchor']
        dx, dy = 8 - ax, 8 - ay
        model = {'textures': {'gun': 'zombietakeover:item/gun_palette', 'particle': 'zombietakeover:item/gun_palette'},
                 'display': display_for(gun), 'elements': [element(b, dx, dy) for b in spec['boxes']]}
        with open(os.path.join(MODELS, gun + '_3d.json'), 'w') as fh:
            json.dump(model, fh, indent=1)
            fh.write('\n')
        wrapper = {'loader': 'neoforge:separate_transforms', 'base': {'parent': 'zombietakeover:item/' + gun + '_3d'},
                   'perspectives': {'gui': {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'zombietakeover:item/' + gun}}}}
        with open(os.path.join(MODELS, gun + '.json'), 'w') as fh:
            json.dump(wrapper, fh, indent=1)
            fh.write('\n')
    print('wrote', len(GUNS), 'gun models')


if __name__ == '__main__':
    main()
