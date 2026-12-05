# Zombie Takeover v0.3: Living City, Armed People, Antidotes

Builds on `2026-12-05-zombie-takeover-v0.2-design.md`. Owner's requests and decisions are marked (owner); everything else is Claude's call and can be overruled.

## Why

Matches are played alone or with friends on LAN, on either side. The goal is that **whoever plays better wins, and both sides are equally hard** (owner). Today the city is mostly empty boxes, the people only run, and a match with no players ends in a human win. v0.3 makes the city feel lived in, gives both sides more to do, and tunes the numbers so neither side is favoured.

## Goals

1. Buildings feel lived in: furnished kitchens and bedrooms, stairs to real second floors, people at home when the match starts.
2. Ordinary people fight back with weapons they find; zombies move as herds.
3. New ways to swing a match: weird weapons, antidotes, and an antidote turret that answers a zombie surge.
4. In multiplayer, nobody knows where anyone spawns.
5. Measured balance: AI-only matches end close to 50/50.

## Non-goals

- Crafting recipes for the new items (they only come from chests).
- Weapons or items for zombie players beyond the antidote.
- Breaking or building ordinary blocks (unchanged: only crates and the turret can be smashed).
- Internet multiplayer (unchanged: LAN only).

## Anti-goals (failure even if it "works")

- One side wins most AI-only matches.
- A player can tell where an enemy player spawned from the map, chat or HUD.
- Furniture or stairs trap people indoors, or mobs get stuck on the second floor.
- Server lag from 150 mobs searching for chests.

## Approach (owner picked option 1)

One release, **0.3.0**, built in two halves, with balance tuning last:
1. **City half:** furniture, stairs, more two-storey buildings, more chests, people indoors, secret spawns.
2. **Fight half:** armed civilians, zombie herds, pineapples, feral cats, antidotes, the turret.
3. **Balance pass** over everything.

Rejected: two releases (0.3 city, 0.4 fight). The city half alone puts helpless people indoors next to zombies, so 0.3 would ship lopsided and balance would be tuned twice.

## Design

### 1. Buildings (owner: second levels, lived in, kitchen and bedroom items)

- About **60% of houses get two storeys** (today about a third). Every two-storey house gets an **oak staircase** along one inside wall, with a matching hole in the upper floor.
- **Ground floor: kitchen and living room.**
  - Smoker or furnace, crafting table, barrels as cupboards, a cauldron sink.
  - A table (fence post with a pressure plate or carpet) and stair "chairs".
  - A lantern or torch.
- **Upstairs, or the back half of a one-storey house: bedroom.**
  - A bed, a bookshelf, a flower pot, carpet.
- Furniture must leave a clear 2-wide path from the door to the stairs and to each chest, so mobs can walk through.
- Blocks with block entities (beds, chests, barrels, furnaces) may need to be placed at match start instead of during world generation. The builder decides by testing.

### 2. More chests (owner)

- Every house has a **kitchen chest** (or barrel). Two-storey houses also have a **bedroom chest** upstairs.
- Markets get a food chest; guard towers keep their weapons chest.
- Roughly 80 chests instead of about 30.
- Loot tables:
  - `kitchen`: food, frying pans, pineapples.
  - `bedroom`: armor, potions, feral cats, rare antidotes.
  - The v0.2 `house` table is replaced by these two; `guard_post` is kept.
- Chests roll their loot the first time anyone opens them (player, civilian or zombie rummage), so whoever gets there first takes the good stuff.

### 3. People at home (owner)

- About **60% of starting civilians spawn inside houses**: 1 to 3 per house, some upstairs. The rest spawn in yards and streets as today.
- Doorways stay open (no door blocks), so people and zombies can get in and out.

### 4. Armed civilians (owner: humans find weapons and use them)

- An unarmed civilian with no zombie within 12 blocks sometimes heads to a **chest within 24 blocks that it hasn't searched**.
  - Chest positions come from the layout, so no block scanning is needed.
  - At the chest, it takes the best weapon inside, if there is one.
- Weapon order: rifle with bullets, sword or axe, frying pan, pineapple, bow with arrows.
- **Armed civilians stop fleeing** and attack zombies (mobs and players) within 12 blocks with that weapon:
  - Swords, axes and frying pans in melee.
  - Pineapples thrown.
  - Rifles and bows fired with the guard's ranged logic.
- Armed civilians still flee when below a third of their health.
- Unarmed civilians flee exactly as today.
- Rifles and bows use up their ammo. When it runs out, the civilian keeps a melee weapon if it has one; otherwise it is unarmed again.
- A dead civilian drops its weapon.

### 5. Zombie herds (owner: turned humans walk to other zombies until they see a human)

- This replaces the v0.2 "head to a random person within 64 blocks" search.
- A zombie that has no target **drifts toward the nearest group of zombies within 48 blocks**, then wanders loosely with them (stays within about 8 blocks).
- With no zombies in range, it wanders at random.
- When a zombie **sees** a human (line of sight, within 24 blocks), it attacks.
- Herd alert (Claude's call): when one zombie starts attacking, herd-mates within 16 blocks join in. This keeps herds dangerous now that they no longer seek people out.

### 6. Weird weapons (owner: pineapples, feral cats, more like them)

- **Pineapple:**
  - A thrown fruit bomb that bursts on impact.
  - Damages and knocks back everything within 3 blocks. It does not break blocks or hurt the thrower's own side.
  - Stacks to 4.
  - Found in kitchens and guard towers.
- **Feral Cat:**
  - A scruffy cat in a sack. Throw it, and a feral cat jumps out.
  - It attacks the nearest enemy of whoever threw it for 30 s, then bolts and disappears.
  - Found in bedrooms.
- **Frying Pan** (Claude's call):
  - A melee weapon about as strong as a stone sword, with big knockback and a loud clang.
  - Found in kitchens.
- All new items and the feral cat get original textures, made by `tools/gen_textures.py`.
- Zombie players still can't use items. The weapons are for humans, armed civilians and guards' loot.

### 7. Antidotes (owner: zombies find antidotes in chests to turn back to human)

- **Antidote** is a drinkable item. Only zombie players can drink it. Drinking it turns you back into a **human**:
  - You switch to the human team where you stand, lose the zombie stats and keep your kills.
  - You can be infected again later.
- Zombie players get one exception to "can't use chests" (Claude's call): **right-clicking a chest makes them rummage it**.
  - Any antidotes inside move to their inventory. Nothing else is taken and no chest screen opens.
  - Chat says either "found an antidote" or "nothing useful".
- Zombies can pick up dropped antidotes.
- Antidotes are rare in bedroom chests. The exact odds are set by the balance pass.
- New stat: **Zombies cured**, shown on the stats screen.

### 8. Antidote machine gun (owner: switches on when zombies gain momentum; owner picked "smashable")

- **One turret** stands in the centre of the plaza, replacing the middle planters. It is a stationary entity with a base and a barrel.
- **Momentum trigger:**
  - When at least **8 people are infected within 60 s**, the turret comes online for **45 s**, then cools down for **60 s**. It can trigger again after that.
  - The numbers are config values, set by the balance pass.
  - Going online is announced in chat and on the HUD, and the turret pulses on the minimap.
- **While online:** every 10 ticks it fires an **antidote dart** at the nearest zombie in line of sight within 32 blocks.
  - **A zombie mob hit by a dart turns back into a civilian.** That's one fewer zombie and one more person, and it counts as a cure.
  - **A zombie player hit by a dart** takes damage and slowness but is **not** cured (Claude's call). A player's chosen side is only given up by drinking an antidote themselves.
- **Smashable:**
  - It has about **150 health**. Only zombie damage (players and mobs) hurts it.
  - Zombie mobs within 12 blocks attack it while it's online.
  - Zombie players can attack it at any time.
  - Once destroyed, it's gone for the match, with an announcement.
  - Its health shows above it.
- Humans can't repair it.

### 9. Secret spawns (owner: nobody knows where they will spawn)

- **Players spawn at a random street spot**: on a road, not near a gate or the plaza turret. The spot must be:
  - at least **40 blocks from every other player**
  - at least **16 blocks from enemy mobs** (no spawning into an instant death)
- This applies to picking a side, respawning as a human, and drinking an antidote (Claude's call: cured players are moved to a random spot, so their zombie teammates don't know where they went).
- Zombie respawns still take over a random zombie mob's body. That body is already somewhere unknown.
- **Minimap:** your own team is always shown. Enemy players only appear within 24 blocks, like mobs.
- Chat no longer announces who joined which side. The leaderboard still shows teams. Infection is still announced, but not where it happened.
- Players waiting on the "choose your side" screen are held in place above the plaza and can't fly around to scout.

### 10. Balance (owner: equally challenging on either side)

- New tool **`tools/balance.sh N`** runs N fresh AI-only matches on the dedicated server:
  - no players
  - full 20-minute timer
  - `/tick sprint` for speed
- It records each result, the final counts, infections, cures and the turret's activity.
- **Target:** zombies win **40–60%** of AI-only matches, over at least 20 matches.
- Knobs, in order of preference:
  1. starting zombies
  2. turret trigger and duration
  3. how often civilians go looking for weapons
  4. antidote odds
  5. guard damage
- Tuned values become the config defaults.
- AI-only balance is a stand-in. Players are strong single units on both sides, so it should carry over, but real LAN play is the real test. The release notes will say so.

## Win rules

Unchanged from v0.2. Cures move people back into the human count.

## Stats screen and HUD

- Stats screen adds **Zombies cured** and the turret's fate: "destroyed at 12:40" or "still standing".
- HUD adds a turret line: offline, ONLINE (with seconds left), cooling down, or destroyed.

## Config (new)

`turretInfectionsTrigger` 8, `turretWindowSeconds` 60, `turretOnlineSeconds` 45, `turretCooldownSeconds` 60, `turretHealth` 150, `civilianArmChance`, `spawnMinPlayerDistance` 40. All are tuned by the balance pass.

## Testing

- **Unit tests (pure logic):**
  - the momentum tracker: the infection window, online, cooldown and re-trigger
  - the spawn-spot picker: distance rules, and a fallback when no spot qualifies
  - cure bookkeeping in `MatchStats`
- **Selftest (dedicated server):**
  - Two-storey houses have stairs.
  - Every house has a chest.
  - Civilians are indoors at the start.
  - An unarmed civilian next to a chest arms itself.
  - An armed civilian damages a zombie.
  - A pineapple hurts a zombie but not a nearby human.
  - A feral cat attacks a zombie.
  - 8 infections bring the turret online.
  - A dart turns a zombie mob into a civilian.
  - Zombie damage can destroy the turret.
  - Rummaging gives a zombie player an antidote.
  - Drinking it switches the team.
  - Random spawns respect the distance rules.
- **Real client:** screenshots of a furnished house (both floors), the turret online, the new items, and the minimap hiding a far enemy.
- **Balance:** the `tools/balance.sh` report is committed with the release.

## Left to the builder

- Exact furniture layouts.
- The turret model.
- The cat's look.
- Loot weights before tuning.
- How a civilian "opens" a chest (lid animation and sound).
- Whether furniture is placed during world generation or at match start.
