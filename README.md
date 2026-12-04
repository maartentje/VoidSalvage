# Void Salvage

<p align="center">
  <img src="src/main/resources/logo.png" alt="Void Salvage logo" width="256" />
</p>

**Turn the void into a source of resources.**

![Minecraft 26.1.2](https://img.shields.io/badge/Minecraft-26.1.2-5C8A3C)
![NeoForge](https://img.shields.io/badge/Mod%20loader-NeoForge-orange)
![Release 1.0.0](https://img.shields.io/badge/Release-1.0.0-blueviolet)
[![CurseForge](https://img.shields.io/badge/Download-CurseForge-orange)](https://www.curseforge.com/minecraft/mc-mods/void-salvage)

Collect floating junk from the void, recover useful materials and automate your resource supply. Void Salvage is designed for skyblock and questing modpacks, but is also usable as a standalone mod.

![Floating junk and Salvage Nets on a skyblock island](docs/images/salvaging.png)

## What you can build

- **Salvage Hooks:** Attract and retrieve floating junk. Upgrade from Crude to Reinforced and Superior for improved collection. Hold Shift to view tier statistics.
- **Salvager:** Process junk into useful resources without fuel or power.
- **Salvage Net:** Automatically collect junk with clear air beneath the net.
- **Salvage Receiver:** Collect items wirelessly from connected nets, even at different heights.
- **Supply Crates:** Open nine themed crates for randomized rewards.

Four junk rarity tiers make deeper collection more rewarding.

![Void Salvage blocks and items](docs/images/blocks-and-items.png)

## Getting started

1. Join a world with open void columns. By default, you receive a Crude Hook on your first login.
2. Hold the hook in your main hand to attract junk. Aim at a piece and hold right-click to retrieve it.
3. Craft materials from junk manually or build a Salvager for additional possible rewards.
4. Upgrade your hook and automate collection with Salvage Nets and a Receiver.

The Void Salvage advancement tab introduces the main mechanics.

![Void Salvage advancements](docs/images/advancements.png)

## Modpack customization and compatibility

Configure hook statistics, rarity weights, allowed dimensions, collection intervals and more. Add or override junk definitions, processing recipes and crate loot through datapacks or use the optional junk override JSON. See the [Modpack Author Guide](docs/modpack-customization.md).

[JEI](https://github.com/mezz/JustEnoughItems) displays junk pools, Salvager recipes and crate rewards. [Jade](https://github.com/Snownee/Jade) provides optional in-game information. Neither integration is required.

Void Salvage does not require a particular progression system or provide a complete standalone skyblock progression.

## Installation

1. Install Minecraft Java Edition **26.1.2** and NeoForge **26.1.2.130** (the current development target).
2. Download the Void Salvage release JAR from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/void-salvage) and place it in the instance's `mods` folder. For multiplayer, install it on the server and connecting clients.
3. Launch the game. JEI and Jade may be installed separately.

## More information

- [Modpack Author Guide](docs/modpack-customization.md)
- [Developer Guide](docs/development.md)
- [Report an issue or suggest a feature](https://github.com/maartentje/VoidSalvage/issues)
- [License](LICENSE.txt)

NeoForge template files retain their MIT license notice in [TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt).
