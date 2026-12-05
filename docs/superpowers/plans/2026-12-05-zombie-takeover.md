# Zombie Takeover Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A NeoForge mod adding a "Zombie City" world type where the player is a zombie who infects a generated city's population before a timer runs out.

**Architecture:** A pure-Java `CityLayout` (seed → lots, roads, gates, crate positions) is the single source of truth, used both by a `FlatLevelSource` subclass that paints city blocks per chunk and by a server-side `MatchManager` (SavedData + tick handler) that runs population, supplies, timer and win/loss. Three `PathfinderMob`s (civilian, guard, follower) use humanoid models with generated skins; a small client package handles HUD, keybinds and the zombie player skin, fed by one sync payload.

**Tech Stack:** Java 21, Minecraft 1.21.1, NeoForge 21.1.268, ModDevGradle 2.0.149, Gradle 8.14, JUnit 5, Python+Pillow for texture generation.

**Spec:** `docs/superpowers/specs/2026-12-05-zombie-takeover-design.md`

## Global Constraints

- Mod id `zombietakeover`, package `com.zombietakeover`, license MIT, no dependencies besides NeoForge.
- City ~200×200 centred on 0,0, walled, 4 gates; defaults: 3 markets, 4 depots, 120 civilians, 20 guards, 20-minute timer, reinforcement wave every 60 s.
- Vanilla mob spawning off and daylight cycle off in this world type only; other world types untouched.
- Everything (layout counts, timer, population, wave interval/size, guard damage, player strength) configurable via a COMMON config (COMMON, not SERVER, because layout is needed at world generation).

## Review Focus

1. **Reloading a saved world mid-match** — timer, fallen sites and result must survive save/quit; population must not respawn twice. Test: smoke test restarts the server and asserts `started=true` and population not doubled.
2. **Non-city worlds** — mod must do nothing in normal worlds (no HUD, no skin swap, no block-break blocking). Test: `MatchManager.isCityWorld` false for non-city generator; smoke test boots a `normal` world and asserts no match.
3. **Player dies with followers vs. without** — respawn on a follower and consume it; with none, loss. Test: `MatchStateTest.playerDeathWithoutFollowersLoses`.
4. **Counts when entities sit in unloaded chunks** — counts must be correct. Mitigation: city chunks force-loaded at match start; smoke test asserts counts == spawned population.
5. **Breaking non-crate blocks / placing blocks** — must be blocked in city worlds. Covered by the event handler and smoke test check.

---

### Task 1: Project scaffold + CityLayout (pure logic)

**Files:** `settings.gradle`, `build.gradle`, `gradle.properties`, `src/main/resources/META-INF/neoforge.mods.toml`, `src/main/java/com/zombietakeover/ZombieTakeover.java`, `.../city/CityLayout.java`, `.../city/Lot.java`, `.../city/LotType.java`, `src/test/java/com/zombietakeover/city/CityLayoutTest.java`, `LICENSE`, `.gitignore`

**Interfaces — Produces:**
- `enum LotType { HOUSE, MARKET, DEPOT, GUARD_POST, PLAZA }`
- `record Lot(int index, LotType type, int minX, int minZ, int size)` with `centerX()`, `centerZ()`, `contains(x,z)`.
- `CityLayout.generate(long seed, int markets, int depots) -> CityLayout`; `lots()`, `lotAt(int x,int z) -> Lot|null`, `isRoad(x,z)`, `isWall(x,z)`, `gates() -> List<int[]>` (x,z), `crates(Lot) -> List<int[]>` (x,z, relative y offset 0), `half()` (=100), constants `LOT=20, ROAD=6, GRID=8`.

- [ ] Write `CityLayoutTest`: same seed → identical layout; different seeds differ; exactly 3 MARKET and 4 DEPOT lots with defaults; one PLAZA containing (0,0); every market/depot pair ≥ 40 blocks apart (Chebyshev between centers) where possible; 4 gates on wall midpoints; each MARKET/DEPOT has ≥ 4 crates inside its lot; roads and lots never overlap.
- [ ] Run `gradle test` → FAIL (classes missing).
- [ ] Implement. Grid: 8×8 lots of 20 with 6-wide roads → 8·20+9·6 = 214 wide; wall on the outer ring; center lot(s) = PLAZA; pick depots/markets by seeded shuffle with greedy distance rejection; ~1/8 of the rest GUARD_POST, others HOUSE.
- [ ] `gradle test` → PASS. `git init`, commit.

### Task 2: World type (chunk generator + preset)

**Files:** `.../world/CityChunkGenerator.java`, `.../world/CityBuilder.java`, `.../registry/ModRegistries.java`, `data/zombietakeover/worldgen/world_preset/zombie_city.json`, `data/minecraft/tags/worldgen/world_preset/normal.json`, lang entry `generator.zombietakeover.zombie_city`.

**Interfaces — Produces:** `CityChunkGenerator extends FlatLevelSource` (codec type `zombietakeover:city`), `static CityLayout layoutFor(long seed)` cached; `CityBuilder.blockAt(CityLayout, int x, int y, int z) -> BlockState|null` (null = leave flat-world block); `GROUND_Y = -61` (top grass layer), city built from y = -60.

- [ ] Implement `CityBuilder` (roads = stone bricks/gray concrete, walls 8 high with gate gaps 6 wide, houses = plank boxes with door gap and windows, markets = open stalls with crates, depots = iron-bar fenced compound with crates, guard posts = cobble tower, plaza = smooth stone). Seed derived via `randomState.getOrCreateRandomFactory(id("city")).at(0,0,0).nextLong()`.
- [ ] Override `fillFromNoise` to call super then paint each column of the chunk; override `spawnOriginalMobs` to do nothing.
- [ ] Preset JSON uses `zombietakeover:city` with flat settings (bedrock, 2 dirt, grass; plains; no features, no structures).
- [ ] `gradle compileJava` passes. Commit.

### Task 3: Blocks, items, entities, rendering assets

**Files:** `.../registry/ModBlocks.java`, `ModItems.java`, `ModEntities.java`, `.../entity/Civilian.java`, `Guard.java`, `ZombieFollower.java`, `Bullet.java`, `.../block/SupplyCrateBlock.java`, `.../client/ClientSetup.java` (renderers), `tools/gen_textures.py`, generated `assets/zombietakeover/textures/**`, blockstates/models/lang.

**Interfaces — Produces:** `ModBlocks.FOOD_CRATE`, `ModBlocks.AMMO_CRATE`; `ModItems.RIFLE`, `ModItems.BULLET`; `ModEntities.CIVILIAN/GUARD/ZOMBIE_FOLLOWER/BULLET`; `ZombieFollower.setOrder(Order, BlockPos)` with `enum Order { FOLLOW, HOLD, CHARGE }` and `owner UUID`; `Guard` implements `RangedAttackMob`, uses ranged goal only while `MatchManager.get(level).ammoFraction() > 0`, interval scaled by `1/ammoFraction`.
- [ ] Generate 64×64 skins (civilian ×3 variants, guard, zombie, zombie player) and 16×16 item/block textures with `tools/gen_textures.py`.
- [ ] Entities: civilian avoids followers and players-in-match (12 blocks) and strolls; guard targets followers + match player; follower targets civilians/guards, obeys orders. Crate hardness 2, drops nothing.
- [ ] `gradle compileJava` passes. Commit.

### Task 4: Match logic

**Files:** `.../match/MatchState.java` (pure), `.../match/MatchManager.java` (SavedData + tick), `.../match/MatchEvents.java`, `.../Config.java`, test `MatchStateTest.java`.

**Interfaces — Produces:** `MatchState` fields `started, ticksLeft, result (NONE/WIN/LOSS), fallenSites:Set<Integer>`, methods `tick(int zombies, int humans) -> Result`, `onPlayerDeath(int followers) -> Result`, `reinforcementSize(int base, int marketsLeft, int marketsTotal)`, `ammoFraction(depotsLeft, depotsTotal)`. `MatchManager.get(ServerLevel)`, `isCityWorld(ServerLevel)`.
- [ ] `MatchStateTest`: timer end with zombies>humans → WIN, equal → LOSS; humans==0 after start → WIN immediately; `onPlayerDeath(0)` → LOSS, `onPlayerDeath(3)` → NONE; reinforcementSize(4,3,3)=4, (4,1,3)=1, (4,0,3)=0; ammoFraction(0,4)=0.
- [ ] Implement; `gradle test` PASS.
- [ ] `MatchManager`: on first server tick in a city world: gamerules (doMobSpawning, doDaylightCycle false, time 6000), force-load city chunks, spawn population on house/guard-post lots, place player at plaza, apply player attribute modifiers; every tick decrement timer; every 20 ticks recount and sync; waves; result → title + `tickRateManager().setFrozen(true)`.
- [ ] `MatchEvents`: infection on human death by zombie (+4 HP to player), crate break → site falls when its last crate is gone, cancel non-crate breaks/placements in city worlds, player respawn on a follower (consume it), no hunger.
- [ ] Commit.

### Task 5: Client — HUD, keybinds, zombie skin, networking

**Files:** `.../net/MatchSyncPayload.java`, `HordeCommandPayload.java`, `ModNetwork.java`, `.../client/HudLayer.java`, `Keybinds.java`, `ZombiePlayerRenderer.java`, `ClientMatchData.java`.
- [ ] Sync payload (server→client every 20 ticks): active, ticksLeft, zombies, humans, depotsLeft/Total, marketsLeft/Total, result. Command payload (client→server): order + looked-at block pos.
- [ ] Keybinds G/H/R; HUD top-left; when active, player rendered with zombie texture via `PlayerRenderer` subclass from `AddLayers` context.
- [ ] `gradle build` passes. Commit.

### Task 6: Smoke test, packaging, CurseForge kit

**Files:** `.../debug/SelfTestCommand.java`, `tools/smoke_test.sh`, `curseforge/description.md`, `curseforge/logo.png`, `CHANGELOG.md`, `README.md`.
- [ ] `/zombietakeover selftest` checks: city world detected; population == configured; killing a civilian with a follower damage source increases followers; removing all crates of one depot marks it fallen and lowers ammoFraction; prints `SELFTEST PASS` or the failing check.
- [ ] `smoke_test.sh`: runs the dedicated server with `level-type=zombietakeover:zombie_city`, issues `selftest` then `stop`, restarts once and asserts match persisted; greps for `SELFTEST PASS` and no `Exception`.
- [ ] `gradle build` → jar in `build/libs/`. CurseForge description, logo, changelog. Commit.
