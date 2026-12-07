# Portable Mega Chest

NeoForge 26.3 mod that adds an oversized portable chest.

## Features

- Placeable Mega Chest block (sneak + empty hand to pick up with contents)
- Breaking also keeps contents on the item
- Default **2700 slots** (100 vanilla chests); configure `slotCount` (27–5400)
- Scrolling GUI (6 visible rows) with a **Sort** button
- Cannot store another Mega Chest inside itself
- Recipe: chest surrounded by netherite blocks

## Versions

- Minecraft 26.3
- NeoForge 26.3.0.117+

## Build

```bash
export JAVA_HOME=... # JDK 25
./gradlew build
```

Jar output: `build/libs/portablemegachest-1.0.0.jar`
