class_name ProgressionRules
extends RefCounted


static func stars_for_run(won: bool, lives_remaining: int) -> int:
	if not won:
		return 0
	return clampi(lives_remaining, 1, 3)


static func unlocked_after_victory(current_max_episode: int, completed_episode: int) -> int:
	if not EpisodeCatalog.is_valid_episode(completed_episode):
		return clampi(current_max_episode, 1, EpisodeCatalog.EPISODE_COUNT)
	return clampi(maxi(current_max_episode, completed_episode + 1), 1, EpisodeCatalog.EPISODE_COUNT)


static func character_is_unlocked(definition: CharacterDefinition, max_unlocked_episode: int) -> bool:
	return definition != null and max_unlocked_episode >= definition.unlock_episode