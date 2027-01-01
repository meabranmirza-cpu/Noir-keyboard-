package com.example.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnimationMode
import com.example.data.KeyboardSettings
import com.example.data.OneHandedMode
import com.example.ui.theme.InterFontFamily
import kotlin.math.roundToInt

/**
 * Compact in-keyboard Quick Settings overlay providing instant access to real typing & layout controls
 * without leaving the active host app. Matches exact panelHeight and opaque anti-ghosting surface.
 */
@Composable
fun QuickSettingsPanel(
    colors: IosKeyboardColors,
    settings: KeyboardSettings,
    panelHeight: Dp,
    onSetToggle: (String, Boolean) -> Unit,
    onSetHeightScale: (Float) -> Unit,
    onSetAnimationMode: (AnimationMode) -> Unit,
    onSetOneHanded: (OneHandedMode) -> Unit,
    onCycleTheme: () -> Unit,
    onOpenFullSettings: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("quick_settings_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Quick Settings",
                color = colors.keyText,
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.chipBg)
                        .clickable(onClick = onOpenFullSettings)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("quick_settings_all_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = colors.keyText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "All",
                        color = colors.keyText,
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "Done",
                    color = colors.accent,
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("quick_settings_done")
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Quick toggles row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickChipToggle(
                    label = "Numbers",
                    active = settings.dedicatedNumberRowEnabled,
                    colors = colors,
                    tag = "quick_toggle_numbers",
                    modifier = Modifier.weight(1f),
                    onClick = { onSetToggle("dedicated_number_row", !settings.dedicatedNumberRowEnabled) }
                )
                QuickChipToggle(
                    label = "Swipe Del",
                    active = settings.backspaceSwipeDeleteEnabled,
                    colors = colors,
                    tag = "quick_toggle_swipe_del",
                    modifier = Modifier.weight(1f),
                    onClick = { onSetToggle("backspace_swipe_delete", !settings.backspaceSwipeDeleteEnabled) }
                )
                QuickChipToggle(
                    label = "Auto-Pair",
                    active = settings.autoPairBracketsEnabled,
                    colors = colors,
                    tag = "quick_toggle_auto_pair",
                    modifier = Modifier.weight(1f),
                    onClick = { onSetToggle("auto_pair_brackets", !settings.autoPairBracketsEnabled) }
                )
            }

            // Height slider compact row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.panelSurface)
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Height",
                    color = colors.secondaryText,
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Slider(
                    value = settings.keyboardHeightScale,
                    onValueChange = onSetHeightScale,
                    valueRange = 0.85f..1.25f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                )
                Text(
                    text = "${(settings.keyboardHeightScale * 100).roundToInt()}%",
                    color = colors.keyText,
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Animation mode quick selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimationMode.entries.forEach { mode ->
                    QuickChipToggle(
                        label = mode.shortLabel,
                        active = settings.animationMode == mode,
                        colors = colors,
                        tag = "quick_anim_${mode.name.lowercase()}",
                        modifier = Modifier.weight(1f),
                        onClick = { onSetAnimationMode(mode) }
                    )
                }
            }

            // One-handed & Theme cycle row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OneHandedMode.entries.forEach { oh ->
                    QuickChipToggle(
                        label = if (oh == OneHandedMode.OFF) "Full" else oh.label,
                        active = settings.oneHandedMode == oh,
                        colors = colors,
                        tag = "quick_1h_${oh.name.lowercase()}",
                        modifier = Modifier.weight(1f),
                        onClick = { onSetOneHanded(oh) }
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1.25f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(colors.chipBg)
                        .clickable(onClick = onCycleTheme)
                        .padding(horizontal = 8.dp)
                        .testTag("quick_cycle_theme"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = " ${settings.activeThemePreset.label.substringBefore(" ")}",
                        color = colors.keyText,
                        fontFamily = InterFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickChipToggle(
    label: String,
    active: Boolean,
    colors: IosKeyboardColors,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) colors.accent else colors.chipBg)
            .clickable(onClick = onClick)
            .testTag(tag)
            .semantics {
                role = Role.Button
                contentDescription = "$label ${if (active) "on" else "off"}"
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) androidx.compose.ui.graphics.Color.White else colors.keyText,
            fontFamily = InterFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
