package com.ankatuber.ankamacropad

data class MacroButton(
    val id: String,
    val name: String,
    val type: String,
    val value: Any?,
    val icon: String? = null,
    val subtitle: String? = null
)
