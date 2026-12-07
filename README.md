# Portable Mega Chest

A NeoForge mod that adds one oversized chest you can place, pick up, and carry like a shulker box — with room for about **100 normal chests** of stuff.

> **Disclaimer:** This is a new mod still in development. Back up your world before using it.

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
- **Fill meter** — top row shows occupied slots / capacity (compact, e.g. `150/2.7k`).
- **Sort** — merges identical stacks up to normal stack limits.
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

### Release channels

| Branch | Versions | GitHub | CurseForge |
|--------|----------|--------|------------|
| `alpha` | `1.2.3-alpha.1` | Pre-release | `alpha` |
| `beta` | `1.2.3-beta.1` | Pre-release | `beta` |
| `main` | `1.2.3` | Latest release | `release` |

Typical flow: land risky work on `alpha` → promote to `beta` → merge to `main` for stable.

```bash
git checkout -b alpha origin/main   # once
git push -u origin alpha

git checkout -b beta origin/main    # once
git push -u origin beta
```

Pushes to those branches run [semantic-release](https://semantic-release.gitbook.io/), which:

1. Bumps `mod_version` from commit messages (`feat:`, `fix:`, `BREAKING CHANGE`, …)
2. Updates `CHANGELOG.md`, `gradle.properties`, and `package.json`
3. Builds the jar
4. Creates a GitHub Release (marked pre-release on `alpha` / `beta`)
5. Uploads to CurseForge with the matching release type when secrets are set

### CurseForge

Repo secrets:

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
