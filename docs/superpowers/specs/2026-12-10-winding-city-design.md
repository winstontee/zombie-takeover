# Winding-street city: design

Status: **scrapped** after play-testing the 0.4.0 build. Kept from it: rotated buildings (lot facing) and the deeper ground. The streets, sidewalks, alleys and yards were cut.

## Why

The player finds the current city too artificial: a fixed 8×8 grid of identical 20×20 plots on straight 6-wide
roads, with only houses, markets, depots, guard posts and the plaza. They want a city that feels real: winding
streets, alleys with dead ends, a city hall, strip malls, high-rises and low-rises, sidewalks, parked cars, bins
and benches. The new city also has to carry Level 2, which runs through sewers and a bunker under the streets.

## Goals

- **Street network.** Streets wind, jog, branch at T-junctions and end in cul-de-sacs. Narrow alleys run behind
  buildings, and some of them dead-end. A different city every match, from the world seed, as now.
- **Districts:**
  - Downtown: city hall on the central plaza, with the antidote gun in front. High-rises around it.
  - Commercial ring: strip malls with parking lots, food markets, low-rise apartments.
  - Residential outskirts: houses with yards.
  - Industrial edge: ammo depots.
  - Guard posts spread throughout.
- **Street detail:** sidewalks along every street, streetlights, benches, trash cans, fire hydrants, parked cars,
  and manhole covers.
- **Room underneath:** the street level sits high enough for the sewers and bunker of Level 2.
- **Gameplay kept:** the match keeps working as now.
  - Spawning, refugee waves at the wall gates, looting chests, supply crates and wreckers, guard posts.
  - The antidote gun, the minimap, the selftests and the balance tool.

## Non-goals

- Level 2 itself (the bunker, sewers, warehouse and retaking the city). That's a separate design. This one only
  reserves the room underground and places the manholes.
- A city that changes during a match (no destruction beyond crates).
- Real curved roads. Minecraft blocks are square, so "winding" means streets made of short straight runs with
  turns and offsets. Diagonals are drawn as stair-steps.

## Anti-goals

These would make it a failure even if it technically works:

- Places where people or zombies get stuck. Every door, every street and every alley must be reachable on foot
  from the plaza, except for dead ends, which are reachable but lead nowhere.
- A slower server. Generation and pathfinding must not make the game lag. The map is worked out once per world,
  not block by block on demand.
- A balance swing nobody can see. The balance tool is rerun on the new city, and the result is reported, before
  the city ships.

## Approaches considered

1. **Rebuilt districts on the grid** (recommended at the time). Straight streets, with plots merged into bigger
   buildings, alleys cut between them, and props added. Least risk, but the streets stay a grid.
2. **Winding streets** (chosen by the player). A new street generator, with buildings fitted along whatever
   streets it makes. Everything that assumes a grid of equal square plots facing north has to be reworked.
3. **One hand-designed map.** The most hand-placed detail, but it's the same city every match and laborious to
   author in code.

The player picked 2.

## How it gets built

### 1. Ground and height

- The world's ground layers get deeper: bedrock, then about 24 layers of stone, then dirt and grass.
- The street level (`FLOOR_Y`) rises by the same amount. That leaves about 20 blocks under the streets for the
  Level 2 sewers and bunker.
- The build height for city blocks (`MAX_HEIGHT`) rises from 12 to about 48, for the high-rises.

### 2. The street map

`CityLayout.generate(seed)` builds a tile map of the whole city once: one cell per block column inside the wall.
Each cell holds a kind and, for buildings, which building it belongs to. Chunk generation and every lookup read
this map.

- **Boulevards (8 wide):** one from each wall gate toward the central plaza. They wander: every few blocks there's
  a chance to shift sideways by a few blocks, but they keep heading inward.
- **Streets (6 wide):** grown outward from the boulevards by "walkers".
  - A walker goes straight for a random 12–40 blocks, then turns left or right, branches into a T, or stops.
  - A walker that stops leaves a **dead end**, with a turning circle at the end.
  - A walker that runs within a few blocks of another street joins it, making a loop. Otherwise it stops.
  - Growth continues until streets reach most of the city.
- **Sidewalks (2 wide):** along both sides of every street and boulevard.
- **Alleys (3 wide):** cut afterwards through the leftover space behind buildings. Some join two streets, some
  dead-end.
- **Connectivity check:** a flood fill from the plaza must reach every street cell and every building door. A
  layout that fails is regenerated with the next seed (deterministic).

### 3. Buildings

Every building is a rectangle that faces a street. Its door side runs along a sidewalk.

- **Facing:** buildings can face any of the four directions. `Lot` gains a facing, plus
  `toWorld(lx, lz)` / `toLocal(x, z)`.
- **Reusing current plans:** the existing house, market, depot and guard-post plans keep their local coordinates
  (door on the "front" side) and are simply rotated.
- **Fitting order:** buildings are fitted along the sidewalks by district:
  1. City hall and the plaza.
  2. Depots and markets, spaced apart as now.
  3. Guard posts.
  4. High-rises downtown.
  5. Strip malls and low-rises.
  6. Houses to fill.
- **Leftover space** becomes yards, small parks or parking lots.

| Building | Footprint | What's in it |
|---|---|---|
| City hall | about 40×40 | Columns and steps facing the plaza. A lobby with chests (antidotes are more likely here). |
| High-rise | 20×20, 6–10 floors | A stair core. Office floors with desks and a chest or two. Roof access. |
| Low-rise apartments | 20×20, 3 floors | Two flats per floor, with a kitchen chest and a bedroom chest. |
| Strip mall | about 40×20 + parking | 3–4 shops with glass fronts, each with its own loot: sporting goods (baseballs, bats), grocery (food, fruit), hardware (brooms, tools), pharmacy (potions, rarely antidotes). |
| House | 20×20 | As now, rotated to face its street. |
| Food market, ammo depot, guard post | as now | As now, rotated to face their street. |

### 4. Street detail

- **On the sidewalks:**
  - Streetlights about every 12 blocks.
  - Benches and trash cans near shops and the plaza.
  - Fire hydrants.
- **Parked cars** along some curbs and in parking lots. A car is a small block model, about 2×4: a coloured body
  of concrete and glass, with black wheels. Cars are solid, so they give cover.
- **Manhole covers** (an iron trapdoor) on some streets, marking where the Level 2 sewers come up. In Level 1
  they're just decoration.

### 5. What changes elsewhere

- **Spawn spots, wave gates and the minimap:** they read the tile map instead of the grid.
- **Furnishing, looting and the house plans:** they convert local coordinates through the lot's facing.
- **Crates and wreckers:** they find crates through the lots as now. Rotation is handled by `toWorld`.
- **Selftests and unit tests:** these get the most rework.
  - New unit tests on the layout: connectivity, no overlaps, building counts, dead ends and alleys present,
    same seed gives the same city.
  - The selftests' fixed sky platforms stay where they are.

## Delivery: three test builds

1. **Streets.** The new street network, deeper ground, and the existing building types (rotated) fitted along it,
   with sidewalks. This is the riskiest part, so it ships first and gets played.
2. **Buildings.** City hall, high-rises, low-rises, and strip malls with shop loot and parking.
3. **Detail.** Cars, streetlights, benches, bins, hydrants, manholes. A balance pass, and the description updated.

Each build reruns the balance tool on the new city and reports the zombie win rate.

## Left to the builder

- The exact walker probabilities, street lengths, and how much of the city is streets versus buildings. Aim for
  roughly the same number of houses as now (about 40), so the population and balance stay comparable.
- Block palettes and decoration choices.
- City size stays at about 214×214 inside the wall. A bigger city would mean more force-loaded chunks and a
  thinner population.

## Risks

- **This is the biggest change to the mod so far.** Almost every grid-dependent part is touched. It's split into
  three builds so the first one can be played before the rest is built on it.
- **Narrow alleys and dead ends change how the AI behaves.** Zombies cornering people in dead ends is a feature;
  people getting stuck there is not. The connectivity check and the selftests guard the "stuck" side.
- **Worlds made on the old version keep the old city.** The new city only appears in new worlds, as with every
  layout change so far.
