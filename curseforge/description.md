# Zombie Takeover

**A city of the living. An outbreak at the gates. Which side are you on?** Join a generated, walled city as a **zombie** spreading the infection, or as a **human** holding the line with the city guards. Play alone or with friends on the same Wi-Fi.

## How to play

1. **Create World → World Type → Zombie City.**
2. Pick a side: **Zombie** or **Human**. Your choice is final for the match.
3. The clock starts (20 minutes by default).
4. **Zombies win** if they outnumber the living when time runs out, or if every human is gone.
5. **Humans win** if the living are still ahead at the end, or if every zombie is destroyed.

## Playing as a Zombie

- You spawn in the central plaza. You're tougher and hit harder than a normal player, and you never get hungry.
- Anyone you kill **rises as a zombie**. Zombies roam the streets and hunt down people on their own.
- Infecting heals you. If you die, you come back **in the body of one of the zombies**.
- **Smash supply crates** to cripple the city:
  - **Ammo depots** (fenced compounds, green crates): each one that falls makes guard rifles jam more. Take them all and guards are down to their fists.
  - **Food markets** (stalls, wooden crates): each one that falls shrinks the refugee waves arriving every minute.
- Zombies can't open chests or pick up items.
- Guards hold their fire for your first 30 seconds.

## Playing as a Human

- You spawn at a guard tower with a stone sword and some bread.
- **Loot chests**: about half the houses have one (food, basic weapons, armor, potions), and every guard tower has a weapons chest (iron gear, bows, crossbows, **Guard Rifles** and **Bullets**).
- **Guard Rifle**: right-click to fire. Uses one Bullet per shot.
- Guards and civilians are on your side; your bullets pass through them.
- **If a zombie kills you, you turn.** You respawn as a zombie and switch sides.

## Map, leaderboard and stats

- A **minimap** in the top-right shows the whole city: markets and depots (crossed out once fallen), every player in their team colour, and mobs near you.
- The HUD shows your side, the clock, zombies vs. people, depots and markets standing, and the top 3 killers.
- Press **K** for the full **kill leaderboard**. Zombies score by infecting; humans score by destroying zombies.
- When the match ends, everyone gets a **stats screen**: winner, time played, final count, people infected, zombies destroyed, sites fallen and the leaderboard.

| Key | Action |
|---|---|
| **K** | Kill leaderboard |
| **J** | Pick a side (if you closed the screen) |

Keys can be changed in Controls → Zombie Takeover.

## Multiplayer (same Wi-Fi)

1. Everyone installs the mod (same version).
2. The host creates a Zombie City world, presses **Esc → Open to LAN**, and starts it.
3. Friends go to **Multiplayer**; the game appears under "Scanning for games on your local network". Join and pick a side.

The match clock starts when the first player picks a side.

## Configuration

`config/zombietakeover-common.toml` controls:
- Match length
- Starting civilians, guards and zombies
- Number of markets and depots
- Wave timing and size
- Guard damage and player rifle damage
- Zombie player health and strength
- Healing per infection

Market and depot counts apply to newly created worlds.

## Requirements

- Minecraft **1.21.1**
- **NeoForge** 21.1.x
- Needed on both client and server

## Notes

- When a match ends, the world freezes behind the stats screen. Make a new Zombie City world to play again; every city is generated fresh from the seed.
- Server operators can run `/zombietakeover status` to see the match state.
