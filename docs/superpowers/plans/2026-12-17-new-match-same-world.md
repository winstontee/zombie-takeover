# New Match in the Same World Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Reset a finished (or, for operators, running) match in the same world so it can be played again, keeping every block the players built.

**Architecture:** A pure rule (`NewMatch.allowed`) says who may reset. `MatchManager.resetForNewMatch()` puts the saved match state back to "nobody has picked a side": it clears mobs, puts crates back, fills the Level 2 underground back in from the world generator's blocks and resets the players. The normal `start()` then repopulates and refurnishes when someone picks a side. There's a command and an end-screen button (C2S payload).

**Tech Stack:** NeoForge 21.1 / MC 1.21.1, Java 21, JUnit 5 (pure classes).

**Spec:** `docs/superpowers/specs/2026-12-17-new-match-same-world-design.md`

## Global Constraints

- Anyone may reset once the match is over; operators (permission 2) at any time; nothing to reset before a match has started.
- Keep: every block, plus decorative entities (item frames, paintings, armor stands, minecarts, boats, display entities). Remove: every other living entity except players, dropped items, XP orbs, projectiles.
- Underground restored only if Level 2 ran (`state.level() == 2`), from `CityBuilder.blockAt` for dy −1..MAX_HEIGHT, else the flat-world layer.
- Network registrar "5" → "6"; mod version 0.5.1.

## Review Focus

1. The reset while frozen (after the end) must unfreeze the world.
2. A Creative player during a reset keeps Creative mode and their inventory, and doesn't get spectator mode forced on them.
3. Containers in the underground are emptied before they're replaced, so no items spill out.
4. A second reset right after the first (Level 1, nothing started) is refused with a message, not a crash.
5. A player who is "out" in Level 2 (spectator) comes back into the pick on reset.

---

### Task 1: Who may reset (pure)

**Files:** Create `match/NewMatch.java`, test `match/NewMatchTest.java`.

**Produces:** `NewMatch.allowed(boolean started, boolean finished, boolean operator) -> boolean`.

- [ ] Tests: `allowed(true, true, false)` true; `allowed(true, false, false)` false; `allowed(true, false, true)` true; `allowed(false, false, true)` false.
- [ ] RED, implement, GREEN, commit.

### Task 2: The reset, command and button

**Files:** modify `match/MatchManager.java` (`resetForNewMatch()`, `requestNewMatch(ServerPlayer or source, boolean operator)`, `originalBlock(BlockPos)`), `match/Level2.java` (`reset()`, `undergroundCells()` for restoring), `net/NewMatchPayload.java` (create, C2S unit), `net/ModNetwork.java` (register, "6"), `client/MatchStatsScreen.java` (button), `debug/SelfTestCommand.java` (`newmatch` for everyone; the rule decides), `debug/Level2SelfTest.java` (steps 10 and 11, step range 1..11), `tools/smoke_test.sh`, lang.

- [ ] Self-test first. Step 10, after the Level 2 game over: place a gold block on a road, remove a market crate, run `resetForNewMatch()`, then check:
  - no zombie, civilian, guard or turret is left;
  - the match is not started, at level 1, not finished;
  - the server is not frozen;
  - the crate is back;
  - the gold block is still there;
  - every 37th underground cell equals `originalBlock`.

  Step 11, after `zombietakeover start`: people and zombies exist again. Wire both steps into the smoke test's third run.
- [ ] Implement as the spec says. Smoke passes. Commit.

### Task 3: Ship 0.5.1

- [ ] Write the CHANGELOG entry, update the description, bump the version.
- [ ] Unit suite, smoke test and balance batch pass.
- [ ] Build the jar, replace the one in `downloads/`, commit, push, check the sha against raw GitHub, send the jar.
