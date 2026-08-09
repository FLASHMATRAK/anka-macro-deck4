package com.ankatuber.ankamacropad

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class ApiClient(private val config: ConnectionConfig) {

    private fun baseUrl(): String {
        val host = if (config.mode == "usb") "127.0.0.1" else config.host
        return "http://$host:${config.port}"
    }

    private fun request(method: String, path: String, body: String? = null): String {
        val connection = URL(baseUrl() + path).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 2500
        connection.readTimeout = 4000
        connection.setRequestProperty("Accept", "application/json")
        if (body != null) {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
        connection.disconnect()
        if (code !in 200..299) error("HTTP $code: $text")
        return text
    }

    fun health(): Boolean = try {
        request("GET", "/health")
        true
    } catch (_: Exception) {
        false
    }

    fun getButtons(): List<MacroButton> {
        val array = JSONArray(request("GET", "/buttons"))
        return buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                add(
                    MacroButton(
                        id = o.getString("id"),
                        name = o.optString("name", o.getString("id")),
                        type = o.optString("type", "key"),
                        value = when (val v = o.opt("value")) {
                            is JSONArray -> List(v.length()) { j -> v.getString(j) }
                            JSONObject.NULL -> null
                            else -> v
                        },
                        icon = o.optString("icon", null),
                        subtitle = o.optString("subtitle", null)
                    )
                )
            }
        }
    }

    fun getProfiles(): List<Profile> {
        val array = JSONArray(request("GET", "/profiles"))
        return buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                add(Profile(o.getString("id"), o.optString("name", o.getString("id"))))
            }
        }
    }

    fun press(id: String) {
        request("POST", "/press", JSONObject().put("id", id).toString())
    }

    fun saveButtons(buttons: List<MacroButton>) {
        val array = JSONArray()
        buttons.forEach {
            val o = JSONObject()
            o.put("id", it.id)
            o.put("name", it.name)
            o.put("type", it.type)
            when (val v = it.value) {
                is List<*> -> {
                    val a = JSONArray()
                    v.forEach { item -> a.put(item) }
                    o.put("value", a)
                }
                null -> o.put("value", JSONObject.NULL)
                else -> o.put("value", v)
            }
            if (!it.icon.isNullOrBlank()) o.put("icon", it.icon)
            if (!it.subtitle.isNullOrBlank()) o.put("subtitle", it.subtitle)
            array.put(o)
        }
        request("PUT", "/buttons", array.toString())
    }

    fun activateProfile(id: String) {
        request("POST", "/profile", JSONObject().put("id", id).toString())
    }
}
