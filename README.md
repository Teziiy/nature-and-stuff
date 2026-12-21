<p align="center"><img src="branding/showcase/media/logo.webp" alt="Nature & Stuff" width="100%"></p>

<p align="center">
<a href="https://modrinth.com/user/Teziiy"><img src="https://img.shields.io/badge/Modrinth-Teziiy-1bd96a?style=for-the-badge&logo=modrinth&logoColor=white&labelColor=3a3a3a" alt="Modrinth Teziiy"></a>
<a href="https://www.curseforge.com/minecraft/mc-mods/nature-stuff"><img src="https://img.shields.io/badge/CurseForge-Download-f16436?style=for-the-badge&logo=curseforge&logoColor=white&labelColor=3a3a3a" alt="CurseForge Download"></a>
<a href="https://github.com/Teziiy/nature-and-stuff"><img src="https://img.shields.io/badge/GitHub-Source-6e40c9?style=for-the-badge&logo=github&logoColor=white&labelColor=3a3a3a" alt="GitHub Source"></a>
<a href="https://github.com/Teziiy/nature-and-stuff/issues"><img src="https://img.shields.io/badge/Issues-Report%20a%20bug-e5534b?style=for-the-badge&logo=github&logoColor=white&labelColor=3a3a3a" alt="Issues Report a bug"></a>
</p>

A client-side Fabric mod for Minecraft 26.4. Little wildlife lives all around you and reacts to what you do: butterflies scatter as you walk through a meadow, squirrels race up the tree you're chopping, ducklings paddle after their mother and fireflies blink over the grass at night.

<p align="center"><img src="branding/showcase/media/c_meadow.webp" alt="Butterflies drifting over a flower meadow" width="100%"></p>

- Dozens of kinds of critters: insects, birds, bats, small animals and fish, each in the right biome at the right time of day
- They react to you: chopping, digging, farming, fishing, feeding, doors, bells, campfires, caves, or just standing still
- Seasons, and thunderstorms that send everything into hiding
- Settings for everything (`/nature settings` or Mod Menu)
- Works with Sodium and Iris shader packs
- Client-side and purely visual: it never changes your blocks, items or gameplay, and works on any server, including vanilla ones

<p align="center">
<img src="branding/showcase/media/c_chop.webp" alt="Birds burst out of a tree as it's chopped" width="49%">
<img src="branding/showcase/media/c_fishing.webp" alt="A heron waits while you fish" width="49%">
</p>

## Building

Requires Java 25.

```
./gradlew build
```

The mod jar is written to `build/libs/`.

`./gradlew runClient` starts a test game. `./gradlew runClientGameTest` builds a showcase area in a new world, puts out every critter and acts out every reaction by itself, and captures the gallery screenshots. The capture code is in `src/gametest` and isn't part of the released mod.

## Licence

[MIT](LICENSE): free to use, change and share, as long as the copyright notice is kept.
