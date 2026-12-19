class_name CharacterCatalog
extends RefCounted

const CHARACTERS: Array[CharacterDefinition] = [
	preload("res://data/characters/zario.tres"),
	preload("res://data/characters/yazir.tres"),
	preload("res://data/characters/x.tres"),
	preload("res://data/characters/boxer.tres"),
	preload("res://data/characters/cow.tres"),
	preload("res://data/characters/nahla.tres"),
	preload("res://data/characters/amine.tres"),
	preload("res://data/characters/samira.tres"),
	preload("res://data/characters/rayan.tres"),
]
const STARTING_LIVES: int = 3
const BASE_MOVE_SPEED: float = 6.0
const BASE_JUMP_SPEED: float = 16.0


static func get_starting_character() -> CharacterDefinition:
	return find_by_id(&"zario")


static func all() -> Array[CharacterDefinition]:
	return CHARACTERS.duplicate()


static func find_by_id(character_id: StringName) -> CharacterDefinition:
	for definition: CharacterDefinition in CHARACTERS:
		if definition.id == character_id:
			return definition
	return null


static func available(max_unlocked_episode: int) -> Array[CharacterDefinition]:
	var result: Array[CharacterDefinition] = []
	for definition: CharacterDefinition in CHARACTERS:
		if max_unlocked_episode >= definition.unlock_episode:
			result.append(definition)
	return result