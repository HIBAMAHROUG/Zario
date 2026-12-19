extends Node

signal audio_settings_changed

const EFFECT_PLAYER_COUNT: int = 8

var music_enabled: bool = true
var effects_enabled: bool = true
var music_volume_db: float = -6.0
var effects_volume_db: float = -3.0

var _music_player: AudioStreamPlayer
var _effect_players: Array[AudioStreamPlayer] = []
var _next_effect_player: int = 0


func _ready() -> void:
	_music_player = AudioStreamPlayer.new()
	_music_player.name = "MusicPlayer"
	add_child(_music_player)
	for player_index: int in range(EFFECT_PLAYER_COUNT):
		var player := AudioStreamPlayer.new()
		player.name = "EffectPlayer%d" % player_index
		add_child(player)
		_effect_players.append(player)
	_apply_music_settings()
	_apply_effect_settings()


func play_music(stream: AudioStream) -> void:
	if stream == null or not music_enabled or _music_player == null:
		return
	_music_player.stream = stream
	_music_player.play()


func stop_music() -> void:
	if _music_player != null:
		_music_player.stop()


func play_effect(stream: AudioStream) -> void:
	if stream == null or not effects_enabled or _effect_players.is_empty():
		return
	var player: AudioStreamPlayer = _effect_players[_next_effect_player]
	_next_effect_player = (_next_effect_player + 1) % _effect_players.size()
	player.stream = stream
	player.play()


func set_music_settings(enabled: bool, volume_db: float) -> void:
	music_enabled = enabled
	music_volume_db = clampf(volume_db, -40.0, 6.0)
	_apply_music_settings()
	audio_settings_changed.emit()


func set_effect_settings(enabled: bool, volume_db: float) -> void:
	effects_enabled = enabled
	effects_volume_db = clampf(volume_db, -40.0, 6.0)
	_apply_effect_settings()
	audio_settings_changed.emit()


func _apply_music_settings() -> void:
	if _music_player == null:
		return
	_music_player.volume_db = music_volume_db
	_music_player.stream_paused = not music_enabled


func _apply_effect_settings() -> void:
	for player: AudioStreamPlayer in _effect_players:
		player.volume_db = effects_volume_db