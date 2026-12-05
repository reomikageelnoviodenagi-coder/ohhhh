# The Stalker – Minecraft Forge 1.20.1 horror mod

A relentless serial stalker that hunts **you**. Every player gets their own stalker (multiplayer ready).

## Building (Forge 1.20.1, Java 17)
1. Download the official **Forge MDK for 1.20.1 (47.3.x)** from files.minecraftforge.net.
2. Copy the MDK's `gradlew`, `gradlew.bat` and `gradle/` folder into this project folder
   (this project ships `build.gradle`, `settings.gradle`, `gradle.properties` and `src/`).
3. Run `./gradlew build` (Windows: `gradlew build`). The jar is in `build/libs/stalkermod-1.20.1-1.0.0.jar`.
4. Test in dev: `./gradlew runClient`.
5. Put the jar in the `mods` folder of every client AND the server (same version on both).

## How the stalker behaves
| Phase | What it does |
|-------|--------------|
| **Stalk** | Appears 28-40 blocks behind you, out of sight. Stares at you. Only creeps closer while you are NOT looking. Freezes when watched, "blinks out" and reappears behind you if you stare too long. If you get near it, or the timer ends, the hunt starts. |
| **Hunt** | Sprint chase, leaps at you when it gets within a few blocks (lunge), opens/breaks wooden doors, teleports back onto your trail if you outrun it or it cannot path to you. Heartbeat, chase music, camera tremors and Darkness pulses build as it closes in. A hit triggers a full-screen jumpscare. |
| **Retreat** | If you hurt it (20% chance) or use a **Banishing Charm** it turns invisible and withdraws, then returns to stalk you again with a shorter stalk phase. |

Sleep is not safe: if it is nearby when you get into bed it wakes you with a scare (once every 2 minutes, configurable).

Escalation: each encounter shortens the next stalk phase (stored on the player, survives death and restarts).
Death or logout removes the stalker; a new one comes after `respawnDelaySeconds`.

## Scares (sent only to the haunted player)
* **FULL** – full-screen image + scream, flash, camera shake, FOV punch (on hits; always on a lethal hit, also shown over the death screen)
* **STING** – short image flicker + sting when the hunt begins
* **STATIC** – glitch static when you first see it
* **TREMOR** – shake + dark vignette when it is right behind you

## Items
* **Banishing Charm** – right-click to send your stalker away (default 90 s). Crafted: gold ingots + eye of ender (` G / GEG / G `), drops from the stalker.
* **Stalker Spawn Egg** – creative tab (adopts the nearest player).

## Commands (OP level 2)
`/stalker spawn [player]`, `/stalker remove [player]`, `/stalker hunt [player]`, `/stalker reset [player]`,
`/stalker status [player]`, `/stalker scare <player> <full|sting|static|tremor>`

## Config
* `config/stalkermod-common.toml` (per server/world): delays, distances, speed, damage, health, night-only, creative targeting, door breaking, etc.
* `config/stalkermod-client.toml` (per player): turn off images, flashing effects or screen shake (photosensitivity), scare volume.

Languages: English and Spanish (es_es).

## Replacing the placeholder art/sounds
All assets are procedurally generated placeholders. Drop in your own files with the same names:
* `assets/stalkermod/textures/gui/jumpscare_0.png … jumpscare_2.png` (1024x576 recommended)
* `assets/stalkermod/textures/entity/stalker.png` (64x64 player-skin layout) and `stalker_eyes.png` (glow layer)
* `assets/stalkermod/sounds/*.ogg` (mono Ogg Vorbis)
More images: add `jumpscare_3.png`, then raise `IMAGE_VARIANTS` in `ClientScareHandler`.
Regenerate the placeholders any time with `python3 tools/gen_assets.py`.


## Windows / TLauncher quick build

This is a **Java Forge mod project**, not a JavaScript mod. To create the normal installable `.jar`:

1. Use a **Forge 1.20.1** profile (Forge 47.3.0) in TLauncher.
2. Install **Java JDK 17** and **Gradle 8.x** on Windows.
3. Double-click `build-for-windows.bat` in this folder. The first build needs internet access to download ForgeGradle/Minecraft dependencies.
4. Copy `build\libs\stalkermod-1.20.1-1.0.0.jar` into your Minecraft `mods` folder.
5. Launch the Forge 1.20.1 profile. Do not put the source folder or this ZIP in `mods`; only the generated JAR goes there.
