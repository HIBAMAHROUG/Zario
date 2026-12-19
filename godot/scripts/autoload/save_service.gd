extends Node

const SAVE_VERSION: int = 1
const DEFAULT_SAVE_PATH: String = "user://superzario_save.cfg"

var _storage_path: String
var _progress: Dictionary


func _init(storage_path: String = DEFAULT_SAVE_PATH) -> void:
	_storage_path = storage_path
	_progress = _read_progress()


var unlocked_episode: int:
	get:
		return int(_progress.get("unlocked_episode", 1))


var total_coins: int:
	get:
		return int(_progress.get("total_coins", 0))


func best_stars(episode_id: int) -> int:
	if not EpisodeCatalog.is_valid_episode(episode_id):
		return 0
	var stars: Dictionary = _progress.get("best_stars", {})
	return int(stars.get(str(episode_id), 0))


func progress_snapshot() -> Dictionary:
	return _progress.duplicate(true)


func complete_episode(episode_id: int, lives_remaining: int, coins_gained: int) -> Error:
	if not EpisodeCatalog.is_valid_episode(episode_id) or lives_remaining <= 0:
		return ERR_INVALID_PARAMETER

	var awarded_stars: int = ProgressionRules.stars_for_run(true, lives_remaining)
	var stars: Dictionary = _progress.get("best_stars", {}).duplicate(true)
	stars[str(episode_id)] = maxi(int(stars.get(str(episode_id), 0)), awarded_stars)
	_progress["best_stars"] = stars
	_progress["unlocked_episode"] = ProgressionRules.unlocked_after_victory(unlocked_episode, episode_id)
	_progress["total_coins"] = total_coins + maxi(coins_gained, 0)
	return _write_progress()


func reset_progress() -> Error:
	_progress = _default_progress()
	return _write_progress()


func reload() -> void:
	_progress = _read_progress()


func _read_progress() -> Dictionary:
	var config := ConfigFile.new()
	if config.load(_storage_path) != OK:
		return _default_progress()
	if int(config.get_value("meta", "version", 0)) != SAVE_VERSION:
		return _default_progress()

	var stored_stars: Variant = config.get_value("progress", "best_stars", {})
	var normalized_stars: Dictionary = {}
	for episode_id: int in range(1, EpisodeCatalog.EPISODE_COUNT + 1):
		var value: int = 0
		if stored_stars is Dictionary:
			value = clampi(int(stored_stars.get(str(episode_id), 0)), 0, 3)
		normalized_stars[str(episode_id)] = value

	return {
		"unlocked_episode": clampi(int(config.get_value("progress", "unlocked_episode", 1)), 1, EpisodeCatalog.EPISODE_COUNT),
		"total_coins": maxi(int(config.get_value("progress", "total_coins", 0)), 0),
		"best_stars": normalized_stars,
	}


func _write_progress() -> Error:
	var config := ConfigFile.new()
	config.set_value("meta", "version", SAVE_VERSION)
	config.set_value("progress", "unlocked_episode", unlocked_episode)
	config.set_value("progress", "total_coins", total_coins)
	config.set_value("progress", "best_stars", _progress.get("best_stars", {}))
	return config.save(_storage_path)


func _default_progress() -> Dictionary:
	var stars: Dictionary = {}
	for episode_id: int in range(1, EpisodeCatalog.EPISODE_COUNT + 1):
		stars[str(episode_id)] = 0
	return {
		"unlocked_episode": 1,
		"total_coins": 0,
		"best_stars": stars,
	}