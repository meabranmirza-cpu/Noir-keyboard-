package com.example.app.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app.components.IosGlassDialog
import com.example.app.components.IosGroupedCard
import com.example.app.components.IosRowDivider
import com.example.app.components.IosSectionFooter
import com.example.app.components.IosSectionHeader
import com.example.app.components.IosSegmentedPicker
import com.example.app.components.IosSliderRow
import com.example.app.components.IosToggleRow
import com.example.app.components.noirAmbientBackdrop
import com.example.data.AppearanceMode
import com.example.data.ClipboardItemEntity
import com.example.data.ClipboardRetention
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardSettings
import com.example.data.OneHandedMode
import com.example.data.PersonalWordEntity
import com.example.data.TextReplacementEntity
import com.example.data.UserPatternEntity
import com.example.ime.PreviewEditorController
import com.example.ime.ui.KeyboardSurface
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    fab: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = Modifier.noirAmbientBackdrop(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent
                )
            )
        },
        floatingActionButton = { fab?.invoke() },
        content = content
    )
}

@Composable
fun AppearanceScreen(
    settings: KeyboardSettings,
    onSetAppearance: (AppearanceMode) -> Unit,
    onSetHeight: (Float) -> Unit,
    onSetOneHanded: (OneHandedMode) -> Unit,
    onBack: () -> Unit
) {
    SubScreenScaffold(title = "Appearance & Layout", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                IosSectionHeader("Live Preview")
                val preview = remember { PreviewEditorController() }
                LaunchedEffect(settings) { preview.syncConfig(settings) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Column {
                        Text(
                            text = preview.textValue.text.ifEmpty { "Tap keys below to test layout & theme…" },
                            color = if (preview.textValue.text.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                        KeyboardSurface(
                            state = preview.toUiState(settings, emptyList()),
                            onKeyPress = preview::onKeyPress,
                            onAlternateSelected = preview::onAlternateSelected,
                            onSwipeTrailCompleted = preview::onSwipeTrailCompleted,
                            onSuggestionSelected = preview::onSuggestionSelected,
                            onUndoCorrection = preview::onUndoAutoCorrection,
                            onEmojiSelected = preview::onEmojiSelected,
                            onToggleEmoji = preview::toggleEmoji,
                            onToggleClipboard = preview::toggleClipboard,
                            onToggleTextEdit = preview::toggleTextEdit,
                            onTextEditAction = { preview.onTextEditAction(it) },
                            onCloseOverlay = preview::closeOverlay,
                            onClipboardPaste = preview::onClipboardPaste,
                            onClipboardPin = {},
                            onClipboardDelete = {},
                            onClipboardClear = {},
                            onVoiceClick = {},
                            onToggleOneHanded = {
                                val next = when (settings.oneHandedMode) {
                                    OneHandedMode.OFF -> OneHandedMode.RIGHT
                                    OneHandedMode.RIGHT -> OneHandedMode.LEFT
                                    OneHandedMode.LEFT -> OneHandedMode.OFF
                                }
                                onSetOneHanded(next)
                            },
                            onSetOneHanded = onSetOneHanded,
                            onOpenSettings = {},
                            onSwitchLanguageLongPress = { preview.setLanguageMenuVisible(true) },
                            onSelectLanguage = preview::selectLanguage,
                            onDismissLanguageMenu = { preview.setLanguageMenuVisible(false) },
                            onSpaceDragStart = preview::onSpaceDragStart,
                            onSpaceDragDelta = preview::onSpaceDragDelta,
                            onSpaceDragEnd = preview::onSpaceDragEnd,
                            applyNavigationBarInsets = false,
                            modifier = Modifier.clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                        )
                    }
                }
            }

            item {
                IosSectionHeader("Theme")
                IosGroupedCard {
                    Column(modifier = Modifier.padding(12.dp)) {
                        val modes = AppearanceMode.entries
                        IosSegmentedPicker(
                            options = modes.map { it.label },
                            selectedIndex = modes.indexOf(settings.appearanceMode).coerceAtLeast(0),
                            onSelected = { onSetAppearance(modes[it]) }
                        )
                    }
                }
            }

            item {
                IosSectionHeader("Size & Reachability")
                IosGroupedCard {
                    IosSliderRow(
                        title = "Keyboard Height",
                        valueLabel = "${(settings.keyboardHeightScale * 100).roundToInt()}%",
                        value = settings.keyboardHeightScale,
                        valueRange = 0.85f..1.25f,
                        onValueChange = onSetHeight
                    )
                    IosRowDivider()
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "One-Handed Mode",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val oneHandedModes = OneHandedMode.entries
                        IosSegmentedPicker(
                            options = oneHandedModes.map { it.label },
                            selectedIndex = oneHandedModes.indexOf(settings.oneHandedMode).coerceAtLeast(0),
                            onSelected = { onSetOneHanded(oneHandedModes[it]) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LanguagesScreen(
    settings: KeyboardSettings,
    onToggleLanguage: (KeyboardLanguage) -> Unit,
    onSetActiveLanguage: (KeyboardLanguage) -> Unit,
    onBack: () -> Unit
) {
    SubScreenScaffold(title = "Languages", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                IosSectionHeader("Enabled Languages")
                IosGroupedCard {
                    KeyboardLanguage.entries.forEachIndexed { idx, lang ->
                        if (idx > 0) IosRowDivider()
                        val isEnabled = lang in settings.enabledLanguages
                        IosToggleRow(
                            title = lang.displayName,
                            subtitle = lang.nativeName,
                            checked = isEnabled,
                            onCheckedChange = { onToggleLanguage(lang) }
                        )
                    }
                }
                IosSectionFooter("At least one language stays enabled. Long-press the Spacebar on the keyboard to switch instantaneously between English and Bangla.")
            }

            item {
                IosSectionHeader("Default Active Keyboard")
                IosGroupedCard {
                    settings.enabledLanguages.forEachIndexed { idx, lang ->
                        if (idx > 0) IosRowDivider()
                        val active = lang == settings.activeLanguage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetActiveLanguage(lang) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(lang.displayName, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    lang.nativeName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PersonalDictionaryScreen(
    words: List<PersonalWordEntity>,
    onAddWord: (String, KeyboardLanguage) -> Unit,
    onDeleteWord: (Int) -> Unit,
    onBack: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var newWord by remember { mutableStateOf("") }
    var newLang by remember { mutableStateOf(KeyboardLanguage.ENGLISH) }

    SubScreenScaffold(
        title = "Personal Dictionary",
        onBack = onBack,
        fab = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "Add word")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            if (words.isEmpty()) {
                item {
                    IosSectionFooter("Add names, slang, or specialized terms so NOIR Keyboard never auto-corrects them away.")
                }
            } else {
                item { IosSectionHeader("Saved Words (${words.size})") }
                item {
                    IosGroupedCard {
                        words.forEachIndexed { idx, item ->
                            if (idx > 0) IosRowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.word, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        if (item.languageCode == "bn_BD") "Bangla" else "English",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteWord(item.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete word",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Word") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newWord,
                        onValueChange = { newWord = it },
                        label = { Text("Word") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    IosSegmentedPicker(
                        options = listOf("English", "Bangla"),
                        selectedIndex = if (newLang == KeyboardLanguage.ENGLISH) 0 else 1,
                        onSelected = { newLang = if (it == 0) KeyboardLanguage.ENGLISH else KeyboardLanguage.BANGLA }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newWord.isNotBlank()) {
                            onAddWord(newWord, newLang)
                            newWord = ""
                            showAddDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun TextReplacementScreen(
    replacements: List<TextReplacementEntity>,
    onAdd: (String, String) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Int?>(null) }
    var shortcut by remember { mutableStateOf("") }
    var phrase by remember { mutableStateOf("") }

    SubScreenScaffold(
        title = "Text Replacement",
        onBack = onBack,
        fab = {
            FloatingActionButton(
                onClick = {
                    editingId = null
                    shortcut = ""
                    phrase = ""
                    showAddDialog = true
                }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add replacement")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            item {
                IosSectionFooter("Type a shortcut followed by Space to expand it automatically. Tap an entry to edit it.")
            }
            if (replacements.isNotEmpty()) {
                item { IosSectionHeader("Shortcuts") }
                item {
                    IosGroupedCard {
                        replacements.forEachIndexed { idx, item ->
                            if (idx > 0) IosRowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editingId = item.id
                                        shortcut = item.shortcut
                                        phrase = item.phrase
                                        showAddDialog = true
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.shortcut,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        item.phrase,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDelete(item.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete replacement",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (editingId == null) "New Text Replacement" else "Edit Text Replacement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = phrase,
                        onValueChange = { phrase = it },
                        label = { Text("Phrase") },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = shortcut,
                        onValueChange = { shortcut = it },
                        label = { Text("Shortcut (e.g. omw)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (shortcut.isNotBlank() && phrase.isNotBlank()) {
                            editingId?.let { onDelete(it) }
                            onAdd(shortcut, phrase)
                            editingId = null
                            shortcut = ""
                            phrase = ""
                            showAddDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ClipboardSettingsScreen(
    settings: KeyboardSettings,
    items: List<ClipboardItemEntity>,
    onToggleEnabled: (Boolean) -> Unit,
    onSetMaxItems: (Int) -> Unit,
    onSetRetentionHours: (Int) -> Unit = {},
    onClearExpired: () -> Unit = {},
    onTogglePin: (ClipboardItemEntity) -> Unit,
    onDeleteItem: (Int) -> Unit,
    onClearUnpinned: () -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit
) {
    var pendingDeletePinned by remember { mutableStateOf<ClipboardItemEntity?>(null) }
    var confirmClearAll by remember { mutableStateOf(false) }
    val nowMillis = remember(items) { System.currentTimeMillis() }
    val pinnedItems = remember(items) { items.filter { it.isPinned } }
    val expiringSoonItems = remember(items, nowMillis) {
        items.filter { ClipboardRetention.isExpiringSoon(it, nowMillis) }
    }
    val recentItems = remember(items) { items.filter { !it.isPinned } }

    SubScreenScaffold(title = "Clipboard History", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            item {
                IosSectionHeader("Settings & Expiration")
                IosGroupedCard {
                    IosToggleRow(
                        title = "Save Clipboard History",
                        subtitle = "Ignored automatically inside sensitive & password fields",
                        checked = settings.clipboardHistoryEnabled,
                        onCheckedChange = onToggleEnabled
                    )
                    IosRowDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Auto-Expire Unpinned Clips",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val hours = ClipboardRetention.allowedHours
                        IosSegmentedPicker(
                            options = hours.map { "${it}h" },
                            selectedIndex = hours.indexOf(settings.clipboardRetentionHours).coerceAtLeast(
                                hours.indexOf(ClipboardRetention.DEFAULT_HOURS)
                            ),
                            onSelected = { onSetRetentionHours(hours[it]) }
                        )
                    }
                    IosRowDivider()
                    IosSliderRow(
                        title = "Max Recent (Unpinned) Clips",
                        valueLabel = "${settings.clipboardMaxItems}",
                        value = settings.clipboardMaxItems.toFloat(),
                        valueRange = 5f..50f,
                        onValueChange = { onSetMaxItems(it.roundToInt()) }
                    )
                }
                IosSectionFooter(
                    "Unpinned clips expire after ${settings.clipboardRetentionHours} hours automatically (checked when keyboard opens and when the app resumes). Pinned clips never expire."
                )
            }

            if (pinnedItems.isNotEmpty()) {
                item {
                    IosSectionHeader("Pinned Permanently (${pinnedItems.size})")
                    IosGroupedCard {
                        pinnedItems.forEachIndexed { idx, item ->
                            if (idx > 0) IosRowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onTogglePin(item) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Unpin",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { pendingDeletePinned = item }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete pinned clip",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                IosSectionHeader("Recent Clips (${recentItems.size})")
                if (recentItems.isEmpty() && pinnedItems.isEmpty()) {
                    IosSectionFooter("No local clips saved yet. Copied text stays strictly on this device.")
                } else if (recentItems.isNotEmpty()) {
                    IosGroupedCard {
                        recentItems.forEachIndexed { idx, item ->
                            if (idx > 0) IosRowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val metaParts = buildList {
                                        if (item.contentType != "TEXT") add(item.contentType)
                                        if (item.expiresAtMillis > 0L) add(ClipboardRetention.formatRemaining(item, nowMillis))
                                    }
                                    if (metaParts.isNotEmpty()) {
                                        val soon = ClipboardRetention.isExpiringSoon(item, nowMillis)
                                        Text(
                                            text = metaParts.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (soon) androidx.compose.ui.graphics.Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { onTogglePin(item) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.PushPin,
                                        contentDescription = "Pin permanently",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteItem(item.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete clip",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                if (items.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (expiringSoonItems.isNotEmpty() || recentItems.any { it.expiresAtMillis in 1..nowMillis }) {
                            TextButton(onClick = onClearExpired, modifier = Modifier.weight(1f)) {
                                Text("Clear Expired")
                            }
                        }
                        TextButton(onClick = onClearUnpinned, modifier = Modifier.weight(1f)) {
                            Text("Clear Recent")
                        }
                        TextButton(onClick = { confirmClearAll = true }, modifier = Modifier.weight(1f)) {
                            Text("Clear All", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    pendingDeletePinned?.let { target ->
        IosGlassDialog(
            onDismissRequest = { pendingDeletePinned = null },
            title = "Delete Pinned Clip?",
            body = { Text("This clip is permanently pinned. Delete it anyway?") },
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeleteItem(target.id)
                pendingDeletePinned = null
            }
        )
    }

    if (confirmClearAll) {
        IosGlassDialog(
            onDismissRequest = { confirmClearAll = false },
            title = "Clear All Clips Including Pinned?",
            body = { Text("This removes all saved recent AND permanently pinned clipboard entries.") },
            confirmText = "Clear All",
            isDestructive = true,
            onConfirm = {
                onClearAll()
                confirmClearAll = false
            }
        )
    }
}

@Composable
fun PrivacyScreen(
    personalPatterns: List<UserPatternEntity> = emptyList(),
    onDeletePersonalPattern: (Int) -> Unit = {},
    onClearLearnedPatterns: () -> Unit = {},
    onClearAllLocalData: () -> Unit,
    onBack: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }

    SubScreenScaffold(title = "Privacy & Permissions", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                IosSectionHeader("Privacy Commitments")
                IosGroupedCard {
                    PrivacyInfoRow(
                        icon = Icons.Rounded.Lock,
                        title = "Zero Network Access",
                        body = "NOIR Keyboard does not request INTERNET permission and never transmits keystrokes, passwords, or dictionary data."
                    )
                    IosRowDivider()
                    PrivacyInfoRow(
                        icon = Icons.Rounded.Security,
                        title = "Local Storage Only",
                        body = "Personal dictionary, text replacements, learned patterns, and clipboard items stay inside this device's private database. Android backups are disabled."
                    )
                    IosRowDivider()
                    PrivacyInfoRow(
                        icon = Icons.Rounded.Mic,
                        title = "Optional Microphone Permission",
                        body = "RECORD_AUDIO is only used when you tap the mic button for Android SpeechRecognizer dictation. Everything else works without it."
                    )
                }
            }

            item {
                IosSectionHeader("Personal Writing Intelligence (${personalPatterns.size})")
                if (personalPatterns.isEmpty()) {
                    IosSectionFooter("Learned words, phrases, and Banglish habits stay strictly on this device. Password and PIN fields are never learned.")
                } else {
                    IosGroupedCard {
                        personalPatterns.take(25).forEachIndexed { idx, p ->
                            if (idx > 0) IosRowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (p.triggerKey.isNotEmpty()) "${p.triggerKey} → ${p.suggestion}" else p.suggestion,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${p.contextKey} • ${p.languageTag} • +${p.acceptedCount} / -${p.rejectedCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeletePersonalPattern(p.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete pattern",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onClearLearnedPatterns) {
                            Text("Reset Learned Patterns")
                        }
                    }
                }
            }

            item {
                IosSectionHeader("Data Control")
                IosGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { confirmClear = true }
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Erase All Local Data & Reset",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    if (confirmClear) {
        IosGlassDialog(
            onDismissRequest = { confirmClear = false },
            title = "Erase All Local Data?",
            body = {
                Text("This deletes saved clipboard clips, personal dictionary entries, learned frequencies, and resets all preferences.")
            },
            confirmText = "Erase",
            isDestructive = true,
            onConfirm = {
                onClearAllLocalData()
                confirmClear = false
            }
        )
    }
}

@Composable
private fun PrivacyInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp).padding(top = 2.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
