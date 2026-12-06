# Zombie Takeover

A NeoForge 1.21.1 mod: a generated city, an outbreak, and players who pick a side (zombie or human), alone or over LAN. The player-facing description is in `curseforge/description.md`; the design is in `docs/superpowers/specs/`.

## Build

```bash
./gradlew build
```
The jar lands in `build/libs/zombietakeover-1.21.1-<version>.jar`.

## Test

```bash
./gradlew test
```
```bash
tools/smoke_test.sh
```
- `./gradlew test` runs the unit tests for the city layout and the match rules.
- `tools/smoke_test.sh` boots a real dedicated server with a Zombie City world and runs `/zombietakeover selftest`, then restarts the server to check that the match persists.

## Balance

```bash
tools/balance.sh 20 zombieSpeed=0.23
```
- Runs N AI-only matches (no players), each on a fresh Zombie City world, sprinting the full timer with `/zombietakeover sim`. A match takes about 2 minutes.
- Any `key=value` after N overrides that config setting for the batch.
- Each match appends a row to `run-server/balance.csv`, and the batch ends with `BALANCE [...] zombies won X of N`.
- The v0.3 tuning, round by round, is in `docs/balance/2026-12-05-v0.3.md`.

## Art

All textures come from `tools/gen_textures.py`. Re-run it after changing colours.
