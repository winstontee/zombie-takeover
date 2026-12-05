# Zombie Takeover — Design

*Working title. Mod id `zombietakeover`. Final name is the owner's call before CurseForge upload.*

## Intent

A Minecraft mod for CurseForge where **you are the zombie**. You spawn as a lone zombie in a generated city full of people and have to take it over before time runs out. Every person you infect joins your horde. The people fight back with armed guards, and they rely on food stores and ammo depots, which you can destroy to cripple them.

The fun is a strategy choice under a timer: grab bodies now, or spend time cutting the city's supply lines so it can't push back.

## Goals

- A **"Zombie City" world type** in the Create World screen. Pick it and you spawn in a finished city with the clock running.
- **Infection builds an army.** A person killed by you or your zombies rises as a zombie that follows you.
- **Win condition:** zombies outnumber people when the timer ends. Infecting everyone wins early.
- **Supply targets:**
  - **Ammo depots:** guards only shoot while at least one depot stands.
  - **Food markets:** while at least one market stands, new people arrive at the city gates on a timer.
- **The people push back.** Guards shoot and kill your zombies, so the zombie count can go down as well as up.
- Ships as a single `.jar` with no dependencies besides NeoForge.

## Non-goals (v1)

- Co-op or multiplayer balance. It should not crash on a server, but the match logic assumes one zombie player.
- Using the city in normal survival worlds (option 2 was rejected).
- Detailed or hand-designed buildings. Boxy generated buildings are accepted for v1.
- Integration with gun mods or other mods.

## Anti-goals (it fails even if it technically works)

- **People who stand still.** Civilians must flee and guards must hunt, or there's no game.
- **A decided match with time left over.** Guards killing zombies and markets bringing reinforcements exist to prevent this.
- **The game lagging to a slideshow** with a full city of mobs. Population limits are set for performance.
- **Being able to dig around the city or build walls to cheese the game.**

## Constraints

- **Minecraft 1.21.1, NeoForge 21.1.x, Java 21.** Built with ModDevGradle.
- **No hand-building in Minecraft.** All buildings, textures and models come from code and generated PNGs.
- **No in-game playtest by Claude.** Verification is automated: unit tests for pure logic, NeoForge GameTests, and a headless dedicated-server boot that creates a Zombie City world. The owner does the first real playtest.
- **The build needs network access** to `maven.neoforged.net` and Mojang's servers (`piston-meta.mojang.com`, `piston-data.mojang.com`, `libraries.minecraft.net`, `resources.download.minecraft.net`). These are blocked in the current environment today.

## Approaches considered

| | Approach | Trade-off | Decision |
|---|---|---|---|
| A | **Generated city, different every world**: street grid with building lots filled in by code | Replayable and easy to tune; boxy buildings at first | **Chosen.** Replay value, and it guarantees depots and markets exist |
| B | One fixed city that ships with the mod | Precise balance, but once you know the depot locations the strategy is solved, and it looks no better than A | Rejected |
| C | Reuse vanilla villages | Least work, but villages are small and scattered and nothing feels like a city | Rejected |

Also decided: a **dedicated world type** instead of a `/zombiecity start` command in any world (owner's pick).

## Design

### World

- **World preset** `zombietakeover:zombie_city`, shown in Create World → World Type.
- **Custom chunk generator.** Land outside the city is flat grassland. The city sits in a square around 0,0. Each chunk is generated deterministically from the world seed, so there's no lag spike from placing the whole city at once.
- **City layout:** a grid of lots separated by roads, about **200×200 blocks**, ringed by a wall with **4 gates**. *(Claude's call: big enough to need planning, small enough to cross on foot in about a minute.)*
- **Lot types** (counts scale with the config):
  - Houses (most lots)
  - **Food markets** (default 3): stalls with **Food Crate** blocks
  - **Ammo depots** (default 4): fenced compounds with **Ammo Crate** blocks
  - Guard posts: where guards spawn and patrol from
  - Plaza at the center: where the player spawns
- Depots and markets are spread across the city so they can't all be taken in one push. *(Claude's call.)*
- Vanilla hostile mob spawning is off in this world type, and the time is fixed at day. *(Claude's call: stray creepers and skeletons would muddy the two sides.)*

### Player as zombie

- In a Zombie City world the player is in **Adventure mode**: they can't break or place blocks except crates. *(Claude's call, from the "no cheesing" anti-goal.)*
- **Zombie skin** rendered for the player. No hunger. Doesn't burn in daylight.
- **Healing comes from infecting.** Each infection restores health. *(Claude's call: rewards aggressive play.)*
- **Stronger than a vanilla player in melee**, but guards with ammo can kill you.
- **If you die:** you respawn after 10 s on one of your zombies, which is consumed. If you die with no zombies left, **you lose.** *(Claude's call.)*

### Horde control

Three keybinds, all rebindable:

| Key (default) | Command | Effect |
|---|---|---|
| `G` | Rally | All your zombies within 48 blocks follow you |
| `H` | Hold | Zombies near you stay put and guard the spot |
| `R` | Charge | Zombies near you rush the block or mob you're looking at |

*(Claude's call: three commands is enough strategy without micromanagement.)*

### Mobs

All three use the player-shaped humanoid model with their own generated skins.

- **Civilian:** wanders the streets and between houses. Flees from zombies within about 12 blocks. Sprints toward the nearest guard when chased.
- **Guard:** patrols near guard posts and depots, and hunts zombies on sight.
  - **With ammo**, it fires a **rifle** with a fast projectile at range.
  - **Without ammo** (all depots destroyed), it falls back to weak melee.
  - Guards can kill zombie followers and the player.
- **Zombie follower:** obeys horde commands and attacks people. When it kills a person, that person rises as a new follower after about 2 s. It can be killed.
- **Infection rule:** a person who dies to a zombie hit (from the player or a follower) becomes a follower. A person who dies any other way stays dead.

### Supplies

- **Ammo Crate / Food Crate** blocks can be broken only by the zombie player (attack-to-break, takes a few seconds).
- **A depot or market falls when all of its crates are gone.** A server-wide message and the HUD announce it.
- **City ammo:** while at least 1 depot stands, guards shoot normally. When all have fallen, guards switch to melee.
- **City food:** while at least 1 market stands, a group of new civilians (plus a guard now and then) **arrives at a random gate every 60 s.** When all have fallen, reinforcements stop.

Both scale with how many are left, so every capture matters, not just the last one. Example: reinforcement size = base × markets left ÷ markets total. *(Claude's call.)*

### Match

- **Starting population** (default): 120 civilians and 20 guards. *(Claude's call: tune after the first playtest for performance.)*
- **Timer:** 20 minutes by default.
- **HUD** in the corner: time left, **zombies vs. people** counts, depots left, markets left.
- **End of match:** on time, zombies > people means a win, otherwise a loss. Infecting everyone is an instant win, and dying with no zombies left is an instant loss. A big title-screen message shows the result, then the game pauses. Play again by making a new world.

### Config

A server config file covers: timer length, starting civilians, starting guards, number of depots and markets, reinforcement interval and size, guard damage, and player strength.

## Verification

- **Unit tests** (plain JUnit) for the pure logic: city layout from a seed (lot counts, depots spread out, everything reachable by road), match state transitions, and reinforcement scaling.
- **NeoForge GameTests** for the mechanics:
  - A zombie kill infects; a non-zombie death doesn't.
  - Breaking every crate makes a depot fall.
  - Guards stop shooting when ammo is out.
  - The timer's win and loss conditions.
- **Headless server boot** with the Zombie City preset. It confirms the world generates, the population spawns, and nothing crashes.
- **Owner's playtest** for feel and balance. A round of fixes is expected afterward.

## CurseForge delivery

Claude provides:
- The built `.jar`
- A project description (markdown)
- A logo PNG
- A changelog

The owner creates the CurseForge project and uploads them, since this needs their account.

## Left to the builder

- Exact building designs within each lot type
- Pathfinding tuning
- Skin pixel art
- Projectile visuals and sounds (vanilla sounds are fine)
- HUD layout
- Any class structure that meets the tests above

## Claude's calls the owner should check

- Adventure mode, with no block breaking except crates
- Respawn on one of your zombies, and a loss if you have none
- Healing by infecting
- No vanilla mobs, always daytime
- Three horde commands (rally / hold / charge)
- City around 200×200, 3 markets, 4 depots, 120 civilians + 20 guards, 20-minute timer
- Supplies weaken the city gradually, not only at the last one
- License: MIT
