# Foreign Foes

> Three mechanical bosses and seven naturally spawning creatures. Every attack is telegraphed, every victory rewarded.

![fig01 – The three bosses together](images/fig01.png)

**Foreign Foes** is a Minecraft 1.20.1 Forge mod that adds creatures with their own biomes, skeletal animations and readable attack patterns — especially three giant bosses you have to outmaneuver rather than out-stat.

## Mod info

| | |
| --- | --- |
| Minecraft | 1.20.1 |
| Loader | Forge 47.x |
| Dependency | [GeckoLib 4.8.6 (1.20.1 Forge)](https://www.curseforge.com/minecraft/mc-mods/geckolib/files/9842853) |
| Side | Client and server |
| Version | 0.1.0 |
| Author | GuChasen |
| License | MIT |

## Installation

1. Install Forge 47.x for Minecraft 1.20.1.
2. Put Foreign Foes and GeckoLib 4.8.6 into the `mods` folder.
3. Launch the game. In multiplayer, install the same mod versions on both sides.

## Bosses

All three bosses have their own boss bar and full ground telegraphs. They never spawn naturally; summon them with the **Convergence Seal**.

### Convergence Seal

![fig02 – Holding the seal, with the current target shown above the hotbar](images/fig02.png)

Once you obtain an Eye of Ender, the recipe book unlocks the seal:

| | | |
| --- | --- | --- |
| Amethyst Shard | Gold Ingot | Amethyst Shard |
| Gold Ingot | Eye of Ender | Gold Ingot |
| Soul Sand | Blaze Powder | Soul Sand |

- **Sneak + right-click**: cycle the whole stack between Duskbell → Cinderspine → Dreamreaver. The item icon, tooltip and hotbar overlay show the current target.
- **Right-click the top face of a solid block**: summon. Leave at least a 5×5 dry area with 6 blocks of headroom, away from other mobs.
- Summoning is disabled on Peaceful. Survival mode consumes one seal only on success; Creative does not.

### Duskbell

![fig03 – Twin bells raised, with a 3–8 block ring telegraphed on the ground](images/fig03.png)

**500 health, 10 armor.** Every move is built around the bell dials, with a clear rhythm between telegraph and impact.

| Wind-up | Response |
| --- | --- |
| One-arm sweep | Get behind or to the side, or leave the 4.5-block, 120° cone |
| Twin bells raised | The first peal hits a ring from 3 to 8 blocks. Hug the boss or move beyond 8 blocks |
| Twin bells pushed forward | A 2.25-block circle appears under you — step out |

A strike lands when the pale ripple on the dial reaches the rim. For ranged marks, the pillar erupts when the bell shadow lands.

![fig04 – Orange bellfire after half health, and the white starlight after the final peal](images/fig04.png)

Below half health the cyan bellfire turns orange: the twin-bell peal follows up on the inner ring 0.8 seconds later, and ranged marks re-lock once. After the final peal a white starlight appears on its chest — Duskbell then takes 50% more damage. That is your window.

### Cinderspine

![fig05 – Claw telegraph and part durability above the hotbar](images/fig05.png)

**600 health, 12 armor.** About 9 blocks wide with the legs spread and 6 blocks tall at the stinger; fight it in the open.

Hitting a claw or the stinger also drains that part's durability, shown above the hotbar.

| Part | Durability | When broken |
| --- | ---: | --- |
| Left / right claw | 70 each | That side can no longer raise for a slam. With both broken it still bites at close range |
| Stinger | 55 | No more venom spit under your feet. It still charges at range |

Breaking any part interrupts the current move and knocks Cinderspine down for 1.7 seconds, during which it takes 50% more damage. Part damage and broken states persist with the entity.

Orange circles mark claw and bite ranges; the green tri-lobe mark is where venom lands. The arrow before a charge shows its path on open ground; once moving, follow the golden circle in front of the scorpion.

### Dreamreaver

![fig06 – Six-Eyed Moth form with three rays and spore bursts](images/fig06.png)

Wingspan about 11 blocks; aim for the central body, as the wings and outer bone hooks have no hitbox.

**720 health, 9 armor.** It transforms at 480 and 240 health. Normal damage cannot skip a phase; a transformation interrupts the current attack and makes it immune to normal damage. The final form never reverts, even if lifesteal brings it back above 240.

| Form | Wind-ups and responses |
| --- | --- |
| Dreambound Chrysalis | Circle to the side against tentacle lashes; sidestep the golden line. Dreamseeds mark three times — keep moving after dodging the first circle |
| Six-Eyed Moth | Back off from the frontal gale as the wings fold; step into the gap between the three rays when the eyespots light up; spores burst repeatedly in three circles and slow you — exit front or back |
| Sleepless Maw | Resist the pull as the maw opens and leave the 5-block devour range; the second cross fissure rotates 45°; shockwaves cover 0–4, 4–8 and 8–12 blocks in order — move inward after the inner ring |

**Effects**: telegraph edges mark the hit area and a pale arc fills as the strike charges. After a dreamseed retargets, the previous mark keeps a brief afterglow. Shockwaves only hit the currently lit band. The moth's three beams show aim lines before the pillars appear. The rotating rings during transformations deal no damage.

### Boss relics

With mob loot enabled, each boss drops a matching relic. Relics are reusable; cooldowns are tracked per player and per relic type, so swapping to another copy does not skip them.

| Relic | Source | Effect | Cooldown |
| --- | --- | --- | ---: |
| Echo Bell | Duskbell | Resistance II for 8s | 35s |
| Cinder Heart | Cinderspine | Cure poison and fire, Fire Resistance for 25s | 45s |
| Dreamwing Brooch | Dreamreaver | Leap forward, Slow Falling for 7s | 24s |

![fig07 – Using a relic, with the cooldown above the hotbar](images/fig07.png)

## Naturally spawning creatures

![fig08 – The seven naturally spawning creatures](images/fig08.png)

| Creature | Biomes | Weight | Group size |
| --- | --- | ---: | ---: |
| Mossback Lizard | Forest, Flower Forest, Jungle, Sparse Jungle, Bamboo Jungle | 8 | 2–4 |
| Thornback Serpent | Swamp, Mangrove Swamp, Jungle, Bamboo Jungle | 24 | 1–2 |
| Hitotsume Kasa | Cherry Grove, Bamboo Jungle, Birch Forest, Old Growth Birch Forest | 14 | 1 |
| Oborogarasu | Dark Forest, Taiga, Old Growth Pine Taiga, Old Growth Spruce Taiga | 18 | 1–2 |
| Shoulder Reaper | Lush Caves, Badlands, Wooded Badlands, Eroded Badlands | 12 | 1 |
| Leaper | Desert, Savanna, Savanna Plateau, Windswept Savanna | 26 | 1–2 |
| Cacodemon | Nether Wastes, Soul Sand Valley | 4 | 1 |

Mossback Lizards use vanilla animal spawn rules (grass blocks, light level 9 or higher). The rest follow monster spawn rules and never spawn on Peaceful. Cacodemons begin on the ground and take flight. Every creature has its own model, textures and animated idle, walk, run and attack cycles; hit timing follows the animation.

Spawn data can be overridden via data packs at `data/foreignfoes/forge/biome_modifier/<creature_id>.json`.

## Effects and performance

Boss telegraphs, pillars, shockwaves and bone trails are rendered client-side. `config/foreignfoes-client.toml` is generated on first launch:

| Setting | Default | Purpose |
| --- | --- | --- |
| `quality` | `"HIGH"` | `"LOW"`, `"MEDIUM"` or `"HIGH"`. Controls mesh detail, trail length and scale count; low keeps all telegraphs |
| `distance` | `64` | Render distance around the caster, 32–128 |
| `shake` | `0.45` | Camera shake, 0–1; `0.0` disables it |
| `shader` | `true` | Animated light patterns. Set to `false` if it conflicts with your shader pack |

## Notes

- Bosses do not spawn naturally and cannot be summoned on Peaceful.
- In multiplayer, install the mod and GeckoLib on both client and server, with matching versions.
- Relic drops follow vanilla mob loot rules.
- If effects misbehave with shaders, try setting `shader` to `false` first.

## License

MIT. Feel free to include it in modpacks or build on it.

Made by GuChasen.
