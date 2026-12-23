# Portable Mega Chest

<p align="center">
  <img src="branding/portable-mega-chest-logo.png" alt="Portable Mega Chest logo" width="320" />
</p>

Portable Mega Chest is a complete storage, crafting, and smelting system for NeoForge **and Fabric** — and every piece of it is portable. Build a base-sized storage network with auto-smelting furnaces and a crafting console, then pick the **entire thing up into one item** and set it down somewhere else exactly as it was. No cables, no setup, and nothing ever lost.

- **Mega Chests** — up to **3,510 slots** (130 vanilla chests) in one block across six metal tiers, with search, sort, passcode locks, hopper support, every plank wood, and dyeable trim. Break one and it keeps everything inside.
- **Storage networks** — place unlocked Mega Chests and crafting tables face to face and they pool into one network. Any crafting table on it opens a console with the whole network's inventory, a 3×3 grid, and a recipe book that crafts straight from storage.
- **Portable Mega Furnaces** — smelt up to **13 items at once**. Put one on a network with a **Smelting Filter** and it feeds itself fuel and ore and sends finished items back into storage on its own.
- **Portable Mega Wrench** — sneak + right-click to pack a whole network (chests, shulkers, furnaces, crafting tables, and everything in them) into one wrench. A ghost preview shows where it lands before you place it.
- **Mega Ender Chests** — a mega-sized personal vault: every one you open shows the same inventory, across dimensions.
- **Mega Shulker Boxes** — open them straight from your hotbar, with optional **vacuum** pickup and **nesting** so you can carry Mega Chests inside.
- **Built to survive** — blast-, wither-, piston-, fire-, and lava-proof. Tracker **compasses** and treasure-style **maps** lead you back to any chest, and if you die your mega storage is placed nearby with a bound map waiting for you when you respawn.
- **In-game guide & advancements** — you get a <img src="branding/in-game-mega-handbook-icon.png" alt="Portable Mega Handbook" width="24" align="absmiddle" /> **Portable Mega Handbook** the first time you join a world to walk you through every recipe and feature, plus a **Portable Mega Chest** advancement tab to track your progress.

> **Disclaimer:** This is a new mod still in development. Back up your world before using it.

## Screenshots

<p align="center">
  <img src="branding/in-game-chest-tiers.jpg" alt="Six Mega Chest metal tiers from netherite to copper" width="720" />
  <br />
  <em>Mega Chest tiers from copper to netherite — undyed trim matches the metal, and the wood body matches any plank type used in the recipe</em>
</p>

<p align="center">
  <img src="branding/in-game-chest-red-view.jpg" alt="Row of pale oak Mega Chests with dyed metal trim in rainbow colors" width="720" />
  <br />
  <em>Dyeable metal trim — color the corner plates and padlock with any dye while keeping the plank body</em>
</p>

<p align="center">
  <img src="branding/in-game-mega-ender-chest.jpg" alt="Six Mega Ender Chest metal tiers with obsidian bodies and portal particles" width="720" />
  <br />
  <em>Mega Ender Chests — obsidian body, six metal tiers (or any dye), and ender portal particles</em>
</p>

<p align="center">
  <img src="branding/in-game-mega-shulker-network.jpg" alt="Six Mega Shulker Box metal tiers from netherite to copper" width="720" />
  <br />
  <em>Mega Shulker Boxes — six metal tiers with independently dyeable shell and trim</em>
</p>

<p align="center">
  <img src="branding/in-game-open-chest-view.png" alt="Mega Chest GUI with search, sort, fill meter, and passcode lock" width="480" />
  <br />
  <em>Open GUI — fill meter, search, sort, scrolling inventory, and passcode lock</em>
</p>

<p align="center">
  <img src="branding/in-game-mega-shulker-gui.png" alt="Mega Shulker Box GUI with vacuum and nesting upgrade icons on the fill meter" width="480" />
  <br />
  <em>Mega Shulker GUI — vacuum and nesting icons on the fill meter; click to enable/disable (dimmed when off)</em>
</p>

<p align="center">
  <img src="branding/in-game-storage-network.jpg" alt="Mega Chests linked face-to-face with a crafting table to form a storage network" width="720" />
  <br />
  <em>Storage Network — any face-adjacent layout of unlocked Mega Chests and Mega Shulker Boxes (cubes, lines, walls, or branches) pools into one network through one or more crafting tables; crafting tables also act as bridges, and locked chests act as network walls</em>
</p>

<p align="center">
  <img src="branding/in-game-storage-console.png" alt="Storage Network console with recipe book, craft grid, and pooled inventory" width="720" />
  <br />
  <em>Crafting-table console — pooled network view, recipe book, and 3×3 craft</em>
</p>

<p align="center">
  <img src="branding/holding-mega-chest-map.jpg" alt="First-person view at night holding a bound Mega Chest Map with a red X marking the chest location" width="720" />
  <br />
  <em>Bound Mega Chest Map — hold it like a treasure map; the red X marks the chest</em>
</p>

## Requirements

This mod ships **one jar per Minecraft line and loader**. Every supported line gets the same features. Pick the jar whose suffix matches your game version:

### Supported versions

| Minecraft | Jar suffix | NeoForge | Fabric | Status | Docs |
|-----------|------------|----------|--------|--------|------|
| 26.4.1 | `+26.4.x` | 26.4.1 builds | Loader 0.20.1 + Fabric API for 26.4.1 | Active | [`main`](https://github.com/wsams/minecraft-portable-mega-chest-mod/tree/main#readme) |
| 26.4 | `+26.4.x` | 26.4.0.34-beta or newer | Loader 0.20.1 + Fabric API `0.169.4+26.4` or newer | Active | [`main`](https://github.com/wsams/minecraft-portable-mega-chest-mod/tree/main#readme) |
| 26.3 | `+26.3` | 26.3.0.117 or newer | Loader 0.20.1 + Fabric API `0.169.0+26.3` or newer | Active | [`mc/26.3`](https://github.com/wsams/minecraft-portable-mega-chest-mod/tree/mc/26.3#readme) |

Each Docs link opens the README on that Minecraft line's branch, so the docs match the jar you downloaded.

- **Java** 25 (ships with the game)
- NeoForge jar: `portablemegachest-neoforge-<version>+<minecraft line>.jar`
- Fabric jar: `portablemegachest-fabric-<version>+<minecraft line>.jar` (requires **Fabric API** in the same `mods` folder)
- 26.4 and 26.4.1 share one `+26.4.x` jar. NeoForge for 26.4.x is still published as **beta** builds; use the newest one for your game version.

### Support policy

- **Active** — the newest Minecraft line, plus the previous line while people still play it. Both get every new feature and fix.
- **Fixes only** — once a newer line (for example 26.5) has a stable loader, the oldest active line moves here for about one to two months: crash and data-loss fixes, no new features.
- **End of life** — no new releases. Old jars stay downloadable on GitHub, CurseForge, and Modrinth.
- Hotfix versions that one jar can cover (like 26.4 and 26.4.1) share a line. A hotfix that breaks compatibility gets its own jar.
- Status changes are announced in the changelog.

## Install

### NeoForge

1. Install NeoForge for your Minecraft version (Prism, CurseForge app, or the official installer). For 26.4 and 26.4.1, use the newest NeoForge **beta** build until that line is marked stable.
2. Download the matching `portablemegachest-neoforge-*.jar` from [Releases](https://github.com/wsams/minecraft-portable-mega-chest-mod/releases), CurseForge, or Modrinth (`+26.4.x` for 26.4 and 26.4.1, `+26.3` for 26.3).
3. Drop the jar into your instance’s `mods` folder (only one Portable Mega Chest jar).
4. Launch the game.

### Fabric

1. Install Fabric Loader for your Minecraft version, plus **Fabric API** for that same game version.
2. Download the matching `portablemegachest-fabric-*.jar` from [Releases](https://github.com/wsams/minecraft-portable-mega-chest-mod/releases), CurseForge, or Modrinth (`+26.4.x` for 26.4 and 26.4.1, `+26.3` for 26.3).
3. Drop **both** Fabric API and the Portable Mega Chest Fabric jar into `mods` (only one Portable Mega Chest jar).
4. Launch the game.

## Recipe

Shaped crafting (any tier). Use planks of **one** type (the wood body matches that plank), four of the tier metal (copper / iron / gold ingot, emerald, diamond, or netherite ingot), and a chest in the center. Craft any tier directly, or upgrade an existing Mega item later. The undyed trim matches that metal until you dye it.

### Tier upgrades

Place any tiered Mega item (**Mega Chest**, **Mega Ender Chest**, **Mega Shulker Box**, **Mega Furnace**, or **Mega Wrench**) in the center of a crafting grid with **four** of a higher metal on the four edges (corners empty). You can jump straight to any higher tier — for example, copper straight to diamond — without stepping through intermediate tiers. Everything on the item is preserved (contents, wood, dye, lock, shulker upgrades, or a wrench's packed network), and Mega Chest / Mega Shulker Box capacity grows to the new tier.

<p align="center">
  <img src="branding/recipe-mega-chest.png" alt="Crafting recipe for a Mega Chest: planks in the four corners, copper ingots on the four edges, and a chest in the center. Swap the copper for iron, gold, emerald, diamond, or netherite for other tiers, and use any single plank type for the wood." width="358" />
</p>

### Mega Ender Chest

Shaped crafting: **obsidian** in the four corners, a **metal ingot** on each edge (cross), and an **ender chest** in the center. Use any of the six Mega Chest metals: copper, iron, gold, emerald, diamond, or netherite. The obsidian body takes that metal's trim color (dyeable). Capacity is the same for every metal and matches the diamond Mega Chest tier (config `diamondSlots`).

<p align="center">
  <img src="branding/recipe-mega-ender-chest.png" alt="Crafting recipe for a Mega Ender Chest: obsidian in the four corners, diamonds on the four edges, and an ender chest in the center." width="358" />
</p>

### Mega Shulker Box

Shaped crafting: **shulker shells** in the four corners, four of the tier metal on the edges (same metals as Mega Chests), and any **vanilla shulker box** in the center. The shulker’s color becomes the initial shell dye. Capacity matches that metal tier.

<p align="center">
  <img src="branding/recipe-mega-shulker-box.png" alt="Crafting recipe for a Mega Shulker Box: shulker shells in the four corners, diamonds on the four edges, and a shulker box in the center. Swap the diamonds for copper, iron, gold, emerald, or netherite for other tiers." width="358" />
</p>

**Upgrades** (stackable, either order — craft again with the same box):

- **Vacuum** — mega shulker + 4 **popped chorus fruit** (shapeless). While the upgrade is **enabled** and the box is in your main inventory or hotbar, pulls nearby item entities into its contents (book order when several vacuum boxes are present).
- **Nesting** — mega shulker + 4 **ender pearls** (shapeless). When **enabled**, allows storing **Mega Chests** inside (one level). Still cannot nest Mega Shulkers or Mega Ender Chests.
- **Toggle** — in the open Mega Shulker GUI, click an upgrade icon to disable (dimmed) or enable (full color). Crafted upgrades stay installed; disabling only pauses the effect.

<p align="center">
  <img src="branding/recipe-mega-shulker-box-vacuum.png" alt="Vacuum upgrade recipe: a Mega Shulker Box in the center with popped chorus fruit on the four edges" width="358" />
  <br />
  <em>Vacuum upgrade — 4 popped chorus fruit</em>
</p>

<p align="center">
  <img src="branding/recipe-mega-shulker-box-nesting.png" alt="Nesting upgrade recipe: a Mega Shulker Box in the center with ender pearls on the four edges" width="358" />
  <br />
  <em>Nesting upgrade — 4 ender pearls</em>
</p>

## Coloring

Craft a Mega Chest or Mega Ender Chest with any **dye** (same idea as leather armor). Only the metal trim changes color on those — plank wood and tier stay put on Mega Chests. Mega Chest contents are kept when you dye it; Mega Ender contents live in your personal storage, not on the item.

**Mega Shulker Box:** dye beside it (same crafting_dye recipe) colors the **shell**. A dye **cross** (four dyes around the box) colors the **metal trim** separately.

<p align="center">
  <img src="branding/recipe-dye-map.png" alt="Crafting recipe to dye a Mega Chest: place the Mega Chest in the crafting grid with any dye beside it. The output is the same chest with dyed metal trim." width="358" />
</p>

## Portable Mega Handbook

An in-game guide that explains how to build and use everything in the mod. You get one the first time you join a world. Lost it? Craft another from a **book** and a **chest** (shapeless).

- **Read** — right-click to open it like a written book. The contents page links to each chapter.
- **Live numbers** — capacity, network size, furnace lanes, and wrench limits match your server's config.
- **Config** — `giveHandbookOnFirstJoin` (default `true`) turns off the first-join gift. The recipe still works.

<p align="center">
  <img src="branding/in-game-mega-handbook-open.png" alt="Portable Mega Handbook opened to Page 1 of 31 showing the title and introduction" width="320" />
  <br />
  <em>The Portable Mega Handbook — right-click to read recipes, live capacity numbers, and tips in-game</em>
</p>

## Advancements

The **Portable Mega Chest** tab in Advancements tracks your progress through the mod:

| Advancement | How to get it |
|-------------|---------------|
| Bigger on the Inside | Get a Mega Chest |
| Netherite Hoard | Get a Netherite Mega Chest |
| Fresh Coat | Dye a Mega block |
| Safe Keeping | Lock Mega storage with a passcode |
| Network Effect | Open a storage console from a crafting table |
| Pack It Up | Pack a storage network into a Portable Mega Wrench |
| Hot Stuff | Get a Portable Mega Furnace |
| Picky Smelter | Get a Smelting Filter |
| X Marks the Chest | Bind a Mega Chest Compass or Map |
| Pocket Dimension | Get a Mega Ender Chest |
| Hold Everything | Get a Mega Shulker Box |
| Suction | Add the Vacuum upgrade to a Mega Shulker Box |
| Chestception | Add the Nesting upgrade to a Mega Shulker Box |
| Mega Collector | Own every Mega block, the wrench, the filter, and both trackers |

There is also one hidden advancement to discover.

## How to use

- **Open** — right-click the placed chest. Mega Shulker Boxes also open from the **selected hotbar** (right-click air, or a block without sneaking). Sneak + use a Mega Shulker on a block to place it.
- **Pick up** — sneak + right-click with an empty main hand, or break it with an axe / by hand. The item goes into your **selected hotbar slot**. Items stay inside the Mega Chest / Mega Shulker item.
- **Scroll** — mouse wheel in the GUI to move through the inventory.
- **Search** — type in the search box to filter slots.
- **Sort** — use the Sort button in the GUI (also merges identical stacks up to normal stack limits).
- **Fill meter** — top row shows occupied slots / capacity (compact, e.g. `150/2.7k`).
- **Hoppers** — hoppers can insert and extract as with a normal chest (that chest only), unless the chest is locked. To fill a whole network, point the hopper at its crafting table instead.
- **Sounds** — Mega Chests open/close like a normal chest; Mega Ender Chests use ender-chest sounds and portal particles; Mega Shulker Boxes use shulker-box sounds.
- **Animated lids** — placed Mega Chests and Mega Ender Chests swing their lid open like a vanilla chest while someone has them open; placed Mega Shulker Boxes lift and twist their lid like a vanilla shulker box. Dyes, metal tiers, and wood types show on the lid too.

You can’t put a Mega Chest, Mega Ender Chest, or Mega Shulker Box inside a Mega Chest or Mega Ender inventory. A Mega Shulker with the nesting upgrade can hold Mega Chests only.

## Mega Ender Chest

Like a vanilla ender chest, but mega-sized: **every Mega Ender Chest you open shows your same personal inventory** (across dimensions). The item never carries contents — pick up/break drops an empty terminal.

- **Not networked** with other Mega Ender Chests or with wood Mega Chests (no multi-chest BFS merge).
- **Crafting table** — if a table has no Mega Chest network but is face-adjacent to an unlocked Mega Ender Chest, it opens a console against **your** mega-ender inventory (same craft/search/sort flow).
- **Hoppers** — use the **placer’s** mega-ender inventory (owner UUID stored on place). Locked terminals block hoppers.
- **Lock / compass / map / death-place** — same as Mega Chests; death placement sets you as owner.

## Mega Shulker Box

End-game **carry** storage with mega capacity: contents stay on the item, open from your hotbar, and join the same face-adjacent Mega Chest crafting-table network when placed.

- **Vacuum upgrade** — while **enabled** and the box is in your main inventory or hotbar (not while placed or while a GUI is open). Multiple vacuum boxes fill in book order: top-left of the inventory, left-to-right and top-to-bottom, then the hotbar left-to-right. Disabled boxes are skipped.
- **Nesting upgrade** — when **enabled**, Mega Chests only inside; never shulker-in-shulker or Mega Ender nesting. Disable via the GUI icon to block new Mega Chest inserts (existing nested chests stay removable).
- **Upgrade indicators** — enchanted glint + tooltip lines while upgrades are installed; GUI icons on the top-right of the fill meter (full color = on, dimmed = off). Click an icon to toggle.
- **Lock / compass / map / death-place / hoppers / blast-proof** — same parity as Mega Chests.

## Lock / passcode

Each Mega Chest (and Mega Shulker / Mega Ender) can use a passcode like a small safe:

- Open the chest, type a code in the bottom **Code** field, click **Lock**. The GUI closes and the chest is locked.
- While locked, empty-hand open is denied. Right-click with a **name tag** whose name matches the code to unlock and open. The name tag is not consumed. The code stays set.
- The chest stays unlocked until you click **Lock** again from inside. **Clear** removes the passcode so you can set a new one. If a code is already set, the field shows `****`; Lock with that mask re-locks without retyping.
- While locked: hoppers cannot insert or extract, and the chest is a wall in the storage network (not a member and not a bridge). Sneak-pickup and breaking still work; the lock travels with the item.

Example: `Crafting Table | Chest A | Locked Chest | Chest B` — the table only sees **A** until the middle chest is unlocked.

## Tracker compass

Craft a **Mega Chest Compass** to find a chest again after a long trip:

<p align="center">
  <img src="branding/recipe-mega-chest-compass.png" alt="Crafting recipe for a Mega Chest Compass: a compass in the center with copper ingots on the four edges (top, bottom, left, and right). The four corners are empty." width="357" />
</p>

- Right-click a placed Mega Chest, Mega Ender Chest, or Mega Shulker Box with the compass to bind it (works on locked chests too). The needle points there in the same dimension.
- Right-click another chest to rebind. Tooltip shows the bound coords.
- If that chest is picked up or broken, the bind clears. Binding does not open the chest or consume the compass.

## Tracker map

Craft a **Mega Chest Map** to share a chest’s location like a treasure map:

<p align="center">
  <img src="branding/recipe-mega-chest-key.png" alt="Crafting recipe for a Mega Chest Map: an empty map in the center with copper ingots on the four edges (top, bottom, left, and right). The four corners are empty." width="356" />
</p>

- Right-click a placed Mega Chest, Mega Ender Chest, or Mega Shulker Box with the map to lock it (works on locked chests too). The map centers on that chest with a red X, frozen like a treasure map.
- Right-click another chest to rebind. Tooltip shows the bound coords.
- Give the bound map to other players; they can hold it like a normal filled map to find the chest.
- If that chest is picked up or broken, the bind clears. Binding does not open the chest or consume the map.

## Death recovery

If you die while carrying Mega Chests, Mega Ender Chests, or Mega Shulker Boxes (and the `keepInventory` gamerule is **off**):

1. Each chest is **removed from normal death drops** and **placed** on a safe block near where you died (Mega Ender terminals are owned by you for hoppers; contents stay in personal storage; Mega Shulkers keep contents on the placed block).
2. When you respawn (bed, world spawn, etc.), you get **one bound Mega Chest Map per successfully placed chest** in your inventory — hold it like a treasure map to find your way back.
3. Everything else you were carrying still drops at the death site as usual.

**Safe placement** means: replaceable space (air or water is fine), solid support underneath, and **not** lava, fire, or the void. Magma blocks count as valid floors. The search checks nearby spots within a short radius.

**Notes:**

- One map per chest you died with (if that chest could be placed).
- Locked / unlocked state, contents, dye, wood, and tier are preserved on the placed chest.
- Chat reports the placed coordinates on success.
- If no safe spot is found for a chest, that chest falls back to dropping as an item (still blast/lava-proof) and **no map** is created for it.
- With `keepInventory` on, nothing special happens — chests stay in your inventory like any other item.
- A **packed Portable Mega Wrench** is stored in a plain chest near the death site instead, and you respawn with a **Mega Wrench Map** to it (see Portable Mega Wrench). Maps can’t be bound to a wrench by hand — only death creates them.
- Servers can disable this with synced config `deathPlaceChests` (default `true`).

## Networking

Mega Chests of any tier or wood link into a **storage network** when they share a **face-adjacent** path (north/south/east/west/up/down — not diagonals) of **unlocked** Mega Chests and/or **crafting tables** as bridges. A locked Mega Chest cuts the path.

- **Open a Mega Chest** — that chest’s inventory only (local GUI; a hopper pointed at a chest fills just that chest).
- **Open a crafting table** that touches the network — opens the **console**: a sorted virtual view of every unlocked member chest, plus a normal 3×3 craft grid and your inventory. The recipe book button on the crafting panel opens the book to the left, the same way a vanilla crafting table does.
- **Insert via the console** — deposits into the pooled network in fill order (stable chest position order). Items do not travel through intermediate chests.
- **Hoppers into the network** — point a hopper (or pipe) at a crafting table on the network and it fills the whole network: matching stacks top up first, then each chest overflows into the next. It's input only, so a hopper under the table can't drain the network. To place a hopper or chest against a networked crafting table, sneak while placing it.
- **Craft / recipe book** — the book counts your inventory and the whole network. Placing a recipe pulls from your inventory first, then from the network.
- **Cap** — default **32** Mega Chests per network (config `maxNetworkSize`, range 1–64). Crafting tables do not count toward the cap.
- Vanilla crafting tables with **no** path to a Mega Chest stay vanilla — unless a Mega Ender Chest is face-adjacent, in which case the table opens your mega-ender console instead.
- Mega Ender Chests never join this BFS network. Mega Shulker Boxes **do** join when unlocked (same rules as Mega Chests).

Example: `Mega Chest | Crafting Table | Mega Chest` is one network. Opening either chest is local; opening the table (or another table on the same net) shows the combined pool.

## Portable Mega Wrench

Carry a whole storage network in one slot. Craft it from three of a metal (copper ingot, iron ingot, gold ingot, emerald, diamond, or netherite ingot) in a `M M` / ` M ` / ` S ` shape with a stick; the metal sets how many storage blocks it can carry (2 / 5 / 7 / 12 / 20 / 32 at the default network cap of 32).

<p align="center">
  <img src="branding/recipe-mega-wrench.png" alt="Crafting recipe for a Portable Mega Wrench: iron ingots in the top-left, top-right, and center slots with a stick in the bottom-center slot. Swap the iron for copper, gold, emerald, diamond, or netherite for other tiers." width="358" />
</p>

- **Pack** — sneak + right-click a Mega Chest, Mega Shulker Box, or bridging crafting table. The whole network (contents, locks, tiers, and tables) goes into the wrench. Locked chests are walls and stay behind.
- **Place** — right-click to set it down again, rotated to face you, with a ghost preview. Nothing is placed unless every block fits.
- **Protected** — the wrench (empty or packed) can’t be burned, blown up, or shredded by cactus on the ground, and it can’t be put inside Mega storage.
- **Death** — if you die carrying a packed wrench (and `keepInventory` is off), it goes into a plain chest near where you died and you respawn with a **Mega Wrench Map** to it. Empty wrenches drop normally. The chest itself is an ordinary chest, so get back to it before something blows it up.

For the two screenshots below, the same small network (a gold Mega Chest, an iron Mega Chest, an emerald Mega Shulker Box, and a crafting table) was built twice and one copy was packed into the wrench. The copy still standing shows exactly what the ghost preview is about to place. Both screenshots show the same packed network, aimed at two different spots.

<p align="center">
  <img src="branding/in-game-mega-wrench-place-good.jpg" alt="First-person view holding a packed Portable Mega Wrench. A green ghost outline of the packed network sits on open ground beside an identical network that is already placed." width="720" />
  <br />
  <em>Clear spot — every block of the ghost is outlined in green, so right-clicking places the whole network</em>
</p>

<p align="center">
  <img src="branding/in-game-mega-wrench-place-bad.jpg" alt="First-person view holding a packed Portable Mega Wrench. The ghost outline runs into a row of white concrete, and the one block that would land on the concrete is outlined in red while the rest stay green." width="720" />
  <br />
  <em>Blocked spot — one block of the ghost would land on white concrete, so it turns red and nothing is placed until every block fits</em>
</p>

## Portable Mega Furnace

A furnace that smelts several items at once and runs itself when it sits on a storage network. Craft it with four furnaces, four of a metal, and a hopper in an `F M F` / `M H M` / `F M F` shape (`F` = furnace, `M` = copper ingot, iron ingot, gold ingot, emerald, diamond, or netherite ingot, `H` = hopper). The metal sets how many items it smelts side by side:

| Tier | Items at once |
|------|---------------|
| Copper | 1 |
| Iron | 2 |
| Gold | 3 |
| Emerald | 5 |
| Diamond | 8 |
| Netherite | 13 |

- **Smelts in parallel** — each lane cooks one item at normal furnace speed, and they all share one fuel slot. One coal still smelts 8 items however many lanes are running.
- **Works on its own** — fill it by hand or with hoppers like a vanilla furnace: top feeds the lanes, the sides feed fuel, the bottom takes output.
- **Runs off your network** — put it next to a Mega Chest, Mega Shulker Box, or a crafting table that connects to them. It keeps itself topped up with coal, charcoal, or coal blocks from the network, pulls the items its **Smelting Filter** lists, and sends everything it makes back into the network. If the network is full, finished items wait in the furnace.
- **Packs with the wrench** — the Portable Mega Wrench picks up furnaces along with the rest of the network and puts them back with everything inside. Furnaces connect chests like a crafting table and don't count toward the network size or the wrench's carry limit.
- **Travels like the rest** — sneak + empty hand picks it up with its contents, filter, lock, and dye. It's blast-proof and the item survives fire, lava, and cactus. Lock it from its GUI the same way as a Mega Chest; a locked furnace stops the network at that point.
- **Experience** — XP from smelting is saved up and paid out when you take output or open the furnace.

<p align="center">
  <img src="branding/in-game-mega-furnace-network.png" alt="A lit Gold Portable Mega Furnace bridging a Copper Mega Chest and a crafting table in a storage network" width="720" />
</p>

<p align="center">
  <img src="branding/in-game-mega-furnace-gui.png" alt="Gold Portable Mega Furnace GUI smelting raw iron in 3 parallel lanes with a Smelting Filter and coal fuel" width="480" />
</p>

### Smelting Filter

Craft a Smelting Filter from paper, a hopper, and redstone (shapeless). Right-click it to pick up to 9 items: click a slot while holding an item to add it (the item isn't used up), click with an empty hand to clear it. Put the filter in the furnace's filter slot and the furnace pulls only those exact items from the network to smelt. With no filter it stops pulling fuel and inputs and returns any leftover inputs to the network.

<p align="center">
  <img src="branding/in-game-smelting-filter-gui.png" alt="Smelting Filter GUI with raw iron, raw gold, and sand configured in the ghost slots" width="480" />
</p>

## Cheats / commands

All tiers and woods share one item id per block. Set tiers and woods with `minecraft:block_state` (or `portablemegachest:mega_wrench_tier` for the wrench):

```
# Mega Chest
/give @s portablemegachest:mega_chest[minecraft:block_state={tier:"copper",wood:"oak"}]
/give @s portablemegachest:mega_chest[minecraft:block_state={tier:"netherite",wood:"cherry"}]

# Mega Ender Chest
/give @s portablemegachest:mega_ender_chest[minecraft:block_state={tier:"diamond"}]

# Mega Shulker Box (with optional vacuum and nesting upgrades)
/give @s portablemegachest:mega_shulker_box[minecraft:block_state={tier:"emerald"}]
/give @s portablemegachest:mega_shulker_box[minecraft:block_state={tier:"netherite"},portablemegachest:mega_shulker_mods={vacuum:true,nesting:true}]

# Portable Mega Wrench
/give @s portablemegachest:mega_wrench[portablemegachest:mega_wrench_tier="netherite"]

# Portable Mega Furnace and Smelting Filter
/give @s portablemegachest:mega_furnace[minecraft:block_state={tier:"netherite"}]
/give @s portablemegachest:smelting_filter

# Trackers
/give @s portablemegachest:mega_chest_compass
/give @s portablemegachest:mega_chest_map

# Portable Mega Handbook
/give @s portablemegachest:mega_handbook
```

**`tier`:** `copper`, `iron`, `gold`, `emerald`, `diamond`, `netherite`  
**`wood`:** `oak`, `spruce`, `birch`, `jungle`, `acacia`, `dark_oak`, `mangrove`, `cherry`, `bamboo`, `crimson`, `warped`, `pale_oak`, `poplar`

Dyed colors (RGB int, e.g. red = `16711680`, blue = `255`):

```
# Dyed trim on Mega Chest or Mega Ender Chest
/give @s portablemegachest:mega_chest[minecraft:block_state={tier:"gold",wood:"oak"},minecraft:dyed_color=16711680]

# Dyed shell (dyed_color) and trim (mega_trim_color) on Mega Shulker Box
/give @s portablemegachest:mega_shulker_box[minecraft:block_state={tier:"diamond"},minecraft:dyed_color=255,portablemegachest:mega_trim_color=16711680]
```

The creative **Portable Mega Chest** tab lists oak×tiers and gold×woods; `/give` is for exact combos.

## Troubleshooting

- **Sneak-pickup does nothing** — empty your **offhand** as well as your main hand. A shield, torch, or other offhand item can take the right-click (especially a shield) so the chest never sees the pick-up. Clear both hands, sneak, then right-click the chest.

## Durability

The Mega Chest is built to keep your stuff:

- **Blast-proof** — creepers, TNT, and other explosions won’t break it
- **Wither / dragon immune** — boss attacks won’t clear it
- **Piston-proof** — pistons can’t push or pull it
- **Fire / lava safe** — the block won’t burn; the item won’t burn, get blown up, or be shredded by cactus on the ground (on NeoForge and Fabric)
- **Creative-safe** — breaking in creative still drops the filled chest instead of voiding it
- **Death-place** — dying with a Mega Chest plants it nearby; you respawn with a bound map (see Death recovery)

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

Servers and single-player can change each tier in the synced config (`copperSlots`, `ironSlots`, …, range 27–5400). New chests use the current value for their tier; already-placed chests keep the size they were created with. Network size is `maxNetworkSize` (default 32). Death placement is `deathPlaceChests` (default true). The first-join Handbook gift is `giveHandbookOnFirstJoin` (default true).

## License

MIT — see [LICENSE](LICENSE).
