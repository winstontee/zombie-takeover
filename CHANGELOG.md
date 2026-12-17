# Changelog

## 0.5.1 — New match in the same world
- **Play again in the city you built.** When a match ends, the stats screen has a **New match (same world)** button, and `/zombietakeover newmatch` does the same. Anyone can use it once the match is over; operators can also use it mid-match.
- **What stays:** every block you placed or broke, in Creative or Survival, plus item frames, paintings, armour stands, minecarts and boats. Creative players keep their inventory.
- **What resets:** all zombies, people, cats, dropped items and projectiles are removed; the ammo and food crates come back; the house chests and barrels are emptied and filled with fresh loot when the match starts; Level 2's bunker, sewers and warehouse are filled back in; scores, sides, the timer and the level go back to the start. Survival players lose their inventory and are healed.
- Everyone goes back to the pick-a-side screen, and the first pick starts the new match with a fresh population.
- Old and new jars don't mix in multiplayer: the server and every player need 0.5.1.

## 0.5.0 — Pick your side, frenzy, walls and Creative
- **Pick your side for Level 2.** When the first game ends, every player gets the pick-a-side screen for 20 seconds (the "city has fallen" screen is now 20 seconds, was 10): join the comeback or defend. Anyone who doesn't pick joins the side that lost, as before. Nobody can be hurt while picking. Each player gets the briefing for the side they start on.
- **The last 15 zombies frenzy.** Once only 15 zombies are left (counting zombie players), every zombie mob is 25 % faster and hunts the nearest human on the streets from anywhere in the city. Everyone is told when it starts. Works in both games.
- **Nobody stays outside the walls.** Anyone outside the city (players on a side, people, zombies, cats) is put back on the nearest street inside within a second. The server log notes who got out and where.
- **Creative mode.** A **Creative (build)** button on the pick-a-side screen: fly and build on no side, nobody attacks you and you don't count. Before anyone picks a side the city is empty, so you can build first and play in your edited city. `/zombietakeover side` joins the match (your Creative inventory is emptied), `/zombietakeover creative` leaves your side to build. Edits stay in that world only.
- Old and new jars don't mix in multiplayer: the server and every player need 0.5.0.

## 0.4.9 — A flamethrower that kills
- **The flamethrower sets zombies on fire and they burn to death in 3 seconds**, even if you only catch them for a moment. Spraying them non-stop kills them just as fast, and jumping into water puts the fire out. A zombie player (40 health) loses about half their health per lighting.
- Civilians with flamethrowers use the same fire.

## 0.4.8 — Guns face the right way
- **Fixed:** guards, civilians, other players and your own character in third person (F5) held every gun backwards, with the stock forward and the barrel behind the head. The barrel now points where they look. First person was already right.
- Only the look changed: a 0.4.7 server and 0.4.8 players (or the other way round) still play together.

## 0.4.7 — Reload and aim down the sights
- **New controls with a gun in hand:** **left-click fires** (hold it for the SMG, minigun, flamethrower and auto shotgun; hold to charge the railgun and let go to fire), **hold right-click to aim**, **R reloads**. Left-click with a gun never breaks blocks or punches. Right-clicking a chest, door or button with a gun in hand still opens it.
- **Magazines.** Every gun holds a set number of shots: Guard Rifle 10, Laser 12, Pulse SMG 30, Plasma Shotgun 6, Railgun 4, Flamethrower 50 sprays, Freeze Ray 8, Minigun 100, Rocket Launcher 1, Tesla Gun 5, Auto Shotgun 12. Each shot costs the same ammo as before, but it comes out of the magazine; R refills it from your Bullets or Energy Cells over 2 to 4 seconds. Clicking an empty gun clicks dry and starts reloading by itself. Switching item cancels the reload. Guns found in chests start full.
- **Aim down the sights.** The view zooms in (the rifle and railgun, which have scopes, zoom further and turn more slowly), the gun comes to the middle of the screen, the crosshair goes away, shots spread less, the kick is smaller and you walk 30 % slower.
- **Reloading shows:** the gun dips down while you reload, with a reload sound.
- **The ammo display** by the hotbar now reads `7 / 10  Bullets 64`: shots in the gun, its magazine size, then your spare ammo. It turns yellow in the last quarter, red when empty, and shows "Reloading…".
- **Guards and civilians reload too:** after a magazine's worth of shots they stop firing for the gun's reload time.
- Old and new jars don't mix in multiplayer: the server and every player need 0.4.7.

## 0.4.6 — Guns that look and feel like guns
- **3D guns.** Every gun is now a solid 3D model (stock, grip, magazine, scope, glowing energy parts) in your hands, in other people's hands and on the ground. The hotbar keeps the flat icons.
- **Held two-handed and aimed.** You, other players, guards and civilians hold guns up at the shoulder with both hands, pointing forward, instead of like a sword. Firing no longer swings the gun.
- **Recoil.** In first person your gun kicks back and up a little with each shot, then settles.
- **Muzzle flash.** Every shot flashes at the barrel in the gun's own colour, with a spark of flame for bullet guns and the flamethrower, and a wisp of smoke.
- **New sounds.** Each gun has its own firing sound, made for this mod: a sharp rifle crack, a rattling minigun, a heavy shotgun boom, laser and pulse zaps, a railgun crack and ring, a crackling tesla gun and more. Guards and civilians use the same sounds.
- Reloading and aiming down the sights are not in this update: guns still fire and use ammo as before.

## 0.4.5 — Map key
- **A colour key under the map.** In the first game it shows ammo depots, food markets, guard towers, houses, the antidote gun, you, zombies, people and guards. In Level 2 it shows your target, the way down or up, you, zombies, people and guards.
- The Level 2 "way down/up" dot on the map is now cyan, so it can't be mistaken for a person.

## 0.4.4 — Ammo count by your gun
- **Ammo count next to the hotbar** while you hold a weapon: "Bullets 24" for the Guard Rifle, "Cells 40" for every energy gun, "Arrows 12" for bows and crossbows. It counts everything in your inventory, turns yellow at 8 or fewer and red at 0.

## 0.4.3 — Level 2 shows you where to go
- **Zombies are pointed at the nearest survivor:** "Nearest survivor: 80 blocks north-west, underground", updated every second.
- **Survivors are pointed at the warehouse**, as before.
- **The way down (or up):** when your target is on the other level, a second line shows the nearest manhole, hatch or stairs: "Way down: 25 blocks east".
- **On the map:** a blinking magenta dot marks your target and a white dot the nearest way down.

## 0.4.2 — The comeback, and guns all over the city
- **Level 2 follows every first game, and you come back on the side that lost.** If the humans win, every player comes back as a zombie (their inventory is left behind) and has to infect every survivor. If the zombies win, every player comes back as a survivor and has to wipe out every zombie. Either way the comeback side has 15 minutes; if time runs out, the first game's winners win again.
- Level 2 always has a fight: the bunker is topped up to 20 people and the city to 40 zombies, even after a wipe-out.
- A zombie player who dies in Level 2 is out only when the survivors are making the comeback. Zombies on the attack keep coming back.
- **More guns and ammo, and not just in guard towers.** About half the house bedrooms hold a gun (Guard Rifle, Pulse SMG, Laser Gun, Plasma Shotgun, Flamethrower, Freeze Ray or crossbow), and every bedroom has Bullets or Energy Cells. Markets sometimes have a gun and always have ammo, and about half the kitchen barrels have ammo. Guard-tower chests now give two weapons and two or three lots of ammo.
- Computer-controlled civilians find those guns too: in 8 AI-only test games zombies won 5 (was 7 of 8).

## 0.4.1 — A fairer first game, and a way to the warehouse
- **The first game starts more even.** 90 civilians and 14 guards against 50 zombies (was 120 and 20 against 30), and refugee waves bring 2 people a minute instead of 4. Before, humans usually ended about 100 to 40 ahead, so Level 2 rarely started. In 8 AI-only test games zombies won 7, every one on time with people left, so each went on to Level 2. A human player with guns pulls that back toward the humans.
- **Your HUD points to the warehouse in Level 2:** "Warehouse: 140 blocks north-east", updated as you move.
- Starting civilians, starting guards and wave size now count as balance settings, so an older config file gets the new numbers once.

## 0.4.0 — Level 2: take the city back
- **Level 2.** If the zombies win because time runs out while people are still alive, the game goes on. "The city has fallen", and the survivors retreat underground.
  - Every human player and up to 20 people go to a **secret bunker** under a house, reached by a trapdoor in its floor.
  - **Sewers** run under every street, with manholes at every other crossing.
  - Across the city is a **warehouse** stocked with weapons, Energy Cells, iron and diamond armour, shields, healing potions and food, with stairs up to the street.
  - About **40 zombies** are left, spread across the city. They're **starving**: 30% faster and can smell people from farther away, but they slowly weaken (down to 3 hearts) unless they infect someone.
  - Survivors **follow the nearest human player**, and come along when you climb in or out. Survivors who reach the warehouse arm up. With no human players they come out armed after 2 minutes.
  - Zombie players stay zombies and run faster. A zombie player who dies in Level 2 is out and watches.
  - No refugee waves and no antidote gun in Level 2. Antidotes still work.
  - **Humans win by wiping out every zombie within 15 minutes.** Zombies win if any zombie is left when time runs out, or if every human falls.
  - Settings: `level2Enabled`, `level2Survivors` (20), `level2Zombies` (40), `level2Minutes` (15).
- **Four new guns**, found in the warehouse. All use Energy Cells:
  - **Minigun**: hold right-click. It spins up for a second, then fires a bullet every other tick, one cell per four shots. You're slowed while firing.
  - **Rocket Launcher**: the rocket flies past people and bursts on a zombie or a wall: 16 damage at the centre, out to 4 blocks. Zombies only, and no damage to buildings. 3 cells.
  - **Tesla Gun**: 10 damage, jumping to the nearest zombie within 6 blocks, five zombies in all. 2 cells.
  - **Auto Shotgun**: hold right-click for a plasma shotgun blast every 6 ticks, one cell each.
  - Fighting civilians use them too.

## 0.3.7 — buildings face every way, deeper ground
- **Buildings face different directions.** Houses, markets, depots and guard posts are turned to face any of the four roads around their plot, instead of all facing north. The city keeps its grid.
- **The ground is deeper:** the street level is 20 blocks higher, leaving room underground for Level 2. Make a new Zombie City world; old worlds keep the old city.
- The winding-street city tried in the 0.4.0 test build was dropped.

## 0.3.6 — zombies wreck supplies, harder-hitting guns
- **Zombies smash markets and depots.** About a quarter of the zombie mobs are *wreckers*: they head for the nearest food or ammo crate and smash it. They only turn to fight a person who comes within 4 blocks. Set the share with `zombieWreckerPercent` (25).
- **Crates break in 6 hits** (was about 15 swings). Each punch from a zombie player counts, and holding the button breaks one about as fast. Set it with `crateHits`.
- **Guns hit harder**, about 1.5 times as hard: laser 12, pulse SMG 3, player rifle 9, guard rifle 3, plasma shotgun 4 per pellet, railgun 21, flamethrower 2 plus the burning, freeze ray 2.
- **The antidote gun cures zombie players** too: a dart turns you back into a human, just like drinking an antidote.
- **Matches last 15 minutes** (were 20), with **30 starting zombies** (were 20) to make up for the shorter time.
- Balance settings and the match length reset to the new defaults once more (balance version 3). Other settings are kept.

## 0.3.5 — more guns, and junk to throw
- **Plasma Shotgun**: right-click for a close-range fan of six plasma pellets that can catch a few zombies at once. 2 Energy Cells a shot.
- **Railgun**: hold right-click for a second to charge, then let go. The slug goes through *every* zombie in a line (64 blocks, heavy damage). 4 Energy Cells a shot.
- **Flamethrower**: hold right-click to spray fire about 6 blocks ahead. Zombies in the cone catch fire. It burns through Energy Cells fast. The flames never set blocks alight, so it won't burn the city down.
- **Freeze Ray**: barely hurts, but the zombie it hits is frozen solid for 5 seconds: it can't move or bite.
- All four are rare finds in guard-tower weapon chests, and guard towers have more Energy Cells.
- **Junk weapons** are common in houses. They're weak, but better than bare hands:
  - **Baseball** and **Rock**: throw them. They drop where they hit, so you can pick them up and throw them again.
  - **Overripe Tomato** and **Coconut**: throw them and they splat. The coconut is heavier and hurts more.
  - **Broom**: hardly does any damage, but sweeps a zombie well back.
- Fighting civilians use all of the new weapons. Unarmed fighters will settle for junk.

## 0.3.4 — futuristic guns, roof ladders, more cats
- **Laser Gun**: right-click fires an instant red beam (48 blocks, heavy damage, about one shot a second).
- **Pulse SMG**: fully automatic, so hold right-click to spray blue pulses (light damage, about 6 shots a second).
- Both use **Energy Cells**, one per shot. Beams pass through people and stop at walls. All three are rare finds in guard-tower weapon chests.
- Fighting civilians pick up and use the new guns too.
- **Every house has a ladder** up its street-facing wall to the flat roof (new worlds).
- **Feral cats are much more common**: kitchens and kitchen barrels now have them, and bedrooms have them twice as often.
- New settings: `laserDamage` (8) and `pulseDamage` (2).

## 0.3.3 — more antidotes
- **Every city hides at least 5 antidotes** in random upstairs bedroom chests (before, a whole city had only 1–2 on average). Set the number with `antidotesPerCity`.

## 0.3.2 — civilians gear up and fight back
- **Fighting civilians gather gear**: they keep searching chests until they have a weapon and all four armour pieces, wear any armour better than what they have on, swap to a better weapon (stone sword < iron sword < iron axe < bow < rifle) and top up their ammo. A melee weapon is kept as a backup for a gun or bow.
- **More gear in houses**: bedrooms always have 1–2 pieces of armour (mostly leather, some chainmail, rarely iron), and kitchens always have a weapon or tool.
- Fighters search chests up to 32 blocks away (was 24).
- **Civilians recover**: a hurt civilian with no zombie within 12 blocks heals 1 health every 10 seconds.
- Infected civilians drop their armour.
- New settings: `fighterHealth` (default 16, same as other civilians) and `civilianRecoverSeconds` (default 10).

## 0.3.1 — more zombies, fewer fighters
- **Twice the starting zombies**: 20 instead of 10.
- **Only about half the civilians fight.** The rest never pick up a weapon and only run. The share is the new `civilianFighterPercent` setting (default 50).
- **The antidote gun fires for less time**: 120 seconds online (was 150), then 45 seconds of cooldown (was 30).
- **Balance settings now update with the mod.** Before, a config file from an older version kept its old values (0.2 wrote `startingZombies = 5`), so updates didn't change your game's balance. Now an older file gets its balance settings (starting zombies, zombie speed, civilians arming, the antidote gun, guard damage) reset to the new defaults once. Other settings are kept.

## 0.3.0 — lived-in city, weird weapons and the antidote gun
- **Lived-in houses**: some houses have a second storey with stairs. Kitchens (tables, chairs, smoker, barrel) and bedrooms (beds, bookshelves, chests) are furnished, and residents are home when the match starts.
- **More than 100 lootable containers** across the city, with kitchen and bedroom loot.
- **Weird weapons**: the **Pineapple** (throw it; it bursts where it lands, hurting the other side), the **Sack of Feral Cat** (open it and an angry cat attacks the nearest enemy for 30 seconds) and the **Frying Pan** (stone-sword damage, big knockback, loud clang).
- **Civilians fight back**: unarmed civilians search chests for weapons when no zombie is near, then use them.
- **Zombies hunt as a pack**: zombies drift toward other zombies, and a zombie that spots a human alerts the idle zombies around it.
- **Antidotes**: rare finds in bedroom chests. A zombie player can open chests to rummage for them (only antidotes, nothing else), and drinking one turns them back into a human.
- **The antidote gun**: a machine gun in the middle of the plaza. When zombies infect people quickly (5 in a minute), it switches on for 150 seconds and fires antidote darts. A dart turns a zombie mob back into a civilian; a zombie player only gets hurt and slowed. Zombies can smash it; once destroyed it's gone for the match. The HUD shows its state and the minimap marks it.
- **Secret spawns**: players spawn at random spots, at least 40 blocks from each other where there's room. The minimap shows enemy players only within 24 blocks.
- **Balance**: tuned over 210 AI-only matches. The shipped defaults are 10 starting zombies and slower zombies (new `zombieSpeed` setting). The report is in `docs/balance/2026-12-05-v0.3.md`.
- Stats screen: zombies cured, and when the antidote gun was destroyed.
- New config settings: `zombieSpeed`, `turretRange`, the antidote gun's trigger, timings and health, `civilianLootChance` and `spawnMinPlayerDistance`.

## 0.2.0 — teams, loot and multiplayer
- **Pick a side** when you join: Zombie or Human. Your choice is final for the match.
- **Human players**: start at a guard tower with a stone sword and bread, fight alongside the guards, and loot chests. A human killed by a zombie turns into a zombie.
- **Loot chests** in about half the houses (food, basic weapons, armor, potions) and in every guard tower (iron gear, bows, crossbows, Guard Rifles, Bullets).
- The **Guard Rifle** can now be fired by players (right-click, uses Bullets).
- **Zombies hunt on their own**: infected people roam the streets and seek out humans instead of following a player. 5 zombies start in the city. The G/H/R horde orders are gone.
- **Multiplayer over LAN** (Open to LAN). HUD, map and rules are per player.
- **Minimap** of the whole city: markets, depots (crossed out once fallen), players in team colours, nearby mobs.
- **Kill leaderboard**: top 3 on the HUD, full board on **K** (L is vanilla Advancements).
- **End-of-match stats screen**: winner, time, final count, infections, zombies destroyed, sites fallen, leaderboard.
- Win rules now work for both sides: Zombies win by outnumbering the living at the end or wiping them out; Humans win otherwise, or by destroying every zombie.

## 0.1.0 — first release
- "Zombie City" world type: a generated, walled 214×214 city with houses, guard posts, food markets, ammo depots and a central plaza.
- Play as the zombie: infection turns people into followers. Rally / Hold / Charge horde orders on G / H / R.
- Civilians who flee, and armed guards whose fire rate depends on the ammo depots still standing.
- Food markets drive refugee waves at the gates. Smash crates to take sites down.
- Timer, HUD, win/loss titles. The match state is saved with the world.
- Common config for timer, population, supplies, waves and combat numbers.
