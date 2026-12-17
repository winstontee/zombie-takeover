# Pick a side for Level 2, last-15 frenzy, nobody outside the walls, Creative button — design

Status: waiting for approval.

## Why

The player asked for four changes after play-testing 0.4.9:
1. At the end of Level 1, you choose which side you're on.
2. Zombies get more aggressive when only 15 are left.
3. No character can be outside the gates.
4. A Creative option, so players can edit the world themselves.

## Decided by the player (2026-12-17)

| Question | Answer |
|---|---|
| Creative | A third button on the pick-a-side screen, usable any time. Before anyone picks a side the city is empty, so you can build; the match starts in your edited city when someone picks a side. During a match a Creative player is on no side, nobody attacks them, and they can rejoin a side later. Edits stay in that one world (new worlds still generate the standard city). |
| "More aggressive" at 15 | Frenzy hunt: every zombie always knows where the nearest human is and charges straight at them, about 25 % faster. No wandering or herding. Bite unchanged. Both levels; the count includes zombie players. |
| Side pick for Level 2 | The pick-a-side screen pops up during the "city has fallen" screen, which grows from 10 to 20 seconds. Anyone who hasn't picked goes to the side that lost Level 1 (today's rule). |

## Approaches considered

- Side pick: (a) reuse the existing pick-a-side screen with a Level 2 title and countdown (my pick, one screen to
  maintain); (b) a new chat-click prompt (easy to miss).
- Frenzy: (a) once a second the match points every zombie at the nearest reachable human and raises speed and
  follow range by attribute modifiers (my pick, same pattern as Level 2's hungry zombies); (b) a new AI goal on
  the zombie (more code in the entity, same effect).
- Outside the walls: (a) once a second, anyone outside the city is put back on the nearest road inside (my pick:
  covers every cause); (b) find and patch each way out. Two AI-only test games (one through Level 2) had no
  character outside the walls, so the way out involves players (likely pillaring or knockback); (a) closes all of
  them and logs each case so the cause shows up.
- Creative: (a) button + two commands (my pick); (b) a separate "build mode" world type (more work, and the
  player chose the button).

## How it works (my calls, open to correction)

### 1. Pick a side for Level 2
- When Level 1 ends, every player who was on a side gets the pick-a-side screen, titled "Level 2: pick your side",
  with the seconds left. The change-over now lasts 20 seconds (was 10).
- Picks are free: you can join either side. Players are moved (bunker or streets) when the 20 seconds end and the
  underground is built, not before.
- Unpicked players go to the side that lost Level 1, as now.
- Level 2's rules don't change: it is still the comeback of the side that lost Level 1, who must wipe out the other
  side before the timer ends. A player who picks the winning side defends.
  - Zombie players who die during a human comeback are out (as now). Human players who die during a zombie
    comeback turn into zombies, like in Level 1.

### 2. Last-15 frenzy
- Active while the match is running (either level, not during the change-over) and the zombie count (followers +
  zombie players) is 1 to 15. Ends if it climbs back above 15.
- Once a second, every zombie follower: speed ×1.25 (on top of Level 2's hunger boost), follow range raised to
  cover the whole city, target set to the nearest human it can reach. Only humans on the street level count, so
  zombies don't pile up over the Level 2 bunker. Herding stops while it lasts.
- Zombie players are counted but not changed.
- Everyone gets a red chat line when it starts: "The last zombies are in a frenzy!"

### 3. Nobody outside the walls
- Once a second, any living character outside the city (players on a side, civilians, guards, zombies, feral cats)
  is moved to the nearest road spot inside. Creative and spectator players are left alone. The server log gets a
  line naming who escaped and where, so the way out can be found and closed later.

### 4. Creative button
- The pick-a-side screen gets a third button, "Creative (build)". It puts you in Creative mode on no side. It
  doesn't start the match, and the screen stops reopening for you.
- `/zombietakeover side` opens the pick-a-side screen again, to join the match. Joining from Creative clears your
  inventory first, so you can't bring Creative items in.
- `/zombietakeover creative` takes a player off their side mid-match and puts them in Creative. They stop counting
  for either side.
- Nobody targets a Creative player: no guards, civilians or zombies.
- Known limit, told to the player: when the match starts it places chests, barrels, beds and smokers at fixed spots
  in houses, so a block built there is replaced. Doors and stairs inside houses are what the AI walks through;
  walling them off traps people.

## Checks
- Pure rules get unit tests: the frenzy threshold, the side-pick default, putting an outside position back inside.
- Server self-tests: a zombie placed outside the wall is put back inside; frenzy speeds up and targets once the
  count drops to 15; a Level 2 pick is honoured and the default applies; a Creative player isn't counted or
  targeted.
- Balance batch afterwards (the frenzy helps the humans finish).
- Multiplayer: new packets mean 0.5.0 servers and players must match.
