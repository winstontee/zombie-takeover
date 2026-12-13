# Capybara Survival

A NeoForge 1.21.1 mod: you are a capybara in the Capybara Wetlands, and you try to survive the jaguar, the puma, the caiman and the green anaconda for as many days as you can. The player-facing description is in `curseforge/description.md`; the design is in `docs/superpowers/specs/`.

A ready-built jar is in `downloads/`.

## Build

```bash
./gradlew build
```

The jar lands in `build/libs/capybarasurvival-1.21.1-<version>.jar`.

## Test

```bash
./gradlew test
```

Unit tests for the pure game rules (`src/main/java/com/capybarasurvival/rules/`).

```bash
tools/smoke_test.sh
```

Boots a real dedicated server three times:
1. A fresh Wetlands world runs `/capybara selftest`, which checks the player body, grazing, runs, herds and every predator with fake players in sky arenas.
2. A restart checks that runs are saved.
3. A normal world checks that the mod leaves players alone.

It prints `SMOKE PASS`, and fails on any selftest failure or any `Exception`/`ERROR` in the server logs, apart from the offline-auth noise.

## Textures

```bash
python3 tools/gen_textures.py
```

Regenerates every entity texture and both logos from a fixed seed (needs Pillow). The UV tables at the top of the script must match the models in `src/main/java/com/capybarasurvival/client/`.
