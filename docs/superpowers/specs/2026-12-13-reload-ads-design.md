# Reload and aim down sights — design

## Why
The player asked for guns that "act and look like TaCZ". 0.4.6 did the look (3D models, two-handed pose, recoil, flash, sounds).
This is the act: magazines you reload, and aiming down the sights. Success = it feels like a shooter mod, and a round is still
close (zombies won 5 of 8 test games before this; reload downtime weakens the humans, so balance is re-run before shipping).

## Approaches (controls)
1. **TaCZ style — chosen by the player.** Left-click fires (hold for automatic guns), right-click held aims, R reloads.
   Every gun's firing moves off right-click onto a trigger the server tracks. Biggest change; familiar to anyone who plays shooters.
2. Keep right-click fire, aim on a keyboard key. Less rework, but aiming on a key while firing with the mouse is clumsy.
3. Left-click fires, right-click toggles aim. Same rework as 1; toggling is less natural than holding.

## Goals
- Every gun has a magazine. Firing empties it; R refills it from your inventory over the gun's reload time.
- Fire modes: **single** (one shot per click), **auto** (fires while held), **charge** (hold to charge, release to fire).
- Hold right-click to aim: zoom, gun moves to the centre of the screen, crosshair hidden, tighter spread, slower walk.
- Guards and civilians also run dry and pause to reload.
- The ammo display shows the magazine and the spare ammo; "Reloading" while it reloads.

## Non-goals
Attachments, scope items, recoil patterns per gun, changing bows/crossbows, changing damage, a reload key for NPCs.
## Anti-goals
- Left-click with a gun must never break blocks or punch (it would ruin the house fights).
- Firing must not depend on the client's timing: the server decides when a shot happens, as today.

## Numbers (builder's call, tunable after balance)
Mag = shots. A shot costs the same ammo as today (e.g. plasma shotgun 2 cells), so reload takes shots × cost from your inventory.

| Gun | Mode | Mag (shots) | Reload |
|---|---|---|---|
| Guard Rifle | single | 10 | 2.0 s |
| Laser Gun | single | 12 | 2.0 s |
| Pulse SMG | auto | 30 | 2.0 s |
| Plasma Shotgun | single | 6 | 2.5 s |
| Railgun | charge | 4 | 3.0 s |
| Flamethrower | auto | 25 (cells) | 3.0 s |
| Freeze Ray | single | 8 | 2.0 s |
| Minigun | auto, 1 s spin-up | 100 | 4.0 s |
| Rocket Launcher | single | 1 | 2.5 s |
| Tesla Gun | single | 5 | 2.5 s |
| Auto Shotgun | auto | 12 | 2.5 s |

Aim: zoom ×0.75 field of view (rifle and railgun, which have scopes: ×0.5, with mouse sensitivity scaled to match),
spread ×0.4 on guns that spread, walk speed −30 %, 4 ticks to raise or lower the sights. No aiming while reloading.

## How it behaves
- Clicking with an empty magazine: dry click, then it starts reloading by itself if you have ammo.
- Reload is cancelled by switching item, dying, or dropping the gun. Firing is blocked while reloading.
- A gun found in a chest or given by command starts **full**.
- The gun dips down and tilts on screen while reloading; a reload sound plays (made the same way as the shot sounds).
- HUD next to the hotbar: `7 / 10  Bullets 64` (shots in the gun / mag size, then spare ammo), red at 0, `Reloading…` while reloading.

## Shape (decided)
- The magazine count lives on the gun item (a data component), so it survives dropping, chests and relogs and syncs to the client.
- Client → server packets: trigger down/up, aim on/off, reload. Server → client: reload started (for the animation and HUD).
- The server keeps per-player trigger state and fires each tick through one shared path per gun, replacing the right-click `use` code.
- Pure, unit-tested pieces: magazine maths (how much a reload takes), the trigger rules per fire mode, aim progress and zoom.
- Right-click with a gun in hand never runs the item's old `use`.

## Left to the builder
Exact sight position per gun on screen, reload animation curve, the reload sound, NPC reload wiring details.
