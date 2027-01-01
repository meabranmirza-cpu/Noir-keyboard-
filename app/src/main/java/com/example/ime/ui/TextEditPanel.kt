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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LastPage
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InterFontFamily

enum class TextEditAction {
    UNDO,
    REDO,
    SELECT_ALL,
    COPY,
    CUT,
    PASTE,
    MOVE_LEFT,
    MOVE_RIGHT,
    MOVE_UP,
    MOVE_DOWN,
    MOVE_START,
    MOVE_END,
    TOGGLE_SELECT
}

@Composable
fun TextEditPanel(
    colors: IosKeyboardColors,
    glass: GlassMaterialSpec,
    isSelecting: Boolean,
    isPasswordField: Boolean,
    panelHeight: Dp,
    onAction: (TextEditAction) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(if (glass.isGlassActive) Color.Transparent else colors.background)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Text Editing",
                color = colors.keyText,
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Done",
                color = colors.accent,
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("text_edit_done")
            )
        }

        // Undo / Redo / Select All / Copy / Cut / Paste
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EditActionTile(
                icon = Icons.AutoMirrored.Rounded.Undo,
                label = "Undo",
                colors = colors,
                glass = glass,
                modifier = Modifier.weight(1f),
                onClick = { onAction(TextEditAction.UNDO) }
            )
            EditActionTile(
                icon = Icons.AutoMirrored.Rounded.Redo,
                label = "Redo",
                colors = colors,
                glass = glass,
                modifier = Modifier.weight(1f),
                onClick = { onAction(TextEditAction.REDO) }
            )
            EditActionTile(
                icon = Icons.Rounded.SelectAll,
                label = "Select All",
                colors = colors,
                glass = glass,
                modifier = Modifier.weight(1f),
                onClick = { onAction(TextEditAction.SELECT_ALL) }
            )
        }

        if (!isPasswordField) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditActionTile(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Copy",
                    colors = colors,
                    glass = glass,
                    modifier = Modifier.weight(1f),
                    onClick = { onAction(TextEditAction.COPY) }
                )
                EditActionTile(
                    icon = Icons.Rounded.ContentCut,
                    label = "Cut",
                    colors = colors,
                    glass = glass,
                    modifier = Modifier.weight(1f),
                    onClick = { onAction(TextEditAction.CUT) }
                )
                EditActionTile(
                    icon = Icons.Rounded.ContentPaste,
                    label = "Paste",
                    colors = colors,
                    glass = glass,
                    modifier = Modifier.weight(1f),
                    onClick = { onAction(TextEditAction.PASTE) }
                )
            }
        }

        // Cursor navigation cluster + Select toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditActionTile(
                icon = Icons.Rounded.FirstPage,
                label = "Start",
                colors = colors,
                glass = glass,
                modifier = Modifier.weight(0.9f),
                onClick = { onAction(TextEditAction.MOVE_START) }
            )
            EditActionTile(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                label = "Left",
                colors = colors,
                glass = glass,
                modifier = Modifier.weight(1f),
                onClick = { onAction(TextEditAction.MOVE_LEFT) }
            )
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelecting) colors.accent else colors.chipBg)
                    .clickable { onAction(TextEditAction.TOGGLE_SELECT) }
                    .semantics {
                        role = Role.Button
                        contentDescription = if (isSelecting) "Selection mode active" else "Enable selection mode"
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isSelecting) "Selecting" else "Select",
                    color = if (isSelecting) Color.White else colors.keyText,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            EditActionTile(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                label = "Right",
                colors = colors,
                glass = glass,
                modifier = Modifier.weight(1f),
                onClick = { onAction(TextEditAction.MOVE_RIGHT) }
            )
            EditActionTile(
                icon = Icons.Rounded.LastPage,
                label = "End",
                colors = colors,
                glass = glass,
                modifier = Modifier.weight(0.9f),
                onClick = { onAction(TextEditAction.MOVE_END) }
            )
        }
    }
}

@Composable
private fun EditActionTile(
    icon: ImageVector,
    label: String,
    colors: IosKeyboardColors,
    glass: GlassMaterialSpec,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .liquidGlassCard(material = glass, shape = shape, elevation = 2.dp)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.keyText,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = colors.secondaryText,
                fontFamily = InterFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
