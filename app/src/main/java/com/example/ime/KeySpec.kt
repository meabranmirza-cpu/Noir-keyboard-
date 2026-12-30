package com.example.ime

enum class KeyType {
    CHAR,
    SHIFT,
    BACKSPACE,
    MODE_SWITCH,
    GLOBE,
    EMOJI,
    MIC,
    SPACE,
    RETURN,
    BANGLA_HASANTA,
    BANGLA_LAYER_SWITCH,
    DOT_COM
}

data class KeySpec(
    val id: String,
    val label: String,
    val output: String = label,
    val type: KeyType = KeyType.CHAR,
    val weight: Float = 1f,
    val alternates: List<String> = emptyList(),
    val targetMode: String? = null,
    val isDarkKey: Boolean = false
)
