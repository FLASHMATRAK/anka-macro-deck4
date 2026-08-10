package com.ankatuber.ankamacropad

import android.app.*
import androidx.compose.runtime.Composable
import android.content.*
import android.graphics.PixelFormat
import android.os.*
import android.provider.Settings
import android.view.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*

class EdgeService : Service() {
    private lateinit var wm: WindowManager
    private var handleView: View? = null
    private var panelView: View? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var buttons = emptyList<MacroButton>()
    private var host = "192.168.1.18"
    private var port = 5000
    private var mode = "wifi"

    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences("anka", MODE_PRIVATE)
        host = prefs.getString("host", host) ?: host
        port = prefs.getInt("port", port)
        mode = prefs.getString("mode", mode) ?: mode
        startForeground(1001, notification())
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showHandle()
    }

    private fun notification(): Notification {
        val channelId = "anka_edge"
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, "ANKA Edge Panel", NotificationManager.IMPORTANCE_LOW)
            )
        }
        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("ANKA Macro Pad")
            .setContentText("Edge panel aktif")
            .setOngoing(true)
            .build()
    }

    private fun params(width: Int, height: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
        }

    private fun showHandle() {
        val handle = HandleView(this) { openPanel() }
        handleView = handle
        wm.addView(handle, params(dp(44), dp(120)))
    }

    private fun openPanel() {
        if (panelView != null) return
        scope.launch {
            val api = ApiClient(ConnectionConfig(host, port, mode))
            buttons = withContext(Dispatchers.IO) {
                try { api.getButtons() } catch (_: Exception) { emptyList() }
            }
            val compose = ComposeView(this@EdgeService)
            compose.setContent {
                AnkaTheme {
                    EdgePanel(
                        buttons = buttons,
                        onPress = { b ->
                            scope.launch { withContext(Dispatchers.IO) { api.press(b.id) } }
                        },
                        onClose = { closePanel() }
                    )
                }
            }
            panelView = compose
            wm.addView(compose, params(dp(230), dp(520)))
        }
    }

    private fun closePanel() {
        panelView?.let {
            wm.removeView(it)
            panelView = null
        }
    }

    override fun onDestroy() {
        closePanel()
        handleView?.let { wm.removeView(it) }
        handleView = null
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

private class HandleView(context: Context, private val onOpen: () -> Unit) :
    android.widget.TextView(context) {
    init {
        text = "‹"
        textSize = 28f
        setTextColor(android.graphics.Color.WHITE)
        gravity = Gravity.CENTER
        setBackgroundColor(android.graphics.Color.argb(215, 25, 15, 7))
        setOnClickListener { onOpen() }
    }
}

@Composable
private fun EdgePanel(
    buttons: List<MacroButton>,
    onPress: (MacroButton) -> Unit,
    onClose: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF170C05), Color(0xFF050505))
                ),
                RoundedCornerShape(26.dp)
            )
            .border(
                1.dp,
                Brush.verticalGradient(listOf(AnkaGold, AnkaRed)),
                RoundedCornerShape(26.dp)
            )
            .padding(10.dp)
    ) {
        Text("ANKA", color = AnkaGold, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Text("MACRO PAD", color = AnkaOrange, fontSize = 8.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(buttons) { b ->
                Button(
                    onClick = { onPress(b) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF17110B),
                        contentColor = AnkaGold
                    )
                ) { Text(b.name, fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text("Kapat", color = AnkaRed)
        }
    }
}
