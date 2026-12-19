class_name ThemeAssetCatalog
extends RefCounted

const DEFAULT_BACKGROUND: StringName = &"matmata_placeholder"

const BACKGROUND_KEYS_BY_THEME: Dictionary = {
	&"matmata": &"matmata_placeholder",
	&"desert": &"desert_placeholder",
	&"salt_lakes": &"salt_lakes_placeholder",
	&"fortress": &"fortress_placeholder",
}

const BACKGROUND_PATHS_BY_THEME: Dictionary = {
	&"matmata": [
		"res://assets/environments/matmata/matmata_village.png",
		"res://assets/environments/matmata/matmata_oasis.png",
		"res://assets/environments/matmata/matmata_sunset.png",
	],
	&"desert": ["res://assets/environments/desert/desert_background.png"],
	&"salt_lakes": ["res://assets/environments/salt_lakes/salt_lakes_background.png"],
	&"fortress": ["res://assets/environments/fortress/fortress_background.png"],
}

const PLACEHOLDER_PATH: String = "res://assets/placeholders/tile_placeholder.svg"


static func background_key(theme_id: StringName) -> StringName:
	return StringName(BACKGROUND_KEYS_BY_THEME.get(theme_id, DEFAULT_BACKGROUND))


static func background_path(theme_id: StringName, variant: int = 0) -> String:
	var configured_paths: Array = BACKGROUND_PATHS_BY_THEME.get(theme_id, [])
	if configured_paths.is_empty():
		return ""
	var index: int = clampi(variant, 0, configured_paths.size() - 1)
	var configured_path: String = configured_paths[index]
	if ResourceLoader.exists(configured_path):
		return configured_path
	return ""


static func texture(theme_id: StringName, variant: int = 0) -> Texture2D:
	var path: String = background_path(theme_id, variant)
	if path == "":
		return null
	var resource: Resource = ResourceLoader.load(path)
	return resource as Texture2D
