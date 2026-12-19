extends SceneTree

const SaveServiceScript = preload("res://scripts/autoload/save_service.gd")
const ThemeAssetCatalogScript = preload("res://scripts/data/theme_asset_catalog.gd")

var _failures: int = 0


func _initialize() -> void:
	_test_character_inventory_and_unlocks()
	_test_episode_structure()
	_test_theme_asset_contract()
	_test_progression_rules()
	_test_theme_assets()
	_test_save_round_trip()
	if _failures == 0:
		print("PASS: all SuperZario baseline tests")
	quit(1 if _failures > 0 else 0)


func _test_character_inventory_and_unlocks() -> void:
	var characters: Array = CharacterCatalog.all()
	_check(characters.size() == 9, "the character roster contains nine entries")
	var expected_unlocks: Array[int] = [1, 3, 6, 9, 12, 14, 16, 18, 20]
	for index: int in range(mini(characters.size(), expected_unlocks.size())):
		_check(characters[index].unlock_episode == expected_unlocks[index], "character unlock episode %d" % index)
	_check(CharacterCatalog.available(1).size() == 1, "only Zario is available at a new save")


func _test_episode_structure() -> void:
	_check(EpisodeCatalog.EPISODE_COUNT == 20, "there are twenty episodes")
	_check(EpisodeCatalog.theme_for_episode(1) == &"matmata", "episodes 1-5 use the Matmata theme")
	_check(EpisodeCatalog.boss_id_for_episode(1).is_empty(), "episode 1 has no boss")
	_check(EpisodeCatalog.boss_id_for_episode(5) == &"giant_scorpion", "the Scorpion Giant remains in episode 5")
	_check(EpisodeCatalog.boss_id_for_episode(10) == &"salt_witch", "episode 10 boss is retained")
	_check(EpisodeCatalog.boss_id_for_episode(15) == &"salt_witch", "episode 15 boss is retained")
	_check(EpisodeCatalog.boss_id_for_episode(20) == &"evil_emperor", "episode 20 boss is retained")
	_check(EpisodeCatalog.body_columns(5) == 120, "episode 5 keeps the original body-length rule")
	_check(EpisodeCatalog.arena_start_column(5) == 120, "episode 5 boss arena begins after its body")
	_check(EpisodeCatalog.total_columns(5) == 142, "episode 5 retains a 22-column boss arena")


func _test_theme_asset_contract() -> void:
	_check(ThemeAssetCatalogScript.background_key(&"matmata") == &"matmata_placeholder", "Matmata has a stable background key")
	_check(ThemeAssetCatalogScript.background_key(&"matmata") == &"matmata_placeholder", "Matmata background resolves by stable key")
	_check(ThemeAssetCatalogScript.background_key(&"desert") == &"desert_placeholder", "desert has a stable background key")
	_check(ThemeAssetCatalogScript.background_key(&"salt_lakes") == &"salt_lakes_placeholder", "salt lakes has a stable background key")
	_check(ThemeAssetCatalogScript.background_key(&"fortress") == &"fortress_placeholder", "fortress has a stable background key")


func _test_progression_rules() -> void:
	_check(ProgressionRules.stars_for_run(false, 3) == 0, "defeat awards zero stars")
	_check(ProgressionRules.stars_for_run(true, 1) == 1, "one remaining life awards one star")
	_check(ProgressionRules.stars_for_run(true, 3) == 3, "three remaining lives award three stars")
	_check(ProgressionRules.unlocked_after_victory(1, 5) == 6, "victory unlocks the following episode")
	_check(ProgressionRules.unlocked_after_victory(20, 20) == 20, "episode unlock is capped at twenty")


func _test_theme_assets() -> void:
	_check(ThemeAssetCatalogScript.background_path(&"matmata", 0).ends_with("matmata_village.png"), "Matmata village variant uses its normalized filename")
	_check(ThemeAssetCatalogScript.background_path(&"matmata", 1).ends_with("matmata_oasis.png"), "Matmata oasis variant uses its normalized filename")
	_check(ThemeAssetCatalogScript.background_path(&"matmata", 2).ends_with("matmata_sunset.png"), "Matmata sunset variant uses its normalized filename")
	_check(ThemeAssetCatalogScript.background_path(&"unknown_theme") == "", "unknown themes have no asset path")
	_check(ThemeAssetCatalogScript.texture(&"matmata", 0) != null, "Matmata village source loads as a texture")


func _test_save_round_trip() -> void:
	const test_path: String = "user://superzario_baseline_test.cfg"
	DirAccess.remove_absolute(ProjectSettings.globalize_path(test_path))
	var saves = SaveServiceScript.new(test_path)
	_check(saves.unlocked_episode == 1, "a missing save starts at episode one")
	_check(saves.complete_episode(5, 3, 7) == OK, "episode completion writes successfully")
	var reopened = SaveServiceScript.new(test_path)
	_check(reopened.unlocked_episode == 6, "unlocked episode persists")
	_check(reopened.best_stars(5) == 3, "best stars persist")
	_check(reopened.total_coins == 7, "total coins persist")
	_check(reopened.complete_episode(5, 1, 2) == OK, "replaying a completed episode saves")
	_check(reopened.best_stars(5) == 3, "replay cannot reduce the best stars")
	_check(reopened.total_coins == 9, "replay rewards add to the coin total")
	saves.free()
	reopened.free()
	DirAccess.remove_absolute(ProjectSettings.globalize_path(test_path))


func _check(condition: bool, description: String) -> void:
	if condition:
		return
	_failures += 1
	push_error("FAIL: " + description)