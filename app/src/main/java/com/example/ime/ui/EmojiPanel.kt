package com.example.ime.ui

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EmojiPeople
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiPeople
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.EmojiDensityMode
import com.example.ime.EmojiCatalog
import com.example.ime.EmojiCategory
import com.example.ime.EmojiItem
import com.example.ui.theme.InterFontFamily

/**
 * Redesigned NOIR iOS 27 Liquid Glass Emoji Panel.
 * Layout:
 * - TOP: Large pill-shaped Liquid Glass "Search Emoji" bar with bilingual autocomplete & combos strip
 * - MIDDLE: Spacious borderless multi-column scrollable Emoji Grid with preferred skin-tone memory
 * - BOTTOM: Minimalist vector-icon category bar with ABC return pill & Backspace control
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EmojiPanel(
    colors: IosKeyboardColors,
    motion: KeyboardMotionSpec = KeyboardMotionSpec(reduceMotion = false, intensity = 0.8f),
    recentEmojis: List<String>,
    frequentEmojis: List<String> = emptyList(),
    favoriteEmojis: List<String> = emptyList(),
    suggestedCombos: List<String> = emptyList(),
    recentSearches: List<String> = emptyList(),
    preferredSkinToneSuffix: String = "",
    emojiSizeScale: Float = 1.0f,
    emojiDensityMode: EmojiDensityMode = EmojiDensityMode.COMFORTABLE,
    emojiSpacingDp: Float = 4.0f,
    showSkinToneHints: Boolean,
    panelHeight: Dp,
    onEmojiSelected: (String) -> Unit,
    onComboSelected: (String) -> Unit = onEmojiSelected,
    onToggleFavorite: (String) -> Unit = {},
    onPreferredSkinToneSelected: (String) -> Unit = {},
    onSearchCommitted: (String) -> Unit = {},
    onClearSearches: () -> Unit = {},
    onClearRecentEmojis: () -> Unit = {},
    onBackspace: () -> Unit,
    onCloseToAlpha: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(EmojiCategory.SMILEYS) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var longPressedItem by remember { mutableStateOf<EmojiItem?>(null) }

    // Double-tap / duplicate insertion guard
    var lastInsertedEmoji by remember { mutableStateOf("") }
    var lastInsertTimeMs by remember { mutableLongStateOf(0L) }

    fun safeInsertEmoji(glyph: String) {
        val now = SystemClock.elapsedRealtime()
        if (glyph == lastInsertedEmoji && (now - lastInsertTimeMs) < 180L) return
        lastInsertedEmoji = glyph
        lastInsertTimeMs = now
        if (searchQuery.trim().length >= 2) {
            onSearchCommitted(searchQuery.trim())
        }
        onEmojiSelected(glyph)
    }

    fun safeInsertCombo(combo: String) {
        val now = SystemClock.elapsedRealtime()
        if (combo == lastInsertedEmoji && (now - lastInsertTimeMs) < 220L) return
        lastInsertedEmoji = combo
        lastInsertTimeMs = now
        onComboSelected(combo)
    }

    val safeScale = emojiSizeScale.coerceIn(0.85f, 1.25f)
    val safeSpacing = emojiSpacingDp.coerceIn(2f, 10f).dp
    val baseCellDp = if (emojiDensityMode == EmojiDensityMode.COMPACT) 38.dp else 44.dp
    val cellSize = (baseCellDp * safeScale).coerceIn(34.dp, 56.dp)
    val glyphSize = ((if (emojiDensityMode == EmojiDensityMode.COMPACT) 23f else 26.5f) * safeScale)
        .coerceIn(20f, 34f).sp

    val displayedItems = remember(selectedCategory, searchQuery, recentEmojis, frequentEmojis, favoriteEmojis) {
        when {
            searchQuery.isNotBlank() -> EmojiCatalog.search(searchQuery)
            selectedCategory == EmojiCategory.RECENT -> recentEmojis.distinct().map { EmojiCatalog.itemFor(it) }
            selectedCategory == EmojiCategory.FREQUENT -> {
                val base = if (frequentEmojis.isNotEmpty()) frequentEmojis else recentEmojis
                base.distinct().map { EmojiCatalog.itemFor(it) }
            }
            selectedCategory == EmojiCategory.FAVORITES -> favoriteEmojis.distinct().map { EmojiCatalog.itemFor(it) }
            else -> EmojiCatalog.byCategory[selectedCategory].orEmpty()
        }
    }

    val autocompleteChips = remember(searchQuery, recentSearches, isSearchFocused) {
        if (searchQuery.isNotBlank() || isSearchFocused) {
            EmojiCatalog.autocompleteQueries(searchQuery, recentSearches, limit = 8)
        } else emptyList()
    }

    val searchPillBrush = remember(colors.isDark, colors.panelSurface) {
        if (colors.isDark) {
            Brush.verticalGradient(
                listOf(
                    colors.panelSurface.copy(alpha = 0.99f),
                    Color(0xFF23252A).copy(alpha = 0.98f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.99f),
                    Color(0xFFF3F4F8).copy(alpha = 0.98f)
                )
            )
        }
    }
    val searchBorderColor = if (isSearchFocused) {
        colors.accent.copy(alpha = 0.72f)
    } else if (colors.isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.85f)
    }

    // Reserve generous room while matching panel height cleanly across devices
    val effectivePanelHeight = (panelHeight + 48.dp).coerceAtLeast(256.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(effectivePanelHeight)
            .background(colors.background)
            .padding(top = 8.dp)
            .testTag("emoji_panel")
    ) {
        // === TOP: Large Pill-Shaped Liquid Glass "Search Emoji" Bar ===
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .shadow(
                    elevation = if (colors.isDark) 2.dp else 4.dp,
                    shape = RoundedCornerShape(22.dp),
                    ambientColor = Color.Black.copy(alpha = 0.10f),
                    spotColor = Color.Black.copy(alpha = 0.12f)
                )
                .clip(RoundedCornerShape(22.dp))
                .background(searchPillBrush)
                .border(
                    width = if (isSearchFocused) 1.2.dp else 0.8.dp,
                    color = searchBorderColor,
                    shape = RoundedCornerShape(22.dp)
                )
                .height(42.dp)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search emojis",
                    tint = if (isSearchFocused) colors.accent else colors.secondaryText,
                    modifier = Modifier.size(19.dp)
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search Emoji",
                            color = colors.secondaryText.copy(alpha = 0.88f),
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.keyText,
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isSearchFocused = it.isFocused }
                            .testTag("emoji_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(colors.secondaryText.copy(alpha = 0.16f))
                            .clickable { searchQuery = "" }
                            .semantics {
                                role = Role.Button
                                contentDescription = "Clear emoji search"
                            }
                            .testTag("emoji_search_clear"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = colors.keyText.copy(alpha = 0.82f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        // === Autocomplete / Recent Searches Strip OR Contextual Emoji Combos Strip ===
        if (autocompleteChips.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .testTag("emoji_autocomplete_strip"),
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(autocompleteChips, key = { "ac_$it" }) { term ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.chipBg.copy(alpha = 0.72f))
                            .clickable {
                                searchQuery = term
                                onSearchCommitted(term)
                            }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = term,
                            color = colors.keyText,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
                if (searchQuery.isBlank() && recentSearches.isNotEmpty()) {
                    item(key = "ac_clear_recent") {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.secondaryText.copy(alpha = 0.10f))
                                .clickable(onClick = onClearSearches)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Clear",
                                color = colors.secondaryText,
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
        } else if (searchQuery.isBlank() && suggestedCombos.isNotEmpty() &&
            (selectedCategory == EmojiCategory.SMILEYS || selectedCategory == EmojiCategory.RECENT || selectedCategory == EmojiCategory.FREQUENT)
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .testTag("emoji_combos_strip"),
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(suggestedCombos.take(10), key = { "combo_$it" }) { combo ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.chipBg.copy(alpha = 0.56f))
                            .clickable { safeInsertCombo(combo) }
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "Emoji combo $combo"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = combo, fontSize = 16.sp, maxLines = 1)
                    }
                }
            }
        }

        // Subtle category header row with optional Clear action for Recent/Frequent
        if (searchQuery.isBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedCategory.title.uppercase(),
                    color = colors.secondaryText,
                    fontFamily = InterFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp
                )
                if ((selectedCategory == EmojiCategory.RECENT || selectedCategory == EmojiCategory.FREQUENT) &&
                    displayedItems.isNotEmpty()
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClearRecentEmojis)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear emoji history",
                            tint = colors.secondaryText.copy(alpha = 0.8f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Clear",
                            color = colors.secondaryText.copy(alpha = 0.85f),
                            fontFamily = InterFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else if (displayedItems.isNotEmpty()) {
                    Text(
                        text = "${displayedItems.size}",
                        color = colors.secondaryText.copy(alpha = 0.65f),
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }

        // === MIDDLE: Spacious, Borderless Multi-Column Emoji Grid ===
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = Triple(selectedCategory, searchQuery.isNotBlank(), displayedItems),
                transitionSpec = {
                    if (!motion.isActive || motion.isLightweight) {
                        fadeIn(motion.layoutTween()) togetherWith fadeOut(motion.layoutTween())
                    } else {
                        val dir = if (targetState.first.ordinal >= initialState.first.ordinal) 1 else -1
                        (fadeIn(motion.layoutTween()) +
                            slideInHorizontally(motion.layoutTween()) { (it / 12) * dir } +
                            scaleIn(motion.layoutTween(), initialScale = if (motion.isBoost) 0.97f else 0.988f))
                            .togetherWith(fadeOut(motion.layoutTween()))
                    }
                },
                label = "emoji_grid_switch"
            ) { (cat, isSearching, itemsList) ->
                if (itemsList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 34.dp, start = 24.dp, end = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val emptyText = when {
                            isSearching -> "No matching emojis for \"$searchQuery\""
                            cat == EmojiCategory.FAVORITES -> "Long-press any emoji to save it to Favorites"
                            cat == EmojiCategory.RECENT || cat == EmojiCategory.FREQUENT -> "Emojis you use will appear here"
                            else -> "No emojis"
                        }
                        Text(
                            text = emptyText,
                            color = colors.secondaryText,
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = cellSize),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(safeSpacing),
                        verticalArrangement = Arrangement.spacedBy(safeSpacing),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = itemsList,
                            key = { "${cat.id}_${if (isSearching) "s" else "b"}_${it.emoji}" }
                        ) { item ->
                            val displayGlyph = remember(item, preferredSkinToneSuffix) {
                                EmojiCatalog.applyPreferredSkinTone(item, preferredSkinToneSuffix)
                            }
                            val interactionSource = remember { MutableInteractionSource() }
                            val infoLabel = remember(item) { item.keywords.substringBefore(' ').ifBlank { item.emoji } }
                            Box(
                                modifier = Modifier
                                    .height(cellSize)
                                    .clip(RoundedCornerShape(10.dp))
                                    .combinedClickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = { safeInsertEmoji(displayGlyph) },
                                        onLongClick = { longPressedItem = item }
                                    )
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "Emoji $infoLabel"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = displayGlyph, fontSize = glyphSize)
                            }
                        }
                    }
                }
            }

            // === Long-Press Enlarged Preview Popup with Info, Variations, Related & Favorite ===
            longPressedItem?.let { item ->
                val isFav = item.emoji in favoriteEmojis
                val hasTones = showSkinToneHints && item.skinTones.isNotEmpty()
                val info = remember(item) { EmojiCatalog.infoFor(item) }
                val activeGlyph = remember(item, preferredSkinToneSuffix) {
                    EmojiCatalog.applyPreferredSkinTone(item, preferredSkinToneSuffix)
                }

                Popup(
                    alignment = Alignment.Center,
                    onDismissRequest = { longPressedItem = null },
                    properties = PopupProperties(focusable = true)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.popupBg,
                        shadowElevation = 14.dp,
                        modifier = Modifier
                            .widthIn(min = 240.dp, max = 330.dp)
                            .border(
                                width = 0.8.dp,
                                color = if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.90f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .testTag("emoji_preview_popup")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Header: Enlarged emoji + Name + Meaning + Favorite toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.chipBg.copy(alpha = 0.55f))
                                        .clickable {
                                            safeInsertEmoji(activeGlyph)
                                            longPressedItem = null
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = activeGlyph, fontSize = 36.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = info.name,
                                        color = colors.popupText,
                                        fontFamily = InterFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = info.meaning,
                                        color = colors.secondaryText,
                                        fontFamily = InterFontFamily,
                                        fontSize = 11.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(colors.chipBg.copy(alpha = 0.65f))
                                        .clickable {
                                            onToggleFavorite(item.emoji)
                                        }
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = if (isFav) "Remove from favorites" else "Add to favorites"
                                        }
                                        .testTag("emoji_preview_favorite_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = null,
                                        tint = if (isFav) colors.accent else colors.popupText,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }

                            // Skin-tone selector row (inserts AND saves preferred skin tone memory)
                            if (hasTones) {
                                HorizontalDivider(color = colors.candidateDivider)
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(item.skinTones, key = { "tone_$it" }) { variant ->
                                        val isCurrentTone = (preferredSkinToneSuffix.isEmpty() && variant == item.emoji) ||
                                            (preferredSkinToneSuffix.isNotEmpty() && variant.contains(preferredSkinToneSuffix))
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isCurrentTone) colors.accent.copy(alpha = 0.16f)
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    val matchedModifier = EmojiCatalog.skinToneModifiers
                                                        .firstOrNull { it.isNotEmpty() && variant.contains(it) }
                                                        .orEmpty()
                                                    onPreferredSkinToneSelected(matchedModifier)
                                                    safeInsertEmoji(variant)
                                                    longPressedItem = null
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = variant, fontSize = 26.sp)
                                        }
                                    }
                                }
                            }

                            // Related emojis row
                            if (info.relatedEmojis.isNotEmpty()) {
                                HorizontalDivider(color = colors.candidateDivider)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Related",
                                        color = colors.secondaryText,
                                        fontFamily = InterFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(end = 4.dp)
                                    )
                                    info.relatedEmojis.take(5).forEach { rel ->
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    safeInsertEmoji(rel)
                                                    longPressedItem = null
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = rel, fontSize = 22.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // === BOTTOM: Minimalist Vector Category Bar (ABC | Categories | Backspace) ===
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(colors.candidateBarBg)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.specialKeyBg)
                    .clickable(onClick = onCloseToAlpha)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Return to keyboard"
                    }
                    .testTag("emoji_abc_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ABC",
                    color = colors.specialKeyText,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(EmojiCategory.entries, key = { it.id }) { cat ->
                    val active = cat == selectedCategory && searchQuery.isBlank()
                    val pillBg by animateColorAsState(
                        targetValue = if (active) colors.chipBg else Color.Transparent,
                        animationSpec = motion.keySpring(),
                        label = "emoji_cat_bg"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (active) colors.accent else colors.secondaryText.copy(alpha = 0.85f),
                        animationSpec = motion.keySpring(),
                        label = "emoji_cat_tint"
                    )
                    val catScale by animateFloatAsState(
                        targetValue = if (active && motion.isActive) (if (motion.isBoost) 1.12f else 1.05f) else 1f,
                        animationSpec = motion.panelSpring(),
                        label = "emoji_cat_scale"
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .graphicsLayer {
                                scaleX = catScale
                                scaleY = catScale
                            }
                            .clip(CircleShape)
                            .background(pillBg)
                            .clickable {
                                searchQuery = ""
                                selectedCategory = cat
                            }
                            .testTag("emoji_cat_${cat.id}")
                            .semantics {
                                role = Role.Button
                                contentDescription = cat.title
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon(cat, active),
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(2.dp))

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onBackspace)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Delete"
                    }
                    .testTag("emoji_backspace_button"),
                contentAlignment = Alignment.Center
            ) {
                BackspaceKeyIcon(color = colors.specialKeyText, filled = false, size = 20.dp)
            }
        }
    }
}

private fun categoryIcon(cat: EmojiCategory, active: Boolean): ImageVector = when (cat) {
    EmojiCategory.RECENT -> if (active) Icons.Rounded.Schedule else Icons.Outlined.Schedule
    EmojiCategory.FREQUENT -> if (active) Icons.Rounded.Whatshot else Icons.Outlined.Whatshot
    EmojiCategory.FAVORITES -> if (active) Icons.Rounded.Star else Icons.Outlined.StarOutline
    EmojiCategory.SMILEYS -> if (active) Icons.Rounded.Mood else Icons.Outlined.Mood
    EmojiCategory.PEOPLE -> if (active) Icons.Rounded.EmojiPeople else Icons.Outlined.EmojiPeople
    EmojiCategory.NATURE -> if (active) Icons.Rounded.Pets else Icons.Outlined.Pets
    EmojiCategory.FOOD -> if (active) Icons.Rounded.Restaurant else Icons.Outlined.Restaurant
    EmojiCategory.TRAVEL -> if (active) Icons.Rounded.Flight else Icons.Outlined.Flight
    EmojiCategory.ACTIVITIES -> if (active) Icons.Rounded.SportsSoccer else Icons.Outlined.SportsSoccer
    EmojiCategory.OBJECTS -> if (active) Icons.Rounded.Lightbulb else Icons.Outlined.Lightbulb
    EmojiCategory.SYMBOLS -> if (active) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    EmojiCategory.FLAGS -> if (active) Icons.Rounded.Flag else Icons.Outlined.Flag
}
