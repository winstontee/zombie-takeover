# Reload and Aim Down Sights Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Magazines with R to reload, left-click trigger, right-click aim down sights, for players and NPCs; ship test jar 0.4.7.

**Architecture:** Pure rules (`GunStats`, `Magazine`, `Trigger`, `Ads`) decide everything testable. The server keeps per-player trigger/aim/reload state in `GunController`, ticks it each player tick and calls one `GunItem.fire(...)` per shot; right-click `use` is gone. The client sends trigger, aim and reload packets, draws ADS (FOV, centred gun, no crosshair) and the reload dip, and shows `mag / size` in the ammo HUD.

**Tech Stack:** NeoForge 21.1.268, MC 1.21.1, Java 21, JUnit 5 (pure classes only), numpy + ffmpeg for the reload sound.

**Spec:** `docs/superpowers/specs/2026-12-13-reload-ads-design.md`

## Global Constraints
- Left-click with a gun in hand never breaks blocks, punches or swings.
- The server decides when a shot happens; the client only reports button state.
- A gun with no magazine data counts as **full**.
- Each shot costs the same ammo as before; creative players never spend magazine or ammo.
- Sounds and art are original (no TaCZ assets). Network registrar version bumps to "4".
- Never edit main Java while a server or balance batch runs. Commit trailer as in the session rules. Version 0.4.7.

## Numbers (from the spec; `GunStats`)
| Gun | mode | mag (shots) | ammo | ammo/shot | shots/ammo | interval | reload | charge/spin | zoom | spreads | NPC shots/attack |
|---|---|---|---|---|---|---|---|---|---|---|---|
| RIFLE | SINGLE | 10 | BULLETS | 1 | 1 | 12 | 40 | 0 | 0.5 | yes | 1 |
| LASER | SINGLE | 12 | CELLS | 1 | 1 | 20 | 40 | 0 | 0.75 | no | 1 |
| SMG | AUTO | 30 | CELLS | 1 | 1 | 3 | 40 | 0 | 0.75 | yes | 3 |
| PLASMA_SHOTGUN | SINGLE | 6 | CELLS | 2 | 1 | 25 | 50 | 0 | 0.75 | no | 1 |
| RAILGUN | CHARGE | 4 | CELLS | 4 | 1 | 30 | 60 | 20 | 0.5 | no | 1 |
| FLAMETHROWER | AUTO | 50 | CELLS | 1 | 2 | 2 | 60 | 0 | 0.75 | no | 1 |
| FREEZE_RAY | SINGLE | 8 | CELLS | 1 | 1 | 15 | 40 | 0 | 0.75 | no | 1 |
| MINIGUN | AUTO | 100 | CELLS | 1 | 4 | 2 | 80 | 20 | 0.75 | yes | 4 |
| ROCKET_LAUNCHER | SINGLE | 1 | CELLS | 3 | 1 | 30 | 50 | 0 | 0.75 | no | 1 |
| TESLA | SINGLE | 5 | CELLS | 2 | 1 | 20 | 50 | 0 | 0.75 | no | 1 |
| AUTO_SHOTGUN | AUTO | 12 | CELLS | 1 | 1 | 6 | 50 | 0 | 0.75 | no | 1 |

(Flamethrower 50 sprays = 25 cells and minigun 100 shots = 25 cells, as the spec's fuel/ammo amounts. Aim: walk −30 %, spread ×0.4, 4 ticks to raise.)

## Review Focus
1. Switching hotbar slot mid-reload or mid-burst → reload cancels, trigger releases, no shot from the new item. (Task 3 test: `switchingItemCancelsReload`.)
2. Holding left-click while a screen/chat opens → trigger releases (client sends up when `screen != null`). (Task 4, checked in screenshot run.)
3. Reload with less ammo than a full magazine, or with ammo that doesn't divide evenly (minigun 4 shots per cell) → partial fill, never more than the magazine, never takes more ammo than needed. (Task 1 tests.)
4. Death or logout while aiming → the −30 % walk-speed modifier is removed. (Task 3: `GunController.clear(player)` on death/logout/item change; self-test `aim_slow_removed`.)
5. A zombie-side player picking up a gun, or a creative player → works without spending; spectators never fire. (Task 3 controller skips spectators; creative test in self-test.)

---

### Task 1: Pure rules — GunStats, Magazine, Trigger, Ads

**Files:**
- Create: `src/main/java/com/zombietakeover/item/GunStats.java`, `Magazine.java`, `Trigger.java`, `Ads.java` (same package)
- Test: `src/test/java/com/zombietakeover/item/GunStatsTest.java`, `MagazineTest.java`, `TriggerTest.java`, `AdsTest.java`

**Interfaces — Produces:**
- `enum FireMode { SINGLE, AUTO, CHARGE }`, `enum AmmoType { BULLETS, CELLS }` (nested in `GunStats`)
- `record GunStats(FireMode mode, int mag, AmmoType ammo, int ammoPerShot, int shotsPerAmmo, int interval, int reloadTicks, int windup, float zoom, boolean spreads, int npcShotsPerAttack)`; `static GunStats of(Gun)`
- `Magazine.Fill fill(GunStats s, int inMag, int reserve)` → `record Fill(int shotsAdded, int ammoTaken)`; `static int reserveShots(GunStats s, int reserve)`
- `final class Trigger` (mutable per-player): `Trigger.Action step(GunStats s, boolean down, long now)`; `enum Action { NONE, FIRE, CHARGED }`; `void reset()`; `int heldTicks()`
- `Ads`: `static float progress(float prev, boolean aiming)` (step of 1/4 per tick, clamped 0..1); `static float fov(float zoom, float progress)` = lerp(1, zoom, smoothstep(progress)); `static float spread(float base, boolean aiming)` = aiming ? base*0.4f : base; `static final double WALK_PENALTY = -0.3`

- [ ] **Step 1: Write failing tests**
  - `GunStatsTest.matchesTheSpecTable`: RIFLE mag 10 BULLETS interval 12 reload 40 zoom 0.5; MINIGUN mag 100 shotsPerAmmo 4 windup 20 reload 80; FLAMETHROWER mag 50 shotsPerAmmo 2; RAILGUN CHARGE windup 20 ammoPerShot 4; every Gun has stats with mag ≥ 1 and reloadTicks ≥ 20.
  - `MagazineTest`: `fill(RIFLE, 3, 64)` = (7, 7); `fill(RIFLE, 3, 2)` = (2, 2); `fill(RIFLE, 10, 64)` = (0, 0); `fill(PLASMA, 0, 5)` = (2, 4) (2 cells per shot, odd cell left); `fill(MINIGUN, 97, 50)` = (3, 1); `fill(MINIGUN, 0, 10)` = (40, 10); `fill(MINIGUN, 0, 0)` = (0, 0); `reserveShots(MINIGUN, 10)` = 40; `reserveShots(PLASMA, 5)` = 2.
  - `TriggerTest`:
    - `singleFiresOncePerClick`: down at t=0 → FIRE; held t=1..30 → NONE; up then down at t=31 → FIRE.
    - `singleRespectsInterval`: RIFLE click at 0 → FIRE; click again at 5 → NONE; click at 12 → FIRE.
    - `autoFiresEveryIntervalWhileHeld`: SMG held from t=0..9 fires at 0,3,6,9.
    - `minigunSpinsUpFirst`: held t=0..23 → first FIRE at t=20, next at 22.
    - `chargeFiresOnReleaseOnlyWhenCharged`: RAILGUN down t=0..10, up at 11 → NONE; down at 40..60 → CHARGED at heldTicks 20, up at 61 → FIRE.
    - `resetDropsTheCharge`: charge 25 ticks, `reset()`, up → NONE.
  - `AdsTest`: progress 0→0.25→…→1 in 4 steps and back; `fov(0.5f, 1f)` = 0.5; `fov(0.5f, 0f)` = 1; `spread(1f, true)` = 0.4.
- [ ] **Step 2:** `./gradlew test -q --tests '*GunStatsTest' --tests '*MagazineTest' --tests '*TriggerTest' --tests '*AdsTest'` → compile errors (RED).
- [ ] **Step 3:** Implement. `Magazine.fill`: `missing = mag - inMag`; `needed = ceil(missing*ammoPerShot/shotsPerAmmo)`; `taken = min(reserve, needed)`; `added = min(missing, taken*shotsPerAmmo/ammoPerShot)`; then shrink `taken` to `ceil(added*ammoPerShot/shotsPerAmmo)`. `Trigger` keeps `wasDown`, `heldTicks`, `lastShot` (Long.MIN_VALUE/2), `charged`.
- [ ] **Step 4:** Same command → all pass.
- [ ] **Step 5:** Commit "Guns: magazine, trigger and aim rules".

### Task 2: Magazine on the item, reload sound, packets

**Files:**
- Create: `registry/ModComponents.java` (DeferredRegister of `DataComponentType<Integer> MAG`, persistent `Codec.INT`, synced `ByteBufCodecs.VAR_INT`), `net/TriggerPayload(boolean down)`, `net/AimPayload(boolean aiming)`, `net/ReloadPayload()` (C2S), `net/ReloadStartedPayload(int ticks)` (S2C; 0 = cancelled)
- Modify: `ZombieTakeover` (register components), `ModNetwork` (registrar "4"; C2S handlers call `GunController`; S2C sets `ClientMatchData.onReload`), `ClientMatchData` (`Consumer<ReloadStartedPayload> onReload`), `ModSounds` (`RELOAD`), `tools/gen_gun_sounds.py` (adds `reload`: two short mechanical clacks), `en_us.json` subtitle
- Test: `GunTest.reloadSoundOnDisk` (sounds.json has `"gun.reload"` and `sounds/gun/reload.ogg` exists)

**Interfaces — Produces:** `Magazine.get(ItemStack, GunStats) -> int` (default = full) and `Magazine.set(ItemStack, int)` (server-side helpers in a non-pure class `MagazineItemData` in `item`), `ModSounds.reload()`.

- [ ] Step 1: add `reloadSoundOnDisk`; run `--tests '*GunTest'` → FAIL.
- [ ] Step 2: add `reload` to the generator, run it; components, packets, registration.
- [ ] Step 3: `./gradlew test -q --tests '*GunTest'` → PASS; `./gradlew compileJava -q` → no errors.
- [ ] Step 4: Commit.

### Task 3: Server firing through GunController

**Files:**
- Create: `item/GunController.java` (per-player `State {Trigger trigger; boolean aiming; long reloadEnd; int reloadSlot; ItemStack held}`), `debug/GunSelfTest.java` (step in `SelfTestCommand`, next free number)
- Modify: `GunItem` (abstract `Gun gun()`, abstract `void fire(ServerLevel, Player, ItemStack, boolean aiming)`, `void onHeld(ServerLevel, Player, int heldTicks)` default no-op, `use()` returns `pass`); all 11 gun items (move the shot body from `use`/`onUseTick`/`releaseUsing` into `fire`, drop the inventory ammo checks, minigun spin sound and railgun charge cue into `onHeld`/CHARGED; rifle and minigun use `Ads.spread`); `Beam` (`countAmmo(Player, AmmoType)`, `takeAmmo(Player, AmmoType, int)`); a server event class hooks `PlayerTickEvent.Post`, `LivingDeathEvent`, `PlayerLoggedOutEvent`.
- Behaviour: each player tick, if main hand isn't a `GunItem` or the slot changed → `clear`. Reloading: blocks firing; at `reloadEnd` apply `Magazine.fill`, take ammo, set MAG. FIRE with mag 0 → `Beam.dryFire` and auto-start reload if `reserveShots > 0`. Otherwise `fire(...)`, mag −1 (not in creative). Aim on → add `AttributeModifier(zombietakeover:aiming, -0.3, ADD_MULTIPLIED_TOTAL)` to MOVEMENT_SPEED; off/clear → remove. Reload start sends `ReloadStartedPayload(ticks)` to the player and plays `ModSounds.reload()`; cancel sends `(0)`. Spectators: ignored.
- Self-test checks: `mag_starts_full` (fresh rifle = 10), `trigger_fires_and_spends` (press → mag 9, a Bullet entity exists), `single_needs_new_click` (held 15 ticks → still 9), `reload_fills_from_bullets` (mag 0, 64 bullets, reload, wait 40 ticks → mag 10, bullets 54), `switching_item_cancels_reload` (start reload, change slot, wait → mag unchanged), `empty_click_auto_reloads`, `aim_slows_and_clears` (aim on → modifier present; clear → gone), `creative_spends_nothing`.

- [ ] Step 1: Write `GunSelfTest` with those checks; build → fails to compile (RED: `GunController` missing).
- [ ] Step 2: Implement controller + item refactor.
- [ ] Step 3: `./gradlew test -q` all green; run the self-test step on the dev server via `tools/smoke_test.sh` (add the step to it) → `STEP n ok`.
- [ ] Step 4: Commit.

### Task 4: Client input, ADS and reload visuals, HUD

**Files:**
- Create: `client/ClientGun.java` (state: aiming, ads progress prev/now, reloadStart/reloadTicks; `float ads(float partial)`, `float reload(float partial)` 0..1), `client/GunInputEvents.java` (game-bus: `InteractionKeyMappingTriggered` cancel + `setSwingHand(false)` for attack and use while holding a gun; `ClientTickEvent.Post` sends TriggerPayload/AimPayload on change, down only when `screen == null`; R → ReloadPayload; `ComputeFovModifierEvent` × `Ads.fov`; crosshair layer hidden when ads > 0.5; aim forced off while reloading; scoped guns (zoom 0.5) scale mouse sensitivity by the FOV factor via `CalculatePlayerTurnEvent` — if that event is missing in 21.1, ledger a ruling and skip)
- Modify: `ClientModEvents` (RELOAD key mapping `key.zombietakeover.reload`, GLFW_KEY_R; `onReload` hook), `GunClientExtensions.applyForgeHandTransform` (lerp hip → sight position by ads; reload dip: down 0.25 and pitch −35° on a sin curve), `AmmoLayer` (guns: `7 / 10  Bullets 64`; `Reloading…` while reloading; red at 0), `en_us.json` (key name, `hud.zombietakeover.reloading`, `hud.zombietakeover.mag`)
- Verify: screenshot script `shots/m5.txt` — hip, aiming (`use on`), firing while aiming, reloading (`key` step or `cmd` that triggers reload via self-test), HUD.

- [ ] Step 1: Build; screenshot run; check: aimed gun centred with sight on the crosshair, zoom visible, crosshair hidden, reload dip visible, HUD text correct. Tune numbers until it looks right.
- [ ] Step 2: `./gradlew test -q` green. Commit.

### Task 5: NPCs reload

**Files:** Modify `entity/Civilian.java` (fields `magLeft = -1` (= full), `reloadUntil`; before each gun attack: if `magLeft == 0` and `tickCount < reloadUntil` → skip; at 0 start reload `reloadUntil = tickCount + reloadTicks`, play reload sound; after each attack `magLeft -= 1`; full = `max(1, mag / npcShotsPerAttack)`; Weapon→Gun map), `entity/Guard.java` (rifle: same rules, mag 10).
Test: `GunStatsTest.npcAttacksPerMag` (`GunStats.npcAttacksPerMag()` = SMG 10, MINIGUN 25, RIFLE 10, ROCKET 1).

- [ ] Step 1: test RED → implement `npcAttacksPerMag()` → GREEN; wire NPCs.
- [ ] Step 2: `tools/smoke_test.sh` → SMOKE PASS.
- [ ] Step 3: `tools/balance.sh 8` → record result. Zombies won 5 of 8 before; if zombies win 8 of 8 or humans win 6+, adjust NPC magazine (npcShotsPerAttack) or reload ticks and rerun once. Ledger the result.
- [ ] Step 4: Commit.

### Task 6: Ship 0.4.7
- [ ] CHANGELOG + `curseforge/description.md` (controls: left-click fire, right-click aim, R reload; magazines).
- [ ] `gradle.properties` → 0.4.7; `./gradlew clean build -q`; swap jar in `downloads/` (keep 0.3.0); commit, push, verify raw sha256 matches; send jar.
