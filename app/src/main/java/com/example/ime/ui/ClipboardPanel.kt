package com.example.ime.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClipboardItemEntity
import com.example.data.ClipboardRetention
import com.example.ui.theme.InterFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClipboardPanel(
    colors: IosKeyboardColors,
    motion: KeyboardMotionSpec = KeyboardMotionSpec(),
    items: List<ClipboardItemEntity>,
    isEnabled: Boolean,
    isPasswordField: Boolean,
    panelHeight: Dp,
    onPaste: (ClipboardItemEntity) -> Unit,
    onTogglePin: (ClipboardItemEntity) -> Unit,
    onPinBatch: (List<Int>, Boolean) -> Unit = { _, _ -> },
    onDelete: (ClipboardItemEntity) -> Unit,
    onDeleteBatch: (List<Int>) -> Unit = {},
    onClearUnpinned: () -> Unit,
    onClearExpired: () -> Unit = {},
    onCopyAgain: (String) -> Unit = {},
    onImportSystemClipboard: () -> Boolean = { false },
    onCloseToAlpha: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectionMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Int>() }
    var importFeedback by remember { mutableStateOf<String?>(null) }
    var pendingDeletePinned by remember { mutableStateOf<List<ClipboardItemEntity>?>(null) }
    val nowMillis = remember(items) { System.currentTimeMillis() }

    val filtered = remember(items, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) items else items.filter { it.content.contains(q, ignoreCase = true) }
    }
    val pinnedItems = remember(filtered) { filtered.filter { it.isPinned } }
    val expiringSoonItems = remember(filtered, nowMillis) {
        filtered.filter { ClipboardRetention.isExpiringSoon(it, nowMillis) }
    }
    val expiredCount = remember(items, nowMillis) {
        items.count { ClipboardRetention.isExpired(it, nowMillis) }
    }
    val recentItems = remember(filtered, expiringSoonItems) {
        val expiringIds = expiringSoonItems.map { it.id }.toSet()
        filtered.filter { !it.isPinned && it.id !in expiringIds }
    }

    fun toggleSelect(id: Int) {
        if (id in selectedIds) selectedIds.remove(id) else selectedIds.add(id)
        if (selectedIds.isEmpty()) selectionMode = false
    }

    fun requestDeleteSingle(item: ClipboardItemEntity) {
        if (item.isPinned) {
            pendingDeletePinned = listOf(item)
        } else {
            onDelete(item)
        }
    }

    fun requestDeleteBatch(ids: List<Int>) {
        val targets = items.filter { it.id in ids }
        if (targets.any { it.isPinned }) {
            pendingDeletePinned = targets
        } else {
            onDeleteBatch(ids)
            selectedIds.clear()
            selectionMode = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("clipboard_panel")
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (selectionMode) "${selectedIds.size} selected" else "Clipboard",
                color = colors.keyText,
                fontFamily = InterFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!isPasswordField && isEnabled && !selectionMode) {
                    Text(
                        text = "Import",
                        color = colors.accent,
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val ok = onImportSystemClipboard()
                                importFeedback = if (ok) "Imported" else "Nothing new to import"
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                            .testTag("clipboard_import_button")
                    )
                    if (items.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectionMode = true
                                    selectedIds.clear()
                                }
                                .testTag("clipboard_select_mode_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SelectAll,
                                contentDescription = "Select multiple",
                                tint = colors.secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (expiredCount > 0) {
                        Text(
                            text = "Clear Expired",
                            color = Color(0xFFE07A00),
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onClearExpired)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("clipboard_clear_expired_button")
                        )
                    }
                    if (recentItems.isNotEmpty() || expiringSoonItems.isNotEmpty()) {
                        Text(
                            text = "Clear",
                            color = colors.secondaryText,
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onClearUnpinned)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("clipboard_clear_recent_button")
                        )
                    }
                }
                if (selectionMode) {
                    Text(
                        text = "Cancel",
                        color = colors.secondaryText,
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectionMode = false
                                selectedIds.clear()
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "Done",
                    color = colors.accent,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onCloseToAlpha)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (importFeedback != null) {
            Text(
                text = importFeedback.orEmpty(),
                color = colors.secondaryText,
                fontFamily = InterFontFamily,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // Batch Actions Toolbar
        if (selectionMode && selectedIds.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.chipBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pin",
                    color = colors.accent,
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        onPinBatch(selectedIds.toList(), true)
                        selectedIds.clear()
                        selectionMode = false
                    }
                )
                Text(
                    text = "Unpin",
                    color = colors.keyText,
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        onPinBatch(selectedIds.toList(), false)
                        selectedIds.clear()
                        selectionMode = false
                    }
                )
                Text(
                    text = "Delete",
                    color = Color(0xFFD93025),
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        requestDeleteBatch(selectedIds.toList())
                    }
                )
            }
        }

        // Search Bar
        if (!isPasswordField && isEnabled && items.isNotEmpty() && !selectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.chipBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.secondaryText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search saved clips…",
                            color = colors.secondaryText.copy(alpha = 0.72f),
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.keyText,
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clipboard_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = "Clear search",
                        tint = colors.secondaryText,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }
        }

        when {
            isPasswordField -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Protected",
                            tint = colors.secondaryText,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "Clipboard hidden in sensitive fields",
                            color = colors.secondaryText,
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            !isEnabled -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Clipboard history is turned off in Settings",
                        color = colors.secondaryText,
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp
                    )
                }
            }
            filtered.isEmpty() -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No matching clips" else "No saved clips yet",
                            color = colors.keyText,
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tap Import or copy text to save privately on this device.",
                            color = colors.secondaryText,
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    if (pinnedItems.isNotEmpty()) {
                        item(key = "section_pinned") {
                            Text(
                                text = "PINNED (PERMANENT)",
                                color = colors.secondaryText,
                                fontFamily = InterFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        items(pinnedItems, key = { "pin_${it.id}" }) { item ->
                            ClipboardEntryRow(
                                item = item,
                                nowMillis = nowMillis,
                                colors = colors,
                                motion = motion,
                                selectionMode = selectionMode,
                                isSelected = item.id in selectedIds,
                                onTap = {
                                    if (selectionMode) toggleSelect(item.id) else onPaste(item)
                                },
                                onLongPressSelect = {
                                    selectionMode = true
                                    if (item.id !in selectedIds) selectedIds.add(item.id)
                                },
                                onCopyAgain = { onCopyAgain(item.content) },
                                onTogglePin = { onTogglePin(item) },
                                onDelete = { requestDeleteSingle(item) },
                                modifier = if (motion.isActive) Modifier.animateItem() else Modifier
                            )
                        }
                    }

                    if (expiringSoonItems.isNotEmpty()) {
                        item(key = "section_expiring_soon") {
                            Text(
                                text = "EXPIRING SOON",
                                color = Color(0xFFD97706),
                                fontFamily = InterFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        items(expiringSoonItems, key = { "exp_${it.id}" }) { item ->
                            ClipboardEntryRow(
                                item = item,
                                nowMillis = nowMillis,
                                colors = colors,
                                motion = motion,
                                selectionMode = selectionMode,
                                isSelected = item.id in selectedIds,
                                onTap = {
                                    if (selectionMode) toggleSelect(item.id) else onPaste(item)
                                },
                                onLongPressSelect = {
                                    selectionMode = true
                                    if (item.id !in selectedIds) selectedIds.add(item.id)
                                },
                                onCopyAgain = { onCopyAgain(item.content) },
                                onTogglePin = { onTogglePin(item) },
                                onDelete = { requestDeleteSingle(item) },
                                modifier = if (motion.isActive) Modifier.animateItem() else Modifier
                            )
                        }
                    }

                    if (recentItems.isNotEmpty()) {
                        item(key = "section_recent") {
                            Text(
                                text = "RECENT COPIES",
                                color = colors.secondaryText,
                                fontFamily = InterFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        items(recentItems, key = { "rec_${it.id}" }) { item ->
                            ClipboardEntryRow(
                                item = item,
                                nowMillis = nowMillis,
                                colors = colors,
                                motion = motion,
                                selectionMode = selectionMode,
                                isSelected = item.id in selectedIds,
                                onTap = {
                                    if (selectionMode) toggleSelect(item.id) else onPaste(item)
                                },
                                onLongPressSelect = {
                                    selectionMode = true
                                    if (item.id !in selectedIds) selectedIds.add(item.id)
                                },
                                onCopyAgain = { onCopyAgain(item.content) },
                                onTogglePin = { onTogglePin(item) },
                                onDelete = { requestDeleteSingle(item) },
                                modifier = if (motion.isActive) Modifier.animateItem() else Modifier
                            )
                        }
                    }
                }
            }
        }
    }

    // Explicit confirmation required before deleting ANY pinned clip
    val confirmTargets = pendingDeletePinned
    if (confirmTargets != null) {
        val pinnedCount = confirmTargets.count { it.isPinned }
        AlertDialog(
            onDismissRequest = { pendingDeletePinned = null },
            title = { Text("Delete pinned clip${if (pinnedCount > 1) "s" else ""}?") },
            text = {
                Text(
                    if (confirmTargets.size == 1) {
                        "This item is permanently pinned. Are you sure you want to delete it?"
                    } else {
                        "Your selection includes $pinnedCount permanently pinned item${if (pinnedCount > 1) "s" else ""}. Delete anyway?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (confirmTargets.size == 1) {
                            onDelete(confirmTargets.first())
                        } else {
                            onDeleteBatch(confirmTargets.map { it.id })
                            selectedIds.clear()
                            selectionMode = false
                        }
                        pendingDeletePinned = null
                    }
                ) {
                    Text("Delete", color = Color(0xFFD93025), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePinned = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClipboardEntryRow(
    item: ClipboardItemEntity,
    nowMillis: Long,
    colors: IosKeyboardColors,
    motion: KeyboardMotionSpec,
    selectionMode: Boolean,
    isSelected: Boolean,
    onTap: () -> Unit,
    onLongPressSelect: () -> Unit,
    onCopyAgain: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val rowBg by animateColorAsState(
        targetValue = if (isSelected) colors.accent.copy(alpha = 0.14f) else colors.chipBg,
        animationSpec = motion.keySpring(),
        label = "clip_row_bg"
    )
    val pinScale by animateFloatAsState(
        targetValue = if (item.isPinned && motion.isActive) (if (motion.isBoost) 1.16f else 1.06f) else 1f,
        animationSpec = motion.panelSpring(),
        label = "clip_pin_scale"
    )

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(rowBg)
                .combinedClickable(
                    onClick = onTap,
                    onLongClick = {
                        if (selectionMode) onLongPressSelect() else menuExpanded = true
                    }
                )
                .padding(horizontal = 11.dp, vertical = 8.dp)
                .testTag("clipboard_item_${item.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) colors.accent else colors.secondaryText,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.content,
                    color = colors.keyText,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    fontWeight = if (item.isPinned) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.isPinned) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "Pinned",
                                color = colors.accent,
                                fontFamily = InterFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (item.contentType != "TEXT") {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.secondaryText.copy(alpha = 0.14f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = item.contentType,
                                color = colors.secondaryText,
                                fontFamily = InterFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (!item.isPinned && item.expiresAtMillis > 0L) {
                        val isSoon = ClipboardRetention.isExpiringSoon(item, nowMillis)
                        val label = ClipboardRetention.formatRemaining(item, nowMillis)
                        Text(
                            text = label,
                            color = if (isSoon) Color(0xFFD97706) else colors.secondaryText.copy(alpha = 0.85f),
                            fontFamily = InterFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = if (isSoon) FontWeight.SemiBold else FontWeight.Normal
                        )
                    } else {
                        Text(
                            text = formatRelativeClipTime(item.createdAt),
                            color = colors.secondaryText.copy(alpha = 0.80f),
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            if (!selectionMode) {
                Icon(
                    imageVector = if (item.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (item.isPinned) "Unpin clip" else "Pin clip permanently",
                    tint = if (item.isPinned) colors.accent else colors.secondaryText,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(20.dp)
                        .graphicsLayer {
                            scaleX = pinScale
                            scaleY = pinScale
                        }
                        .clickable(onClick = onTogglePin)
                        .testTag("clipboard_pin_${item.id}")
                )
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete clip",
                    tint = colors.secondaryText,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(20.dp)
                        .clickable(onClick = onDelete)
                        .testTag("clipboard_delete_${item.id}")
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Paste") },
                leadingIcon = { Icon(Icons.Rounded.ContentPasteGo, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onTap()
                }
            )
            DropdownMenuItem(
                text = { Text("Copy again") },
                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onCopyAgain()
                }
            )
            DropdownMenuItem(
                text = { Text(if (item.isPinned) "Unpin" else "Pin permanently") },
                leadingIcon = {
                    Icon(
                        if (item.isPinned) Icons.Outlined.PushPin else Icons.Rounded.PushPin,
                        contentDescription = null
                    )
                },
                onClick = {
                    menuExpanded = false
                    onTogglePin()
                }
            )
            DropdownMenuItem(
                text = { Text("Select multiple") },
                leadingIcon = { Icon(Icons.Rounded.SelectAll, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onLongPressSelect()
                }
            )
            DropdownMenuItem(
                text = { Text("Delete", color = Color(0xFFD93025)) },
                leadingIcon = {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = Color(0xFFD93025))
                },
                onClick = {
                    menuExpanded = false
                    onDelete()
                }
            )
        }
    }
}

private fun formatRelativeClipTime(timestampMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)) / 1000L
    return when {
        diffSec < 60 -> "Just now"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        diffSec < 86400 -> "${diffSec / 3600}h ago"
        diffSec < 604800 -> "${diffSec / 86400}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestampMs))
    }
}
