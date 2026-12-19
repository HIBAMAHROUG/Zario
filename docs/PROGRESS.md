# SUPERZARIO Godot Migration Progress

## Current status

Phase 1 is complete. The Godot project imports with Godot 4.3, baseline tests pass cleanly, and gameplay implementation can begin in Phase 2.

## Completed

- Audited the Android/Kotlin source, report, resources, Gradle configuration, and repository state.
- Confirmed 20 episodes; themes are episodes 1-5 Matmata, 6-10 desert, 11-15 salt lakes, and 16-20 fortress.
- Confirmed canonical boss episodes: 5 Scorpion Giant, 10 and 15 Salt Witch, 20 Evil Emperor. Episode 1 has no boss.
- Captured all nine character unlock thresholds and original ability parameters in typed `.tres` resources.
- Added Godot 4 project configuration with a 1280 x 720 landscape design viewport and autoload service registration.
- Added progression rules, a versioned `ConfigFile` save service, session coordinator, and independent music/effects service.
- Added baseline tests for character unlocks, episode structure, progression, and save round trips.
- Added a comprehensive `MIGRATION_AUDIT.md` covering source architecture, mechanics, assets, risks, and phase structure.
- Added a reusable Godot theme background scene/catalog with stable Matmata, desert, salt-lakes, and fortress asset keys and a themed fallback.
- Integrated three real Matmata background PNGs as village, oasis, and sunset variants. The bootstrap scene now displays the Matmata village variant, and the catalog provides stable variant selection from 0-2.
- Added baseline texture-path coverage for all three Matmata variants; native rerun is pending because the temporary Godot runtime is unavailable and external DNS resolution is currently blocked.
- The chat-attached Matmata images remain reference material only; their source PNG/JPEG files were not available to copy into the repository, so no visual asset ownership has been inferred.
- Audited assets: no source sprite/texture/font/animation files and no audio files were found; Android visuals are Canvas primitives and audio is generated tones with optional missing resources.
- Added original temporary placeholder SVGs, an asset inventory, Android export/signing guidance, and Godot build-output ignore rules.

## Remaining work

- Complete and validate the final Android export preset with matching export templates and signing configuration.
- Complete external reference-device APK installation and gameplay verification.
- Phase 2: player `CharacterBody2D`, collisions, buffering/coyote time, touch input, abilities, enemies/boss contracts, projectiles, coins, traps, and destructible blocks.
- Phase 3: deterministic generator and the complete Matmata slice, including the Episode 5 boss and locked exit.
- Phase 4: progression UI flows, retry/defeat handling, and persistence migration/version handling.
- Phase 5: menus, HUD, pause/results, audio settings persistence, Android back/lifecycle, responsive layout, and licensed art/audio.
- Phase 6: automated/runtime QA, Android export, reference-device performance, and APK install/playthrough verification.

## Known issues and verification limits

- Existing Android debug build passed before and after the Godot foundation slice: `./gradlew :app:assembleDebug`.
- Editor diagnostics reported no errors for the initial GDScript foundation files.
- Godot 4.3 was downloaded temporarily and successfully imported the project in headless mode.
- The baseline suite passed with `Godot_v4.3-stable_linux.x86_64 --headless --path . --script res://tests/run_baseline_tests.gd`.
- The baseline suite initially leaked temporary `SaveService` Node instances; test cleanup now frees those nodes and verbose headless validation exits cleanly.
- No Android APK has been exported or tested on a reference device. No device acceptance is claimed.
- Final Matmata PNG variants are present and wired: village, oasis, and sunset. Native Godot rerun/import verification remains pending until the temporary runtime can be restored.
- Exact Kotlin RNG parity is intentionally not required. The Godot generator must use a reproducible configured seed and preserve the original episode/gameplay constraints.
- The pre-existing untracked `RAPPORT_TECHNIQUE.md` was not modified.