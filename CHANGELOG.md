# Changelog

## 0.4.0 — winding streets (city build 1 of 3)
- **A new city plan every match.** Streets wind and jog, branch at T-junctions and end in **cul-de-sacs** with turning circles. A road runs round the inside of the wall, and four boulevards wander in from the gates to the plaza.
- **Sidewalks** line every street (smooth stone), **alleys** run behind some rows of buildings (polished andesite), and leftover land is **grassy yards** with the odd bush. The minimap shows yards in green.
- **Buildings face their street**, in any direction: houses, markets, depots and guard posts are turned to front the nearest sidewalk.
- **Fewer, more spread-out buildings:** about 45 lots instead of 64, so around 30 houses instead of about 47. Civilian numbers are unchanged; they just share fewer homes.
- **The ground is deeper:** the street level is 20 blocks higher, leaving room underground for Level 2's sewers and bunker. Make a new Zombie City world; old worlds keep the old city.
- Balance check on the new city (10 AI-only matches, defaults): zombies won 3 of 10, down from 6 of 10 on the grid. If the humans have it too easy for you, raise `startingZombies`.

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
