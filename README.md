# Portable Mega Chest

A NeoForge mod that adds one oversized chest you can place, pick up, and carry like a shulker box — with room for about **100 normal chests** of stuff.

## Requirements

- **Minecraft** 26.3
- **NeoForge** 26.3.0.117 or newer for that version
- **Java** 25 (ships with the 26.3 game)

## Install

1. Install NeoForge for Minecraft 26.3 (Prism, CurseForge app, or the official installer).
2. Download the latest `portablemegachest-*.jar` from the repo’s **Releases** page (or CurseForge once published).
3. Drop the jar into your instance’s `mods` folder.
4. Launch the game.

## Recipe

Shaped crafting:

```
P G P
G C G
P G P
```

| Key | Ingredient |
|-----|------------|
| P   | Any planks |
| G   | Gold ingot |
| C   | Chest      |

## Coloring

Craft a Mega Chest with any **dye** (same idea as leather armor). Color stays when you place or pick it up. Contents are kept when you dye it.

## How to use

- **Open** — right-click the placed chest.
- **Pick up** — sneak + empty hand, or break it with an axe / by hand. Items stay inside the Mega Chest item.
- **Scroll** — mouse wheel in the GUI to move through the inventory.
- **Search** — type in the search box to filter slots.
- **Sort** — use the Sort button in the GUI.
- **Grouped stacks** — identical items show as one slot with a combined count (e.g. `640` or `1.5k`).
- **Fill meter** — top center shows `used/max` item count (compact, e.g. `150/173k`).
- **Hoppers** — hoppers can insert and extract as with a normal chest.

You can’t put a Mega Chest inside another Mega Chest.

## Capacity

Default size is **2700 slots** (100 × 27). Change it in the synced config:

- Key: `slotCount`
- Range: 27–5400

New chests use the current config value. Already-placed chests keep the size they were created with.

## Versioning

This project uses [Semantic Versioning](https://semver.org/) and [Conventional Commits](https://www.conventionalcommits.org/).

- Mod version: `mod_version` in `gradle.properties` (also mirrored in `package.json`)
- Built jar name: `portablemegachest-<mod_version>+<minecraft_version>.jar`
- In-game / `neoforge.mods.toml` version: `mod_version` only

Pushes to `main` run [semantic-release](https://semantic-release.gitbook.io/), which:

1. Bumps `mod_version` from commit messages (`feat:`, `fix:`, `BREAKING CHANGE`, …)
2. Updates `CHANGELOG.md`, `gradle.properties`, and `package.json`
3. Builds the jar
4. Creates a GitHub Release with the jar attached
5. Optionally uploads to CurseForge when secrets are set

### CurseForge (optional)

Add these repository secrets, then the release workflow publishes after GitHub Releases:

| Secret | Purpose |
|--------|---------|
| `CURSEFORGE_TOKEN` | CurseForge API token |
| `CURSEFORGE_PROJECT_ID` | Numeric CurseForge project id |

Without those secrets, GitHub Releases still work; CurseForge is skipped.

### Local build

```bash
export JAVA_HOME=...   # JDK 25
./gradlew build
```

Jar output: `build/libs/portablemegachest-<version>+26.3.jar`

## License

MIT — see `gradle.properties` (`mod_license`).
