# Capybara Survival: Design

*Mod id `capybarasurvival`, display name "Capybara Survival". The final name is the owner's call before it goes up on CurseForge.*

## Intent

A Minecraft mod for CurseForge where **you play as a capybara**. You spawn with a herd in a wetland world and try to survive as many days as you can against the capybara's real predators: the **jaguar**, the **puma**, the **caiman** and the **green anaconda**. You can't craft and you can't use tools. You graze, you swim, and you stay with the herd.

The tension comes from water. Water saves you from the puma, but it's where the caiman and the anaconda hide, and the jaguar hunts on land and in the water alike. Every choice about where to graze is a risk.

The owner installs mods through the CurseForge app, so the product is a single jar for a NeoForge 1.21.1 profile, plus a CurseForge page.

## Goals

- A **"Capybara Wetlands" world type** in Create World. In that world every player is a capybara.
- **A capybara body**: a four-legged model, a low camera and a small hitbox. Strong swimmer, long breath, no hands.
- **Survival by grazing**: the vanilla hunger bar, refilled only by eating plants.
- **Wild herds** that graze and rest in water, bark an alarm at predators, and flee.
- **Four predators**, each with its own hunting style taken from the real animal (see Design).
- **A run**: count the days you survive. When you die, a stats screen shows days survived and what killed you, and the next run starts fresh. Each player's best run is kept.
- Works **alone or over LAN**. Each player has their own run.
- Ships as **one jar** with no dependencies besides NeoForge, a CurseForge description, a logo and screenshots, the same way Zombie Takeover does.

## Non-goals (v1)

- Capybaras and predators spawning in normal worlds. v1 is the Wetlands world only.
- Breeding, pups, or growing up.
- Custom sound files. v1 uses vanilla sounds at shifted pitches.
- Other prey animals, or predators fighting each other.
- Controller support or custom keybinds beyond what vanilla gives.

## Anti-goals (it fails even if it technically works)

- **The capybara as a fighter.** If you can bite every predator to death, it's no longer prey survival. The bite exists for emergencies, not for clearing the map.
- **A safe spot.** If deep water, a pillar, a cave or the middle of a herd is permanently safe, the game is solved. Each refuge has to have a predator that counters it.
- **Unfair deaths.** Every predator needs a tell you can read before it strikes: the alarm bark, bubbles, eyes on the surface, a stalking crouch.
- **Vanilla monsters stealing the show.** No zombies, creepers, skeletons or phantoms in the Wetlands.
- **Lag** from too many mobs. Population caps are set per player.

## Constraints

- **Minecraft 1.21.1, NeoForge 21.1.x, Java 21**, built with ModDevGradle. This matches Zombie Takeover, so the build, the server smoke test and the texture tooling can be reused.
- **A separate mod** in its own folder (`capybara-survival/`) with its own Gradle build. Nothing is shared with Zombie Takeover at runtime. *(Claude's call: the branch lives in the Zombie Takeover repo; moving the folder to its own repo is recommended and is the owner's call.)*
- **Original art only.** Models are built in Java, and textures come from a Python generator script with a fixed seed. Nothing is copied from vanilla mobs or other mods.
- **No in-game playtest by Claude.** Verification is automated: unit tests for pure logic, a selftest command on a real dedicated server, and a headless client boot for screenshots. The owner does the first real playtest.

## Approaches considered

| | Approach | Trade-off | Decision |
|---|---|---|---|
| A | **Play as the capybara** in a dedicated world type | Needs a new player body, camera and controls. Best fits "survival game" and the predator list | **Chosen (owner)** |
| B | Normal Minecraft player protecting a herd | Cheaper, but it's an animal add-on, not a survival game | Rejected |
| C | A datapack and resource pack only | No new player body, no custom AI. Can't deliver A | Rejected |

For the world: **vanilla terrain, limited to wetland biomes** *(Claude's call)*, rather than a hand-built map generator like Zombie Takeover's city. Vanilla rivers, swamps and jungles already give the land and water mix the game needs, and it costs JSON, not code.

## Design

### World: Capybara Wetlands

- A **world preset** `capybarasurvival:wetlands`: vanilla overworld noise with a multi-noise biome source that lists only **river, swamp, mangrove swamp, jungle, sparse jungle, savanna, plains and beach**, with ocean kept for the coast. *(Claude's call: a rough stand-in for the Pantanal and the Llanos. The exact climate parameters are the builder's.)*
- **Vanilla monster spawning is cancelled** in this world (spawn event filter on `MobCategory.MONSTER`, phantoms included). Passive vanilla animals stay.
- The mod's own spawning (herds and predators) is driven by the mod, not by vanilla biome spawn lists, so caps and the daily difficulty ramp are under its control.
- In any other world type the mod does nothing. A status command must report `wetlands=false` there.

### You are a capybara

- **Game mode: Adventure.** You can't break or place blocks.
- **Hitbox** about 0.9 wide × 0.9 tall, **eye height** about 0.7. You fit under one-block gaps and can't climb a one-block step without jumping. *(Claude's call. Uses NeoForge's entity size event.)*
- **Body:** a custom player renderer draws a capybara model with walk, swim and sit poses. First person shows no hands. Other players see you as a capybara.
- **No items.** Item pickup is blocked, the hotbar is hidden and the inventory screen doesn't open. Armour can't be worn. *(Claude's call: removes every crafting and gear escape.)*
- **Swimming:** full speed in water (water movement efficiency attribute), and you can stay under for **about 5 minutes** (oxygen bonus attribute, tuned so the average comes out near 5 minutes). This matches the real animal and makes diving a real escape from the jaguar and the puma.
- **Grazing:** use (right-click) on a plant to eat it. *(Claude's call for the values; tune in playtest.)*

  | Plant | Food | What happens to the block |
  |---|---|---|
  | Short grass, fern | 1 | removed |
  | Tall grass, large fern | 2 | removed |
  | Grass block | 1 | turns to dirt, grows back as vanilla grass does |
  | Seagrass (underwater) | 1 | removed |
  | Sugar cane | 2 | top block removed |
  | Melon block | 4 | removed |
  | Lily pad | 1 | removed |

  Grazing takes about 1 second with a chewing sound, so it's a moment of exposure.
- **Bite:** a melee hit for 2 damage *(Claude's call)*. Enough to make a stalking puma back off; nowhere near enough to kill a jaguar safely.
- **Sitting in water heals**: standing still in water with your head above the surface heals slowly when the hunger bar is high. This is the reason to sit in a pond, and the caiman and anaconda are the reason not to sit there too long. *(Claude's call.)*

### The herd

- **Wild capybaras** (a mod animal using the same model) spawn in herds of **4–8** near water. You spawn inside one.
- They graze, wander, and **rest in shallow water** at midday and in the evening.
- **Alarm bark:** a wild capybara that sees a predator within 24 blocks barks. Every player within 32 blocks gets a sound and a HUD warning with the predator's name and an arrow toward it. The herd scatters:
  - from a land predator (jaguar, puma): **into water**
  - from a water predator (caiman, anaconda): **away from water**
- **Safety in numbers:** when a predator chooses whom to hunt among capybaras it can see, it picks the **most isolated** one (the fewest other capybaras within 8 blocks). Staying in the middle of the herd makes a wild capybara the likelier target, but it doesn't make you safe: once a predator has locked onto you, the herd doesn't save you. *(Claude's call: realistic, and it avoids the "middle of the herd is always safe" anti-goal.)*
- Herds thin out as predators eat them. New herds spawn over time out of the player's sight, so the world never runs dry.

### The predators

Numbers are starting points for tuning. For scale, a capybara player has 20 health.

| | Jaguar | Puma | Caiman | Green anaconda |
|---|---|---|---|---|
| **Where** | jungle, swamp, mangrove, river banks | savanna, plains, sparse jungle | rivers, swamps, mangrove water | swamp and mangrove water, reeds |
| **When** | mostly dusk and night. By day it rests and attacks only within 6 blocks | any time | any time | any time |
| **Health / hit** | 30 / 6 | 24 / 5 | 30 / 7 | 26 / 2 per second while squeezing |
| **Land** | fast | fast in short bursts, then tires | slow, never more than 4 blocks from water | slow |
| **Water** | swims and follows you in | **never enters water** | fast, hides submerged | fast, hides submerged |
| **Tell** | crouched stalk and a low growl before the pounce | crouched stalk, gives up quickly when spotted | bubbles and eyes on the surface | ripples, reed rustle |

- **Jaguar, the main threat.** It stalks slowly until it's about 10 blocks away, then sprints and pounces. It follows you into water. It gives up after about 20 seconds without line of sight, so diving deep and swimming away is the counter.
- **Puma, the far-from-water hunter.** It only targets capybaras that are **more than 12 blocks from water**, and the further from water you are, the sooner it notices you. If you reach water it paces the shore, then leaves. Grazing far inland is what it punishes.
- **Caiman, the ambusher.** It lies still underwater and lunges at anything in the water within 6 blocks, or at the bank within 3 blocks. It barely chases on land. Drinking or resting at the edge is the risk.
- **Green anaconda, the grabber.** It hides in swamp water and reeds and lunges within 4 blocks. **A hit grabs you**: you're held in place and squeezed. **Mash jump to break free** (about 8 presses within 3 seconds; the HUD shows a meter). Once you break free, it's stunned for 5 seconds. Other capybaras can't help you.
- Predators **hunt wild capybaras too**, so you'll see hunts happen. That's the scenery, and it's also your warning.
- **Difficulty ramps by day:** each player's predator cap grows with their days survived *(Claude's call: start with 1 jaguar, 1 puma, 2 caimans and 1 anaconda near a player; add one predator per 2 days, up to double)*. Predators spawn at least 24 blocks away and out of sight, and despawn when they're far from every player.
- No predator targets players outside the Wetlands world (they don't exist there).

### The run

- **Day counter:** a run starts at day 1 when you spawn. Each dawn you see, you've survived another day.
- **HUD** (top-left): day number, best run, and the alarm warning when one is active. During an anaconda grab, the break-free meter.
- **Death ends the run.** A stats screen shows:
  - days survived (and whether it's a new best)
  - what killed you (jaguar, puma, caiman, anaconda, drowning, starving, falling)
  - plants grazed, blocks swum, alarms heard, close escapes (a predator was within 4 blocks and you lived)
- **Play again:** respawning starts a new run as a fresh capybara inside a herd somewhere in the world, at least 64 blocks from where you died.
  If no herd is near the chosen spot, a new herd spawns around you. *(Claude's call.)*
- **Difficulty:** on Peaceful no predators spawn, which makes it a practice mode. Starving to death only happens on Hard, as in vanilla. *(Claude's call.)*
- **Persistence:** runs and best records are saved with the world, so quitting and reloading carries on.
- **LAN:** each player is a capybara with their own run and stats. Players can't bite each other. *(Claude's call.)*

### Commands

- `/capybara status`: prints `wetlands=<bool>` and, per player, the day, the best run, and the predators near them. Used by the smoke test.
- `/capybara selftest` (op only): spawns each predator and a herd near the caller, checks that the AI goals are installed, and that the grazing, grab and run-state rules work on a real server. Prints `SELFTEST PASS/FAIL` lines and `SELFTEST DONE ok`.
- `/capybara newrun` (op only): ends the current run without dying. For testing.

### Art

- **Models** are built in Java (LayerDefinitions): capybara (shared by the player and wild capybaras), jaguar, puma, caiman and anaconda. The anaconda is a chain of segments that follows the head.
- **Textures** come from `tools/gen_textures.py` with a fixed seed: a brown capybara; a jaguar with rosettes; a plain tawny puma; an olive caiman with scutes; a dark-spotted green anaconda. Plus a logo and spawn eggs for creative testing.

## Verification

- **Unit tests** (no Minecraft): picking the most isolated target, the puma's distance-from-water rule, the day counter, the run stats, the grazing table, the break-free meter, and the predator cap ramp.
- **Server smoke test** (`tools/smoke_test.sh`, adapted from Zombie Takeover): boot a dedicated server on a fresh Wetlands world, run `/capybara selftest` and `/capybara status`, restart and check that runs persist, then boot a normal world and check `wetlands=false`. No errors in the log.
- **Client screenshots** for the CurseForge page, taken headlessly as Zombie Takeover's were.

## Left to the builder

- The exact biome climate parameters, the attribute values for breath and swim speed, the AI goal structure, the model geometry, and every tuning number marked as a starting point.
- How herds are tracked: a simple "nearby capybaras" query is fine for v1.
