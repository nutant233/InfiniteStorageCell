# Infinite Storage Cell

[简体中文](README.zh-CN.md)

Store items and fluids in the same ME Drive slot with [Applied Energistics 2](https://www.curseforge.com/minecraft/mc-mods/applied-energistics-2). For example, put an **Infinity General Cell** in your drive and use your ME network to supply a processing line with both iron ingots and water.

## Features

- **Dedicated cells.** Use an Infinity Item Cell for quarry output or an Infinity Fluid Cell for fluids from your machines. Neither has a fixed byte budget or a limit on the number of distinct resources.
- **Mixed storage.** The Infinity General Cell accepts items, fluids, and other storage types registered with AE2. To store Mekanism chemicals, install a compatible AE2 integration such as Applied Mekanistics.
- **Large quantities.** Upgrade a filled General Cell to a BigInteger Universal Cell when a single resource reaches the 64-bit limit. You can leave its contents in place.

## Crafting and upgrades

To craft an Infinity Storage Component, put a Spatial Anchor in the center of the crafting grid. Place a Nether Star in each corner, a Block of Netherite above and below the anchor, and a 256k ME Storage Component on each side.

Use a smithing table for the following upgrades. On Minecraft 1.20.1, 1.21.1, and 26.1.2, put a Fluix Upgrade Smithing Template in the first slot. On 1.18.2 and 1.19.2, use just the base and addition.

1. Combine an empty 256k ME Item or Fluid Storage Cell with an Infinity Storage Component to make the corresponding Infinity Cell.
2. Put an empty Infinity Item Cell in the base slot and an empty Infinity Fluid Cell in the addition slot to make an Infinity General Cell.
3. Use **one Infinity General Cell** as the base and **one Infinity Storage Component** as the addition to make a BigInteger Universal Cell.

## Storage limits

Regular cells hold up to **9,223,372,036,854,775,807** units of each resource. The BigInteger cell tracks larger quantities exactly. AE2 still reports at most that many units per query. If you store 17 more units than the limit and withdraw the full amount AE2 reports, 17 units remain.

## World saves

The cell carries an identifier that links it to its contents in the world save. Copying the item to another world only copies the identifier. Back up the whole world before upgrading.
