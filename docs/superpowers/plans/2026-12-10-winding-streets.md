# Winding Streets (city build 1) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the 8×8 street grid with a generated network of winding boulevards, side streets, dead ends,
alleys and sidewalks. Fit the existing building types along it, each facing its street, and lower the bedrock to
leave room underground for Level 2.

**Architecture:**
- `CityLayout.generate(seed, markets, depots)` keeps its signature. It now builds a tile map, one cell per column
  inside the wall, by growing streets with walkers, then packs 20×20 lots against the sidewalks.
- `Lot` gains a `facing`. Every lot-local coordinate goes through `Lot.toWorld` / `Lot.toLocal`, and every
  directional block state goes through `Lot.rotation()`.
- The existing house, market, depot, guard-post and plaza plans stay in local coordinates, with the door on the
  local north side.

**Tech Stack:** Java 21, NeoForge 21.1 (MC 1.21.1), JUnit 5, in-game selftests (`tools/run_server.sh`,
`tools/smoke_test.sh`), balance tool (`tools/balance.sh`).

**Spec:** `docs/superpowers/specs/2026-12-10-winding-city-design.md` (sections 1, 2, 3 and 5; build 1 only).

## Global Constraints

- `CityLayout.generate` must be deterministic per seed. The client calls it too, from `ModNetwork`, and it must
  finish in well under a second.
- City interior stays `[-HALF, HALF)` with `HALF = 107`. The wall ring and the four gates stay centred on each side.
- Counts are unchanged: markets and depots from config (3 and 4), 4 plaza lots fixed around the origin, at least 4
  guard posts, at least 35 houses.
- Supply sites stay at least 40 blocks apart (Chebyshev distance between lot centres).
- Every building door faces a sidewalk. Every road, sidewalk and alley cell is reachable on foot from the plaza.
- Ground layers: bedrock 1, stone 24, dirt 2, grass 1. `FLOOR_Y` becomes the first air layer above that, which is
  -36.
- Commit messages end with the session's Co-Authored-By and Claude-Session lines. No model names in code or
  commits.

## Review Focus

1. **Lots on the plaza's corners and next to the wall:** no lot overlaps the plaza or the wall ring, and the gate
   cells stay open.
2. **Rotated buildings:** chests, beds, stairs, ladders and stall counters face the right way, and furniture stays
   inside the walls, for all four facings. The in-game selftests cover chests, stairs and reachability.
3. **Seeds whose streets pack few lots:** the generator must still meet the house and site counts, or retry
   deterministically.
4. **Zombies and people pathing into dead ends and alleys:** the selftests' reachability check, plus the smoke
   test.
5. **The client's minimap with the new layout:** it must not crash, and it draws lots at their new positions.

---

### Task 1: Deeper ground

**Files:**
- Modify: `src/main/resources/data/zombietakeover/worldgen/world_preset/zombie_city.json`
- Modify: `src/main/java/com/zombietakeover/world/CityBuilder.java` (`FLOOR_Y`)
- Test: `src/test/java/com/zombietakeover/world/GroundTest.java`

- [ ] Write `GroundTest.groundLayersPutTheStreetAtFloorY`: parse the preset JSON and sum the overworld layer
  heights from -64. Assert:
  - the top layer is grass at `FLOOR_Y - 1`;
  - there are at least 20 stone layers.
- [ ] Run `./gradlew test --tests '*GroundTest'`. Expect FAIL (no stone, grass at -61).
- [ ] Add a stone layer of height 24 between bedrock and dirt, and set `FLOOR_Y = -36` (update its comment).
- [ ] Run the test. Expect PASS.
- [ ] Commit.

### Task 2: Lots face a direction

**Files:**
- Modify: `city/Lot.java`, `city/CityLayout.java`, `match/Furnisher.java`, `match/MatchManager.java`,
  `world/CityBuilder.java`
- Test: `src/test/java/com/zombietakeover/city/LotTest.java`

**Interfaces produced:**
- `record Lot(int index, LotType type, int minX, int minZ, int size, Direction facing)`. `facing` is the way the
  front (door) side looks out, and a local `lz = 0` row is the front.
- `int[] toWorld(int lx, int lz)` and `int[] toLocal(int x, int z)`.
  - NORTH: `(minX+lx, minZ+lz)`
  - SOUTH: `(minX+S-1-lx, minZ+S-1-lz)`
  - EAST: `(minX+S-1-lz, minZ+lx)`
  - WEST: `(minX+lz, minZ+S-1-lx)`
- `Rotation rotation()`: NORTH→NONE, EAST→CLOCKWISE_90, SOUTH→CLOCKWISE_180, WEST→COUNTERCLOCKWISE_90.
- `List<int[]> CityLayout.cratesLocal(Lot)`. `crates(Lot)` maps those through `toWorld`.

Steps:
- [ ] Write `LotTest`:
  - `toLocalUndoesToWorldForEveryFacing`
  - `frontRowLooksOutTheFacingSide`: local (9, 0) is the lot cell next to the facing side's outside neighbour.
  - `northFacingIsTheOldLayout`
- [ ] Run. Expect a compile FAIL.
- [ ] Implement `Lot`. Replace every `lot.minX() + …` / `x - lot.minX()` use with `toWorld` / `toLocal`:
  - `Furnisher.at`, Furnisher line 130
  - `MatchManager` resident and guard spawns
  - `CityBuilder.blockAt`
  - `CityLayout.crates`
- [ ] Rotate directional states: `CityBuilder` lot blocks via `state.rotate(lot.rotation())`, and Furnisher's
  chest and bed directions via `lot.rotation().rotate(dir)`.
- [ ] Do the market stall counter's "open toward the north" test in local coordinates.
- [ ] All existing lots are NORTH. Run `./gradlew test` and the selftests. Expect everything to pass unchanged.
- [ ] Commit.

### Task 3: The street generator

**Files:**
- Rewrite: `city/CityLayout.java`
- Create: `city/Tile.java` (enum `ROAD, SIDEWALK, ALLEY, YARD, LOT`)
- Rewrite test: `src/test/java/com/zombietakeover/city/CityLayoutTest.java`

**Interfaces produced:**
- `Tile tileAt(int x, int z)`: null outside the interior.
- `isRoad(x, z)` is true for ROAD only. `isWalkway(x, z)` is true for ROAD, SIDEWALK and ALLEY.
- `List<int[]> deadEnds()`: the road cells where a street stops.
- `int turns()`: the number of turns the walkers took.
- Unchanged: `lotAt`, `lots`, `lot`, `inside`, `isWall`, `isGate`, `gates`, `spawnSpots`, `crates`, `half`.

**Algorithm (spec section 2):**
1. Fixed plaza: 4 lots facing NORTH at min corners {-23, 3}², a 6-wide cross between them, and a ring road plus
   sidewalk around the 46×46 plaza block.
2. Boulevards, 8 wide, from each gate inward to the ring. Every 16–30 blocks they jog sideways 4–10 blocks with a
   short perpendicular run.
3. A queue of branch points every 24–48 blocks along both sides of each street. A walker 6 wide:
   - goes straight for 16–48 blocks, then turns left or right (55%), stops (15%, a dead end with a radius-4
     turnaround) or goes on;
   - joins and stops when it comes within 3 blocks of another street ahead;
   - stops (dead end) when a parallel street lies 1–23 blocks to the side, so 20-deep lots still fit;
   - stops 8 blocks short of the wall.
4. Sidewalks: 2 wide next to every road cell that isn't road.
5. Lot packing: scan sidewalk-adjacent positions in seeded order. A 20×20 lot fits if every cell is empty and its
   front row touches sidewalk at local x 6..13. Its facing points toward that sidewalk.
6. Types: sites first (spread 40, depots farther out than markets), then posts (max(4, free/8)), then houses.
7. Leftover empty cells:
   - a component 3+ wide that touches a walkway becomes ALLEY;
   - the rest becomes YARD.
8. If the house or site counts aren't met, regenerate with `seed + 1` (deterministic).

Steps:
- [ ] Rewrite `CityLayoutTest`. Keep the determinism, count, gate, crate, spawn-spot and site-spacing tests.
  Replace the grid-specific tests (`everyInteriorColumnIsExactlyRoadOrLot`, the plaza-at-origin cells) with:
  - `everyInteriorColumnHasOneTile`
  - `lotsNeverOverlapStreetsOrEachOther`
  - `everyDoorOpensOntoASidewalk`: the cells at local (9, -1) and (10, -1) are walkway.
  - `everyWalkwayIsReachableFromThePlaza`: flood fill.
  - `streetsHaveDeadEndsAndTurns`: deadEnds ≥ 3, turns ≥ 10, over seeds 0..19.
  - `alleysExist`
  - `lotsFaceEveryDirection`: all 4 facings appear across seeds 0..19.
  - `atLeastThirtyFiveHouses`
  - `generatesQuickly`: 20 seeds in under 2 s.
- [ ] Run. Expect FAIL.
- [ ] Implement.
- [ ] Run. Expect PASS.
- [ ] Commit.

### Task 4: Painting the new tiles, and the consumers

**Files:**
- Modify: `world/CityBuilder.java`
  - ROAD: gray concrete; boulevard cells the same.
  - SIDEWALK: smooth stone, at dy -1.
  - ALLEY: polished andesite.
  - YARD: grass, with an oak sapling-free bush (oak leaves, persistent) on a sparse seeded pattern.
- Modify: `client/MinimapLayer.java`: paint walkway and yard from `tileAt`, at the map's resolution.
- Modify: `debug/SelfTestCommand.java` where it assumes grid geometry.
- Modify: `MatchManager` if spawn or wave code assumes the grid.

Steps:
- [ ] Add selftest `streets_painted`: for 200 sampled walkway columns, the block at `FLOOR_Y - 1` matches its tile.
- [ ] Run the selftests. Expect FAIL until the painting is in.
- [ ] Implement the painting and fix any selftests that relied on the grid.
- [ ] Run the full selftests, `./gradlew clean build` and `tools/smoke_test.sh`. Expect all to pass.
- [ ] Commit.

### Task 5: Balance and ship the test build

- [ ] Run `tools/balance.sh 10` and record the result in `docs/balance/2026-12-05-v0.3.md`.
- [ ] If zombies win under 3 or over 7 of 10, adjust `startingZombies` and rerun once.
- [ ] Bump `mod_version` to 0.4.0. Update the CHANGELOG and the description.
- [ ] Build, smoke test, put the jar in `downloads/` (remove the old test jar), push, check the raw link's
  sha256, and send it.
