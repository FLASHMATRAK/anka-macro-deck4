package com.ankatuber.ankamacropad

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("anka", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AnkaTheme {
                AnkaApp(
                    initialConfig = ConnectionConfig(
                        host = prefs.getString("host", "192.168.1.18") ?: "192.168.1.18",
                        port = prefs.getInt("port", 5000),
                        mode = prefs.getString("mode", "wifi") ?: "wifi"
                    ),
                    onSaveConfig = { config ->
                        prefs.edit()
                            .putString("host", config.host)
                            .putInt("port", config.port)
                            .putString("mode", config.mode)
                            .apply()
                    },
                    onStartEdge = {
                        if (Settings.canDrawOverlays(this)) {
                            ContextCompat.startForegroundService(
                                this,
                                Intent(this, EdgeService::class.java)
                            )
                        } else {
                            startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName")
                                )
                            )
                        }
                    }
                )
            }
        }
    }
}
