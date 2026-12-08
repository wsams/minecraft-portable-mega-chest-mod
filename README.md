# Portable Mega Chest

<p align="center">
  <img src="branding/portable-mega-chest-logo.png" alt="Portable Mega Chest logo" width="320" />
</p>

A NeoForge mod that adds one oversized chest you can place, pick up, and carry like a shulker box — with room for about **100 normal chests** of stuff.

> **Disclaimer:** This is a new mod still in development. Back up your world before using it.

## Screenshots

<p align="center">
  <img src="branding/in-game-chest-tiers.jpg" alt="Six Mega Chest metal tiers from copper to netherite" width="720" />
  <br />
  <em>Tiers from copper to netherite — undyed trim matches the metal</em>
</p>

<p align="center">
  <img src="branding/in-game-chest-wood-varieties.jpg" alt="Mega Chests crafted from every plank type" width="720" />
  <br />
  <em>Wood body matches the plank type used in the recipe</em>
</p>

<p align="center">
  <img src="branding/in-game-chest-red-view.jpg" alt="Dyed Mega Chest placed in a base" width="720" />
  <br />
  <em>Placed chest with dyed metal trim (corners, bands, and lock)</em>
</p>

<p align="center">
  <img src="branding/in-game-open-chest-view.png" alt="Mega Chest GUI with search, sort, and fill meter" width="480" />
  <br />
  <em>Open GUI — fill meter, search, sort, and scrolling inventory</em>
</p>

## Requirements

- **Minecraft** 26.3
- **NeoForge** 26.3.0.117 or newer for that version
- **Java** 25 (ships with the 26.3 game)

## Install

1. Install NeoForge for Minecraft 26.3 (Prism, CurseForge app, or the official installer).
2. Download the latest `portablemegachest-*.jar` from the [Releases](https://github.com/wsams/minecraft-portable-mega-chest-mod/releases) page or CurseForge.
3. Drop the jar into your instance’s `mods` folder.
4. Launch the game.

## Recipe

Shaped crafting (any tier):

```
P G P
G C G
P G P
```

| Key | Ingredient |
|-----|------------|
| P   | Planks of **one** type (oak, cherry, …) — the chest wood matches that plank |
| G   | Tier metal — copper / iron / gold ingot, emerald, diamond, or netherite ingot (4 total) |
| C   | Chest |

Craft any tier directly; there is no upgrade path between tiers. The undyed trim matches that metal until you dye it.

## Coloring

Craft a Mega Chest with any **dye** (same idea as leather armor). Only the metal trim (corners, bands, and lock) changes color — the plank wood and tier stay put. Color stays when you place or pick it up. Contents are kept when you dye it.

## How to use

- **Open** — right-click the placed chest.
- **Pick up** — sneak + right-click with an empty main hand, or break it with an axe / by hand. Items stay inside the Mega Chest item.
- **Scroll** — mouse wheel in the GUI to move through the inventory.
- **Search** — type in the search box to filter slots.
- **Sort** — use the Sort button in the GUI (also merges identical stacks up to normal stack limits).
- **Fill meter** — top row shows occupied slots / capacity (compact, e.g. `150/2.7k`).
- **Hoppers** — hoppers can insert and extract as with a normal chest.

You can’t put a Mega Chest inside another Mega Chest.

## Troubleshooting

- **Sneak-pickup does nothing** — empty your **offhand** as well as your main hand. A shield, torch, or other offhand item can take the right-click (especially a shield) so the chest never sees the pick-up. Clear both hands, sneak, then right-click the chest.

## Durability

The Mega Chest is built to keep your stuff:

- **Blast-proof** — creepers, TNT, and other explosions won’t break it
- **Wither / dragon immune** — boss attacks won’t clear it
- **Piston-proof** — pistons can’t push or pull it
- **Fire / lava safe** — the block won’t burn; the item won’t burn or get blown up on the ground
- **Creative-safe** — breaking in creative still drops the filled chest instead of voiding it

You can still break it on purpose (or sneak + empty hand) to pick it up with everything inside.

## Capacity

Size depends on the metal tier (each “chest” = 27 slots). Defaults:

| Tier | Default slots | ≈ vanilla chests |
|------|---------------|------------------|
| Copper | 270 | 10 |
| Iron | 540 | 20 |
| Gold | 810 | 30 |
| Emerald | 1350 | 50 |
| Diamond | 2160 | 80 |
| Netherite | 3510 | 130 |

Servers and single-player can change each tier in the synced config (`copperSlots`, `ironSlots`, …, range 27–5400). New chests use the current value for their tier; already-placed chests keep the size they were created with.

## License

MIT
