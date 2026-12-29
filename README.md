# The Absolute Mastery

A Fabric mod for Minecraft 26.3. Whatever you do, you get better at it, and quickly: about a minute of use masters a skill. Mastered skills stay for good, also after death.

It belongs to The Absolute Defending: there your body adapts to what hurts you, here it adapts to what you do.

## How it works

1. **Use a skill.** A medallion in the corner of the screen shows how it grows from 0 to 100%. Its bonuses grow with every percent.
2. **At 25% you learn its technique,** a special move that comes by itself while you use the skill and gets stronger until 100%.
3. **At 100% the skill is mastered.** Everything is at its best, and nothing takes that away.

While you use a skill, gear of light, porcelain and gold forms on your body, and it grows with the skill in three steps. It goes a few seconds after you stop. Everybody can see it.

Press **K** to see all skills in a circle around you. Hold the mouse over one, or use the arrow keys, to put on its gear and to read what it does now and what it will do. A banner opens when you learn a technique or master a skill.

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
| Mining | Breaking stone and ores with a pickaxe | 150% faster, 50% chance of twice the ore | **Vein breaker:** 25 connected ores at once | A lamp, a drill and crystals |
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
