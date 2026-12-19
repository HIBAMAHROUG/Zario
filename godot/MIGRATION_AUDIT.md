# SUPERZARIO Migration Audit

## Existing Kotlin Architecture

The original application is a compact Android/Kotlin game:

- `MainActivity`: main menu and reset/quit actions.
- `EpisodeActivity`: episode and character selection.
- `GameActivity`: game lifecycle, overlays, music, and save completion.
- `GameView`: fixed-step 60 Hz simulation, input, Canvas rendering, collision rules, enemies, projectiles, and game completion.
- `GameGLView`: Episode 1-only prototype GLES2 renderer.
- `Level`: deterministic level data and the Java `Random`-based generator.
- `Physics`: axis-separated grid collision resolution.
- `Entities`: player-adjacent bodies, enemies, bosses, and projectiles.
- `Support`: character registry, story text, save service, and generated/optional audio.

The current Android debug build is known to assemble successfully. It was not a Godot runtime and has no automated test suite.

## Gameplay Mechanics

- The player starts with three lives.
- Physics uses a 60 Hz fixed accumulator and 12-row grid coordinates.
- Gravity is 40 units/s², the terminal vertical velocity is 25 units/s, and a jump starts at 16 units/s.
- Horizontal movement normally uses 6 units/s; X moves at 7.5 units/s.
- A character can be thrown off the grid and respawn at the latest safe ground position with invulnerability.
- Spikes and enemies damage the player.
- Stomping enemies damages them and rebounds the player.
- Friendly projectiles damage enemies; hostile projectiles damage or salt-freeze the player unless protected.
- Coins are collected by grid intersection. Ordinary enemies award 2 coins; bosses award 50.
- Victory awards 1-3 stars based on lives remaining; defeat awards zero.
- A boss must die before the finish flag becomes active.

The original report and source agree that jump buffering and coyote time are not implemented in Kotlin. They are required features for the Godot migration.

## Character Inventory

| Character | Unlock | Original ability |
|---|---:|---|
| Zario | 1 | Stone projectile, 0.45 s cooldown |
| Yazir | 3 | 1.12 jump multiplier, extra jump, special jump, 1.2 s cooldown |
| X | 6 | 1.25 move speed, 0.20 s dash, invulnerability, 1 s cooldown |
| Le Boxeur | 9 | Melee hit that breaks bricks, 0.18 s action, 0.45 s cooldown |
| La Vache | 12 | Solid/protective form for 2 s, 3.5 s cooldown |
| Nahla | 14 | Flame projectile at 14 units/s, 0.28 s cooldown |
| Amine | 16 | Shield/solid form for 1.8 s, 3 s cooldown |
| Samira | 18 | Hammer-style melee and brick destruction, 0.28 s action, 0.7 s cooldown |
| Rayan | 20 | 0.32 s dash, brief invulnerability, 0.75 s cooldown |

## Enemy and Boss Inventory

Ordinary enemies are scorpion, serpent, and emperor soldier, plus bat enemies from episode 11. The original boss kinds are:

- Episode 5: Giant Scorpion.
- Episode 10: Salt Witch.
- Episode 15: Salt Witch, with stronger health and behavior from the existing boss system.
- Episode 20: Evil Emperor.

Episode 1 has no boss and must remain playable as a normal episode.

## Level Structure

- 12 rows per level.
- Base body length: `90 + 6 * episode` columns.
- Boss episodes add 22 columns; regular episodes add 6.
- Start column is 10 for generated hazards, with an arena start at the body boundary for boss episodes.
- Exit is `total_columns - 3`.
- Bosses are placed 8 columns before the end of the boss arena.
- Themes are Matmata, desert, salt lakes, and fortress in groups of five episodes.
- Episodes 11+ add bats; episodes 16+ add emperor soldiers.
- Gap width and enemy difficulty increase at the original episode thresholds.

The Godot generator must be deterministic and testable. Kotlin Java `Random` parity is not required.

## Progression and Persistence

The original save stores:

- Maximum unlocked episode; default 1.
- Total coins; default 0.
- Best stars for each episode; default 0.
- Reset of all progress.

The Godot migration adds a save schema version and normalizes malformed values. It must preserve the original unlock thresholds and episode star/coin semantics.

## Asset Inventory

No reusable source sprites, textures, animations, fonts, or raw audio files were found in `app/src/main/res/` or tracked Kotlin render code. Characters, enemies, bosses, environments, and effects are rendered procedurally with Android Canvas primitives. Raw audio is empty; only `ToneGenerator` tones and optional missing music resource lookups exist.

The migration therefore uses project-owned temporary SVG placeholders only. Placeholder dimensions and names are replaceable independently of gameplay scripts. No third-party copyrighted assets are included.

## Migration Risks

1. Godot physics and Android grid collision can differ; collision invariants need automated tests.
2. Boss/exit logic can be accidentally duplicated; reuse a shared boss contract and exit state.
3. Character abilities vary substantially; data must not hardcode unlock or damage policy into UI code.
4. Procedural generation must remain seed-stable across restarts and platforms.
5. Mobile controls need safe areas, multi-touch isolation, and Android lifecycle handling.
6. Save format must be versioned and migration-safe.
7. Placeholder art must not become behavior-coupled.
8. Godot APK acceptance cannot be claimed until actual device testing.

## Proposed Godot Directory Structure

```text
godot/
  project.godot
  scenes/
  scripts/
    autoload/
    data/
    gameplay/
    actors/
    ui/
  data/
    characters/
    episodes/
  assets/
    placeholders/
    licensed/
  tests/
  MIGRATION_AUDIT.md
  ASSET_INVENTORY.md
  ANDROID_EXPORT.md
```

## Phase Plan

1. Repository audit and foundation: complete.
2. Core gameplay: `CharacterBody2D`, movement, jumping, coyote time, buffering, abilities, enemy/boss contracts, objects, and projectiles.
3. Matmata: deterministic generation, reusable level composition, three enemy types, Episode 5 Scorpion Giant, and gated exit.
4. Progression: lives, characters, stars, coins, unlocks, save/retry/defeat handling.
5. UI, audio, and mobile: menus, character selection, HUD, overlays, settings, back/lifecycle, and responsive controls.
6. QA and release: tests, Android export, APK install, gameplay progression, profiling, and actual device verification.
