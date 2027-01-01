package com.example.app.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app.components.IosGroupedCard
import com.example.app.components.IosRowDivider
import com.example.app.components.IosSectionFooter
import com.example.app.components.IosSectionHeader
import com.example.app.components.IosSegmentedPicker
import com.example.app.components.IosSliderRow
import com.example.app.components.IosToggleRow
import com.example.data.AppearanceMode
import com.example.data.CustomThemeRecord
import com.example.data.GlassStyle
import com.example.data.GradientPalette
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePreset
import com.example.ime.PreviewEditorController
import com.example.ime.ui.KeyboardSurface
import com.example.ime.ui.resolveGlassMaterial
import com.example.ime.ui.resolveKeyboardColors
import kotlin.math.roundToInt

@Composable
fun LiquidGlassScreen(
    settings: KeyboardSettings,
    onSetAppearance: (AppearanceMode) -> Unit,
    onSetGlassStyle: (GlassStyle) -> Unit,
    onApplyPreset: (KeyboardThemePreset) -> Unit,
    onSetGradientIndex: (Int) -> Unit,
    onSaveCustomTheme: (String) -> Unit,
    onApplyCustomTheme: (CustomThemeRecord) -> Unit,
    onOverwriteCustomTheme: (String) -> Unit,
    onRenameCustomTheme: (String, String) -> Unit,
    onDuplicateCustomTheme: (CustomThemeRecord) -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    onSetFloat: (String, Float) -> Unit,
    onSetToggle: (String, Boolean) -> Unit,
    onSetPerAppGlassOverride: (String, Float?) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    var showSaveDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CustomThemeRecord?>(null) }
    var themeNameInput by remember { mutableStateOf("") }

    SubScreenScaffold(title = "Themes & Liquid Glass", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            item {
                IosSectionHeader("Live Interactive Preview")
                val preview = remember { PreviewEditorController() }
                LaunchedEffect(settings) { preview.syncConfig(settings) }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = preview.textValue.text.ifEmpty { "Tap keys below to test ${settings.activeThemePreset.label}…" },
                                color = if (preview.textValue.text.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (preview.textValue.text.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable { preview.clearText() },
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
                        // Preview backdrop sample demonstrates real glass translucency (live IME uses actual host app behind window)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                                .background(
                                    Brush.linearGradient(
                                        if (systemDark) {
                                            listOf(Color(0xFF1B3A5C), Color(0xFF3E2B5C), Color(0xFF17454D))
                                        } else {
                                            listOf(Color(0xFFDCEBFF), Color(0xFFF3E2F8), Color(0xFFD9F2EA))
                                        }
                                    )
                                )
                        ) {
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
                                onToggleOneHanded = {},
                                onSetOneHanded = {},
                                onOpenSettings = {},
                                onSwitchLanguageLongPress = { preview.setLanguageMenuVisible(true) },
                                onSelectLanguage = preview::selectLanguage,
                                onDismissLanguageMenu = { preview.setLanguageMenuVisible(false) },
                                onSpaceDragStart = preview::onSpaceDragStart,
                                onSpaceDragDelta = preview::onSpaceDragDelta,
                                onSpaceDragEnd = preview::onSpaceDragEnd,
                                applyNavigationBarInsets = false,
                                modifier = Modifier.clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                            )
                        }
                    }
                }
                val liveBlurSupported = remember {
                    android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
                }
                IosSectionFooter(
                    if (liveBlurSupported) {
                        "Preview uses a sample backdrop. The live keyboard uses Android 12+ cross-window blur over the actual app when supported by your device."
                    } else {
                        "Preview uses a sample backdrop. On Android 7–11, the live keyboard uses lightweight translucent frosted tinting over the active app."
                    }
                )
            }

            // 10 Built-in Theme Presets
            item {
                IosSectionHeader("Theme Collection (10 Presets)")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(KeyboardThemePreset.entries) { preset ->
                        val isSelected = settings.activeThemePreset == preset && settings.activeCustomThemeId.isNullOrBlank()
                        ThemePresetCard(
                            preset = preset,
                            settings = settings,
                            systemDark = systemDark,
                            selected = isSelected,
                            onClick = { onApplyPreset(preset) }
                        )
                    }
                }
                IosSectionFooter("Every theme updates the real Android keyboard immediately and persists across restarts.")
            }

            // Curated Gradients for Custom Gradient preset
            item {
                IosSectionHeader("Atmospheric Gradient")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(GradientPalette.entries) { idx, palette ->
                        val dark = when (settings.appearanceMode) {
                            AppearanceMode.DARK -> true
                            AppearanceMode.LIGHT -> false
                            AppearanceMode.AUTOMATIC -> systemDark
                        }
                        val stops = (if (dark) palette.darkStops else palette.lightStops).map { Color(it) }
                        val selected = settings.activeThemePreset == KeyboardThemePreset.CUSTOM_GRADIENT &&
                            settings.customGradientIndex == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSetGradientIndex(idx) }
                                .padding(4.dp)
                                .testTag("gradient_palette_${palette.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(stops))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected gradient",
                                        tint = Color(palette.accentHex),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = palette.label,
                                fontSize = 11.sp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            item {
                IosSectionHeader("Material Style")
                IosGroupedCard {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val styles = GlassStyle.entries
                        IosSegmentedPicker(
                            options = styles.map { it.label.replace(" Glass", "") },
                            selectedIndex = styles.indexOf(settings.glassStyle).coerceAtLeast(0),
                            onSelected = { onSetGlassStyle(styles[it]) }
                        )
                        Text(
                            text = settings.glassStyle.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                IosSectionHeader("Appearance")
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
                IosSectionHeader("Glass & Keycap Controls")
                IosGroupedCard {
                    IosSliderRow(
                        title = "Background Visibility",
                        valueLabel = "${(settings.backgroundVisibilityLevel * 100).roundToInt()}%",
                        value = settings.backgroundVisibilityLevel,
                        valueRange = 0f..1f,
                        onValueChange = { onSetFloat("bg_visibility", it) }
                    )
                    IosRowDivider()
                    IosSliderRow(
                        title = "Glass Tint Strength",
                        valueLabel = "${(settings.glassTintStrength * 100).roundToInt()}%",
                        value = settings.glassTintStrength,
                        valueRange = 0f..1f,
                        onValueChange = { onSetFloat("glass_tint", it) }
                    )
                    IosRowDivider()
                    IosSliderRow(
                        title = "Glass Intensity",
                        valueLabel = "${(settings.glassIntensity * 100).roundToInt()}%",
                        value = settings.glassIntensity,
                        valueRange = 0f..1f,
                        onValueChange = { onSetFloat("glass_intensity", it) }
                    )
                    IosRowDivider()
                    IosSliderRow(
                        title = "Key Surface Opacity",
                        valueLabel = "${(settings.keySurfaceOpacity * 100).roundToInt()}%",
                        value = settings.keySurfaceOpacity,
                        valueRange = 0.40f..1.0f,
                        onValueChange = { onSetFloat("key_opacity", it) }
                    )
                    IosRowDivider()
                    IosSliderRow(
                        title = "Background Opacity",
                        valueLabel = "${(settings.backgroundOpacity * 100).roundToInt()}%",
                        value = settings.backgroundOpacity,
                        valueRange = 0.25f..1.0f,
                        onValueChange = { onSetFloat("bg_opacity", it) }
                    )
                    IosRowDivider()
                    IosSliderRow(
                        title = "Transparency Level",
                        valueLabel = "${(settings.glassTransparency * 100).roundToInt()}%",
                        value = settings.glassTransparency,
                        valueRange = 0f..1f,
                        onValueChange = { onSetFloat("glass_transparency", it) }
                    )
                    IosRowDivider()
                    IosSliderRow(
                        title = "Backdrop Blur",
                        valueLabel = "${(settings.glassBlurIntensity * 100).roundToInt()}%",
                        value = settings.glassBlurIntensity,
                        valueRange = 0f..1f,
                        onValueChange = { onSetFloat("glass_blur", it) }
                    )
                    IosRowDivider()
                    IosSliderRow(
                        title = "Edge Reflections",
                        valueLabel = "${(settings.glassReflectionIntensity * 100).roundToInt()}%",
                        value = settings.glassReflectionIntensity,
                        valueRange = 0f..1f,
                        onValueChange = { onSetFloat("glass_reflection", it) }
                    )
                    IosRowDivider()
                    IosSliderRow(
                        title = "Shadow Depth",
                        valueLabel = "${(settings.glassShadowDepth * 100).roundToInt()}%",
                        value = settings.glassShadowDepth,
                        valueRange = 0f..1f,
                        onValueChange = { onSetFloat("glass_shadow", it) }
                    )
                    IosRowDivider()
                    IosSliderRow(
                        title = "Specular Highlights",
                        valueLabel = "${(settings.glassHighlightIntensity * 100).roundToInt()}%",
                        value = settings.glassHighlightIntensity,
                        valueRange = 0f..1f,
                        onValueChange = { onSetFloat("glass_highlight", it) }
                    )
                    IosRowDivider()
                    IosSliderRow(
                        title = "Corner Roundness",
                        valueLabel = "${settings.cornerRadiusDp.roundToInt()}dp",
                        value = settings.cornerRadiusDp,
                        valueRange = 4f..14f,
                        onValueChange = { onSetFloat("corner_radius", it) }
                    )
                    IosRowDivider()
                    IosSliderRow(
                        title = "Animation Intensity",
                        valueLabel = "${(settings.animationIntensity * 100).roundToInt()}%",
                        value = settings.animationIntensity,
                        valueRange = 0f..1f,
                        onValueChange = { onSetFloat("anim_intensity", it) }
                    )
                }
                IosSectionFooter("Choose Classic or enable Reduce Transparency below for solid high-speed surfaces.")
            }

            item {
                IosSectionHeader("Living Flow & Contour Glow")
                IosGroupedCard {
                    IosToggleRow(
                        title = "Contour Glow Rim",
                        subtitle = "Luminous hairline lighting along keycaps, capsules, and popups",
                        checked = settings.contourGlowEnabled,
                        onCheckedChange = { onSetToggle("contour_glow", it) }
                    )
                    if (settings.contourGlowEnabled) {
                        IosRowDivider()
                        IosSliderRow(
                            title = "Contour Glow Intensity",
                            valueLabel = "${(settings.contourGlowIntensity * 100).roundToInt()}%",
                            value = settings.contourGlowIntensity,
                            valueRange = 0f..1f,
                            onValueChange = { onSetFloat("contour_glow_intensity", it) }
                        )
                    }
                    IosRowDivider()
                    IosToggleRow(
                        title = "Living Flow Motion",
                        subtitle = "Elastic spring responses and fluid capsule transitions",
                        checked = settings.livingFlowEnabled,
                        onCheckedChange = { onSetToggle("living_flow", it) }
                    )
                    IosRowDivider()
                    IosToggleRow(
                        title = "Dynamic Light Trail",
                        subtitle = "Subtle light follow effect during active gestures (auto-off in low-power)",
                        checked = settings.dynamicLightTrailEnabled,
                        onCheckedChange = { onSetToggle("dynamic_light_trail", it) }
                    )
                }
            }

            item {
                val commonApps = remember {
                    listOf(
                        "com.whatsapp" to "WhatsApp",
                        "com.facebook.orca" to "Messenger",
                        "com.instagram.android" to "Instagram",
                        "org.telegram.messenger" to "Telegram",
                        "com.android.chrome" to "Chrome",
                        "com.google.android.gm" to "Gmail",
                        "com.google.android.apps.messaging" to "Messages"
                    )
                }
                IosSectionHeader("Per-App Glass Overrides")
                IosGroupedCard {
                    commonApps.forEachIndexed { idx, (pkg, name) ->
                        if (idx > 0) IosRowDivider()
                        val override = settings.perAppGlassProfiles[pkg]
                        val displayValue = override ?: settings.backgroundOpacity
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (override != null) FontWeight.SemiBold else FontWeight.Normal
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (override != null) "Custom ${(override * 100).roundToInt()}%" else "Global",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 12.sp,
                                        color = if (override != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (override != null) {
                                        TextButton(
                                            onClick = { onSetPerAppGlassOverride(pkg, null) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text("Reset", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                            IosSliderRow(
                                title = "Tray Opacity",
                                valueLabel = "${(displayValue * 100).roundToInt()}%",
                                value = displayValue,
                                valueRange = 0.25f..1.0f,
                                onValueChange = { onSetPerAppGlassOverride(pkg, it) }
                            )
                        }
                    }
                }
                IosSectionFooter("Automatically adjusts keyboard tray translucency when typing inside each app.")
            }

            // Custom Themes Manager (Save, Rename, Duplicate, Edit/Overwrite, Delete)
            item {
                IosSectionHeader("Saved Custom Themes")
                IosGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                themeNameInput = ""
                                showSaveDialog = true
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("save_custom_theme_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Save Current Look as Custom Theme",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    settings.savedCustomThemes.forEach { theme ->
                        val isActive = settings.activeCustomThemeId == theme.id
                        IosRowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onApplyCustomTheme(theme) }
                                .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = theme.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isActive) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Active theme",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${theme.basePreset.label} • ${theme.cornerRadiusDp.roundToInt()}dp radius",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isActive) {
                                TextButton(onClick = { onOverwriteCustomTheme(theme.id) }) {
                                    Text("Update", fontSize = 12.sp)
                                }
                            }
                            IconButton(onClick = {
                                renameTarget = theme
                                themeNameInput = theme.name
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Rename theme", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDuplicateCustomTheme(theme) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate theme", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteCustomTheme(theme.id) }) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete theme",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                IosSectionHeader("Readability & Accessibility")
                IosGroupedCard {
                    IosToggleRow(
                        title = "Reduce Transparency",
                        subtitle = "Switch keyboard & settings to solid Classic surfaces",
                        checked = settings.reduceTransparency,
                        onCheckedChange = { onSetToggle("reduce_transparency", it) }
                    )
                    IosRowDivider()
                    IosToggleRow(
                        title = "Reduce Motion",
                        subtitle = "Minimize key, layout, and panel animations",
                        checked = settings.reduceMotion,
                        onCheckedChange = { onSetToggle("reduce_motion", it) }
                    )
                    IosRowDivider()
                    IosToggleRow(
                        title = "High Contrast",
                        subtitle = "Stronger key boundaries and label contrast",
                        checked = settings.highContrast,
                        onCheckedChange = { onSetToggle("high_contrast", it) }
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Theme") },
            text = {
                OutlinedTextField(
                    value = themeNameInput,
                    onValueChange = { themeNameInput = it },
                    label = { Text("Theme name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveCustomTheme(themeNameInput)
                        showSaveDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Theme") },
            text = {
                OutlinedTextField(
                    value = themeNameInput,
                    onValueChange = { themeNameInput = it },
                    label = { Text("New name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameCustomTheme(target.id, themeNameInput)
                        renameTarget = null
                    }
                ) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ThemePresetCard(
    preset: KeyboardThemePreset,
    settings: KeyboardSettings,
    systemDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val previewGlass = remember(preset, settings.customGradientIndex, systemDark) {
        val sampleSettings = settings.copy(
            activeThemePreset = preset,
            glassStyle = preset.recommendedGlass,
            reduceTransparency = false
        )
        resolveGlassMaterial(sampleSettings, isDark = systemDark)
    }
    val previewColors = remember(previewGlass) { resolveKeyboardColors(previewGlass) }

    Column(
        modifier = Modifier
            .width(114.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 2.dp else 0.75.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
            .testTag("theme_preset_${preset.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Mini live keyboard swatch
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(previewGlass.trayGradient)
                .padding(5.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                    repeat(5) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(previewColors.keyBg)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(previewColors.specialKeyBg)
                    )
                    Box(
                        modifier = Modifier
                            .weight(2.6f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(previewColors.keyBg)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(previewColors.primaryActionBg)
                    )
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
        Text(
            text = preset.label,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 12.sp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = preset.subtitle,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
