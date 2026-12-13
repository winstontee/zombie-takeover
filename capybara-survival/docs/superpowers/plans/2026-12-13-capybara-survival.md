# Capybara Survival Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A NeoForge 1.21.1 mod where the player is a capybara surviving jaguars, pumas, caimans and green anacondas in a "Capybara Wetlands" world, counting the days they last.

**Architecture:** A standalone Gradle project in `capybara-survival/`, using the same ModDevGradle layout as Zombie Takeover. All game rules that don't need Minecraft live in `rules/` as plain Java and are unit-tested. Everything that touches the world is checked by `/capybara selftest` on a real dedicated server, driven by `tools/smoke_test.sh`.

**Tech Stack:** Java 21, NeoForge 21.1.x (Minecraft 1.21.1), ModDevGradle 2.0.x, JUnit 5, Python 3 + Pillow for textures.

**Spec:** `capybara-survival/docs/superpowers/specs/2026-12-13-capybara-survival-design.md`

## Global Constraints

- Minecraft `1.21.1`, NeoForge `21.1.268`, Java 21, ModDevGradle `2.0.149` (copy versions from the root `build.gradle` / `gradle.properties`).
- Mod id `capybarasurvival`, display name `Capybara Survival`, package `com.capybarasurvival`, license MIT, version `0.1.0`.
- No runtime dependency on Zombie Takeover. No dependencies besides NeoForge.
- Original art only: models in Java, textures from `tools/gen_textures.py` (fixed seed). No vanilla mob models reused for the predators or the capybara.
- The mod does nothing in a world that isn't Capybara Wetlands.
- All paths below are relative to `capybara-survival/` unless they start with `/`.

## Review Focus

1. **A player who logs in to an existing Wetlands world** (or reloads) must still be a capybara: size, attributes, adventure mode and run state are re-applied on login, not only on first join. Pinned by selftest check `relogin_reapplies`.
2. **Dying while grabbed by the anaconda, or the anaconda dying mid-grab**, must release the hold; no player stays frozen. Pinned by unit test `BreakFreeTest.releasesWhenHolderGone` and selftest `grab_release_on_death`.
3. **Respawning with no herd and no water nearby** (desert-ish chunk, ocean) must still give a valid land spawn and a fresh herd. Pinned by selftest `respawn_far_with_herd`.
4. **Normal worlds**: joining a normal world after playing Wetlands must give a normal player (full size, items, hotbar). Pinned by smoke test step 3 (`wetlands=false`, player size check in status).
5. **Peaceful difficulty**: no predators spawn and existing ones are removed; herds still spawn. Pinned by selftest `peaceful_no_predators`.

---

### Task 1: Project scaffold, Wetlands world type, status command

**Files:**
- Create: `settings.gradle`, `build.gradle`, `gradle.properties`, `gradlew`, `gradlew.bat`, `gradle/wrapper/*` (copied from the repo root), `.gitignore`, `README.md`
- Create: `src/main/resources/META-INF/neoforge.mods.toml`
- Create: `src/main/java/com/capybarasurvival/CapybaraSurvival.java`
- Create: `src/main/java/com/capybarasurvival/world/WetlandsChunkGenerator.java`, `world/Wetlands.java`, `registry/ModWorldgen.java`
- Create: `src/main/resources/data/capybarasurvival/worldgen/world_preset/wetlands.json`, `src/main/resources/data/minecraft/tags/worldgen/world_preset/normal.json`
- Create: `src/main/java/com/capybarasurvival/debug/CapybaraCommand.java`
- Create: `tools/run_server.sh`, `tools/smoke_test.sh`

**Interfaces:**
- Produces: `CapybaraSurvival.MODID = "capybarasurvival"`, `CapybaraSurvival.id(String) -> ResourceLocation`.
- Produces: `Wetlands.isWetlands(@Nullable Level) -> boolean` (overworld server level whose generator is a `WetlandsChunkGenerator`), `Wetlands.isCapybara(Player) -> boolean` (in Wetlands, not creative/spectator).
- Produces: `CapybaraCommand.register(dispatcher)` with `status`; later tasks add `selftest` and `newrun`. `status` prints one log line `STATUS wetlands=<bool> players=<n>` and per player `PLAYER <name> capybara=<bool> width=<w> day=<d> best=<b>` (day/best are 0 until Task 4).

- [ ] **Step 1:** Copy the wrapper and build files from the repo root; set `mod_id=capybarasurvival`, `mod_name=Capybara Survival`, `mod_version=0.1.0`, `group=com.capybarasurvival`, `rootProject.name='capybarasurvival'`.
- [ ] **Step 2:** `WetlandsChunkGenerator extends NoiseBasedChunkGenerator`, registered as chunk generator codec `capybarasurvival:wetlands` (same fields as `minecraft:noise`). The preset `wetlands.json` uses it with `settings: minecraft:overworld` and a `minecraft:multi_noise` biome source listing only river, swamp, mangrove_swamp, jungle, sparse_jungle, savanna, plains, beach, ocean (climate points are the builder's; rivers on low weirdness, swamps/mangroves on high humidity, savanna/plains on low humidity). Tag it into `minecraft:normal` so it shows in Create World.
- [ ] **Step 3:** `tools/run_server.sh` adapted from the root one: default `LEVEL=capybarasurvival:wetlands`, config name `capybarasurvival-common.toml`.
- [ ] **Step 4:** Run `./gradlew build` → `BUILD SUCCESSFUL`. Run `tools/run_server.sh --fresh "capybara status"` → log has `STATUS wetlands=true`. Run with `--level-type minecraft:normal` → `STATUS wetlands=false`.
- [ ] **Step 5:** Commit `feat(capybara): project scaffold and Wetlands world type`.

### Task 2: Pure game rules

**Files:**
- Create in `src/main/java/com/capybarasurvival/rules/`: `PredatorKind.java`, `DeathCause.java`, `Grazing.java`, `HuntRules.java`, `BreakFree.java`, `DayCounter.java`, `RunStats.java`, `PredatorCaps.java`, `Breath.java`, `EscapeTracker.java`
- Test: matching `*Test.java` in `src/test/java/com/capybarasurvival/rules/`

**Interfaces (all plain Java, no Minecraft imports):**
- `enum PredatorKind { JAGUAR, PUMA, CAIMAN, ANACONDA }` with `String key()` → lowercase name.
- `enum DeathCause { JAGUAR, PUMA, CAIMAN, ANACONDA, DROWNING, STARVING, FALLING, OTHER }`, `static DeathCause of(PredatorKind)`.
- `Grazing.bite(String blockId) -> Optional<Grazing.Bite>`; `record Bite(int food, String replaceWith)` where `replaceWith` is a block id, `"minecraft:air"`, or `"TOP"` (remove only the top block of a stack). Table from the spec: short_grass/fern 1 air; tall_grass/large_fern 2 air (both halves); grass_block 1 → dirt; seagrass 1 → water; tall_seagrass 1 → water; sugar_cane 2 TOP; melon 4 air; lily_pad 1 air. `Grazing.CHEW_TICKS = 20`.
- `HuntRules.mostIsolated(List<T> candidates, ToIntFunction<T> neighboursWithin8) -> Optional<T>` (fewest neighbours; ties → first in list).
- `HuntRules.pumaNoticeRange(double blocksFromWater) -> double`: 0 when ≤ 12, else `min(32, blocksFromWater)`.
- `HuntRules.jaguarRange(boolean daytime) -> double`: 6 by day, 32 at dusk/night. `HuntRules.isDaytime(long dayTime)`: `dayTime % 24000` in `[0, 12000)`.
- `HuntRules.caimanCanStrike(boolean targetInWater, double distance, double targetBlocksFromWater) -> boolean`: in water and distance ≤ 6, or on land with `targetBlocksFromWater ≤ 3` and distance ≤ 3.
- `HuntRules.isSpotted(double[] look, double[] toPredator) -> boolean`: cosine ≥ 0.95.
- `BreakFree(int pressesNeeded=8, int windowTicks=60)`: `press(long tick)`, `boolean freed()`, `float progress()` (0..1, presses within window / needed), `void reset()`.
- `DayCounter.daysSurvived(long startDayTime, long nowDayTime) -> int` = `floor(now/24000) - floor(start/24000) + 1`.
- `RunStats`: mutable fields `startDayTime, grazed, blocksSwum (double), alarms, closeEscapes, DeathCause cause`; `int days(long now)`; `Map<String,Number> toMap()` / `static RunStats fromMap(Map<String,Number>)` for saving.
- `PredatorCaps.caps(int day) -> EnumMap<PredatorKind,Integer>`: day 1 = J1 P1 C2 A1; add one per completed 2 days (`(day-1)/2` extras), cycling J, C, P, A; total capped at 10.
- `Breath.oxygenBonusFor(int seconds) -> int` = `seconds * 20 / 300 - 1` (5 minutes → 19, because vanilla loses 1 air per tick with probability `1/(bonus+1)` and has 300 air).
- `EscapeTracker`: `tick(long tick, boolean predatorWithin4, boolean predatorWithin16) -> boolean` returns true once when a danger (within 4) is followed by 200 ticks with nothing within 16.

- [ ] **Step 1: Write failing tests**, one test class per rule file. Key assertions:
  - `GrazingTest`: `bite("minecraft:melon").food()==4`; `bite("minecraft:grass_block").replaceWith()=="minecraft:dirt"`; `bite("minecraft:stone")` empty.
  - `HuntRulesTest`: `mostIsolated` picks the candidate with 0 neighbours out of (3,0,2); `pumaNoticeRange(10)==0`, `(13)==13`, `(40)==32`; `jaguarRange(true)==6`; `isDaytime(23999)==false`, `isDaytime(24000)==true`; `caimanCanStrike(true,6,0)` true, `(true,7,0)` false, `(false,3,2)` true, `(false,3,5)` false; `isSpotted` true for parallel vectors, false for perpendicular.
  - `BreakFreeTest`: 8 presses at ticks 0..70 step 10 → not freed (window 60); 8 presses at ticks 0..56 step 8 → freed; `releasesWhenHolderGone`: `reset()` clears progress to 0.
  - `DayCounterTest`: `(0,23999)==1`, `(0,24000)==2`, `(23000,24000)==2`, `(5000,5000)==1`.
  - `RunStatsTest`: round-trip through `toMap/fromMap` preserves every field.
  - `PredatorCapsTest`: day1 sum 5; day3 jaguar 2; day 50 sum 10.
  - `BreathTest`: `oxygenBonusFor(300)==19`.
  - `EscapeTrackerTest`: danger at tick 0, clear until 199 → false, tick 200 → true, tick 201 → false.
- [ ] **Step 2:** `./gradlew test` → fails to compile (classes missing).
- [ ] **Step 3:** Implement each class to the signatures above.
- [ ] **Step 4:** `./gradlew test` → all pass.
- [ ] **Step 5:** Commit `feat(capybara): pure survival rules with tests`.

### Task 3: The player is a capybara (server side)

**Files:**
- Create: `src/main/java/com/capybarasurvival/player/CapybaraPlayer.java` (apply/strip), `player/PlayerEvents.java` (event wiring), `player/GrazeTracker.java`
- Create: `src/main/java/com/capybarasurvival/world/WorldEvents.java` (monster block)
- Modify: `debug/CapybaraCommand.java` (add `selftest` with these checks)

**Interfaces:**
- Consumes: `Wetlands.isCapybara`, `Grazing`, `Breath`.
- Produces: `CapybaraPlayer.SIZE = EntityDimensions.scalable(0.9f, 0.9f).withEyeHeight(0.7f)`; `CapybaraPlayer.apply(ServerPlayer)` (adventure mode; permanent modifiers with id `capybarasurvival:capybara` on `OXYGEN_BONUS` = `Breath.oxygenBonusFor(300)`, `WATER_MOVEMENT_EFFICIENCY` = 1.0, `ATTACK_DAMAGE` to 2 total; `refreshDimensions()`); `CapybaraPlayer.isGrabbed(Player)` stub returning false until Task 7.
- Produces: `GrazeTracker.start(ServerPlayer, BlockPos)`, `GrazeTracker.tick(ServerPlayer)`.

- [ ] **Step 1:** Add selftest checks (print `SELFTEST PASS <name>` / `SELFTEST FAIL <name> <why>`, end with `SELFTEST DONE ok|failed`), run against a fake player is not available, so checks act on the command's player if present, else spawn `FakePlayerFactory` player in the Wetlands: `size_capybara` (bbWidth 0.9), `adventure_mode`, `oxygen_bonus_19`, `graze_melon` (place melon, graze, after 20 ticks food +4 and block air), `no_item_pickup` (drop item at feet, after 20 ticks not in inventory), `no_monsters` (spawn zombie via `addFreshEntity` → rejected), `relogin_reapplies` (strip modifiers, fire login handler, check restored).
- [ ] **Step 2:** Run smoke → selftest FAILs.
- [ ] **Step 3:** Implement: `EntityEvent.Size` sets `SIZE` for capybara players in every pose; login/respawn/dimension-change call `apply`; `ItemEntityPickupEvent.Pre` deny; `PlayerInteractEvent.RightClickBlock` → `GrazeTracker.start` (cancel normal use; chew 20 ticks with Slowness II, complete only if the block is unchanged and within 3 blocks; `FoodData.eat(food, 0.3f)`); heal in water: every 60 ticks, +1 health if in water, not under water, horizontal speed < 0.05, food ≥ 14; `LivingIncomingDamageEvent` cancels player-on-player damage in Wetlands; `EntityJoinLevelEvent` cancels `MobCategory.MONSTER` entities in a Wetlands level; drop the player's starting inventory on first join (clear inventory).
- [ ] **Step 4:** Smoke test → all Task 3 checks PASS.
- [ ] **Step 5:** Commit `feat(capybara): play as a capybara`.

### Task 4: Runs, days and death

**Files:**
- Create: `src/main/java/com/capybarasurvival/run/RunManager.java` (SavedData), `run/RunEvents.java`, `run/Respawn.java`
- Create: `src/main/java/com/capybarasurvival/net/ModNetwork.java`, `net/RunSyncPayload.java`, `net/RunEndPayload.java`, `net/ClientRunData.java`

**Interfaces:**
- Consumes: `RunStats`, `DayCounter`, `DeathCause`, `EscapeTracker`.
- Produces: `RunManager.get(ServerLevel) -> RunManager`; `RunStats current(UUID)`; `int best(UUID)`; `void newRun(ServerPlayer)`; `RunEndPayload endRun(ServerPlayer, DeathCause)` (updates best, returns the stats screen payload).
- Produces: `RunSyncPayload(boolean wetlands, int day, int best, float grabProgress, boolean grabbed)` sent every 20 ticks; `RunEndPayload(int days, boolean newBest, String cause, int grazed, int blocksSwum, int alarms, int closeEscapes)`.
- Produces: `Respawn.findSpot(ServerLevel, BlockPos awayFrom, int minDist=64, RandomSource) -> BlockPos` (land block next to water when one is found within the sampled area, else any safe surface block); `Respawn.ensureHerd(ServerLevel, BlockPos)` — stub until Task 5.
- `RunEvents` increments `grazed` (GrazeTracker hook), `blocksSwum` (horizontal movement while in water), death cause from `LivingDeathEvent` (predator entity → its kind; else damage type drown/starve/fall/other).

- [ ] **Step 1:** Selftest checks: `run_starts_day1`, `run_day_advances` (`setDayTime(+24000)` → day 2), `death_records_cause` (kill with fall damage → payload cause FALLING), `best_kept` (best ≥ previous days), `respawn_far_with_herd` (spot ≥ 64 from death, on a solid non-liquid block), `newrun_resets`. Smoke step 2 (restart) checks `day`/`best` persisted in `PLAYER` status lines.
- [ ] **Step 2:** Run → FAIL. **Step 3:** Implement; `/capybara newrun`. **Step 4:** Smoke → PASS.
- [ ] **Step 5:** Commit `feat(capybara): survival runs, day counter and death stats`.

### Task 5: Wild capybaras, herds and alarms

**Files:**
- Create: `src/main/java/com/capybarasurvival/entity/WildCapybara.java`, `entity/ai/RestInWaterGoal.java`, `entity/ai/HerdFleeGoal.java`, `entity/ai/StayWithHerdGoal.java`
- Create: `src/main/java/com/capybarasurvival/entity/Predator.java` (abstract base, used by Tasks 6–7; here only `kind()` is needed)
- Create: `src/main/java/com/capybarasurvival/spawn/HerdSpawner.java`, `registry/ModEntities.java`, `registry/ModItems.java` (spawn eggs)
- Create: `net/AlarmPayload.java`
- Modify: `run/Respawn.java` (`ensureHerd` real)

**Interfaces:**
- Produces: `WildCapybara extends Animal` (health 10, speed 0.25, size 0.9×0.9), synced `SITTING` flag; `void alarm(Predator)` makes it flee per spec (land kind → nearest water within 16; water kind → away from water and predator).
- Produces: `Predator extends PathfinderMob` with abstract `PredatorKind kind()`; `static boolean isAquatic(PredatorKind)` (CAIMAN, ANACONDA).
- Produces: `HerdSpawner.spawnHerd(ServerLevel, BlockPos near, RandomSource) -> int` (4–8 capybaras, near water when possible); `HerdSpawner.tick(ServerLevel)` every 1200 ticks per player: if < 4 wild capybaras within 64 blocks, spawn a herd 32–64 blocks away out of line of sight.
- Produces: `AlarmPayload(String kind, double x, double y, double z)` to players within 32 of the barker. Bark cooldown 200 ticks per capybara, scan every 20 ticks, predator within 24 with line of sight. Alarm heard increments `RunStats.alarms`.

- [ ] **Step 1:** Selftest checks: `herd_spawns_4_to_8`, and `respawn_far_with_herd` now also counts ≥ 3 capybaras within 16. (The flee and alarm checks need a real predator, so they're in Task 6.)
- [ ] **Step 2–4:** Run → FAIL; implement; run → PASS.
- [ ] **Step 5:** Commit `feat(capybara): wild herds and alarm barks`.

### Task 6: Land predators: jaguar and puma

**Files:**
- Create: `src/main/java/com/capybarasurvival/entity/Jaguar.java`, `entity/Puma.java`, `entity/ai/HuntTargetGoal.java`, `entity/ai/StalkAndPounceGoal.java`, `world/WaterProximity.java`

**Interfaces:**
- Consumes: `HuntRules`, `Predator`, `WildCapybara`, `Wetlands.isCapybara`.
- Produces: `WaterProximity.blocksFromWater(Level, BlockPos, int maxRadius=32) -> double` (ring sample at step 2; cached per entity for 20 ticks via a small helper).
- Produces: `HuntTargetGoal(Predator, double range, Predicate<LivingEntity> extra)` choosing `HuntRules.mostIsolated` among visible capybaras (wild or player) in range; lock-on until `giveUpTicks` without line of sight.
- Produces: `StalkAndPounceGoal(Predator, double stalkSpeed, double sprintSpeed, int maxSprintTicks)`: approach at stalk speed (synced `STALKING` flag) until within 10, then sprint and leap.
- Jaguar: health 30, damage 6, speed 0.32, amphibious navigation (swims after targets), range `HuntRules.jaguarRange(isDaytime)`, give up after 400 ticks without sight, growl sound when switching from stalk to sprint.
- Puma: health 24, damage 5, speed 0.33, water path malus −1 (never enters water), target only if `HuntRules.pumaNoticeRange(blocksFromWater(target)) ≥ distance`, sprint at most 120 ticks then rests 200; abandons a target for 600 ticks if `HuntRules.isSpotted` during stalk; target in water → pace shore 100 ticks then leave.
- Both hunt wild capybaras.

- [ ] **Step 1:** Selftest checks: `jaguar_targets_isolated` (one lone capybara and a herd of 4 at equal distance at night → jaguar targets the lone one), `jaguar_day_range_6`, `puma_ignores_near_water` (capybara 5 blocks from water → no target), `puma_hunts_far_from_water`, `puma_never_paths_into_water` (path to target across water → null or avoids water nodes), `capybara_flees_to_water_from_jaguar`, `alarm_sent`.
- [ ] **Step 2–4:** Run → FAIL; implement; run → PASS.
- [ ] **Step 5:** Commit `feat(capybara): jaguar and puma`.

### Task 7: Water predators: caiman and anaconda

**Files:**
- Create: `src/main/java/com/capybarasurvival/entity/Caiman.java`, `entity/Anaconda.java`, `entity/ai/AmbushGoal.java`, `player/Grab.java`, `net/BreakFreePayload.java`
- Modify: `player/CapybaraPlayer.java` (`isGrabbed` real), `net/ModNetwork.java`

**Interfaces:**
- Consumes: `HuntRules.caimanCanStrike`, `BreakFree`.
- Produces: `AmbushGoal(Predator, double strikeRange, BiPredicate<Predator,LivingEntity> canStrike)`: sit still in water, sinking to surface level −0.4 (eyes out), bubble particles every 40 ticks; on a valid target, lunge (velocity toward target, 1.2 blocks/tick cap) and bite on contact; cooldown 60 ticks; never path more than 4 blocks from water.
- Caiman: health 30, damage 7, fast swim (0.5 in water), slow on land (0.12).
- Anaconda: health 26, strike range 4, a hit on a capybara player calls `Grab.start(ServerPlayer, Anaconda)`; on wild capybaras, plain damage.
- Produces: `Grab.start/ tick/ release(ServerPlayer)`: player movement and jump locked with modifiers `capybarasurvival:grabbed` (MOVEMENT_SPEED −1 multiplied total, JUMP_STRENGTH −1 multiplied total); 2 damage per 20 ticks from the anaconda; `BreakFreePayload` (client → server, no fields) feeds `BreakFree.press`; freed → release and stun the anaconda 100 ticks (no goals run); released also when anaconda or player dies/leaves or distance > 4.
- `RunSyncPayload.grabbed/grabProgress` filled from `Grab`.

- [ ] **Step 1:** Selftest checks: `caiman_strikes_in_water`, `caiman_ignores_far_inland`, `anaconda_grabs_player`, `break_free_releases` (8 synthetic presses → released, anaconda stunned), `grab_release_on_death` (kill anaconda mid-grab → modifiers gone).
- [ ] **Step 2–4:** Run → FAIL; implement; run → PASS.
- [ ] **Step 5:** Commit `feat(capybara): caiman and anaconda`.

### Task 8: Predator spawning and the daily ramp

**Files:**
- Create: `src/main/java/com/capybarasurvival/spawn/PredatorSpawner.java`

**Interfaces:**
- Consumes: `PredatorCaps.caps(day)`, `RunManager`, `WaterProximity`.
- Produces: `PredatorSpawner.tick(ServerLevel)` every 100 ticks per capybara player: count each kind within 96 blocks; below cap → try one spawn of the most-lacking kind at 24–64 blocks, out of the player's line of sight, in a fitting spot (jaguar: land ≤ 8 from water in jungle/swamp/mangrove/river biome; puma: land in savanna/plains/sparse jungle ≥ 8 from water; caiman: water ≥ 2 deep in river/swamp/mangrove; anaconda: water in swamp/mangrove). Discard predators > 128 blocks from every player. Peaceful → no spawns, `Predator.shouldDespawnInPeaceful()` true.
- `/capybara status` adds per player `predators=J<n>,P<n>,C<n>,A<n>` within 96 blocks.

- [ ] **Step 1:** Selftest checks: `spawner_fills_caps` (force 20 spawner ticks → at least 3 predators near the player), `predators_out_of_sight_and_far` (each spawned ≥ 24 blocks away), `peaceful_no_predators`.
- [ ] **Step 2–4:** Run → FAIL; implement; run → PASS.
- [ ] **Step 5:** Commit `feat(capybara): predator spawning ramps with days survived`.

### Task 9: Client: models, textures, player body, HUD, stats screen

**Files:**
- Create in `src/main/java/com/capybarasurvival/client/`: `CapybaraModel.java`, `BigCatModel.java` (jaguar and puma; jaguar scale 1.1, puma 1.0), `CaimanModel.java`, `AnacondaModel.java` (segment chain following head yaw history), renderers for each entity, `CapybaraPlayerRenderer.java`, `ClientModEvents.java`, `ClientGameEvents.java`, `RunHud.java`, `RunStatsScreen.java`
- Create: `tools/gen_textures.py`, generated PNGs under `src/main/resources/assets/capybarasurvival/textures/entity/`, `src/main/resources/logo.png`, `assets/capybarasurvival/lang/en_us.json`, spawn egg item models

**Interfaces:**
- Consumes: `ClientRunData` (latest `RunSyncPayload`, latest alarm with arrival time, pending `RunEndPayload`).
- Player body: `RenderPlayerEvent.Pre` cancelled and `CapybaraPlayerRenderer` draws `CapybaraModel` with the capybara texture when `ClientRunData.wetlands()`; crouch = sit pose; `RenderHandEvent` cancelled (no first-person hands); `RenderGuiLayerEvent.Pre` cancels `VanillaGuiLayers.HOTBAR` and `SELECTED_ITEM_NAME`; `ScreenEvent.Opening` cancels `InventoryScreen`.
- HUD top-left: `Day N`, `Best N`; alarm line for 5 s after an `AlarmPayload`: `⚠ Jaguar!` plus an arrow character chosen from the direction relative to player yaw; while grabbed: `Mash JUMP to break free` and a 100-px bar at `grabProgress`.
- Jump mash: client tick, while `grabbed`, each jump key press edge sends `BreakFreePayload`.
- `RunStatsScreen(RunEndPayload)`: replaces the `DeathScreen` (via `ScreenEvent.Opening`, or on payload arrival if the death screen is already open); lines: days survived (+ "New best!"), killed by, plants grazed, blocks swum, alarms heard, close escapes; one button "Play again" → `player.respawn()` and close. Not closable with Esc.
- Textures: base fur colours from the spec (capybara brown, jaguar gold with black rosettes, puma tawny, caiman olive with darker scutes, anaconda green with black spots), painted per box using each model's texOffs (keep the UV table at the top of the script in step with the models).

- [ ] **Step 1:** `./gradlew build` → compiles. `python3 tools/gen_textures.py` → writes every PNG (script exits 0 and lists them).
- [ ] **Step 2:** Headless client boot under `xvfb-run` (`./gradlew runClient -PquickPlay=<world>` after creating a Wetlands world with the server and copying it into `run-client/saves/`) reaches the world without exceptions in `run-client/logs/latest.log`.
- [ ] **Step 3:** Commit `feat(capybara): models, textures, HUD and stats screen`.

### Task 10: Ship it

**Files:**
- Modify: `tools/smoke_test.sh` (final form), `README.md`
- Create: `CHANGELOG.md`, `curseforge/description.md`, `curseforge/logo.png`, `curseforge/screenshot-*.png`, `downloads/capybarasurvival-1.21.1-0.1.0.jar`

- [ ] **Step 1:** `./gradlew test` → all pass. `tools/smoke_test.sh` → `SMOKE PASS` (fresh Wetlands selftest; restart keeps runs; normal world `wetlands=false` and a full-size player; no `Exception|ERROR` lines beyond the auth noise filter).
- [ ] **Step 2:** Screenshots under Xvfb with `/capybara` spawn eggs: the capybara player with a herd, a jaguar stalking, a puma, a caiman's eyes in a river, the anaconda grab HUD, the stats screen.
- [ ] **Step 3:** Write `curseforge/description.md` (how to install with the CurseForge app on a NeoForge 1.21.1 profile, how to play, the four predators, tips), README build/test lines, CHANGELOG 0.1.0.
- [ ] **Step 4:** Copy the jar to `downloads/`. Commit `release(capybara): 0.1.0` and push the branch.
