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

## Art

All textures come from `tools/gen_textures.py`. Re-run it after changing colours.
