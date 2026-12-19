class_name CharacterDefinition
extends Resource

@export var id: StringName
@export var display_name: String
@export_range(1, 20, 1) var unlock_episode: int = 1
@export var ability_id: StringName
@export var ability_label: String
@export_multiline var ability_description: String
@export var visual_key: StringName
@export_range(0.0, 10.0, 0.01) var action_cooldown_seconds: float = 0.0
@export_range(0.1, 4.0, 0.01) var move_speed_multiplier: float = 1.0
@export_range(0.1, 4.0, 0.01) var jump_multiplier: float = 1.0
@export_range(0, 3, 1) var extra_jumps: int = 0
@export_range(0.0, 5.0, 0.01) var ability_duration_seconds: float = 0.0
@export_range(0.0, 5.0, 0.01) var dash_duration_seconds: float = 0.0
@export_range(0.0, 5.0, 0.01) var invulnerability_seconds: float = 0.0
@export_range(0.0, 40.0, 0.1) var projectile_speed: float = 0.0
@export var breaks_blocks: bool = false
@export var blocks_hostile_projectiles: bool = false