# Original Asset Inventory

Audit source: `app/src/main/res/` and `app/src/main/java/com/zario/game/`.

| Asset category | Existing reusable assets | Current source representation | Godot migration action |
|---|---|---|---|
| Character sprites | None found | Characters are drawn from Android Canvas primitives in `GameView.kt` | Temporary keyed SVG placeholders; replace with original commissioned/owned art |
| Enemy and boss sprites | None found | Enemies and bosses are Canvas paths and shapes in `GameView.kt` | Temporary enemy placeholder; separate keyed assets/animations can replace it |
| Tiles/environment | None found | Theme palettes, hills, clouds, Matmata homes, tiles, and traps are drawn in code | Temporary tile placeholder; build environment art as modular theme assets |
| UI graphics/fonts | No external image/font assets found | Native Android layouts and Canvas text | Rebuild UI in Godot; choose licensed/original fonts before release |
| Matmata background references | Three chat-attached reference images were visible but no source files were exposed to the workspace | No existing production image asset | Added stable environment directories and a replaceable `ThemeBackground` scene; copy the owned/licensed PNG to `assets/environments/matmata/matmata_background.png` before a visual release |
| Audio | No files in `app/src/main/res/raw/` | `ToneGenerator`; optional `music_theme_1` to `music_theme_4` lookup | `AudioService` accepts streams; acquire and license audio before production |
| Animation/particles | No animation or particle files found | Small procedural Canvas movement effects | Implement Godot animation/effects after core mechanics; replaceable resource references |

The temporary SVGs in `assets/placeholders/` are project-owned, generic migration scaffolding only. They are not final SuperZario character designs. No third-party copyrighted art or audio has been introduced.