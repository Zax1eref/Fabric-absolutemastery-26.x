# The Absolute Mastery

A Fabric mod for Minecraft 26.3. Whatever you do, you get better at it, and quickly: about a minute of use masters a skill. Mastered skills stay for good, also after death.

It belongs to The Absolute Defending: there your body adapts to what hurts you, here it adapts to what you do.

## How it works

1. **Use a skill.** A medallion in the corner of the screen shows how it grows from 0 to 100%. Its bonuses grow with every percent.
2. **At 25% you learn its technique,** a special move that comes by itself while you use the skill and gets stronger until 100%.
3. **At 100% the skill is mastered.** Everything is at its best, and nothing takes that away.

While you use a skill, gear forms on your body, made of light and of the material of your tool (or of your armor, if you hold none), and it grows with the skill in three steps. It goes a few seconds after you stop. Everybody can see it.

The better you know a skill, the more its gear becomes one with your equipment. A nobler kind of its own material and lines of light grow over the tool in your hand, from the grip to the tip, and over the armor you wear, from the edges inwards. At 100% nothing is left of the old surface: a tool stays like that whenever you hold it, and the armor whenever the gear is there. It works with the items and armor of other mods and resource packs too. Until then, shields with a banner on them keep their picture and only get the gold and the light, and so do blocks.

At 100% the thing in your hand also takes a new shape, made of the gear of its skill:

| Skill | Becomes |
|---|---|
| Blades | A phantom blade with two small ones flying along |
| Heavy weapons | A greataxe, or a war hammer from a mace |
| Polearms | A spear or a trident with a head of light |
| Archery | A bow or a crossbow with a string and arrows of light |
| Blocking | A tall shield with a taller one of light behind it |
| Mining | A pickaxe of the crystals it breaks |
| Woodcutting | A circular saw |
| Digging | The bucket of a digger |
| Farming | A scythe |
| Fishing | A rod with a big hook and fish of light around it |

What it is made of gives it another look, and so do the pieces that armor grows at 100% while the gear is there:

| Material | Tools | Armor |
|---|---|---|
| Wood | Wood grain, twigs and living leaves | |
| Stone | Cracked rock, with stones that float around it | |
| Copper | Copper and verdigris, a coil with two poles | Goggles, a lightning rod, coils and gears |
| Iron | Riveted steel, a collar with spikes | A crest, large shoulder plates and spikes |
| Gold | Engraved gold on ivory, a sun with rubies | A crown, a halo and a sun behind the back |
| Diamond | Facets, crystals that grow and float | Crystals all over |
| Netherite | Dark plates with glowing cracks, horns and embers | Horns, spines, claws and embers |
| Leather | | Feathers and fur |
| Chainmail | | Chains and spikes |
| Tridents, turtle shells | Scales, fins and corals | A shell with fins and corals |

Bows, crossbows, fishing rods and shields count as wood. Things of other mods are recognized by their names, and everything else, like the mace, is made of porcelain and gold. The light always has the color of the skill.

An axe takes the shape of the skill you used it for last. **What is fused completely never wears out,** and a mastered archer **never runs out of arrows:** bows and crossbows shoot without any in the inventory and use up none. Worn armor does not wear out while the gear is on it.

Press **K** to see all skills in a circle around you. Hold the mouse over one, or use the arrow keys, to put on its gear and to read what it does now and what it will do. A banner opens when you learn a technique or master a skill.

Is the gear in your way? Press **Space** in that screen, or click on "Armor shown" below your character, and you no longer see any gear, neither yours nor that of others. It keeps working, the new shapes in your hand stay, and other players still see it. The game remembers your choice.

## The skills

The numbers are those of a mastered skill.

| Skill | Practise by | Bonus | Technique | Gear |
|---|---|---|---|---|
| Unarmed | Hitting with an empty hand | +9 damage, 50% faster hits, more knockback | **Shockwave:** every second hit throws back all enemies around | Gauntlets, the fists of a giant |
| Blades | Hitting with swords | 60% more damage, 40% faster hits | **Phantom blades:** every second hit also strikes 5 enemies | A fan of floating swords |
| Heavy weapons | Hitting with axes and maces | 60% more damage, 40% faster hits | **Sunder:** every second hit goes through armor and stuns | Shoulder plates, two crossed axes |
| Polearms | Hitting with spears and tridents, also thrown | 60% more damage, 1.5 blocks more reach | **Impale:** every second hit goes through everything in a line | A circle of spears |
| Archery | Hitting with arrows and other projectiles | Twice the damage | **Ricochet:** every arrow goes on to 4 more enemies | A quiver, a bow and sights |
| Blocking | Blocking with a shield | No knockback behind a shield | **Riposte:** all blocked damage goes back to the attacker | A wall of floating shields |
| Mining | Breaking stone and ores with a pickaxe | 150% faster, 50% chance of twice the ore | **Vein breaker:** 25 connected ores at once, and everything drops where you dig | A lamp, a drill and crystals |
| Woodcutting | Breaking logs | 150% faster with an axe | **Timber:** 100 logs of a tree at once | Circular saws |
| Digging | Digging with a shovel | 150% faster | **Earth mover:** 8 more blocks at once | Claws and two digger arms |
| Farming | Planting, cutting ripe crops | Always a double harvest | **Great harvest:** ripe crops up to 4 blocks around too, and all are planted again | Leaves, a wreath and a scythe |
| Fishing | Catching something | Bites come 10 seconds sooner, +3 luck | **Full net:** always twice as much | Fish of light, a hook and circles of water |
| Running | Sprinting | 40% faster for 70% less food | **Free runner:** sprint up whole blocks | Winged heels, jets and ribbons |
| Swimming | Swimming | Less drag, longer air, faster mining under water | **Current rider:** a dolphin's grace | Fins |
| Acrobatics | Jumping and falling | Higher jumps, 7 blocks more without harm, half the damage from falls | **Meteor landing:** falls from 4 blocks end in a shockwave | Rings, springs and wings |
| Stealth | Sneaking, hitting mobs that have not noticed you | 140% faster sneaking, mobs notice you from 70% less far | **Ambush:** three times the damage to mobs that have not noticed you | A scarf, a hood and a cloak |
| Building | Placing blocks | 3 blocks more reach | **Quick hands:** place blocks four times as fast | Floating blocks |

Techniques only strike monsters and mobs that attack you: pets, villagers and other players are safe. Vein breaker, Timber and Earth mover break a single block while you sneak, and a log without leaves nearby is never seen as a tree.

## Commands

For operators:

- `/mastery set <skill> <percent>` sets one of your skills.
- `/mastery reset` makes you a beginner again.

## Installing

Needs Fabric Loader 0.20.1 or newer, Fabric API and Java 25. Install it on the server and on the clients: players without it get better too, but see nothing of it.

## Building

`gradlew build` puts the mod into `build/libs` and plays through its tests on a server without a window. `python tools/textures.py` draws the gear again, `python tools/interface.py` everything on the screen.
