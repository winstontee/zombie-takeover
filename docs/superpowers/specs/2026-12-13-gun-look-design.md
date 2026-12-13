# Guns that look and act like guns (TaCZ-style look) — design

**Asked for:** "the guns look basic, and the people don't shoot them correctly — they hold them like a sword. Make them
act and look like TaCZ." Scope chosen: **look first** (3D models, two-handed aiming for players and the computer
people, recoil, muzzle flash, new sounds). Firing stays as it is; magazines/reload and aim-down-sights are a later
version.

## Goals
- Every gun (Guard Rifle, Laser Gun, Pulse SMG, Plasma Shotgun, Railgun, Flamethrower, Freeze Ray, Minigun, Rocket
  Launcher, Tesla Gun, Auto Shotgun) is a 3D model in hand, on the ground and in item frames. Inventory keeps a clean
  2D icon (as TaCZ does).
- Players, civilians and guards hold a gun two-handed at the shoulder, pointing where they look/aim.
- In first person the gun sits forward-right, doesn't swing like a sword, and kicks back when it fires.
- Every shot shows a muzzle flash (and smoke) at the barrel and plays a gun-specific sound, for players and NPCs alike.

## Non-goals / anti-goals
- No copying TaCZ's models, textures, sounds or code: all assets are generated here, original.
- No change to damage, fire rates, ammo use or balance.
- No new dependencies (no GeckoLib): vanilla JSON cuboid models + code-driven transforms.

## Approaches considered
1. **Vanilla JSON cuboid models + NeoForge client item extensions (picked).** Models generated from a box list by a
   script; arm pose and first-person placement/recoil through `IClientItemExtensions`; NPC pose set in our renderer.
   No dependency, works with every resource pack, small.
2. GeckoLib animated models: real keyframed reload/inspect animations, but a new dependency, and the animations matter
   mostly for reloads, which are out of scope.
3. Custom BakedModel/renderer per gun: most control, most code; nothing in scope needs it.

## Design
- **Models:** `tools/gen_gun_models.py` builds each gun from named boxes (barrel, body, stock, grip, magazine, scope,
  coils...) in a 32×32-unit space, writes `models/item/<gun>_3d.json` with per-face UVs into a generated
  `textures/item/<gun>_3d.png` (flat colour cells with light noise and edge shading), and makes `models/item/<gun>.json`
  a `neoforge:separate_transforms` model: 3D base, the existing 2D sprite for `gui`.
- **Pose:** players — `IClientItemExtensions.getArmPose` returns `CROSSBOW_HOLD` for guns. Civilians/guards —
  `HumanRenderer` sets the same pose on its model when the mob holds a gun.
- **First person:** `applyForgeHandTransform` places the gun, removes the swing, adds recoil from the last shot.
- **Shot effects:** `GunFx.shot(level, shooter, Gun)` (server) plays the gun's sound and sends `GunShotPayload`
  (entity id, gun) to the shooter and everyone tracking them; the client records the shot time (recoil) and spawns a
  muzzle flash + smoke at the barrel. Called from every gun's fire path, so players and NPCs both get it.
- **Sounds:** `tools/gen_gun_sounds.py` synthesises one short original sound per gun (numpy → ffmpeg Vorbis), registered
  as `zombietakeover:gun.<gun>`.
- **Seeing it:** a dev-only screenshot director (active only with `-Dzombietakeover.shots`) drives a client in a flat
  world under Xvfb and saves screenshots, so the look is checked before shipping.

## Left to the builder
Exact box layouts, colours, display transforms and recoil curve — tuned against screenshots.
