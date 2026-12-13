# Capybara Survival

**You are a capybara. Everything in the wetlands wants to eat you. How many days can you last?**

Start a **Capybara Wetlands** world and you're born into a herd of capybaras by the river. You can't build, you can't hold anything, and you can't fight much: you can graze, swim, listen for the herd's alarm barks, and run. Four real predators of the capybara hunt you, each in its own way. When you die, a stats screen shows how long you lasted and what got you. Then you start again.

## Install with the CurseForge app

1. In the CurseForge app, open **Minecraft → Create Custom Profile**.
2. Pick Minecraft **1.21.1** and the **NeoForge** loader (21.1.x), then create the profile.
3. Add **Capybara Survival** to the profile. If you have the jar file rather than the CurseForge listing, open the profile's **⋯ → Open Folder**, and drop the jar into the `mods` folder.
4. Press **Play**.

No other mods are needed.

## Start a run

1. **Singleplayer → Create New World → World tab → World Type: Capybara Wetlands.**
2. When you first load the world, Minecraft warns that it uses **experimental settings**. Every modded world type triggers this warning. Choose **"I know what I'm doing!"** and it won't ask again for that world.
3. You spawn as a capybara next to water, inside a herd.

In any other world type the mod does nothing, so your normal worlds stay normal.

## How to play

- **Graze**: right-click short grass, ferns, tall grass, grass blocks, seagrass, sugar cane, melons or lily pads to eat. Chewing takes a second, and you're exposed while you do it.
- **Swim**: capybaras are strong swimmers. You move at full speed in water and can hold your breath for about **5 minutes**. Diving is your best escape.
- **Rest in water**: stand still in water with your head above the surface, and you heal slowly while you're well fed.
- **Listen to the herd**: when a wild capybara sees a predator, it barks. You hear it, and the HUD shows **⚠ Jaguar! →** with an arrow pointing at the danger. The herd runs into the water from land hunters, and away from the water from water hunters.
- **Bite**: you can bite for 2 damage. That's enough to annoy a puma, not to win a fight.
- **Survive the night**: the day counter goes up every dawn you see. Predators get more numerous the longer you last.

## The predators

| | Where | How it hunts | How to survive it |
|---|---|---|---|
| **Jaguar** | jungle, swamp, mangrove, river banks | Rests by day and strikes only if you come close. At dusk and night it stalks low through the grass, sprints and pounces. It swims after you. | Look for a crouched shape low in the grass. Dive deep and swim away: it gives up after about 20 seconds without seeing you. |
| **Puma** | savanna, plains, sparse jungle | Only hunts capybaras **more than 12 blocks from water**. | Never graze far from water. It won't enter water: reach it, and the puma paces the shore and leaves. It also gives up when it's spotted. |
| **Caiman** | rivers, swamps, mangrove water | Lies still underwater and lunges at anything in the water within 6 blocks, or at the bank within 3. | Watch for bubbles. Don't linger at the water's edge. |
| **Green anaconda** | swamp and mangrove water | Hides in the water and lunges within 4 blocks. **It grabs you and squeezes.** | **Mash JUMP** to break free (about 8 presses in 3 seconds; the HUD shows a meter). When you escape, it's stunned for 5 seconds. |

Predators hunt wild capybaras too. When they choose among a herd, they pick the most isolated animal, so stragglers die first. Watching a hunt is often your warning.

## When you die

The stats screen shows:
- days survived, and whether it's a new best
- what killed you
- plants grazed, blocks swum, alarm barks heard and close escapes

**Play again** starts a fresh run as a new capybara in a herd, at least 64 blocks from where you died. Your best run is saved with the world.

## Tips

- Stay near water, always. Every predator but the puma is worst near water, and the puma is worst away from it. The safe zone is a few blocks from the bank, not in the water and not far from it.
- Dusk is the jaguar's hour. Be in open ground where you can see it coming, or in deep water.
- A close escape counts on your stats: a predator came within 4 blocks and you lived.
- On **Peaceful** no predators spawn. Use it to practise grazing and swimming.

## Play with friends

Open your world to LAN. Every player is a capybara with their own run and stats. Players can't bite each other.

## Commands

- `/capybara status`: shows whether this is a Wetlands world, and each player's day, best run and nearby predators.
- `/capybara newrun` (cheats on): start your run over without dying.
- `/capybara selftest` (cheats on): checks the mod's rules in the current world. Used for development.

## Details

- Minecraft 1.21.1, NeoForge 21.1.x. Works in singleplayer, LAN and on dedicated servers (install the mod on the server and on every client).
- All models and textures are original.
- License: MIT.
