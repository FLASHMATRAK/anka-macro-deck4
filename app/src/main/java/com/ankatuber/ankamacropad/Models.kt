package com.ankatuber.ankamacropad

data class MacroButton(
    val id: String,
    val name: String,
    val type: String,
    val value: Any? = null,
    val icon: String? = null,
    val subtitle: String? = null
)

data class Profile(
    val id: String,
    val name: String
)

data class ConnectionConfig(
    val host: String = "192.168.1.18",
    val port: Int = 5000,
    val mode: String = "wifi"
)
