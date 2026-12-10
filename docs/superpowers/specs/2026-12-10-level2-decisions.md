# Level 2 (retake the city): decisions so far

Status: notes for a later design. Nothing is built yet. It comes after the winding-street city.

## What the player asked for

When a match ends with the zombies winning, a next level starts:

1. The remaining humans start in an **underground bunker** with a **secret entrance** in the city.
2. They work through the **sewer system** to the **weapons warehouse**.
3. At the warehouse they stock up on new crazy weapons (high damage, automatic), plus lots of ammo and armour.
4. Then they all go and try to **retake the city** from the zombies, who are **agitated because they're hungry**.

## Decided

| Question | Answer |
|---|---|
| Build order | The winding-street city first, so the sewers and the bunker are laid out under the new streets. |
| How the humans win | **Wipe them out**: kill or cure every zombie before time runs out. |
| Computer-controlled survivors during the sewer trip | **Follow the players**: survivors follow the nearest human player through the sewers. A player who rushes ahead can lose them. |
| Hungry zombies | **Faster and starving**: zombies are faster and see further, and slowly lose health unless they infect someone, so they have to attack. |
| Length of the first game | 15 minutes (done in 0.3.6). |

## Open, for the Level 2 design

- **Zombie count.** A Level 1 zombie win usually leaves 60–130 zombies. Wiping that many out needs a cap on how
  many carry over (or the starvation clock to thin them), or Level 2 can't be won.
- **Zombie players.** What do they do in Level 2: stay zombies, or get a fresh pick of sides?
- **Time limit.** How long Level 2 lasts, and what happens when time runs out.
- **New weapons.** Which "crazy" warehouse weapons, beyond the current guns.
- **Secret entrance.** Where it is, and how players find it.
- **After Level 2.** What happens when the humans win (and when they lose).
