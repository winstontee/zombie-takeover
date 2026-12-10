# Level 2: Retake the City — design

Status: draft, waiting for approval.

## Why

When the zombies win, the match just stops. The player wants a second act: the surviving humans regroup in a secret
bunker, crawl through the sewers to a weapons warehouse, gear up with absurd guns and armour, and go back up to
take the city from zombies that are now starving and frantic.

## Goals

- **Level 2 starts after a zombie win on time.** If Level 1 ends with the timer out, zombies ahead and at least one
  human alive (player or computer-controlled), Level 2 begins. A wipe-out (no humans left) and a human win end the
  match as now.
- **Bunker with a secret entrance.** Every surviving human starts in an underground bunker. Its way up to the
  street is a hidden hatch inside an ordinary house.
- **Sewers.** Tunnels run under the city's roads, with manhole ladders up to the street at crossings.
- **Weapons warehouse.** A big underground hall at the far side of the city from the bunker, stocked with the
  four new weapons, piles of Energy Cells, armour and healing.
- **Retake the city.** Back on the surface, kill or cure every zombie within 15 minutes.
- **Hungry zombies.** Faster, see further, and slowly starve unless they infect someone.

## Non-goals

- Changing Level 1.
- A Level 3, or a loop back to Level 1.
- Breakable city blocks (the rocket launcher does not dig holes).

## Anti-goals

- Level 2 that can't be won: too many zombies, or survivors who can't find the way.
- Level 2 that can't be lost: humans hiding in the bunker until the zombies starve.
- Server lag at the change-over.

## Decided by the player

| Question | Answer |
|---|---|
| How the humans win | Wipe them out: kill or cure every zombie before time runs out. |
| Computer-controlled survivors | Follow the nearest human player. A player who rushes ahead can lose them. |
| Hungry zombies | Faster and starving. |
| Zombie count | Capped at about 40 carried over from Level 1. |
| Zombie players | Stay zombies and defend the city. |
| Time limit | 15 minutes; if time runs out the zombies win. |
| Warehouse weapons | All four: minigun, rocket launcher, tesla gun, auto shotgun. |

## Approaches considered (for building the underground)

1. **Carve it at the change-over** (my pick). When Level 2 starts, the server builds the bunker, sewers and
   warehouse under the already-loaded city, spread over the 10-second "The city has fallen" screen. Level 1 is
   untouched and nobody can stumble into the warehouse early.
2. **Generate it with the world.** Always there, so Level 1 players could find the warehouse unless it's sealed,
   and every world pays for it even when Level 2 never happens.
3. **A separate dimension.** Clean, but survivors would have to leave the city and come back; far more work.

## How it plays (my calls, open to correction)

### The change-over
- Level 1's end screen shows for 10 seconds with "The city has fallen… the survivors retreat underground".
- Every living human is moved into the bunker: human players, and up to 20 computer-controlled civilians and
  guards (the rest are lost). Players get full health and food.
- Zombie mobs: about 40 are kept (picked spread across the city), the rest vanish. Zombie players stay zombies and
  stay where they are.
- Refugee waves, supply crates, the plaza turret and the antidote gun are switched off for Level 2.

### Underground (built 12-20 blocks under the streets, inside the deeper stone)
- **Bunker** under a house picked well away from the warehouse: a lit 14×14 room with bunks, a few chests of food
  and basic weapons, a ladder up to the house (the secret entrance: a trapdoor under a carpet in a back room), and a
  steel door out to the sewers.
- **Sewers** under every road: 3 wide, 3 tall, stone-brick walls, a water channel down the middle with walkways,
  dim lighting. A manhole (iron trapdoor + ladder) at every other crossing leads up to the street.
- **Warehouse** under the opposite side of the city: a 30×30 hall, 8 high, with racks of chests, lit bright, with
  its own wide stairway up to the street.
  - The four new weapons, enough for every survivor.
  - Stacks of Energy Cells.
  - Iron and diamond armour sets, shields.
  - Healing potions and food.

### The new weapons (all use Energy Cells)
- **Minigun**: hold to spin up (1 second), then a fast stream of heavy bullets. You walk slowly while it fires.
- **Rocket launcher**: a rocket that explodes on impact and hurts every zombie nearby. No block damage.
- **Tesla gun**: a lightning arc that jumps from zombie to zombie, up to 5.
- **Auto shotgun**: a fully automatic plasma shotgun.
- Computer-controlled survivors who reach the warehouse arm themselves with them.

### The survivors
- Computer-controlled survivors follow the nearest human player within 24 blocks; out of range, they wait where
  they are.
- With no human player left in Level 2 (an AI-only match, or every player died), the survivors make their own way:
  after 2 minutes they arm up from the warehouse stock and come up through the manholes. This also lets the
  balance tool play Level 2.

### Hungry zombies
- 30% faster and see 50% further.
- Lose 1 heart every 15 seconds; infecting someone resets their clock. A zombie that starves to death counts as
  wiped out, so hiding is possible but slow (a full-health zombie lasts about 5 minutes) and the 15-minute timer
  stops it paying off.
- Zombie players are faster too but don't starve, and in Level 2 a zombie player who dies is out (spectates).
  Otherwise "wipe them out" could never happen.

### Winning and losing
- Humans win when no zombie mob and no zombie player is left.
- Zombies win when every human is dead, or when the 15 minutes run out.
- Antidotes still work: a cured zombie player becomes a human for Level 2.
- The end screen shows Level 2's own stats, then the world freezes as it does now.

## Builds

1. **Level 2 core:** change-over, bunker, sewers, warehouse (stocked with today's guns and the armour), survivors
   following players, hungry zombies, Level 2 win and loss, selftests, balance tool support.
2. **The four new weapons**, with textures, added to the warehouse; survivors use them.

Both go out in one test build for play-testing.

## Left to the builder

- Exact tunnel depth, lighting spacing, chest contents and counts, and the zombie-spread picking.
- Texture art for the four weapons, in the style of the existing guns.
