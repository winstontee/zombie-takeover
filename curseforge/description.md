# Zombie Takeover

**You are the zombie.** Start as a lone infected in a city full of people. Every person you bring down rises again on your side. Grow a horde, cut the city's supply lines, and outnumber the living before time runs out.

## How to play

1. **Create World → World Type → Zombie City.**
2. You spawn in the central plaza with the clock running (20 minutes by default).
3. **Win:** have more zombies than people when time runs out, or infect everyone for an early win.
4. **Lose:** the clock runs out with the living ahead, or you die with no zombies left to come back as.

## Your horde

- Anyone killed by you or your zombies **rises as an infected** that follows you.
- Infecting heals you. You're tougher and hit harder than a normal player.
- If you die, you **respawn in the body of one of your zombies**.

| Key | Order |
|---|---|
| **G** | Rally: zombies within 48 blocks follow you |
| **H** | Hold: nearby zombies stand their ground |
| **R** | Charge: nearby zombies rush where you're looking |

Keys can be changed in Controls → Zombie Takeover.

## The city fights back

- **Civilians** run from zombies.
- **Guards** carry rifles and shoot your horde on sight.
- **Ammo depots** (fenced compounds with green crates) keep the guards supplied. Smash the crates to take a depot. Each one that falls makes the guards' guns jam more often. Take them all and guards are down to their fists.
- **Food markets** (stalls with wooden crates) keep refugees arriving at the city gates every minute. Each market that falls shrinks the waves. Take them all and no one else comes.

You can't dig or build in the city; you can only smash supply crates. The HUD shows the clock, zombies vs. people, and how many depots and markets are still standing.

## Configuration

`config/zombietakeover-common.toml` controls:
- Match length
- Starting civilians and guards
- Number of markets and depots
- Wave timing and size
- Guard damage
- Zombie player health and strength
- Healing per infection

Market and depot counts apply to newly created worlds.

## Requirements

- Minecraft **1.21.1**
- **NeoForge** 21.1.x
- Needed on both client and server

## Notes

- Built for single player. It runs on a dedicated server, but match balance assumes one zombie player.
- When a match ends, the world freezes on the result screen. Make a new Zombie City world to play again; every city is generated fresh from the seed.
- Server operators can run `/zombietakeover status` to see the match state.
