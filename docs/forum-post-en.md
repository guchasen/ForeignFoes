# Foreign Foes — Formidable Visitors to Your World

**Requires GeckoLib 4.8.6 or later for Forge.**

**Foreign Foes** adds hostile mobs and bosses to Minecraft. Roaming creatures spawn naturally in specific biomes, while bosses require a summoning item.

## Summoning Bosses

Craft a **Seal of Convergence** using the recipe below.

![Crafting recipe for the Seal of Convergence](./images/召唤物合成.png)

Hold the seal and **sneak while right-clicking** to cycle through bosses. The seal’s icon, its tooltip, and the message above the hotbar show the selected boss.

![Seal tooltip showing the selected boss](./images/召唤物使用.png)

![Seal icons for the Duskbell Hierophant, Cinderspine Emperor, and Dreamreaver Matriarch](./images/seals_transparent.png)

Find an open area, stop sneaking, and **right-click the top of a solid block** to summon the boss.

Summoning is disabled on Peaceful. In Survival, the seal is consumed only if the summoning succeeds. In Creative, the seal is reusable.

## Duskbell Hierophant

![The Duskbell Hierophant with cyan and orange bellfire](images/duskbell_dual.png)

The Hierophant swings its twin bells in sweeping arcs, sends out shockwaves, and calls down pillars of light on distant targets.

![The Hierophant attacking with both bells](./images/敲钟攻击方式二.png)

As its health falls, the bellfire turns from cyan to orange. A second shockwave now hits the inner ring shortly after the first, and the pillars of light lock on again.

![Ground markings warning of the Hierophant’s attack](./images/敲钟攻击方式.png)

## Cinderspine Emperor

![The Cinderspine Emperor intact on the left and with both claws and its stinger broken on the right](images/cinderspine_pair.png)

Each claw and the stinger can be broken separately. Breaking any of them interrupts the Emperor’s attack and briefly knocks it down. It takes extra damage while down.

![Left claw durability shown after a hit](./images/左钳可破坏.png)

A broken claw prevents the Emperor from slamming on that side.

![The Emperor with its left claw broken](./images/左钳被破坏.png)

Breaking the stinger stops it from spitting venom.

![The Emperor with both claws and its stinger broken](./images/全被破坏.png)

Even without its claws or stinger, the Emperor can still bite and charge.

![The Cinderspine Emperor charging](./images/蝎子冲击.png)

Orange circles mark the reach of melee attacks. Green markers show where venom will land.

![The Emperor’s melee attack](./images/蝎子攻击.png)

![Green markers showing where venom will land](./images/蝎子放毒.png)

## Dreamreaver Matriarch

![The Bound Chrysalis, Six-Eyed Moth, and Sleepless Maw forms](./images/dreamreaver_forms.png)

The Matriarch transforms as its health falls. Each form has a distinct set of attacks.

### Bound Chrysalis

The chrysalis lashes forward with its tendrils and releases dreamseeds that repeatedly mark the target.

![The Bound Chrysalis attacking, with warning marks on the ground](./images/飞蛾1攻击.png)

### Six-Eyed Moth

The moth beats its wings to stir up powerful gusts, fires beams of light, and scatters wing scales that slow nearby targets.

![The Six-Eyed Moth attacking, with warning marks on the ground](./images/飞蛾2攻击.png)

### Sleepless Maw

The maw draws in and devours nearby targets. It also opens cross-shaped fissures and sends shockwaves outward.

![The Sleepless Maw attacking, with warning marks on the ground](./images/飞蛾3攻击.png)

## Boss Relics

With mob loot enabled, each boss drops a unique relic. Right-click to activate its ability. The relic can be used again once the cooldown ends.

![Echoing Bell, Cinderheart, and Dreamwing Brooch](./images/items_transparent.png)

| Relic | Dropped by | Effect |
| --- | --- | --- |
| Echoing Bell | Duskbell Hierophant | Grants temporary Resistance when rung |
| Cinderheart | Cinderspine Emperor | Cures poison, extinguishes flames, and grants temporary Fire Resistance |
| Dreamwing Brooch | Dreamreaver Matriarch | Launches you forward and grants Slow Falling |

## Naturally Spawning Creatures

![Creatures found across different biomes](images/foes.png)

Each creature has its own model, textures, and skeletal animations.

| Creature | Biomes |
| --- | --- |
| Mossback Lizard | Forest, Flower Forest, Jungle, Sparse Jungle, Bamboo Jungle |
| Thornback Serpent | Swamp, Mangrove Swamp, Jungle, Bamboo Jungle |
| Hitotsume Kasa | Cherry Grove, Bamboo Jungle, Birch Forest, Old Growth Birch Forest |
| Oborogarasu | Dark Forest, Taiga, Old Growth Pine Taiga, Old Growth Spruce Taiga |
| Shoulder Reaper | Dripstone Caves, Badlands, Wooded Badlands, Eroded Badlands |
| Leaper | Desert, Savanna, Savanna Plateau, Windswept Savanna |
| Cacodemon | Nether Wastes, Soul Sand Valley |

These creatures currently have no unique drops. More creatures and unique drops are planned for future updates.

Modpack authors can use a data pack to override `data/foreignfoes/forge/biome_modifier/<creature_id>.json` and adjust biomes, spawn weights, and group sizes.

## Visual Effects and Performance

The client renders ground warnings, pillars of light, shockwaves, and motion trails. After the first launch, adjust these effects in the `[effects]` section of `config/foreignfoes-client.toml`.

| Setting | Purpose |
| --- | --- |
| `quality` | Controls mesh detail, trail length, and the number of scales. Attack warnings remain visible even on low settings |
| `distance` | Sets how far from the caster effects remain visible |
| `shake` | Adjusts or disables camera shake |
| `shader` | Controls animated light patterns. If a shader pack causes visual issues, set this to `false` to use Minecraft’s built-in solid-color shader |

## Installation and License

For multiplayer, install matching versions of Foreign Foes and GeckoLib on both the client and the server.

Foreign Foes is available under the MIT License. You’re welcome to include it in modpacks or build on it.

Created by GuChasen
