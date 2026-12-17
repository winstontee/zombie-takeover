# New match in the same world — design

Status: waiting for approval.

## Why

The player wants to build in Creative to make the city more detailed, then play in it, and keep playing in it. Edits
already stay in the world, but a world plays only one match: once it ends, the world is frozen, and playing again
means a new world, which gets the standard city without the edits.

## Decided by the player (2026-12-17)

Replay in the same world: a "new match" command and a button on the end-of-match screen reset the game in the same
world. Creative edits stay. Build, play, build more, play again. Saving the city for new worlds is not part of this.

## Approaches

- (a) Reset the match in place (picked): put the game back to "nobody has picked a side yet" and let the normal
  start (populate, furnish, turret) run again when someone picks.
- (b) Save the city to a file and load it into new worlds: bigger, and the player didn't pick it.

## How it works (my calls, open to correction)

- **Who can start a new match:**
  - anyone, once the match is over (after Level 1 with Level 2 off, or after Level 2);
  - operators at any time, which restarts a running match.
- **How:**
  - `/zombietakeover newmatch`;
  - a "New match (same world)" button next to Done on the end-of-match screen.
- **What resets:**
  - Every zombie, person, cat, turret, dropped item and projectile in the world is removed.
  - The match clock, the score, the leaderboard (kills and deaths), sides, Level 2 state and the frenzy are reset.
    The world unfreezes.
  - Supply crates are put back where the city plan has them.
  - The Level 2 underground (bunker, sewers, warehouse, manholes, the hatch) is filled back in to what the world
    generated there, so the next Level 1 has no tunnels to find.
- **Players:**
  - Inventories are emptied, zombie stats removed, and health and food are full.
  - Everyone gets the pick-a-side screen, as in a new world. Creative players stay in Creative.
  - The match starts when someone picks a side, as in a new world. That start fills the city with people and
    zombies, refills the chests, barrels and weapon chests, and sets up the antidote turret.
- **What stays:** every block you placed or broke.
- **Known limits, told to the player:**
  - The match start still places chests, barrels, beds and smokers at their fixed spots in houses.
  - Blocks you built exactly where the underground's hatch, manholes or warehouse stairs reach the street are
    restored to the street.
- Everyone gets a chat line: "New match: pick your side."

## Checks

- Server self-test: finish a match, run the reset, then check:
  - no mobs left;
  - the state is "not started" at Level 1;
  - a crate is back;
  - a block placed before the reset is still there;
  - a sampled underground cell is back to its generated block;
  - after `start`, people and zombies exist again.
- Smoke test and a balance batch (no balance change expected).
