class_name ThemeBackground
extends TextureRect

const FALLBACK_COLORS: Dictionary = {
	&"matmata": Color("#B56C42"),
	&"desert": Color("#D29A58"),
	&"salt_lakes": Color("#77AAB4"),
	&"fortress": Color("#514762"),
}

@export var theme_id: StringName = &"matmata"
@export_range(0, 2, 1) var variant: int = 0


func _ready() -> void:
	refresh()


func apply_theme(new_theme_id: StringName) -> void:
	theme_id = new_theme_id
	refresh()


func refresh() -> void:
	texture = ThemeAssetCatalog.texture(theme_id, variant)
	stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	expand_mode = TextureRect.EXPAND_FIT_WIDTH_PROPORTIONAL
	modulate = Color.WHITE

	if texture == null:
		visible = true
		var fallback := get_node_or_null("FallbackColor") as ColorRect
		if fallback != null:
			fallback.color = FALLBACK_COLORS.get(theme_id, Color("#6B4423"))
			fallback.visible = true
	else:
		visible = true
		var fallback := get_node_or_null("FallbackColor") as ColorRect
		if fallback != null:
			fallback.visible = false
