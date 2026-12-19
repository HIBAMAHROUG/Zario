extends Node

signal episode_started(episode_id: int, character_id: StringName)
signal episode_finished(episode_id: int, won: bool, stars: int, coins: int)

var current_episode_id: int = 1
var selected_character_id: StringName = &"zario"
var run_active: bool = false


func start_episode(episode_id: int, character_id: StringName) -> bool:
	if not EpisodeCatalog.is_valid_episode(episode_id) or episode_id > SaveService.unlocked_episode:
		return false
	var character: CharacterDefinition = CharacterCatalog.find_by_id(character_id)
	if not ProgressionRules.character_is_unlocked(character, SaveService.unlocked_episode):
		return false

	current_episode_id = episode_id
	selected_character_id = character_id
	run_active = true
	episode_started.emit(current_episode_id, selected_character_id)
	return true


func finish_episode(won: bool, lives_remaining: int, coins_collected: int) -> void:
	if not run_active:
		return
	run_active = false
	var stars: int = ProgressionRules.stars_for_run(won, lives_remaining)
	if won:
		SaveService.complete_episode(current_episode_id, lives_remaining, coins_collected)
	episode_finished.emit(current_episode_id, won, stars, maxi(coins_collected, 0))