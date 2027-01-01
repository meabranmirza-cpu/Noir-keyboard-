package com.example.app.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.app.ImeStatus
import com.example.app.components.IosGroupedCard
import com.example.app.components.IosNavigationRow
import com.example.app.components.IosRowDivider
import com.example.app.components.IosSectionHeader
import com.example.app.components.noirAmbientBackdrop
import com.example.data.AnimationMode
import com.example.data.ClipboardItemEntity
import com.example.data.EmojiDensityMode
import com.example.data.InputFieldType
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardSettings
import com.example.data.OneHandedMode
import com.example.data.PersonalWordEntity
import com.example.data.TabletLayoutMode
import com.example.data.TextReplacementEntity
import com.example.data.UserPatternEntity
import com.example.ime.PreviewEditorController
import com.example.ime.ui.KeyboardSurface
import com.example.ime.ui.LocalGlassMaterial
import com.example.ime.ui.liquidGlassCard
import com.example.ui.theme.BanglaFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IosGreenLight
import com.example.ui.theme.IosOrangeLight

@Suppress("DEPRECATION")
@Composable
fun HomeScreen(
    settings: KeyboardSettings,
    imeStatus: ImeStatus,
    personalWords: List<PersonalWordEntity>,
    replacements: List<TextReplacementEntity>,
    clipboardItems: List<ClipboardItemEntity>,
    personalPatterns: List<UserPatternEntity> = emptyList(),
    onOpenSettingsTab: () -> Unit,
    onOpenLiquidGlass: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onToggleLanguage: (KeyboardLanguage) -> Unit,
    onSetOneHanded: (OneHandedMode) -> Unit,
    onSetTabletLayout: (TabletLayoutMode) -> Unit,
    onSetToggle: (String, Boolean) -> Unit = { _, _ -> },
    onSetHeightScale: (Float) -> Unit = {},
    onSetAnimationMode: (AnimationMode) -> Unit = {},
    onCycleThemePreset: () -> Unit = {},
    onRecordEmoji: (String) -> Unit = {},
    onEmojiContextSelected: (String, String, List<String>) -> Unit = { g, _, _ -> onRecordEmoji(g) },
    onRecordEmojiCombo: (String) -> Unit = {},
    onToggleFavoriteEmoji: (String) -> Unit = {},
    onSetPreferredSkinTone: (String) -> Unit = {},
    onEmojiCategoryChanged: (String) -> Unit = {},
    onSetEmojiDensityMode: (EmojiDensityMode) -> Unit = {},
    onRecordEmojiSearch: (String) -> Unit = {},
    onClearEmojiSearches: () -> Unit = {},
    onClearRecentEmojis: () -> Unit = {},
    onResetEmojiPersonalization: () -> Unit = onClearRecentEmojis,
    onClipboardPin: (ClipboardItemEntity) -> Unit = {},
    onClipboardPinBatch: (List<Int>, Boolean) -> Unit = { _, _ -> },
    onClipboardDelete: (ClipboardItemEntity) -> Unit = {},
    onClipboardDeleteBatch: (List<Int>) -> Unit = {},
    onClipboardClear: () -> Unit = {},
    onClearExpiredClipboard: () -> Unit = {},
    onImportClipboardText: (String) -> Unit = {},
    onRefreshStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val glass = LocalGlassMaterial.current
    val previewController = remember { PreviewEditorController() }

    LaunchedEffect(settings, personalWords, replacements, personalPatterns) {
        previewController.syncConfig(
            settings = settings,
            personalWords = personalWords,
            replacements = replacements,
            personalPatterns = personalPatterns
        )
    }

    LaunchedEffect(clipboardItems, settings.clipboardHistoryEnabled, previewController.fieldType) {
        val candidate = if (settings.clipboardHistoryEnabled) clipboardItems.firstOrNull { !it.isPinned } ?: clipboardItems.firstOrNull() else null
        previewController.setDetectedClipboardPreview(candidate)
    }

    var showEmbeddedPreview by remember { mutableStateOf(true) }
    var systemFieldText by remember { mutableStateOf("") }
    val isReady = imeStatus.isEnabled && imeStatus.isSelected

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .noirAmbientBackdrop()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.noir_logo),
                            contentDescription = "NOIR Keyboard logo",
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(13.dp))
                        )
                        Column {
                            Text(
                                text = "NOIR Keyboard",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "English & বাংলা • On-device IME",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val badgeAccent = if (isReady) IosGreenLight else IosOrangeLight
                    Surface(
                        shape = CircleShape,
                        color = badgeAccent.copy(alpha = if (glass.isGlassActive) 0.14f else 0.16f),
                        modifier = Modifier.border(
                            width = 0.85.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (glass.isDark) 0.55f else 0.90f),
                                    badgeAccent.copy(alpha = 0.35f),
                                    Color.White.copy(alpha = if (glass.isDark) 0.38f else 0.72f)
                                )
                            ),
                            shape = CircleShape
                        )
                    ) {
                        Text(
                            text = if (isReady) "Active" else "Setup",
                            color = badgeAccent,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 2-Step Activation Card
        item {
            IosSectionHeader("Setup Android Keyboard")
            IosGroupedCard {
                SetupStepRow(
                    step = "1",
                    title = "Enable NOIR Keyboard",
                    subtitle = if (imeStatus.isEnabled) "Enabled in Android Settings" else "Turn on NOIR Keyboard in On-screen keyboards",
                    completed = imeStatus.isEnabled,
                    buttonText = if (imeStatus.isEnabled) "Manage" else "Enable",
                    tag = "enable_ime_button",
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                        }
                    }
                )
                IosRowDivider()
                SetupStepRow(
                    step = "2",
                    title = "Switch Input Method",
                    subtitle = if (imeStatus.isSelected) "NOIR Keyboard is your active keyboard" else "Choose NOIR Keyboard from the picker",
                    completed = imeStatus.isSelected,
                    buttonText = if (imeStatus.isSelected) "Switch" else "Select",
                    tag = "select_ime_button",
                    onClick = {
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.showInputMethodPicker()
                        onRefreshStatus()
                    }
                )
            }
        }

        // Embedded Fully Interactive Keyboard Preview
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "INTERACTIVE PREVIEW",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = if (showEmbeddedPreview) "Hide" else "Show",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showEmbeddedPreview = !showEmbeddedPreview }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            AnimatedVisibility(visible = showEmbeddedPreview) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .liquidGlassCard(glass, RoundedCornerShape(22.dp), elevation = 10.dp)
                ) {
                    Column {
                        // Field type chips
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(
                                listOf(
                                    InputFieldType.TEXT to "Text",
                                    InputFieldType.SEARCH to "Search",
                                    InputFieldType.PERSON_NAME to "Name",
                                    InputFieldType.EMAIL to "Email",
                                    InputFieldType.URL to "URL",
                                    InputFieldType.PASSWORD to "Password",
                                    InputFieldType.PIN to "PIN",
                                    InputFieldType.PHONE to "Phone",
                                    InputFieldType.NUMBER to "Number",
                                    InputFieldType.DECIMAL to "Decimal",
                                    InputFieldType.DATE_TIME to "Date/Time"
                                )
                            ) { (type, label) ->
                                FilterChip(
                                    selected = previewController.fieldType == type,
                                    onClick = { previewController.setEditorFieldType(type) },
                                    label = { Text(label, fontSize = 12.sp) }
                                )
                            }
                        }

                        // Real interactive preview text editor with cursor, selection & Clear button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (glass.isGlassActive) {
                                        if (glass.isDark) Color.Black.copy(alpha = 0.24f)
                                        else Color.White.copy(alpha = 0.52f)
                                    } else {
                                        MaterialTheme.colorScheme.background
                                    }
                                )
                                .then(
                                    if (glass.isGlassActive) {
                                        Modifier.border(
                                            width = 0.75.dp,
                                            brush = glass.fresnelRimBrush,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                    } else Modifier
                                )
                                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp, max = 110.dp)
                            ) {
                                if (previewController.textValue.text.isEmpty()) {
                                    Text(
                                        text = if (previewController.activeLanguage == KeyboardLanguage.BANGLA) {
                                            "নিচের কীবোর্ডে ট্যাপ করে লিখুন…"
                                        } else {
                                            "Tap keys below, long-press, or swipe to type…"
                                        },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontFamily = if (previewController.activeLanguage == KeyboardLanguage.BANGLA) BanglaFontFamily else InterFontFamily
                                    )
                                }
                                BasicTextField(
                                    value = previewController.textValue,
                                    onValueChange = previewController::updateFieldValueFromEditor,
                                    textStyle = TextStyle(
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = 16.sp,
                                        fontFamily = if (previewController.activeLanguage == KeyboardLanguage.BANGLA) BanglaFontFamily else InterFontFamily
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    visualTransformation = if (
                                        previewController.fieldType == InputFieldType.PASSWORD ||
                                        previewController.fieldType == InputFieldType.PIN
                                    ) {
                                        PasswordVisualTransformation()
                                    } else {
                                        VisualTransformation.None
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("preview_text_field")
                                )
                            }
                            if (previewController.textValue.text.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable { previewController.clearText() }
                                        .testTag("clear_preview_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Clear preview text",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (glass.isGlassActive) {
                                        Modifier.drawBehind {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        if (glass.isDark) Color(0xFF28558A).copy(alpha = 0.36f)
                                                        else Color(0xFFBAD8FF).copy(alpha = 0.42f),
                                                        Color.Transparent
                                                    ),
                                                    center = Offset(size.width * 0.18f, size.height * 0.30f),
                                                    radius = size.width * 0.58f
                                                ),
                                                radius = size.width * 0.58f,
                                                center = Offset(size.width * 0.18f, size.height * 0.30f)
                                            )
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        if (glass.isDark) Color(0xFF24594E).copy(alpha = 0.30f)
                                                        else Color(0xFFBCE8DC).copy(alpha = 0.38f),
                                                        Color.Transparent
                                                    ),
                                                    center = Offset(size.width * 0.84f, size.height * 0.72f),
                                                    radius = size.width * 0.54f
                                                ),
                                                radius = size.width * 0.54f,
                                                center = Offset(size.width * 0.84f, size.height * 0.72f)
                                            )
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        if (glass.isDark) Color(0xFF5A442C).copy(alpha = 0.24f)
                                                        else Color(0xFFFFE5C2).copy(alpha = 0.34f),
                                                        Color.Transparent
                                                    ),
                                                    center = Offset(size.width * 0.52f, size.height * 0.18f),
                                                    radius = size.width * 0.42f
                                                ),
                                                radius = size.width * 0.42f,
                                                center = Offset(size.width * 0.52f, size.height * 0.18f)
                                            )
                                        }
                                    } else Modifier
                                )
                        ) {
                            KeyboardSurface(
                                state = previewController.toUiState(settings, clipboardItems),
                            onKeyPress = previewController::onKeyPress,
                            onAlternateSelected = previewController::onAlternateSelected,
                            onSwipeTrailCompleted = previewController::onSwipeTrailCompleted,
                            onSuggestionSelected = previewController::onSuggestionSelected,
                            onPasteSuggestionClick = previewController::onClipboardPaste,
                            onDismissPasteSuggestion = previewController::onDismissPasteSuggestion,
                            onRemoveDuplicateWord = previewController::onRemoveDuplicateWord,
                            onUndoCorrection = previewController::onUndoAutoCorrection,
                            onEmojiSelected = { emoji ->
                                previewController.onEmojiSelected(emoji)
                                onRecordEmoji(emoji)
                            },
                            onEmojiWithContextSelected = { emoji, contextKey, ignoredEmojis ->
                                previewController.onEmojiSelected(emoji)
                                onEmojiContextSelected(emoji, contextKey, ignoredEmojis)
                            },
                            onEmojiComboSelected = { combo ->
                                previewController.onEmojiSelected(combo)
                                onRecordEmojiCombo(combo)
                            },
                            onToggleFavoriteEmoji = onToggleFavoriteEmoji,
                            onSetPreferredSkinTone = onSetPreferredSkinTone,
                            onEmojiCategoryChanged = onEmojiCategoryChanged,
                            onRecordEmojiSearch = onRecordEmojiSearch,
                            onClearEmojiSearches = onClearEmojiSearches,
                            onClearRecentEmojis = onClearRecentEmojis,
                            onResetEmojiPersonalization = onResetEmojiPersonalization,
                            onToggleEmoji = previewController::toggleEmoji,
                            onToggleClipboard = previewController::toggleClipboard,
                            onToggleTextEdit = previewController::toggleTextEdit,
                            onToggleQuickSettings = previewController::toggleQuickSettings,
                            onTextEditAction = { action ->
                                previewController.onTextEditAction(
                                    action = action,
                                    systemClipboardText = clipboardManager.getText()?.text,
                                    onWriteClipboard = { copied -> clipboardManager.setText(AnnotatedString(copied)) }
                                )
                            },
                            onCloseOverlay = previewController::closeOverlay,
                            onClipboardPaste = previewController::onClipboardPaste,
                            onClipboardPin = onClipboardPin,
                            onClipboardPinBatch = onClipboardPinBatch,
                            onClipboardDelete = onClipboardDelete,
                            onClipboardDeleteBatch = onClipboardDeleteBatch,
                            onClipboardClear = onClipboardClear,
                            onClearExpiredClipboard = onClearExpiredClipboard,
                            onClipboardCopyAgain = { text -> clipboardManager.setText(AnnotatedString(text)) },
                            onImportSystemClipboard = {
                                val text = clipboardManager.getText()?.text.orEmpty()
                                if (text.isNotBlank() &&
                                    previewController.fieldType != InputFieldType.PASSWORD &&
                                    previewController.fieldType != InputFieldType.VISIBLE_PASSWORD &&
                                    previewController.fieldType != InputFieldType.PIN
                                ) {
                                    onImportClipboardText(text)
                                    true
                                } else false
                            },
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
                            onSetTabletLayout = onSetTabletLayout,
                            onQuickToggle = { key, enabled ->
                                if (key == "emoji_density_compact") {
                                    onSetEmojiDensityMode(if (enabled) EmojiDensityMode.COMPACT else EmojiDensityMode.COMFORTABLE)
                                } else {
                                    onSetToggle(key, enabled)
                                }
                            },
                            onQuickHeightScale = onSetHeightScale,
                            onQuickAnimationMode = onSetAnimationMode,
                            onQuickCycleTheme = onCycleThemePreset,
                            onOpenSettings = onOpenSettingsTab,
                            onSwitchLanguageLongPress = { previewController.setLanguageMenuVisible(true) },
                            onSelectLanguage = previewController::selectLanguage,
                            onDismissLanguageMenu = { previewController.setLanguageMenuVisible(false) },
                            onSpaceDragStart = previewController::onSpaceDragStart,
                            onSpaceDragDelta = previewController::onSpaceDragDelta,
                            onSpaceDragEnd = previewController::onSpaceDragEnd,
                            onBackspaceSwipeDeleteWord = previewController::onBackspaceSwipeDeleteWord,
                            applyNavigationBarInsets = false,
                                modifier = Modifier.clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                            )
                        }
                    }
                }
            }
        }

        // Real System Input Field Test
        item {
            IosSectionHeader("Test System Keyboard")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .liquidGlassCard(glass, RoundedCornerShape(20.dp), elevation = 6.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = systemFieldText,
                        onValueChange = { systemFieldText = it },
                        placeholder = { Text("Tap here to test the active Android IME") },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("system_ime_test_field")
                    )
                    Text(
                        text = if (isReady) {
                            "NOIR Keyboard is active! Try typing English, Bangla, or double-tap space."
                        } else {
                            "Enable & select NOIR Keyboard in Step 1 & 2 to test it system-wide."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Actions
        item {
            IosSectionHeader("Quick Customize")
            IosGroupedCard {
                IosNavigationRow(
                    title = "Themes & Liquid Glass",
                    value = settings.activeThemePreset.label,
                    icon = Icons.Rounded.TouchApp,
                    iconBg = Color(0xFF5AC8FA),
                    onClick = onOpenLiquidGlass
                )
                IosRowDivider()
                IosNavigationRow(
                    title = "Appearance & Size",
                    value = settings.appearanceMode.label,
                    icon = Icons.Rounded.Palette,
                    iconBg = Color(0xFF007AFF),
                    onClick = onOpenAppearance
                )
                IosRowDivider()
                IosNavigationRow(
                    title = "Languages",
                    value = settings.enabledLanguages.joinToString(", ") { it.displayName },
                    icon = Icons.Rounded.Language,
                    iconBg = Color(0xFF34C759),
                    onClick = onOpenLanguages
                )
                IosRowDivider()
                IosNavigationRow(
                    title = "Privacy & Permissions",
                    value = "Local only",
                    icon = Icons.Rounded.Security,
                    iconBg = Color(0xFF5856D6),
                    onClick = onOpenPrivacy
                )
            }
        }
    }
}

@Composable
private fun SetupStepRow(
    step: String,
    title: String,
    subtitle: String,
    completed: Boolean,
    buttonText: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (completed) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Completed",
                tint = IosGreenLight,
                modifier = Modifier.size(28.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = step,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (completed) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                contentColor = if (completed) MaterialTheme.colorScheme.onSurface else Color.White
            ),
            modifier = Modifier.testTag(tag)
        ) {
            Text(text = buttonText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
