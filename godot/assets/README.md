# Asset Pipeline

Gameplay scenes should reference assets through stable keys and exported resource fields, not hard-coded file paths in gameplay rules. Replacing a placeholder should preserve the asset key, import settings, and intended canvas size.

Temporary SVGs in `placeholders/` are original project-owned shapes, not final character, enemy, or environment art. Actor placeholders use a 128 x 128 canvas; coin and tile placeholders use 64 x 64. Character-specific visuals are selected with `CharacterDefinition.visual_key`.

## Episode backgrounds

Theme backgrounds use `scripts/environment/theme_background.gd` and `scenes/environment/theme_background.tscn`. Gameplay should select themes by episode ID; it must not reference asset files directly.

Place owned, licensed, 16:9-or-wider images at:

- `assets/environments/matmata/matmata_village.png`
- `assets/environments/matmata/matmata_oasis.png`
- `assets/environments/matmata/matmata_sunset.png`
- `assets/environments/desert/desert_background.png`
- `assets/environments/salt_lakes/salt_lakes_background.png`
- `assets/environments/fortress/fortress_background.png`

The three Matmata reference variants are integrated by filename and selectable through the background scene's `variant` property. Preserve source rights and record the license for every final background.

Audio is loaded as `AudioStream` resources through `AudioService`. Music and sound effect settings remain independent. Add only owned or appropriately licensed recordings and record their source and license in this directory before shipping.