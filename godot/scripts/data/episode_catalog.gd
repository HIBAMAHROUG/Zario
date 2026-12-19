class_name EpisodeCatalog
extends RefCounted

const EPISODE_COUNT: int = 20
const THEME_IDS: Array[StringName] = [
	&"matmata",
	&"desert",
	&"salt_lakes",
	&"fortress",
]
const BOSS_IDS_BY_EPISODE: Dictionary = {
	5: &"giant_scorpion",
	10: &"salt_witch",
	15: &"salt_witch",
	20: &"evil_emperor",
}
const BASE_BODY_COLUMNS: int = 90
const COLUMNS_PER_EPISODE: int = 6
const BOSS_ARENA_COLUMNS: int = 22
const REGULAR_END_COLUMNS: int = 6


static func is_valid_episode(episode_id: int) -> bool:
	return episode_id >= 1 and episode_id <= EPISODE_COUNT


static func theme_for_episode(episode_id: int) -> StringName:
	if not is_valid_episode(episode_id):
		return &""
	return THEME_IDS[int((episode_id - 1) / 5)]


static func boss_id_for_episode(episode_id: int) -> StringName:
	return BOSS_IDS_BY_EPISODE.get(episode_id, &"")


static func boss_health_for_episode(episode_id: int) -> int:
	if boss_id_for_episode(episode_id).is_empty():
		return 0
	return 4 + int(episode_id / 5)


static func body_columns(episode_id: int) -> int:
	if not is_valid_episode(episode_id):
		return 0
	return BASE_BODY_COLUMNS + episode_id * COLUMNS_PER_EPISODE


static func arena_columns(episode_id: int) -> int:
	if not is_valid_episode(episode_id):
		return 0
	return BOSS_ARENA_COLUMNS if not boss_id_for_episode(episode_id).is_empty() else REGULAR_END_COLUMNS


static func total_columns(episode_id: int) -> int:
	return body_columns(episode_id) + arena_columns(episode_id)


static func arena_start_column(episode_id: int) -> int:
	return body_columns(episode_id) if not boss_id_for_episode(episode_id).is_empty() else -1


static func exit_flag_column(episode_id: int) -> int:
	return total_columns(episode_id) - 3 if is_valid_episode(episode_id) else -1