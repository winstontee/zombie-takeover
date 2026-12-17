# Sides, Frenzy, Walls, Creative Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Players pick their Level 2 side, the last 15 zombies frenzy, nobody stays outside the walls, and a Creative button lets players build.

**Architecture:** Pure rules (`Frenzy`, `Level2Picks`, `CityLayout.nearestSpot`) get unit tests. Server behaviour lives in `MatchManager` (once-a-second work) and `Level2` (change-over). The existing pick-a-side screen gains a Level 2 mode, a countdown and a Creative button. Server checks go in the existing self-tests.

**Tech Stack:** NeoForge 21.1 / MC 1.21.1, Java 21, JUnit 5 (pure classes only).

**Spec:** `docs/superpowers/specs/2026-12-17-sides-frenzy-walls-creative-design.md`

## Global Constraints

- Frenzy threshold 15 zombies (followers + zombie players), active from 1 to 15; speed ×1.25 (ADD_MULTIPLIED_TOTAL 0.25); follow range covers the city (256).
- Level 2 change-over 20 seconds (400 ticks, was 200). Unpicked → `state.level2PlayerTeam()` (the side that lost Level 1).
- Nobody outside `layout.inside(x, z)` once a second, except creative and spectator players and the antidote turret; moved to the nearest `layout.spawnSpots()` point at `FLOOR_Y`. Log `ESCAPED <type> <name> x y z`.
- Creative: on no side, not counted, not targeted; joining a side from Creative clears the inventory.
- Network registrar version "4" → "5"; mod version 0.5.0.
- Commit endings as in the session rules; push to `v0.3.1` after each task.

## Review Focus

1. A player closes the Level 2 pick screen without picking: they get the default, and `/zombietakeover side` reopens the Level 2 screen while the change-over runs.
2. Zombies bite a player while the pick screen is open: players take no damage during the change-over.
3. A Creative player logs out and back in, or respawns: they stay Creative, with no forced spectator mode and no pick screen.
4. The count wobbles 15↔16: the frenzy line is announced once per level, not on every wobble.
5. A character in the gate gap or on the wall line: treated as outside and pulled in; the turret is never moved.

---

### Task 1: Pure rules

**Files:** Create `match/Frenzy.java`, `match/Level2Picks.java`; modify `city/CityLayout.java`. Tests: `match/FrenzyTest.java`, `match/Level2PicksTest.java`, `city/CityLayoutTest.java` (add).

**Produces:**
- `Frenzy.THRESHOLD = 15`, `Frenzy.SPEED_BONUS = 0.25`, `Frenzy.FOLLOW_RANGE = 256.0`, `static boolean active(int zombies)`, `static boolean onStreet(double y, int floorY)` (y ≥ floorY − 2).
- `Level2Picks.sideFor(@Nullable Team picked, Team comeback) -> Team`.
- `CityLayout.nearestSpot(int x, int z) -> int[]` (nearest of `spawnSpots()`).

- [ ] Tests: `active(15)`, `active(1)` true; `active(16)`, `active(0)` false. `onStreet(floorY, floorY)` true, `onStreet(floorY - 15, floorY)` false. `sideFor(null, HUMAN) == HUMAN`, `sideFor(NONE, ZOMBIE) == ZOMBIE`, `sideFor(ZOMBIE, HUMAN) == ZOMBIE`. `nearestSpot(500, 0)` is inside and no other spawn spot is closer to (500, 0).
- [ ] Run `./gradlew test -q`: RED (missing symbols). Implement. GREEN. Commit.

### Task 2: Nobody outside the walls

**Files:** modify `match/MatchManager.java` (`keepInside()` once a second while started and not finished, both levels, change-over included), `debug/SelfTestCommand.java` (check `escapee_brought_back`).

- [ ] Self-test first: summon a zombie follower at (half + 6, FLOOR_Y, 0), call `m.keepInsideForTest()`, check that `layout.inside` holds for it and it is at `FLOOR_Y`.
- [ ] Implement `keepInside()`: every `LivingEntity` in the overworld except creative or spectator players, players on no side, and `AntidoteTurret`. Expose `keepInsideForTest()`.
- [ ] Smoke test: `escapee_brought_back` passes. Commit.

### Task 3: Last-15 frenzy

**Files:** modify `match/MatchManager.java` (`frenzy()` once a second, after `recount()`, not during the change-over), lang (`message.zombietakeover.frenzy`), `debug/SelfTestCommand.java` (check `frenzy_hunts`).

- [ ] Self-test first: discard followers until 15 or fewer are left, run `m.frenzyForTest()`, then check one follower has the speed modifier `zombietakeover:frenzy_speed` and a human target.
- [ ] Implement: while `Frenzy.active(zombies)`, every follower gets modifiers `frenzy_speed` (SPEED_BONUS, ADD_MULTIPLIED_TOTAL) and `frenzy_range` (FOLLOW_RANGE − base, ADD_VALUE). A follower with no live human target gets the nearest human with `Frenzy.onStreet`. When inactive, remove both modifiers. Announce in red once per level (`frenzyAnnouncedLevel`).
- [ ] Smoke test passes. Commit.

### Task 4: Creative button and commands

**Files:** create `net/GoCreativePayload.java` (C2S, unit); modify `net/ModNetwork.java` (register, version "5"), `client/TeamSelectScreen.java` (third button "Creative (build)" below the two), `match/MatchManager.java`, `debug/SelfTestCommand.java` (commands `side`, `creative`; check `creative_not_counted`), lang.

**Produces:** `MatchManager.goCreative(ServerPlayer)`, `MatchManager.openSidePicker(ServerPlayer)`.

- [ ] Self-test first: a player on a side calls `goCreative`, then check `team == NONE`, `isCreative()`, not counted by `recount()`, and `Sides.isHuman/isZombie` false.
- [ ] `goCreative`: leaves their side (stats team NONE, zombie stats removed), switches to CREATIVE, recount, sync. `remindUnpicked`, `onPlayerJoin` and `onRespawn` skip creative players. `chooseTeam` from creative clears the inventory first. `/zombietakeover side` → `openSidePicker` (Level 2 screen while picks are open, otherwise the normal one if on no side, otherwise the message "You're already on a side."). `/zombietakeover creative` → `goCreative`.
- [ ] Smoke test passes; screenshot of the screen shows three buttons. Commit.

### Task 5: Pick a side for Level 2

**Files:** modify `net/OpenTeamChoicePayload.java` (`boolean level2`), `net/ClientMatchData.java` (`onTeamChoice` becomes `Consumer<Boolean>`), `client/ClientModEvents.java`, `client/TeamSelectScreen.java` (Level 2 title, countdown from the synced change-over ticks, footer "Not picked in time: you join the side that lost Level 1."), `match/Level2.java`, `match/MatchManager.java` (route `chooseTeam` to `level2.pick` while picks are open), `match/MatchEvents.java` (no damage to match players during the change-over), `debug/Level2SelfTest.java`, lang.

**Produces:** `Level2.pick(ServerPlayer, Team)`, `Level2.acceptingPicks()`, `Level2.CHANGEOVER_TICKS = 400`.

- [ ] Self-test first: after `forceTimeUpForTest()`, a fake player on the zombie side picks ZOMBIE and another picks nothing. Tick the change-over to the end, then check the picker is still a zombie and the other is on `level2PlayerTeam()` (`level2_pick_honoured`). Update the existing checks that expect sides to switch at `begin()`.
- [ ] `begin()`: no switching. It sends `OpenTeamChoicePayload(true)` to players on a side, clears the picks and sizes the bunker for every player on a side plus the survivors. `tickChangeover()`: counts down every tick (also while building), builds, then once built and at 0 applies `Level2Picks.sideFor` to each player on a side (`switchSides` where it differs) and calls `moveEveryone()`. `acceptingPicks()` = `!moved`.
- [ ] Smoke test passes (selftest_level2 included); screenshot of the Level 2 screen. Commit.

### Task 6: Ship 0.5.0

- [ ] Write the CHANGELOG entry, update `curseforge/description.md` (Creative, commands, frenzy, Level 2 pick), bump the version.
- [ ] Unit suite, smoke test and a balance batch (`tools/balance.sh 8`) all pass.
- [ ] Build the jar, replace the one in `downloads/`, commit, push, check the sha256 against raw GitHub, send the jar.
