# Zombie Takeover v0.2: Teams, Loot, Minimap, Leaderboard

Builds on `2026-12-05-zombie-takeover-design.md`. Owner's requests are marked (owner); everything else is Claude's call.

## Changes

1. **Pick a side on join** (owner). Joining a Zombie City shows a "Zombie or Human?" screen. Until a player picks, they float above the plaza as a spectator. The match clock starts when the first player picks.
   - **Zombie players** spawn in the plaza, keep the zombie stats and skin, and smash supply crates. They can't open chests or pick up items.
   - **Human players** spawn at a guard post with a starter kit (stone sword, 3 bread). Guards and civilians are on their side: bullets pass through them, and civilians don't flee from them. They can't break supply crates.
2. **Infection spreads to players** (owner). A human player killed by a zombie (player or mob) switches to the zombie team and respawns as a zombie. A human who dies any other way respawns as a human at the plaza.
3. **Zombies hunt on their own** (owner). Infected mobs no longer follow anyone. They roam the streets, chase any human (mob or player) within 24 blocks, and every few seconds head toward a random person within 64 blocks. The G/H/R horde keys are removed. 5 roaming zombies start in the city, so a match with only human players still has an outbreak (config `startingZombies`).
4. **Loot chests** (owner). About half the houses get a chest with food, basic weapons, armor pieces and useful items. Every guard post tower has a weapons chest: iron gear, bows, crossbows, and the **Guard Rifle**, which human players can now fire using Bullets from chests. Filled from loot tables when the match starts.
5. **Multiplayer over LAN** (owner). Uses vanilla Open to LAN. All rules are per player; the HUD and map are per player.
6. **Minimap** (owner). Top-right, the whole city drawn from the layout:
   - Roads, houses, guard posts and the plaza.
   - Markets (orange) and depots (green), dimmed with an X once fallen.
   - You as an arrow.
   - Other players as dots in team colours.
   - Nearby mobs (within 40 blocks) as small dots.
7. **Kill leaderboard** (owner). Per player: team, kills, deaths.
   - Zombie kills are people infected.
   - Human kills are zombies killed (mobs or players).
   - Top 3 are shown under the HUD. **K** opens the full board (L is taken by vanilla Advancements).
8. **End-of-game stats screen** (owner). When the match ends, every player gets a screen with:
   - The winner and the time played
   - Final zombies vs. people
   - People infected and zombies destroyed
   - Depots and markets fallen
   - The full leaderboard
   The world still freezes behind it.

## Win rules (updated)
- Timer end: more zombies than humans means **Zombies win**, otherwise **Humans win**. Players count on their team's side.
- All humans gone means Zombies win early.
- All zombies gone (no zombie mobs and no zombie players) means Humans win early.
- A zombie player who dies with no zombie mobs left and no other zombie player alive ends the match: **Humans win**. This keeps the v0.1 rule.
- Win and loss checks wait 5 s after start or load (unchanged).

## Not doing
- Internet multiplayer setup (LAN only, per owner).
- A free-scrolling, rotating minimap or terrain rendering. The map is a schematic of the city.
