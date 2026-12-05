# Zombie Takeover v0.3 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Furnished two-storey houses with residents and many chests, civilians who arm themselves, herding zombies, three weird weapons, antidotes, a smashable antidote turret, secret spawns, and AI-only balance at 40–60% zombie wins.

**Architecture:** New pure classes hold the rules that can be unit-tested:
- `HousePlan`: storeys, stairs, chest spots, indoor spots.
- `SpawnPicker`: random spawn spots.
- `Momentum`: the turret trigger.
- `MatchStats`: extended with cures.

`CityBuilder` paints the non-block-entity furniture during world generation. A new `Furnisher` places chests, barrels, beds and smokers when the match starts. New entities live in `entity/` with their goals in `entity/ai/`. `MatchManager` gains only thin calls into these classes.

**Tech Stack:** Java 21, Minecraft 1.21.1, NeoForge 21.1.268, ModDevGradle 2.0.149, JUnit 5, Python + Pillow for textures.

**Spec:** `docs/superpowers/specs/2026-12-05-zombie-takeover-v0.3-design.md`

## Global Constraints

- Mod id `zombietakeover`; version becomes `0.3.0`. NeoForge is the only dependency.
- New items come from loot only, with no recipes. Zombie players can't use items except drinking the antidote.
- Only supply crates and the turret can be damaged in the city. No other blocks break.
- Original art only, all made by `tools/gen_textures.py`.
- Turret defaults before tuning: trigger 8 infections in 60 s, online 45 s, cooldown 60 s, health 150, fires every 10 ticks, range 32. Darts cure zombie mobs; on zombie players they only hurt (4 damage) and slow.
- Spawn rules: at least 40 blocks from other players and 16 from enemy mobs. The minimap shows enemies within 24 blocks only.
- Balance target: zombies win 40–60% of at least 20 AI-only full-length matches.

## Review Focus

1. **Mobs stuck indoors or upstairs.** A person at a house door must be able to walk to every chest, upstairs included. Test: selftest `chests_reachable` (Task 2).
2. **Old v0.2 worlds and restarts.** A world loaded mid-match must not crash, must get exactly one turret, and must keep the turret's phase, cooldown and health. Test: smoke-test restart asserts `turrets=1` and the same phase (Task 8).
3. **A crowded city at spawn time.** When no spot meets the distance rules, the picker must still return the best spot and never loop forever. Test: `SpawnPickerTest.fallsBackToFarthestSpot` (Task 3).
4. **Unrolled chests.** Rummaging a chest nobody has opened must roll its loot first, then hand over the antidotes. Test: selftest `rummage_rolls_loot` (Task 7).
5. **Pineapple friendly fire.** A pineapple must not hurt the thrower's side, whether thrown by a player or by an armed civilian, and must not destroy item drops. Test: selftest `pineapple_spares_humans` (Task 4).

---

### Task 1: Houses with stairs, second floors and furniture (world generation)

**Files:**
- Create: `src/main/java/com/zombietakeover/city/HousePlan.java`
- Create: `src/main/java/com/zombietakeover/world/HouseInterior.java`
- Modify: `src/main/java/com/zombietakeover/world/CityBuilder.java` (`house`)
- Test: `src/test/java/com/zombietakeover/city/HousePlanTest.java`

**Interfaces:**
- Produces, in `HousePlan` (all coordinates are lot-relative `{lx, dy, lz}`; dy 0 is the ground-floor air layer, and the upper floor's air starts at dy 5):
  - `static int stories(Lot lot)`: 2 when `floorMod(index*7, 5) < 3`, else 1.
  - `static int roof(Lot lot)`: `stories*4`.
  - `static boolean twoStorey(Lot lot)`.
  - `static List<int[]> stairSteps(Lot lot)`: `{15,0,12},{15,1,11},{15,2,10},{15,3,9},{15,4,8}`, all facing north. Empty for one-storey houses.
  - `static boolean isStairHole(Lot lot, int lx, int lz)`: true for lx 15 and lz 9..12 in two-storey houses.
  - `static List<int[]> chestSpots(Lot lot)`: the kitchen chest is `{4,0,6}`. Two-storey houses also get the bedroom chest `{4,5,15}`.
  - `static int[] kitchenBarrel()` = `{6,0,4}`, `static int[] smoker()` = `{4,0,4}`.
  - `static int[][] bed(Lot lot)`: foot then head. One storey: `{14,0,14},{14,0,15}`. Two storey: `{6,5,14},{6,5,15}`.
  - `static List<int[]> indoorSpots(Lot lot)`: ground floor lx 9..12 × lz 6..11, dy 0. Two-storey houses add lx 8..12 × lz 9..13, dy 5.
- Produces `HouseInterior.blockAt(Lot lot, int lx, int dy, int lz) -> BlockState|null`. It covers non-block-entity furniture only:
  - crafting table `{5,0,4}`
  - cauldron `{7,0,4}`
  - table: fence `{6,0,8}` plus pressure plate `{6,1,8}`
  - chairs: oak stairs `{5,0,8}` facing east and `{7,0,8}` facing west
  - bookshelf (one storey `{15,0,12}`, two storey `{4,5,12}`)
  - flower pot with a flower on the bookshelf
  - lantern (`{9,3,9}`, plus `{9,7,9}` upstairs)
  - carpet on the living-room floor at lx 9..12 × lz 9..12 (dy 0), and upstairs
  - the stair steps
  - Returns null where nothing goes.

- [ ] **Step 1: Write failing `HousePlanTest`**
  - `aboutSixtyPercentTwoStorey`: over a generated layout with seed 42, the share of two-storey HOUSE lots is between 0.5 and 0.7.
  - `stairsClimbOneBlockPerStep`: consecutive steps rise by 1 dy and move 1 lz north. The last step's dy is 4.
  - `stairHoleAboveLowerSteps`: `isStairHole` covers lz 9..12 at lx 15. Stair step `{15,4,8}` is not in the hole.
  - `chestAndFurnitureCellsDontOverlap`: chest spots, barrel, smoker, bed cells, stair steps, the table cell `{6,0,8}`, chair cells and the bookshelf are pairwise distinct.
  - `doorwayAndPathStayClear`: none of the furniture cells is in lx 8..11 × lz 4..5 (the doorway approach) or lx 9..12 × lz 6..11.
  - `indoorSpotsAreInsideTheFootprint`: every spot has 4 ≤ lx, lz ≤ 15.
- [ ] **Step 2:** Run `./gradlew test --tests '*HousePlanTest'`. Expected: FAIL, because the class doesn't exist.
- [ ] **Step 3: Implement `HousePlan`** with the values above.
- [ ] **Step 4: Change `CityBuilder.house`**:
  - Use `HousePlan.stories` and `roof`.
  - Leave the upper floor open where `isStairHole`.
  - Consult `HouseInterior.blockAt` for interior cells before returning air.
  - Windows: keep `floorDy == 2`.
- [ ] **Step 5:** Run `./gradlew test`. Expected: all pass, including the existing `CityLayoutTest`.
- [ ] **Step 6:** Commit `feat: two-storey houses with stairs and furniture`.

### Task 2: Furnisher: chests everywhere, block-entity furniture, people at home

**Files:**
- Create: `src/main/java/com/zombietakeover/match/Furnisher.java`
- Create loot tables in `src/main/resources/data/zombietakeover/loot_table/chests/`: `kitchen.json`, `bedroom.json`, `market.json`
- Delete: `src/main/resources/data/zombietakeover/loot_table/chests/house.json`
- Modify: `MatchManager` (`placeChests` → `Furnisher.furnish`, `populate`, `chestPos` → `Furnisher.chestPositions`)
- Modify: `SelfTestCommand`

**Interfaces:**
- Consumes: `HousePlan` from Task 1.
- Produces:
  - `Furnisher.furnish(ServerLevel, CityLayout, RandomSource)` places:
    - chests at `HousePlan.chestSpots`, with the KITCHEN table at dy 0 and the BEDROOM table at dy 5
    - the kitchen barrel (KITCHEN table)
    - smoker
    - bed (red, head south)
    - a market chest at `{10,0,2}` of each market (MARKET table)
    - the guard tower chest `{11,0,11}` (ARMORY table)
  - `static List<BlockPos> Furnisher.chestPositions(CityLayout)`: every lootable container (chests and barrels). Used by AI and the selftest.
  - Loot keys `Furnisher.KITCHEN`, `BEDROOM`, `MARKET`, `ARMORY` (`ResourceKey<LootTable>`).
- `populate`:
  - 60% of starting civilians spawn indoors. Fill every house with 1 civilian first, then the rest go to random houses at `HousePlan.indoorSpots`, cycling the upper and lower floors.
  - The remaining 40% spawn in yards and streets as today.
- Loot tables, using items from Task 4 once it exists (until then, leave those entries out):
  - kitchen: food, frying pan, pineapple 1–3
  - bedroom: armor pieces, healing potion, feral cat, antidote (weight 3 of about 60)
  - market: bread, apples, carrots, baked potatoes, and a pineapple

- [ ] **Step 1: Add selftest checks** (they fail until Step 2):
  - `every_house_has_chest`: every HOUSE lot has a chest at its kitchen spot.
  - `stairs_built`: every two-storey house has an oak stair at `{15,0,12}`.
  - `civilians_indoors`: at least 50% of starting civilians are inside a house footprint (lx 4..15, lz 4..15).
  - `chests_reachable`: for the first 5 two-storey houses, a temporary civilian at the doorway `{9,0,2}` gets a path with `canReach()` to a cell next to each chest.
  - `chest_count`: `chestPositions` has at least 75 entries.
  - Replace the old `loot_rolls_house` check with `loot_rolls_kitchen` and `loot_rolls_bedroom`.
- [ ] **Step 2:** Implement `Furnisher`, the loot tables and the `populate` change.
- [ ] **Step 3:** Run `./gradlew build && tools/smoke_test.sh`. Expected: `SMOKE PASS`, and all the new checks PASS.
- [ ] **Step 4:** Commit `feat: furnished houses, 75+ chests, residents at home`.

### Task 3: Secret spawns

**Files:**
- Create: `src/main/java/com/zombietakeover/match/SpawnPicker.java`
- Modify: `CityLayout` (adds `spawnSpots()`), `MatchManager` (`preparePlayer`, `onRespawn`, `chooseTeam`, `holdForPick`, `tick`), `client/MinimapLayer.java`
- Test: `src/test/java/com/zombietakeover/match/SpawnPickerTest.java`, `CityLayoutTest`

**Interfaces:**
- `List<int[]> CityLayout.spawnSpots()`: road cell centres sampled every 4 blocks. Excludes walls, gates and cells within 12 blocks of a gate, and cells within 20 blocks of (0,0) (the turret).
- `static int[] SpawnPicker.pick(List<int[]> spots, List<double[]> players, List<double[]> enemies, double minPlayer, double minEnemy, RandomGenerator rng)`:
  - Returns a random spot that meets both distances.
  - If none qualifies, returns the spot with the largest smallest-distance to any player or enemy.
  - Throws only when `spots` is empty.

- [ ] **Step 1: Write failing tests**
  - `picksOnlyQualifyingSpots`: 1000 picks with one player at (0,0), and every result is at least 40 blocks away.
  - `fallsBackToFarthestSpot`: three spots and players next to all of them returns the farthest spot.
  - `emptyCrowdIsAnySpot`: with no players or enemies, a pick returns a spot from the list.
  - `CityLayoutTest.spawnSpotsAreRoadsAwayFromGatesAndPlaza`.
- [ ] **Step 2:** Run the tests. Expected: FAIL (compile error).
- [ ] **Step 3: Implement**, then wire it into `MatchManager`:
  - Use `SpawnPicker` when a player picks a side, respawns as a human, or is cured.
  - Enemies are the other side's mobs.
  - Remove the `joined_zombies` / `joined_humans` broadcast. Keep the personal how-to message.
  - In `tick`, every 20 ticks, teleport unpicked spectators back to the hold point if they've moved more than 2 blocks.
- [ ] **Step 4: Minimap:** draw other players only when they're on my team or within 24 blocks.
- [ ] **Step 5:** Run `./gradlew test` (PASS) and the smoke test. Add a selftest check `spawn_spots_ok`: the layout has more than 50 spawn spots, and every one is road.
- [ ] **Step 6:** Commit `feat: secret random spawns, map hides distant enemies`.

### Task 4: Weird weapons and the antidote item

**Files:**
- Create in `item/`: `PineappleItem`, `FeralCatItem`, `AntidoteItem`
- Create in `entity/`: `ThrownPineapple`, `FeralCat`
- Create in `client/`: `FeralCatRenderer`
- Modify: `ModItems`, `ModEntities`, `ClientModEvents` (renderers), `tools/gen_textures.py`, lang, item models
- Modify: `SelfTestCommand`

**Interfaces:**
- `ModItems.PINEAPPLE`, `FERAL_CAT`, `FRYING_PAN`, `ANTIDOTE`.
  - `FRYING_PAN` is a plain `SwordItem` (`Tiers.STONE`, attributes `SwordItem.createAttributes(Tiers.STONE, 2, -2.6f)`, plus `Attributes.ATTACK_KNOCKBACK` +1.5).
  - Hitting with the frying pan plays an anvil clang (`AttackEntityEvent` handler, server side).
- `ThrownPineapple extends ThrowableItemProjectile`. On hit it calls `static void burst(ServerLevel, Entity source, Vec3 at)`:
  - Hurts every `LivingEntity` within 3.0 blocks for `8*(1 - d/3.0) + 2`.
  - Knockback 0.8, explosion particles and sound, no blocks or items touched.
  - The damage source is `level.damageSources().thrown(this, owner)`, so the existing friendly-fire rule spares the owner's side.
- `FeralCat extends Cat`:
  - Goals cleared. It has Float, MeleeAttack(1.4) and a target goal for the nearest enemy of `ownerTeam` within 16 blocks.
  - `ownerTeam` is an `int` synced field: 2 means it hunts zombies, 1 means it hunts humans.
  - It discards itself after 600 ticks.
  - `static FeralCat release(ServerLevel, LivingEntity thrower, Vec3 at)`.
  - Attack damage 3, health 10.
- `FeralCatItem`: use it to throw a short projectile, or simply spawn the cat 2 blocks ahead. Either works, as long as the release goes through `FeralCat.release`.
- `AntidoteItem`: drinkable (`UseAnim.DRINK`, 32 ticks). `finishUsingItem` on the server calls `MatchManager.get(level).cure(serverPlayer)` (defined in Task 7; until then, a stub returning false).
  - Humans can't start drinking (`use` returns fail, with an action-bar message `message.zombietakeover.antidote_humans`).
- Textures: pineapple, feral cat item, frying pan, antidote, dart (for Task 8), feral cat entity (64×32 cat layout, scruffy grey-orange).

- [ ] **Step 1: Add selftest checks**, which fail until implemented:
  - `pineapple_hurts_zombie`: a burst next to a zombie mob lowers its health.
  - `pineapple_spares_humans`: a burst with a civilian as owner leaves a nearby civilian and a dropped `ItemEntity` untouched.
  - `feral_cat_attacks`: a cat released by a human, next to a NoAI zombie, has hurt it within the AI window. Judged in `selftest_ai`.
- [ ] **Step 2:** Implement the items, entities, renderers, textures and lang. Add the items to the loot tables from Task 2 and to the creative tab.
- [ ] **Step 3:** Run `./gradlew build && tools/smoke_test.sh`. Expected: PASS.
- [ ] **Step 4:** Commit `feat: pineapples, feral cats, frying pans, antidote item`.

### Task 5: Civilians arm themselves

**Files:**
- Create: `src/main/java/com/zombietakeover/entity/ai/LootChestGoal.java`, `ArmedAttackGoal.java`
- Modify: `entity/Civilian.java`, `Config.java`, `SelfTestCommand`

**Interfaces:**
- `Civilian`:
  - Attributes add `ATTACK_DAMAGE` 1.0. Main-hand weapon modifiers then apply.
  - New fields `int ammo` (saved) and `Set<Long> searched` (packed BlockPos, not saved).
  - `boolean armed()` is true for a sword, axe or frying pan; for a pineapple; or for a rifle or bow with `ammo > 0`.
  - `void arm(ItemStack weapon, int ammo)`.
  - Implements `RangedAttackMob`: it fires a `Bullet` (rifle, damage `Config.GUARD_DAMAGE`) or an `Arrow` (bow). Pineapples are thrown as `ThrownPineapple`, using 1 per throw from the stack.
  - Goals:
    - The avoid and panic goals only run while unarmed, or while armed with health below a third.
    - `ArmedAttackGoal` (priority 2) melees or shoots the nearest zombie within 12 blocks.
    - `LootChestGoal` (priority 4).
  - On death it drops the main-hand stack.
- `LootChestGoal`:
  - Runs while not armed, with no zombie within 12 blocks, `random.nextInt(Config.CIVILIAN_LOOT_CHANCE)==0` (default 200), and an unsearched chest from `Furnisher.chestPositions` within 24 blocks.
  - It walks there and gives up after 200 ticks.
  - Within 2 blocks it plays the chest lid animation and sound, `unpackLootTable(null)`, and takes the best weapon by priority: rifle (with bullets), bow (with arrows), sword or axe, frying pan, pineapple.
  - It marks the chest searched.
- `Config.CIVILIAN_LOOT_CHANCE` (int, default 200, range 1..10000).

- [ ] **Step 1: Selftest checks:**
  - `civilian_arms_from_chest`: a civilian beside a chest holding only an iron sword is holding the sword within 300 ticks. Judged in `selftest_ai`, with `CIVILIAN_LOOT_CHANCE` forced to 1 for the test entity through a package-private override.
  - `armed_civilian_fights`: a sword-armed civilian next to a NoAI zombie has hurt it.
- [ ] **Step 2:** Implement.
- [ ] **Step 3:** Build and run the smoke test. Expected: PASS.
- [ ] **Step 4:** Commit `feat: civilians loot chests and fight back`.

### Task 6: Zombie herds

**Files:**
- Create: `src/main/java/com/zombietakeover/entity/ai/HerdGoal.java`
- Modify: `entity/ZombieFollower.java` (remove `SearchGoal`, add `HerdGoal` at priority 4, alert herd-mates)
- Modify: `SelfTestCommand`

**Interfaces:**
- `HerdGoal`:
  - With no target and a 1/40 chance, it finds zombie mobs within 48 blocks (excluding itself).
  - If the nearest is more than 8 blocks away, it paths to the centroid of those within 16 blocks of that nearest one.
  - Otherwise it does nothing, so the random stroll takes over.
- Herd alert: in `ZombieFollower.setTarget(LivingEntity)`, when the target goes from null to a human, every zombie mob within 16 blocks with no target gets the same target.
- The target goal still requires line of sight (`mustSee = true`) within FOLLOW_RANGE 24.

- [ ] **Step 1: Selftest checks** (in `selftest_ai`):
  - `zombie_joins_herd`: a lone zombie 30 blocks from a group of 3 NoAI zombies, with no humans in range, ends up within 10 blocks of them.
  - `herd_alert`: when one zombie targets a civilian, a mate 10 blocks away has the same target.
- [ ] **Step 2:** Implement.
- [ ] **Step 3:** Build and run the smoke test. Expected: PASS. The existing `zombie_hunts_people` check still passes.
- [ ] **Step 4:** Commit `feat: zombies herd and alert each other`.

### Task 7: Antidotes: cure, rummage, stats

**Files:**
- Modify: `MatchStats` (cures), `MatchManager` (`cure`, `rummage`, persistence), `MatchEvents` (`openContainer`, `pickup`), `MatchEndPayload`, `MatchStatsScreen`, lang
- Test: `MatchStatsTest`

**Interfaces:**
- `MatchStats`:
  - `boolean cure(UUID id)`: ZOMBIE→HUMAN. Returns false otherwise.
  - `void countCure()`, `int cures()`.
  - `restore(entries, infections, zombiesDestroyed, cures)`, replacing the 3-argument version.
- `boolean MatchManager.cure(ServerPlayer p)`:
  - Only for a zombie player.
  - Switches the team, removes the zombie stats, and teleports with `SpawnPicker`.
  - Sends a personal message. Counts the cure, recounts and syncs.
- `void MatchManager.rummage(ServerPlayer p, RandomizableContainerBlockEntity c)`:
  - Calls `unpackLootTable(p)` and moves every ANTIDOTE stack into the player's inventory.
  - Sends the action-bar message `found_antidote` or `nothing_useful`.
- `MatchEvents.openContainer`: for a zombie player on a `RandomizableContainerBlockEntity`, cancel the event and rummage. Any other container stays cancelled.
- `pickup`: zombie players can pick up ANTIDOTE only.
- `MatchEndPayload` adds `int cures` and `int turretDestroyedAtTicks` (−1 means it's still standing; this is filled in Task 8 and is 0 until then).

- [ ] **Step 1: Failing unit tests:**
  - `cureSwitchesZombieToHuman`
  - `cureIgnoresHumans`
  - `curesCountAndRestore`
- [ ] **Step 2:** Run the tests. Expected: FAIL.
- [ ] **Step 3:** Implement. The stats screen gets a "Zombies cured" row.
- [ ] **Step 4: Selftest checks:**
  - `rummage_rolls_loot`: an unrolled chest with a loot table that has only an antidote (test table `chests/test_antidote.json` under `data/zombietakeover/loot_table/`) gives a FakePlayer on the zombie team 1 antidote.
  - `antidote_cures`: `cure(fakePlayer)` makes the team HUMAN.
  - Use `FakePlayerFactory`.
- [ ] **Step 5:** Run `./gradlew build` and the smoke test. Expected: PASS.
- [ ] **Step 6:** Commit `feat: antidotes cure zombie players; zombies rummage chests`.

### Task 8: Momentum and the antidote turret

**Files:**
- Create: `src/main/java/com/zombietakeover/match/Momentum.java`
- Create: `entity/AntidoteTurret.java`, `entity/AntidoteDart.java`
- Create: `client/TurretModel.java`, `client/TurretRenderer.java`
- Modify: `CityBuilder.plaza` (no planter in the 4 inner corners of the plaza; the turret pad at (0,0) is smooth stone)
- Modify: `MatchManager`, `MatchSyncPayload`, `ClientMatchData`, `HudLayer`, `MinimapLayer`, `Config`, `ModEntities`, lang, textures
- Test: `src/test/java/com/zombietakeover/match/MomentumTest.java`

**Interfaces:**
- `Momentum`:
  - `enum Phase { OFFLINE, ONLINE, COOLDOWN, DESTROYED }`
  - Constructor `Momentum(int trigger, int windowTicks, int onlineTicks, int cooldownTicks)`
  - `void recordInfection(long tick)`
  - `Phase update(long tick)`
  - `Phase phase()`, `int phaseTicksLeft(long tick)`, `void destroy()`
  - `long[] recent()` and `void restore(Phase, long phaseEndsAt, long[] recent)`
  - Going ONLINE clears the window. Infections during ONLINE and COOLDOWN are not counted. DESTROYED is final.
- `AntidoteTurret extends Mob`:
  - No goals, no movement, knockback resistance 1, no gravity. Max health = `Config.TURRET_HEALTH`.
  - `hurt` accepts only damage whose attacker satisfies `Sides.isZombie`.
  - `aiStep` on the server: while `MatchManager` reports ONLINE, every 10 ticks it fires an `AntidoteDart` at the nearest zombie in line of sight within 32 blocks.
  - Its custom name shows `health/max`.
  - Death → `MatchManager.onTurretDestroyed()`.
- `AntidoteDart extends ThrowableItemProjectile`:
  - Hitting a zombie mob replaces it with a civilian at the same spot (keeping its rotation), counts a cure, and plays a sound.
  - Hitting a zombie player deals 4 damage and Slowness II for 60 ticks.
  - It passes through humans and the turret.
- `ZombieFollower`: while the turret is ONLINE and within 12 blocks, it targets the turret (`NearestAttackableTargetGoal<AntidoteTurret>` at priority 3, gated on the phase).
- `MatchManager`:
  - Holds a `Momentum`. `onMobKilled` and `onPlayerDied` infections call `recordInfection`.
  - `tick` calls `update` and announces transitions (lang `turret_online`, `turret_cooldown`, `turret_destroyed`).
  - `start()` spawns the turret at (0.5, FLOOR_Y, 0.5).
  - On load, if the match is started and not destroyed and no turret entity exists after the grace period, it spawns one.
  - Saves the phase, phase end tick, recent infection ticks, turret UUID and destroyed-at tick.
- `MatchSyncPayload` adds `int turretPhase`, `int turretSecondsLeft`.
  - The HUD line reads "Antidote gun: offline / ONLINE 32s / cooling 18s / destroyed".
  - The minimap pulses a cyan square at the centre while ONLINE.
- Config:
  - `turretInfectionsTrigger` 8 (1..100)
  - `turretWindowSeconds` 60
  - `turretOnlineSeconds` 45
  - `turretCooldownSeconds` 60
  - `turretHealth` 150

- [ ] **Step 1: Failing `MomentumTest`:**
  - `sevenInfectionsStayOffline`
  - `eighthWithinWindowGoesOnline`
  - `oldInfectionsFallOutOfWindow` (8 spread over 61 s stays offline)
  - `onlineLastsThenCoolsDown`
  - `noTriggerDuringCooldown`
  - `retriggersAfterCooldownWithFreshInfections`
  - `destroyedIsFinal`
  - `restoreRoundTrips`
- [ ] **Step 2:** Run the tests. Expected: FAIL.
- [ ] **Step 3:** Implement `Momentum`, then run the tests. Expected: PASS.
- [ ] **Step 4:** Implement the turret, dart, renderer, wiring and HUD.
- [ ] **Step 5: Selftest checks:**
  - `turret_spawned`: exactly 1 turret.
  - `turret_goes_online`: recording 8 infections makes the phase ONLINE.
  - `dart_cures_zombie`: a dart hitting a zombie mob leaves a civilian at that spot, and cures go up by 1.
  - `dart_spares_player_team`: a FakePlayer zombie hit by a dart stays ZOMBIE.
  - `turret_smashable`: enough zombie-sourced damage destroys it, and the phase becomes DESTROYED.
  - The smoke test's restart check asserts `turrets=1` in `status` (add `turrets=` and `turret=` phase to the `status` output).
- [ ] **Step 6:** Run the build and smoke test. Expected: PASS.
- [ ] **Step 7:** Commit `feat: antidote turret answers zombie surges`.

### Task 9: Balance

**Files:**
- Create: `tools/balance.sh`, `docs/balance/2026-12-05-v0.3.md` (the report)
- Modify: `SelfTestCommand` (adds `zombietakeover sim`), `MatchManager.end` (logs a `MATCH END` line), `Config` defaults

**Interfaces:**
- `/zombietakeover sim` starts the match with no players and runs `tick sprint 24000`.
- `end()` logs `MATCH END result=<R> ticks=<t> zombies=<z> humans=<h> infections=<i> cures=<c> turret=<phase|destroyedAt>`.
- `tools/balance.sh N [config overrides as key=value]`:
  - Each run gets a fresh world, writes overrides into `run-server/config/zombietakeover-common.toml`, runs `sim`, and waits for `MATCH END` (timeout 15 min).
  - Appends one CSV row per match to `run-server/balance.csv`.
  - Prints the zombie win rate.

- [ ] **Step 1:** Implement the tool. Run `tools/balance.sh 2` as a check that rows appear.
- [ ] **Step 2: Baseline:** `tools/balance.sh 20` with the defaults. Record the win rate.
- [ ] **Step 3: Tune** in the spec's knob order, until 20 matches give 8–12 zombie wins. Record every round's settings and results in the report.
- [ ] **Step 4:** Make the tuned values the `Config` defaults. Run `./gradlew test`. Expected: PASS.
- [ ] **Step 5:** Commit `balance: tuned defaults, 20-match report`.

### Task 10: Release 0.3.0

- [ ] **Step 1:** Real client under Xvfb. Take screenshots of:
  - a furnished ground floor and upstairs bedroom
  - a civilian holding a weapon
  - the turret ONLINE HUD line
  - a pineapple burst
  - the minimap without a far enemy (needs a second fake player; skip it if that isn't feasible and say so)
- [ ] **Step 2:** Update the docs:
  - `mod_version=0.3.0`
  - `CHANGELOG.md`
  - `curseforge/description.md` (new items, turret, rummaging, secret spawns, a balance note)
  - `README.md` (`tools/balance.sh`)
- [ ] **Step 3:** Run `./gradlew clean build`, then `tools/smoke_test.sh`. Expected: all tests and `SMOKE PASS`.
- [ ] **Step 4:** Copy the jar to `downloads/zombietakeover-1.21.1-0.3.0.jar` (with `git add -f`) and remove the 0.2.0 jar. Commit, push, and confirm the raw link downloads the same bytes.
