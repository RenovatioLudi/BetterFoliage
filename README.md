# Better Foliage Legacy

A client-side port of Better Foliage, as it looks and behaves in Kynake's Legacy Edition for 1.7.10, to Minecraft
1.20.1 (Forge, Fabric) and 1.21.1, 26.1.2, 26.2, 26.3 and 26.4 (NeoForge, Fabric). Servers don't need it.

## What it draws
Round leaves and falling leaves, short grass and mycelium plants, connected grass, round logs (off by default, as in the
original), cacti with arms, lily pad roots and flowers, reeds, algae, coral, netherrack vines and souls rising from soul
sand.

## Using it
- Open the settings from the mods list: the Config button on NeoForge and Forge, or Mod Menu's button on Fabric. You
  can also give it a key under Controls. It has none at first.
- `/betterfoliage` names the block and biome you're looking at, for the block and biome lists.
- Settings are in `config/BetterFoliage_LegacyEdition.cfg`. A config file from 1.7.10 can be copied over.
- Resource packs can add to the lists and add more textures to a set, as in the original.
- Block and biome lists also take tags (`#minecraft:is_river`), except the two leaf lists.

Fabric needs Fabric API. With Sodium 0.5 (the version for 1.20.1) it also needs Indium, or the grass, leaves and other
block effects don't show. The game says so in chat when Indium is missing.

## Differences from 1.7.10
- The settings key isn't set at first. 1.7.10 used F8, which other mods use too. On Fabric without Mod Menu, set a key
  under Controls to open the settings.
- 1.7.10's Better Foliage left the whole game without mipmaps. Here only the plants it adds go without, so they look
  grainy in the distance as they did, and other blocks keep your mipmap setting. From 26.1 the game can't draw part of
  the world without mipmaps, so there the plants have them too.
- The wind that carries falling leaves keeps changing when the daylight cycle is off or the time is set back. In
  1.7.10 it stopped changing then.
- With Better Foliage Renewed installed, the effects Renewed also has are left to it
  (`general.deferToRenewed=false` turns that off).
- Support for other 1.7.10 mods (GregTech, shader mods and so on) isn't ported.
- The `opacityHack` setting is gone. It worked around a 1.7.10 drawing problem.
- Apart from Done and the category buttons, the buttons of the settings screen are in English in every language.
- Sodium has been tried on Fabric and NeoForge, and Embeddium on Forge 1.20.1. Sodium 0.9.4 for 26.3 needs Fabric
  Loader 0.20.0 or newer, with or without this mod.

## Building
`tools/build.sh all` builds every version. The jars land in `dist/dev/`. `tools/build.sh 26.2` builds one.

The script runs Gradle offline. On a new machine, first run `python3 tools/sync.py 26.2` and then `./gradlew build` in
`Versions/26.2`, once for each version you want, so Gradle can download what it needs.

## Credits and license
Better Foliage is by octarine-noise. The Legacy Edition is by Kynake, and this port follows its code and uses its
textures and translations. MIT license, see LICENSE.
