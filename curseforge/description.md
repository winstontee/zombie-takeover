# Zombie Takeover

**A city of the living. An outbreak at the gates. Which side are you on?** Join a generated, walled city as a **zombie** spreading the infection, or as a **human** holding the line with the city guards. Play alone or with friends on the same Wi-Fi.

## How to play

1. **Create World → World Type → Zombie City.**
2. Pick a side: **Zombie** or **Human**. Your choice is final for the match.
3. The clock starts (15 minutes by default).
4. **Zombies win** if they outnumber the living when time runs out, or if every human is gone.
5. **Humans win** if the living are still ahead at the end, or if every zombie is destroyed.

## The city

- A new plan every match: winding streets with sidewalks, cul-de-sacs, back alleys and grassy yards, a road round the inside of the wall, and four boulevards from the gates to the central plaza. Every building faces its street.
- Houses are lived in: furnished kitchens and bedrooms, some with a second storey, and residents at home when the match starts.
- Chests and barrels all over town hold food, weapons and stranger things.
- **Weird weapons** turn up in houses:
  - **Pineapple**: throw it and it bursts where it lands, hurting the other side.
  - **Sack of Feral Cat**: open it and a very angry cat goes for the nearest enemy for 30 seconds.
  - **Frying Pan**: hits like a stone sword, with a lot more knockback and a loud clang.
  - **Junk**: baseballs, rocks, overripe tomatoes and coconuts to throw, and a broom that sweeps zombies back. Weak, but better than nothing.
- **Futuristic guns** turn up, rarely, in guard-tower weapon chests:
  - **Laser Gun**: right-click for an instant beam with heavy damage.
  - **Pulse SMG**: hold right-click for automatic fire.
  - **Plasma Shotgun**: a close-range fan of plasma.
  - **Railgun**: hold to charge, then fire a slug through every zombie in a line.
  - **Flamethrower**: hold to set zombies a few blocks ahead on fire.
  - **Freeze Ray**: freezes a zombie for 5 seconds, so it can't move or bite.
  - All use **Energy Cells**. Beams pass through people and stop at walls.
- Every house has a **ladder up to its flat roof**.
- About half the civilians are fighters: when no zombie is near they search chests for weapons and armour, keep upgrading until they have a full set, and fight back. The rest never arm themselves and only run.
- Hurt civilians slowly recover when no zombie is around.
- **Nobody knows where anyone spawns.** Every player starts at a random spot, at least 40 blocks from the others when there's room. The minimap only shows enemy players within 24 blocks of you.

## The antidote gun

A machine gun stands in the middle of the plaza. When the zombies gain momentum (5 people infected within a minute), it switches **ONLINE for 120 seconds** and fires antidote darts at every zombie it can see within 64 blocks:
- A dart turns a zombie mob back into a civilian.
- A zombie player hit by a dart is cured back to human, just like drinking an antidote.

After that it cools down for 45 seconds before it can switch on again. **Zombies can smash it** (150 health). Once destroyed, it's gone for the rest of the match. The HUD shows its state and the minimap marks it in cyan.

## Playing as a Zombie

- You spawn somewhere in the city, and nobody knows where. You're tougher and hit harder than a normal player, and you never get hungry.
- Anyone you kill **rises as a zombie**. Zombies roam the streets and hunt down people on their own.
- Infecting heals you. If you die, you come back **in the body of one of the zombies**.
- Zombies drift toward each other to form packs. When one spots a human, it alerts the idle zombies around it.
- **Smash supply crates** to cripple the city. Each crate takes 6 hits. About a quarter of the zombie mobs, the *wreckers*, go after crates on their own:
  - **Ammo depots** (fenced compounds, green crates): each one that falls makes guard rifles jam more. Take them all and guards are down to their fists.
  - **Food markets** (stalls, wooden crates): each one that falls shrinks the refugee waves arriving every minute.
- Zombies can't use chests normally, but you can **rummage** through one: right-click it, and any **Antidote** inside goes to your inventory. Antidotes are only in upstairs bedroom chests: every city hides at least 5, so a zombie who goes looking can find one.
- **Drink an Antidote to turn back into a human.** You switch sides on the spot and respawn somewhere in the city. Antidotes are the only items zombies can pick up.
- Guards hold their fire for your first 30 seconds.

## Playing as a Human

- You spawn somewhere in the city with a stone sword and some bread, and nobody knows where.
- **Loot chests and barrels**: houses have kitchen and bedroom loot (food, weapons, armor, potions, pineapples, cats, frying pans), and every guard tower has a weapons chest (iron gear, bows, crossbows, **Guard Rifles** and **Bullets**).
- **Guard Rifle**: right-click to fire. Uses one Bullet per shot.
- Guards and civilians are on your side; your bullets pass through them.
- **If a zombie kills you, you turn.** You respawn as a zombie and switch sides.

## Map, leaderboard and stats

- A **minimap** in the top-right shows the whole city: markets and depots (crossed out once fallen), every player in their team colour, and mobs near you.
- The HUD shows your side, the clock, zombies vs. people, depots and markets standing, and the top 3 killers.
- Press **K** for the full **kill leaderboard**. Zombies score by infecting; humans score by destroying zombies.
- When the match ends, everyone gets a **stats screen**: winner, time played, final count, people infected, zombies destroyed, zombies cured, sites fallen, when the antidote gun was destroyed (if it was) and the leaderboard.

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
- Zombie speed
- The antidote gun: trigger, how long it stays online, cooldown, health and range
- How often civilians search chests for weapons, and how many of them are willing to fight
- How far apart players spawn

Market and depot counts apply to newly created worlds.

When an update changes the game's balance, the balance settings in this file (starting zombies, zombie speed, civilians arming, the antidote gun, guard damage) are reset to the new defaults once. Your other settings are kept.

## Balance

Matches last 15 minutes and start with 30 zombies. About half the civilians are willing to fight, and a quarter of the zombies go after supply crates. In AI-only test matches (no players) zombies won about 6 in 10.

AI-only matches are only a stand-in for real play. If one side wins too often for your group, the settings with the most effect are `turretOnlineSeconds` and `turretCooldownSeconds` (how long the antidote gun fires and rests), `startingZombies` and `civilianFighterPercent`.

## Requirements

- Minecraft **1.21.1**
- **NeoForge** 21.1.x
- Needed on both client and server

## Notes

- When a match ends, the world freezes behind the stats screen. Make a new Zombie City world to play again; every city is generated fresh from the seed.
- Server operators can run `/zombietakeover status` to see the match state.
