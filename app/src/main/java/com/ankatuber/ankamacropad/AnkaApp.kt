package com.ankatuber.ankamacropad

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    var editingButton by remember { mutableStateOf<MacroButton?>(null) }
    var connected by remember { mutableStateOf(false) }
    var selectedProfile by remember { mutableStateOf("default") }

    val scope = rememberCoroutineScope()
    val api = remember(config.host, config.port, config.mode) {
        ApiClient(config)
    }

    fun refresh() {
        scope.launch {
            val isConnected = withContext(Dispatchers.IO) {
                api.health()
            }

            connected = isConnected

            if (isConnected) {
                buttons = withContext(Dispatchers.IO) {
                    api.getButtons()
                }

                profiles = withContext(Dispatchers.IO) {
                    api.getProfiles()
                }
            }
        }
    }

    LaunchedEffect(config.host, config.port, config.mode) {
        refresh()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF050505),
                        Color(0xFF0D0804),
                        Color(0xFF050505)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {

            Header(
                connected = connected,
                editMode = editMode,
                onSettings = {
                    showSettings = true
                },
                onEdit = {
                    editMode = !editMode
                },
                onRefresh = {
                    refresh()
                }
            )

            if (selectedTab == 0) {

                ProfileStrip(
                    profiles = profiles,
                    selected = selectedProfile,
                    onSelect = { profileId ->

                        selectedProfile = profileId

                        scope.launch {
                            withContext(Dispatchers.IO) {
                                api.activateProfile(profileId)
                            }

                            refresh()
                        }
                    }
                )

                ButtonGrid(
                    buttons = buttons,
                    editMode = editMode,

                    onPress = { button ->
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                api.press(button.id)
                            }
                        }
                    },

                    onEdit = { button ->
                        editingButton = button
                        showEditor = true
                    },

                    onDelete = { button ->

                        val updatedButtons =
                            buttons.filterNot { current ->
                                current.id == button.id
                            }

                        buttons = updatedButtons

                        scope.launch {
                            withContext(Dispatchers.IO) {
                                api.saveButtons(updatedButtons)
                            }
                        }
                    },

                    onAdd = {
                        editingButton = null
                        showEditor = true
                    }
                )

            } else {

                ProfilesScreen(
                    profiles = profiles,
                    selected = selectedProfile,
                    onSelect = { profileId ->

                        selectedProfile = profileId

                        scope.launch {
                            withContext(Dispatchers.IO) {
                                api.activateProfile(profileId)
                            }

                            refresh()
                        }
                    }
                )
            }

            Spacer(
                modifier = Modifier.weight(1f)
            )

            BottomBar(
                selectedTab = selectedTab,
                onTab = { tab ->
                    selectedTab = tab
                }
            )
        }

        if (showSettings) {

            SettingsDialog(
                config = config,

                onDismiss = {
                    showSettings = false
                },

                onSave = { newConfig ->
                    config = newConfig
                    onSaveConfig(newConfig)
                    showSettings = false
                },

                onStartEdge = onStartEdge
            )
        }

        if (showEditor) {

            ButtonEditorDialog(
                existing = editingButton,

                onDismiss = {
                    showEditor = false
                },

                onSave = { newButton ->

                    val updatedButtons: List<MacroButton>

                    val oldButton = editingButton

                    if (oldButton == null) {
                        updatedButtons = buttons + newButton
                    } else {
                        updatedButtons = buttons.map { currentButton ->
                            if (currentButton.id == oldButton.id) {
                                newButton
                            } else {
                                currentButton
                            }
                        }
                    }

                    buttons = updatedButtons

                    scope.launch {
                        withContext(Dispatchers.IO) {
                            api.saveButtons(updatedButtons)
                        }
                    }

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
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 18.dp,
                vertical = 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {

        LogoMark(
            modifier = Modifier.size(48.dp)
        )

        Spacer(
            modifier = Modifier.width(10.dp)
        )

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "ANKA",
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AnkaGold
            )

            Text(
                text = "MACRO PAD",
                fontSize = 10.sp,
                letterSpacing = 3.sp,
                color = AnkaOrange
            )
        }

        StatusDot(connected)

        IconButton(
            onClick = onRefresh
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Yenile",
                tint = AnkaGold
            )
        }

        IconButton(
            onClick = onSettings
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Ayarlar",
                tint = AnkaGold
            )
        }

        IconButton(
            onClick = onEdit
        ) {
            Icon(
                imageVector = if (editMode) {
                    Icons.Default.Check
                } else {
                    Icons.Default.Edit
                },
                contentDescription = "Düzenle",
                tint = AnkaGold
            )
        }
    }
}

@Composable
private fun LogoMark(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF321407),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = 1.dp,
                color = AnkaOrange,
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "✦",
            color = AnkaOrange,
            fontSize = 27.sp
        )
    }
}

@Composable
private fun StatusDot(
    connected: Boolean
) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(
                if (connected) {
                    AnkaGold
                } else {
                    AnkaRed
                }
            )
    )
}

@Composable
private fun ProfileStrip(
    profiles: List<Profile>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        profiles.forEach { profile ->

            FilterChip(
                selected = profile.id == selected,

                onClick = {
                    onSelect(profile.id)
                },

                label = {
                    Text(profile.name)
                },

                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AnkaOrange.copy(alpha = 0.2f),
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

        modifier = Modifier
    .fillMaxWidth()
    .weight(1f, fill = true)
    .padding(12.dp),

        contentPadding = PaddingValues(6.dp),

        horizontalArrangement = Arrangement.spacedBy(10.dp),

        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        items(
            items = buttons,
            key = { button ->
                button.id
            }
        ) { button ->

            MacroCard(
                button = button,
                editMode = editMode,
                onPress = onPress,
                onEdit = onEdit,
                onDelete = onDelete
            )
        }

        if (editMode) {

            item {

                val newButton = MacroButton(
                    id = "new_button",
                    name = "Yeni Tuş",
                    type = "new",
                    value = null,
                    icon = "add"
                )

                MacroCard(
                    button = newButton,
                    editMode = false,
                    onPress = {},
                    onEdit = {
                        onAdd()
                    },
                    onDelete = {}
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
    val backgroundBrush =
        if (button.type == "new") {
            Brush.linearGradient(
                colors = listOf(
                    AnkaOrange,
                    AnkaRed
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF231507),
                    Color(0xFF0D0B08)
                )
            )
        }

    val cardModifier = Modifier
        .fillMaxWidth()
        .aspectRatio(0.95f)
        .clip(RoundedCornerShape(18.dp))
        .background(backgroundBrush)
        .border(
            width = 1.5.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    AnkaGold,
                    AnkaRed
                )
            ),
            shape = RoundedCornerShape(18.dp)
        )
        .clickable {
            if (editMode) {
                onEdit(button)
            } else {
                onPress(button)
            }
        }
        .padding(8.dp)

    Box(
        modifier = cardModifier,
        contentAlignment = Alignment.Center
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            if (button.icon == "add") {

                Text(
                    text = "+",
                    fontSize = 48.sp,
                    color = Color.White
                )

            } else {

                Text(
                    text = button.name,
                    fontSize = if (button.name.length > 8) {
                        15.sp
                    } else {
                        26.sp
                    },
                    fontWeight = FontWeight.Bold,
                    color = AnkaGold,
                    maxLines = 2
                )

                Spacer(
                    modifier = Modifier.height(7.dp)
                )

                Text(
                    text = button.subtitle ?: typeLabel(button.type),
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 2
                )
            }
        }

        if (editMode && button.type != "new") {

            IconButton(
                onClick = {
                    onDelete(button)
                },

                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Sil",
                    tint = AnkaRed
                )
            }
        }
    }
}

private fun typeLabel(
    type: String
): String {
    return when (type) {
        "text" -> "Yazı"
        "hotkey" -> "Kısayol"
        "key" -> "Tuş"
        "command" -> "Komut"
        else -> type
    }
}

@Composable
private fun BottomBar(
    selectedTab: Int,
    onTab: (Int) -> Unit
) {
    NavigationBar(
        containerColor = Color(0xFF090807)
    ) {

        NavigationBarItem(
            selected = selectedTab == 0,

            onClick = {
                onTab(0)
            },

            icon = {
                Icon(
                    Icons.Default.GridView,
                    contentDescription = "Panel"
                )
            },

            label = {
                Text("Panel")
            },

            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AnkaGold,
                selectedTextColor = AnkaGold,
                indicatorColor = AnkaOrange.copy(alpha = 0.18f)
            )
        )

        NavigationBarItem(
            selected = selectedTab == 1,

            onClick = {
                onTab(1)
            },

            icon = {
                Icon(
                    Icons.Default.Folder,
                    contentDescription = "Profiller"
                )
            },

            label = {
                Text("Profiller")
            },

            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = AnkaGold,
                selectedTextColor = AnkaGold,
                indicatorColor = AnkaOrange.copy(alpha = 0.18f)
            )
        )
    }
}

@Composable
private fun ProfilesScreen(
    profiles: List<Profile>,
    selected: String,
    onSelect: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
            count = profiles.size,
            key = { index -> profiles[index].id }
        ) { index ->

            val profile = profiles[index]

            Card(
                onClick = {
                    onSelect(profile.id)
                },
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF14100C)
                ),
                border = if (profile.id == selected) {
                    BorderStroke(1.dp, AnkaOrange)
                } else {
                    null
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = AnkaOrange
                    )

                    Spacer(
                        modifier = Modifier.width(14.dp)
                    )

                    Text(
                        text = profile.name,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
            Card(
                onClick = {
                    onSelect(profile.id)
                },

                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF14100C)
                ),

                border = if (profile.id == selected) {
                    BorderStroke(1.dp, AnkaOrange)
                } else {
                    null
                }
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),

                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = AnkaOrange
                    )

                    Spacer(
                        modifier = Modifier.width(14.dp)
                    )

                    Text(
                        text = profile.name,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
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
    var host by remember {
        mutableStateOf(config.host)
    }

    var port by remember {
        mutableStateOf(config.port.toString())
    }

    var mode by remember {
        mutableStateOf(config.mode)
    }

    AlertDialog(
        onDismissRequest = onDismiss,

        containerColor = Color(0xFF120D08),

        title = {
            Text(
                text = "Bağlantı",
                color = AnkaGold
            )
        },

        text = {

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    SegmentedButton(
                        selected = mode == "wifi",
                        onClick = {
                            mode = "wifi"
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = 0,
                            count = 2
                        )
                    ) {
                        Text("Wi-Fi")
                    }

                    SegmentedButton(
                        selected = mode == "usb",
                        onClick = {
                            mode = "usb"
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = 1,
                            count = 2
                        )
                    ) {
                        Text("USB")
                    }
                }

                OutlinedTextField(
                    value = host,
                    onValueChange = {
                        host = it
                    },
                    label = {
                        Text("PC IP")
                    }
                )

                OutlinedTextField(
                    value = port,
                    onValueChange = {
                        port = it
                    },
                    label = {
                        Text("Port")
                    }
                )

                Text(
                    text = if (mode == "usb") {
                        "USB modu için PC'de: adb reverse tcp:5000 tcp:5000"
                    } else {
                        "PC ve telefon aynı yerel ağda olmalı."
                    },
                    color = Color.LightGray,
                    fontSize = 12.sp
                )

                Button(
                    onClick = onStartEdge,

                    modifier = Modifier.fillMaxWidth(),

                    colors = ButtonDefaults.buttonColors(
                        containerColor = AnkaOrange
                    )
                ) {
                    Text(
                        text = "Edge Paneli Başlat",
                        color = Color.Black
                    )
                }
            }
        },

        confirmButton = {

            TextButton(
                onClick = {

                    val newPort =
                        port.toIntOrNull() ?: 5000

                    onSave(
                        ConnectionConfig(
                            host = host,
                            port = newPort,
                            mode = mode
                        )
                    )
                }
            ) {
                Text(
                    text = "Kaydet",
                    color = AnkaGold
                )
            }
        },

        dismissButton = {

            TextButton(
                onClick = onDismiss
            ) {
                Text(
                    text = "Kapat",
                    color = Color.White
                )
            }
        }
    )
}

@Composable
private fun ButtonEditorDialog(
    existing: MacroButton?,
    onDismiss: () -> Unit,
    onSave: (MacroButton) -> Unit
) {
    var name by remember {
        mutableStateOf(
            existing?.name ?: ""
        )
    }

    var type by remember {
        mutableStateOf(
            existing?.type ?: "text"
        )
    }

    var value by remember {

        mutableStateOf(
            when (val currentValue = existing?.value) {

                is List<*> ->
                    currentValue.joinToString(",")

                null ->
                    ""

                else ->
                    currentValue.toString()
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,

        containerColor = Color(0xFF120D08),

        title = {
            Text(
                text = if (existing == null) {
                    "Yeni Tuş"
                } else {
                    "Tuşu Düzenle"
                },
                color = AnkaGold
            )
        },

        text = {

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                OutlinedTextField(
                    value = name,

                    onValueChange = {
                        name = it
                    },

                    label = {
                        Text("Görünen ad")
                    }
                )

                Text(
                    text = "Tür",
                    color = AnkaGold
                )

                Row(
                    modifier = Modifier.horizontalScroll(
                        rememberScrollState()
                    )
                ) {

                    listOf(
                        "text",
                        "key",
                        "hotkey",
                        "command"
                    ).forEach { actionType ->

                        FilterChip(
                            selected = type == actionType,

                            onClick = {
                                type = actionType
                            },

                            label = {
                                Text(actionType)
                            },

                            modifier = Modifier.padding(
                                end = 5.dp
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = value,

                    onValueChange = {
                        value = it
                    },

                    label = {
                        Text(
                            text = if (type == "hotkey") {
                                "Kısayol: CTRL,C"
                            } else {
                                "Değer"
                            }
                        )
                    }
                )
            }
        },

        confirmButton = {

            Button(
                onClick = {

                    val parsedValue: Any =

                        if (type == "hotkey") {
                            value
                                .split(",")
                                .map {
                                    it.trim().uppercase()
                                }
                        } else {
                            value
                        }

                    val finalName =
                        name.ifBlank {
                            value
                        }

                    val newButton = MacroButton(
                        id = existing?.id
                            ?: UUID.randomUUID().toString(),

                        name = finalName,

                        type = type,

                        value = parsedValue
                    )

                    onSave(newButton)
                },

                colors = ButtonDefaults.buttonColors(
                    containerColor = AnkaOrange
                )
            ) {

                Text(
                    text = "Kaydet",
                    color = Color.Black
                )
            }
        },

        dismissButton = {

            TextButton(
                onClick = onDismiss
            ) {
                Text("İptal")
            }
        }
    )
}
