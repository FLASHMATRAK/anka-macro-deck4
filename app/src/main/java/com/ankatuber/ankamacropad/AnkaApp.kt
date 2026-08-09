package com.ankatuber.ankamacropad

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun AnkaApp(
    initialConfig: ConnectionConfig,
    onSaveConfig: (ConnectionConfig) -> Unit,
    onStartEdge: () -> Unit
) {
    var config by remember { mutableStateOf(initialConfig) }
    var buttons by remember { mutableStateOf<List<MacroButton>>(emptyList()) }
    var profiles by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var editMode by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MacroButton?>(null) }
    var connected by remember { mutableStateOf(false) }
    var selectedProfile by remember { mutableStateOf("default") }
    val scope = rememberCoroutineScope()
    val api = remember(config) { ApiClient(config) }

    fun refresh() {
        scope.launch {
            connected = withContext(Dispatchers.IO) { api.health() }
            if (connected) {
                buttons = withContext(Dispatchers.IO) { api.getButtons() }
                profiles = withContext(Dispatchers.IO) { api.getProfiles() }
            }
        }
    }

    LaunchedEffect(config) { refresh() }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF050505), Color(0xFF0D0804), Color(0xFF050505))
                )
            )
    ) {
        Column(Modifier.fillMaxSize()) {
            Header(
                connected = connected,
                editMode = editMode,
                onSettings = { showSettings = true },
                onEdit = { editMode = !editMode },
                onRefresh = { refresh() }
            )

            if (selectedTab == 0) {
                ProfileStrip(
                    profiles = profiles,
                    selected = selectedProfile,
                    onSelect = { id ->
                        selectedProfile = id
                        scope.launch {
                            withContext(Dispatchers.IO) { api.activateProfile(id) }
                            refresh()
                        }
                    }
                )
                ButtonGrid(
                    buttons = buttons,
                    editMode = editMode,
                    onPress = { b ->
                        scope.launch { withContext(Dispatchers.IO) { api.press(b.id) } }
                    },
                    onEdit = { b -> editing = b; showEditor = true },
                    onDelete = { b ->
                        buttons = buttons.filterNot { it.id == b.id }
                        scope.launch { withContext(Dispatchers.IO) { api.saveButtons(buttons) } }
                    },
                    onAdd = { editing = null; showEditor = true }
                )
            } else {
                ProfilesScreen(
                    profiles = profiles,
                    selected = selectedProfile,
                    onSelect = { id ->
                        selectedProfile = id
                        scope.launch {
                            withContext(Dispatchers.IO) { api.activateProfile(id) }
                            refresh()
                        }
                    }
                )
            }

            Spacer(Modifier.weight(1f))
            BottomBar(selectedTab = selectedTab, onTab = { selectedTab = it })
        }

        if (showSettings) {
            SettingsDialog(
                config = config,
                onDismiss = { showSettings = false },
                onSave = {
                    config = it
                    onSaveConfig(it)
                    showSettings = false
                },
                onStartEdge = onStartEdge
            )
        }

        if (showEditor) {
            ButtonEditorDialog(
                existing = editing,
                onDismiss = { showEditor = false },
                onSave = { button ->
                    val newList = if (editing == null) buttons + button
                    else buttons.map { if (it.id == editing!!.id) button else it }
                    buttons = newList
                    scope.launch { withContext(Dispatchers.IO) { api.saveButtons(newList) } }
                    showEditor = false
                }
            )
        }
    }
}

@Composable
private fun Header(
    connected: Boolean,
    editMode: Boolean,
    onSettings: () -> Unit,
    onEdit: () -> Unit,
    onRefresh: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LogoMark(Modifier.size(48.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("ANKA", fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, color = AnkaGold)
            Text("MACRO PAD", fontSize = 10.sp, letterSpacing = 3.sp, color = AnkaOrange)
        }
        StatusDot(connected)
        IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, null, tint = AnkaGold) }
        IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, null, tint = AnkaGold) }
        IconButton(onClick = onEdit) {
            Icon(
                if (editMode) Icons.Default.Check else Icons.Default.Edit,
                null,
                tint = AnkaGold
            )
        }
    }
}

@Composable
private fun LogoMark(modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.radialGradient(listOf(Color(0xFF321407), Color.Transparent)))
            .border(1.dp, AnkaOrange, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text("✦", color = AnkaOrange, fontSize = 27.sp)
    }
}

@Composable
private fun StatusDot(connected: Boolean) {
    Box(
        Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape)
            .background(if (connected) Color(0xFFFFB300) else AnkaRed)
    )
}

@Composable
private fun ProfileStrip(profiles: List<Profile>, selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        profiles.forEach {
            FilterChip(
                selected = it.id == selected,
                onClick = { onSelect(it.id) },
                label = { Text(it.name) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AnkaOrange.copy(alpha = .2f),
                    selectedLabelColor = AnkaGold
                )
            )
        }
    }
}

@Composable
private fun ButtonGrid(
    buttons: List<MacroButton>,
    editMode: Boolean,
    onPress: (MacroButton) -> Unit,
    onEdit: (MacroButton) -> Unit,
    onDelete: (MacroButton) -> Unit,
    onAdd: () -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxWidth().weight(1f).padding(12.dp),
        contentPadding = PaddingValues(6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(buttons, key = { it.id }) { b ->
            MacroCard(b, editMode, onPress, onEdit, onDelete)
        }
        if (editMode) {
            item {
                MacroCard(
                    MacroButton("new-${UUID.randomUUID()}", "Yeni Tuş", "new", null, "add"),
                    false,
                    {},
                    { onAdd() },
                    {}
                )
            }
        }
    }
}

@Composable
private fun MacroCard(
    button: MacroButton,
    editMode: Boolean,
    onPress: (MacroButton) -> Unit,
    onEdit: (MacroButton) -> Unit,
    onDelete: (MacroButton) -> Unit
) {
    val clickable = Modifier
        .fillMaxWidth()
        .aspectRatio(.95f)
        .clip(RoundedCornerShape(18.dp))
        .background(
            if (button.type == "new")
                Brush.linearGradient(listOf(AnkaOrange, AnkaRed))
            else
                Brush.verticalGradient(listOf(Color(0xFF231507), Color(0xFF0D0B08)))
        )
        .border(
            1.5.dp,
            Brush.linearGradient(listOf(AnkaGold, AnkaRed)),
            RoundedCornerShape(18.dp)
        )
        .clickable { if (editMode) onEdit(button) else onPress(button) }
        .padding(8.dp)

    Box(clickable, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (button.icon == "add") {
                Text("+", fontSize = 48.sp, color = Color.White)
            } else {
                Text(
                    button.name,
                    fontSize = if (button.name.length > 8) 15.sp else 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = AnkaGold,
                    maxLines = 2
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    button.subtitle ?: typeLabel(button.type),
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = .8f),
                    maxLines = 2
                )
            }
        }
        if (editMode && button.type != "new") {
            IconButton(
                onClick = { onDelete(button) },
                modifier = Modifier.align(Alignment.TopEnd).size(32.dp)
            ) {
                Icon(Icons.Default.Delete, null, tint = AnkaRed)
            }
        }
    }
}

private fun typeLabel(type: String) = when (type) {
    "text" -> "Yazı"
    "hotkey" -> "Kısayol"
    "key" -> "Tuş"
    "command" -> "Komut"
    else -> type
}

@Composable
private fun BottomBar(selectedTab: Int, onTab: (Int) -> Unit) {
    NavigationBar(containerColor = Color(0xFF090807)) {
        NavigationBarItem(
            selected = selectedTab == 0,
            onClick = { onTab(0) },
            icon = { Icon(Icons.Default.GridView, null) },
            label = { Text("Panel") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AnkaGold,
                selectedTextColor = AnkaGold,
                indicatorColor = AnkaOrange.copy(alpha = .18f)
            )
        )
        NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onTab(1) },
            icon = { Icon(Icons.Default.Folder, null) },
            label = { Text("Profiller") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AnkaGold,
                selectedTextColor = AnkaGold,
                indicatorColor = AnkaOrange.copy(alpha = .18f)
            )
        )
    }
}

@Composable
private fun ProfilesScreen(profiles: List<Profile>, selected: String, onSelect: (String) -> Unit) {
    LazyColumn(
        Modifier.fillMaxWidth().weight(1f).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(profiles) { profile ->
            Card(
                onClick = { onSelect(profile.id) },
                colors = CardDefaults.cardColors(containerColor = Color(0xFF14100C)),
                border = if (profile.id == selected) BorderStroke(1.dp, AnkaOrange) else null
            ) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Folder, null, tint = AnkaOrange)
                    Spacer(Modifier.width(14.dp))
                    Text(profile.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    config: ConnectionConfig,
    onDismiss: () -> Unit,
    onSave: (ConnectionConfig) -> Unit,
    onStartEdge: () -> Unit
) {
    var host by remember { mutableStateOf(config.host) }
    var port by remember { mutableStateOf(config.port.toString()) }
    var mode by remember { mutableStateOf(config.mode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF120D08),
        title = { Text("Bağlantı", color = AnkaGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == "wifi",
                        onClick = { mode = "wifi" },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Wi-Fi") }
                    SegmentedButton(
                        selected = mode == "usb",
                        onClick = { mode = "usb" },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("USB") }
                }
                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("PC IP") })
                OutlinedTextField(value = port, onValueChange = { port = it }, label = { Text("Port") })
                Text(
                    if (mode == "usb")
                        "USB modu için PC'de: adb reverse tcp:5000 tcp:5000"
                    else
                        "PC ve telefon aynı yerel ağda olmalı.",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
                Button(
                    onClick = onStartEdge,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AnkaOrange)
                ) { Text("Edge Paneli Başlat", color = Color.Black) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(ConnectionConfig(host, port.toIntOrNull() ?: 5000, mode))
            }) { Text("Kaydet", color = AnkaGold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kapat", color = Color.White) }
        }
    )
}

@Composable
private fun ButtonEditorDialog(
    existing: MacroButton?,
    onDismiss: () -> Unit,
    onSave: (MacroButton) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: "text") }
    var value by remember {
        mutableStateOf(
            when (val v = existing?.value) {
                is List<*> -> v.joinToString(",")
                null -> ""
                else -> v.toString()
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF120D08),
        title = { Text(if (existing == null) "Yeni Tuş" else "Tuşu Düzenle", color = AnkaGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Görünen ad") })
                Text("Tür", color = AnkaGold)
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("text", "key", "hotkey", "command").forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t) },
                            modifier = Modifier.padding(end = 5.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value,
                    { value = it },
                    label = {
                        Text(
                            if (type == "hotkey") "Kısayol: CTRL,C"
                            else "Değer"
                        )
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed: Any = if (type == "hotkey") value.split(",").map { it.trim().uppercase() } else value
                    onSave(
                        MacroButton(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            name = name.ifBlank { value },
                            type = type,
                            value = parsed
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AnkaOrange)
            ) { Text("Kaydet", color = Color.Black) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}
