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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiPeople
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.EmojiDensityMode
import com.example.ime.EmojiCatalog
import com.example.ime.EmojiCategory
import com.example.ime.EmojiCollection
import com.example.ime.EmojiExpandedLibrary
import com.example.ime.EmojiItem
import com.example.ime.ThreeTypeEmojiSuggestions
import com.example.ui.theme.InterFontFamily

/**
 * Redesigned NOIR iOS 27 Liquid Glass Emoji Panel (Four-Row Grid + Single-Row Suggestion Bar).
 * Strict vertical hierarchy optimized for maximum emoji visibility:
 * 1. TOP: Full-width pill-shaped Liquid Glass "Search Emoji" bar with integrated Menu button
 * 2. SINGLE ROW: One compact horizontally scrollable suggestion bar combining individual emojis + combos
 * 3. HEADER: Compact category / collection title and available count
 * 4. MAIN AREA: Dynamically sized borderless grid guaranteeing at least 4 complete visible rows
 * 5. BOTTOM: Refined minimalist vector category bar with active indicator dot, ABC & Backspace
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
    threeTypeSuggestions: ThreeTypeEmojiSuggestions = ThreeTypeEmojiSuggestions.DEFAULT,
    threeTypeBarEnabled: Boolean = true,
    personalLearningEnabled: Boolean = true,
    recentSearches: List<String> = emptyList(),
    preferredSkinToneSuffix: String = "",
    initialCategoryId: String = "smileys",
    emojiSizeScale: Float = 1.0f,
    emojiDensityMode: EmojiDensityMode = EmojiDensityMode.COMFORTABLE,
    emojiSpacingDp: Float = 4.0f,
    showSkinToneHints: Boolean,
    panelHeight: Dp,
    onEmojiSelected: (String) -> Unit,
    onEmojiWithContextSelected: (String, String, List<String>) -> Unit = { glyph, _, _ -> onEmojiSelected(glyph) },
    onComboSelected: (String) -> Unit = onEmojiSelected,
    onToggleFavorite: (String) -> Unit = {},
    onPreferredSkinToneSelected: (String) -> Unit = {},
    onCategoryChanged: (String) -> Unit = {},
    onTogglePersonalLearning: (Boolean) -> Unit = {},
    onSetDensityMode: (EmojiDensityMode) -> Unit = {},
    onSearchCommitted: (String) -> Unit = {},
    onClearSearches: () -> Unit = {},
    onClearRecentEmojis: () -> Unit = {},
    onResetEmojiPersonalization: () -> Unit = onClearRecentEmojis,
    onOpenSettings: () -> Unit = {},
    onBackspace: () -> Unit,
    onCloseToAlpha: () -> Unit
) {
    val initialCat = remember(initialCategoryId) {
        EmojiCategory.entries.firstOrNull { it.id == initialCategoryId } ?: EmojiCategory.SMILEYS
    }
    var selectedCategory by remember(initialCategoryId) { mutableStateOf(initialCat) }
    var activeCollection by remember { mutableStateOf(EmojiCollection.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var showMenuPopup by remember { mutableStateOf(false) }
    var longPressedItem by remember { mutableStateOf<EmojiItem?>(null) }

    // Double-tap / duplicate insertion guard
    var lastInsertedEmoji by remember { mutableStateOf("") }
    var lastInsertTimeMs by remember { mutableLongStateOf(0L) }

    fun safeInsertEmoji(glyph: String, fromThreeType: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (glyph == lastInsertedEmoji && (now - lastInsertTimeMs) < 180L) return
        lastInsertedEmoji = glyph
        lastInsertTimeMs = now
        if (searchQuery.trim().length >= 2) {
            onSearchCommitted(searchQuery.trim())
        }
        if (fromThreeType) {
            onEmojiWithContextSelected(glyph, threeTypeSuggestions.contextKey, threeTypeSuggestions.allDisplayed())
        } else {
            onEmojiSelected(glyph)
        }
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
    val baseColMinDp = if (emojiDensityMode == EmojiDensityMode.COMPACT) 36.dp else 41.dp
    val adaptiveColWidth = (baseColMinDp * safeScale).coerceIn(33.dp, 54.dp)

    val displayedItems = remember(selectedCategory, activeCollection, searchQuery, recentEmojis, frequentEmojis, favoriteEmojis) {
        when {
            searchQuery.isNotBlank() -> EmojiCatalog.search(searchQuery)
            activeCollection != EmojiCollection.ALL -> EmojiCatalog.itemsForCollection(activeCollection)
            selectedCategory == EmojiCategory.RECENT -> recentEmojis.distinct().map { EmojiCatalog.itemFor(it) }
            selectedCategory == EmojiCategory.FREQUENT -> {
                val base = if (frequentEmojis.isNotEmpty()) frequentEmojis else recentEmojis
                base.distinct().map { EmojiCatalog.itemFor(it) }
            }
            selectedCategory == EmojiCategory.FAVORITES -> favoriteEmojis.distinct().map { EmojiCatalog.itemFor(it) }
            else -> EmojiCatalog.byCategory[selectedCategory].orEmpty()
        }
    }

    // Build unified single-row individual emoji suggestions (context-aware 3-type interleaved with recent/frequent fallback)
    val singleRowIndividuals = remember(threeTypeSuggestions, threeTypeBarEnabled, frequentEmojis, recentEmojis) {
        val primary = if (threeTypeBarEnabled && !threeTypeSuggestions.isEmpty) {
            buildList {
                // Take balanced pairs from Text, Feeling, and Aesthetic for immediate variety on screen
                for (i in 0..2) {
                    threeTypeSuggestions.textMatch.getOrNull(i)?.let(::add)
                    threeTypeSuggestions.feelingMatch.getOrNull(i)?.let(::add)
                    threeTypeSuggestions.aestheticMatch.getOrNull(i)?.let(::add)
                }
            }
        } else emptyList()
        val combined = (primary + frequentEmojis + recentEmojis)
            .filter { it.isNotBlank() }
            .distinct()
        val front = combined.take(6)
        val overflow = combined.drop(6).take(6)
        front to overflow
    }
    val primaryRowEmojis = singleRowIndividuals.first
    val overflowRowEmojis = singleRowIndividuals.second
    val threeTypeGlyphSet = remember(threeTypeSuggestions) {
        threeTypeSuggestions.allDisplayed().toSet()
    }

    val autocompleteChips = remember(searchQuery, recentSearches, isSearchFocused) {
        if (searchQuery.isNotBlank() || isSearchFocused) {
            EmojiCatalog.autocompleteQueries(searchQuery, recentSearches, limit = 8)
        } else emptyList()
    }

    val glassSurfaceBrush = remember(colors.isDark, colors.panelSurface) {
        if (colors.isDark) {
            Brush.verticalGradient(
                listOf(
                    colors.panelSurface.copy(alpha = 0.94f),
                    Color(0xFF1E2025).copy(alpha = 0.90f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color(0xFFF2F4F8).copy(alpha = 0.88f)
                )
            )
        }
    }
    val glassBorderHighlight = if (colors.isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.88f)
    }
    val searchBorderColor = if (isSearchFocused) {
        colors.accent.copy(alpha = 0.72f)
    } else {
        glassBorderHighlight
    }

    val menuInteraction = remember { MutableInteractionSource() }
    val menuPressed by menuInteraction.collectIsPressedAsState()
    val menuScale by animateFloatAsState(
        targetValue = if (menuPressed && motion.isActive) 0.90f else 1f,
        animationSpec = motion.keySpring(),
        label = "emoji_menu_btn_scale"
    )

    // Total height keeps parity with Alpha layout and leaves room for >= 4 full rows in portrait
    val effectivePanelHeight = panelHeight.coerceAtLeast(296.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(effectivePanelHeight)
            .background(colors.background)
            .padding(top = 4.dp)
            .testTag("emoji_panel")
    ) {
        // === 1. TOP: Refined Liquid Glass "Search Emoji" Pill with Integrated Menu Button ===
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (colors.isDark) 2.dp else 3.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.10f)
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(glassSurfaceBrush)
                    .border(
                        width = if (isSearchFocused) 1.2.dp else 0.75.dp,
                        color = searchBorderColor,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .height(40.dp)
                    .padding(start = 13.dp, end = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search emojis",
                        tint = if (isSearchFocused) colors.accent else colors.secondaryText,
                        modifier = Modifier.size(19.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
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
                            onValueChange = {
                                searchQuery = it
                                if (it.isNotBlank() && showMenuPopup) showMenuPopup = false
                            },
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
                                .size(28.dp)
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

                    // Subtle separator before integrated menu control to prevent accidental clears
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .height(20.dp)
                            .background(colors.candidateDivider.copy(alpha = 0.7f))
                    )

                    // Dedicated Menu / Settings Button integrated at extreme right of Search Bar
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .graphicsLayer {
                                scaleX = menuScale
                                scaleY = menuScale
                            }
                            .clip(CircleShape)
                            .background(
                                if (showMenuPopup || activeCollection != EmojiCollection.ALL) {
                                    colors.accent.copy(alpha = 0.16f)
                                } else Color.Transparent
                            )
                            .clickable(
                                interactionSource = menuInteraction,
                                indication = null
                            ) {
                                showMenuPopup = !showMenuPopup
                            }
                            .semantics {
                                role = Role.Button
                                contentDescription = "Emoji menu and settings"
                            }
                            .testTag("emoji_menu_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = null,
                            tint = if (showMenuPopup || activeCollection != EmojiCollection.ALL) {
                                colors.accent
                            } else colors.keyText.copy(alpha = 0.78f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Inline Liquid Glass Emoji Menu Popover
            if (showMenuPopup) {
                Popup(
                    alignment = Alignment.TopEnd,
                    offset = IntOffset(0, 114),
                    onDismissRequest = { showMenuPopup = false },
                    properties = PopupProperties(focusable = true)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.popupBg,
                        shadowElevation = 14.dp,
                        modifier = Modifier
                            .width(248.dp)
                            .heightIn(max = 310.dp)
                            .border(
                                width = 0.8.dp,
                                color = if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.90f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .testTag("emoji_menu_popup")
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 6.dp)
                        ) {
                            MenuSectionLabel("QUICK FILTERS", colors)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                QuickFilterChip(
                                    label = "Favorites",
                                    selected = activeCollection == EmojiCollection.ALL && selectedCategory == EmojiCategory.FAVORITES,
                                    colors = colors,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        activeCollection = EmojiCollection.ALL
                                        searchQuery = ""
                                        selectedCategory = EmojiCategory.FAVORITES
                                        onCategoryChanged(EmojiCategory.FAVORITES.id)
                                        showMenuPopup = false
                                    }
                                )
                                QuickFilterChip(
                                    label = "Recent",
                                    selected = activeCollection == EmojiCollection.ALL && selectedCategory == EmojiCategory.RECENT,
                                    colors = colors,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        activeCollection = EmojiCollection.ALL
                                        searchQuery = ""
                                        selectedCategory = EmojiCategory.RECENT
                                        onCategoryChanged(EmojiCategory.RECENT.id)
                                        showMenuPopup = false
                                    }
                                )
                                QuickFilterChip(
                                    label = "Frequent",
                                    selected = activeCollection == EmojiCollection.ALL && selectedCategory == EmojiCategory.FREQUENT,
                                    colors = colors,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        activeCollection = EmojiCollection.ALL
                                        searchQuery = ""
                                        selectedCategory = EmojiCategory.FREQUENT
                                        onCategoryChanged(EmojiCategory.FREQUENT.id)
                                        showMenuPopup = false
                                    }
                                )
                            }

                            HorizontalDivider(
                                color = colors.candidateDivider,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            MenuSectionLabel("COLLECTIONS", colors)
                            EmojiCollection.entries.forEach { col ->
                                val selected = activeCollection == col
                                EmojiMenuRow(
                                    label = col.label,
                                    colors = colors,
                                    trailingCheck = selected,
                                    onClick = {
                                        activeCollection = col
                                        searchQuery = ""
                                        showMenuPopup = false
                                    }
                                )
                            }

                            HorizontalDivider(
                                color = colors.candidateDivider,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            MenuSectionLabel("PREFERENCES", colors)
                            EmojiMenuRow(
                                label = "Grid: ${emojiDensityMode.label}",
                                colors = colors,
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = {
                                    val next = if (emojiDensityMode == EmojiDensityMode.COMFORTABLE) {
                                        EmojiDensityMode.COMPACT
                                    } else EmojiDensityMode.COMFORTABLE
                                    onSetDensityMode(next)
                                    showMenuPopup = false
                                }
                            )
                            EmojiMenuRow(
                                label = if (personalLearningEnabled) "Learning: On" else "Learning: Off",
                                colors = colors,
                                icon = Icons.Rounded.Psychology,
                                trailingCheck = personalLearningEnabled,
                                onClick = {
                                    onTogglePersonalLearning(!personalLearningEnabled)
                                    showMenuPopup = false
                                }
                            )
                            EmojiMenuRow(
                                label = "Clear History & Searches",
                                colors = colors,
                                icon = Icons.Rounded.DeleteOutline,
                                onClick = {
                                    onClearRecentEmojis()
                                    showMenuPopup = false
                                }
                            )
                            EmojiMenuRow(
                                label = "Reset Preferences",
                                colors = colors,
                                icon = Icons.Rounded.Refresh,
                                onClick = {
                                    onResetEmojiPersonalization()
                                    showMenuPopup = false
                                }
                            )
                            EmojiMenuRow(
                                label = "Full Emoji Settings",
                                colors = colors,
                                icon = Icons.Outlined.Settings,
                                onClick = {
                                    showMenuPopup = false
                                    onOpenSettings()
                                }
                            )
                        }
                    }
                }
            }
        }

        // === 2. SINGLE-ROW SUGGESTION BAR: Fixed 36.dp height eliminates layout jumps ===
        val showAutocomplete = autocompleteChips.isNotEmpty()
        val hasSingleRowSuggestions = primaryRowEmojis.isNotEmpty() || suggestedCombos.isNotEmpty()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 4.dp)
                .height(36.dp)
                .shadow(
                    elevation = if (colors.isDark) 1.dp else 2.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = Color.Black.copy(alpha = 0.05f),
                    spotColor = Color.Black.copy(alpha = 0.07f)
                )
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (colors.isDark) Color.White.copy(alpha = 0.055f)
                    else Color.White.copy(alpha = 0.72f)
                )
                .border(
                    width = 0.65.dp,
                    color = if (colors.isDark) Color.White.copy(alpha = 0.13f)
                    else Color.White.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(18.dp)
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            AnimatedContent(
                targetState = showAutocomplete,
                transitionSpec = {
                    fadeIn(motion.layoutTween()) togetherWith fadeOut(motion.layoutTween())
                },
                label = "emoji_single_suggestion_row",
                modifier = Modifier.fillMaxSize()
            ) { isAutocomplete ->
                if (isAutocomplete) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("emoji_autocomplete_strip"),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(autocompleteChips, key = { "ac_$it" }) { term ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.chipBg.copy(alpha = 0.78f))
                                    .clickable {
                                        searchQuery = term
                                        onSearchCommitted(term)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = term,
                                    color = colors.keyText,
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                        if (searchQuery.isBlank() && recentSearches.isNotEmpty()) {
                            item(key = "ac_clear_recent") {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.secondaryText.copy(alpha = 0.12f))
                                        .clickable(onClick = onClearSearches)
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Clear",
                                        color = colors.secondaryText,
                                        fontFamily = InterFontFamily,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                } else if (hasSingleRowSuggestions) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("emoji_unified_suggestion_row"),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (primaryRowEmojis.isNotEmpty()) {
                            item(key = "single_row_individuals") {
                                Row(
                                    modifier = Modifier.testTag("emoji_three_type_strip"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    primaryRowEmojis.forEachIndexed { idx, glyph ->
                                        Box(
                                            modifier = Modifier
                                                .width(32.dp)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(9.dp))
                                                .clickable {
                                                    safeInsertEmoji(
                                                        glyph = glyph,
                                                        fromThreeType = glyph in threeTypeGlyphSet
                                                    )
                                                }
                                                .semantics {
                                                    role = Role.Button
                                                    contentDescription = "Suggested emoji $glyph"
                                                }
                                                .testTag("emoji_quick_$idx"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = glyph, fontSize = 18.5.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        if (primaryRowEmojis.isNotEmpty() && suggestedCombos.isNotEmpty()) {
                            item(key = "single_row_divider_combos") {
                                Box(
                                    modifier = Modifier
                                        .width(0.8.dp)
                                        .height(18.dp)
                                        .background(colors.candidateDivider.copy(alpha = 0.85f))
                                )
                            }
                        }

                        if (suggestedCombos.isNotEmpty()) {
                            item(key = "single_row_combos") {
                                Row(
                                    modifier = Modifier.testTag("emoji_combos_strip"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    suggestedCombos.take(10).forEach { combo ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (colors.isDark) Color.White.copy(alpha = 0.08f)
                                                    else colors.chipBg.copy(alpha = 0.65f)
                                                )
                                                .border(
                                                    width = 0.5.dp,
                                                    color = if (colors.isDark) Color.White.copy(alpha = 0.10f)
                                                    else Color.White.copy(alpha = 0.72f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { safeInsertCombo(combo) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                .semantics {
                                                    role = Role.Button
                                                    contentDescription = "Emoji combo $combo"
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = combo, fontSize = 14.5.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        if (overflowRowEmojis.isNotEmpty()) {
                            item(key = "single_row_divider_more") {
                                Box(
                                    modifier = Modifier
                                        .width(0.8.dp)
                                        .height(18.dp)
                                        .background(colors.candidateDivider.copy(alpha = 0.85f))
                                )
                            }
                            items(overflowRowEmojis, key = { "overflow_$it" }) { glyph ->
                                Box(
                                    modifier = Modifier
                                        .width(32.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable {
                                            safeInsertEmoji(
                                                glyph = glyph,
                                                fromThreeType = glyph in threeTypeGlyphSet
                                            )
                                        }
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = "More suggested emoji $glyph"
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = glyph, fontSize = 18.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "Tap emojis to personalize suggestions",
                            color = colors.secondaryText.copy(alpha = 0.75f),
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // === 3. COMPACT CATEGORY TITLE & COUNT ROW (fixed 21.dp budget for zero layout jump) ===
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(21.dp)
                .padding(horizontal = 14.dp)
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val heading = when {
                searchQuery.isNotBlank() -> "SEARCH RESULTS"
                activeCollection != EmojiCollection.ALL -> activeCollection.label.uppercase()
                else -> selectedCategory.title.uppercase()
            }
            Text(
                text = heading,
                color = colors.secondaryText.copy(alpha = 0.90f),
                fontFamily = InterFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.45.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (searchQuery.isBlank() && activeCollection != EmojiCollection.ALL) {
                Text(
                    text = "Show All",
                    color = colors.accent,
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { activeCollection = EmojiCollection.ALL }
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                )
            } else if (searchQuery.isBlank() &&
                (selectedCategory == EmojiCategory.RECENT || selectedCategory == EmojiCategory.FREQUENT) &&
                displayedItems.isNotEmpty()
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable(onClick = onClearRecentEmojis)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Clear emoji history",
                        tint = colors.secondaryText.copy(alpha = 0.8f),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Clear",
                        color = colors.secondaryText.copy(alpha = 0.85f),
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else if (displayedItems.isNotEmpty()) {
                Text(
                    text = "${displayedItems.size}",
                    color = colors.secondaryText.copy(alpha = 0.68f),
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // === 4. MAIN AREA: Dynamically Sized Borderless Grid (>= 4 Complete Visible Rows) ===
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val gridVertGap = (safeSpacing * 0.75f).coerceIn(2.dp, 4.dp)
            val gridHorizGap = (safeSpacing * 0.85f).coerceIn(2.dp, 6.dp)
            val gridVertPad = 1.dp
            // Fit at least 4 complete rows inside available vertical space without partial clipping
            val fourRowHeight = (maxHeight - (gridVertPad * 2) - (gridVertGap * 3)) / 4f
            val maxPreferredCell = (if (emojiDensityMode == EmojiDensityMode.COMPACT) 42.dp else 48.dp) * safeScale
            val cellHeight = fourRowHeight.coerceIn(33.dp, maxPreferredCell.coerceAtLeast(36.dp))
            val glyphSize = ((cellHeight.value * 0.62f) * safeScale.coerceIn(0.90f, 1.15f))
                .coerceIn(20.5f, 30f).sp

            AnimatedContent(
                targetState = Triple(
                    if (activeCollection != EmojiCollection.ALL) activeCollection.id else selectedCategory.id,
                    searchQuery.isNotBlank(),
                    displayedItems
                ),
                transitionSpec = {
                    if (!motion.isActive || motion.isLightweight) {
                        fadeIn(motion.layoutTween()) togetherWith fadeOut(motion.layoutTween())
                    } else {
                        (fadeIn(motion.layoutTween()) +
                            scaleIn(motion.layoutTween(), initialScale = if (motion.isBoost) 0.98f else 0.992f))
                            .togetherWith(fadeOut(motion.layoutTween()))
                    }
                },
                label = "emoji_grid_switch"
            ) { (sectionId, isSearching, itemsList) ->
                if (itemsList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val emptyText = when {
                            isSearching -> "No matching emojis for \"$searchQuery\""
                            sectionId == EmojiCategory.FAVORITES.id -> "Long-press any emoji to save it to Favorites"
                            sectionId == EmojiCategory.RECENT.id || sectionId == EmojiCategory.FREQUENT.id -> "Emojis you use will appear here"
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
                        columns = GridCells.Adaptive(minSize = adaptiveColWidth),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = gridVertPad),
                        horizontalArrangement = Arrangement.spacedBy(gridHorizGap),
                        verticalArrangement = Arrangement.spacedBy(gridVertGap),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("emoji_grid")
                    ) {
                        items(
                            items = itemsList,
                            key = { "${sectionId}_${if (isSearching) "s" else "b"}_${it.entryType.name}_${it.emoji}" },
                            contentType = { if (EmojiExpandedLibrary.isWideEntry(it)) "wide" else "glyph" },
                            span = { item ->
                                if (EmojiExpandedLibrary.isWideEntry(item)) GridItemSpan(2) else GridItemSpan(1)
                            }
                        ) { item ->
                            val isWide = EmojiExpandedLibrary.isWideEntry(item)
                            val displayGlyph = remember(item, preferredSkinToneSuffix) {
                                EmojiCatalog.applyPreferredSkinTone(item, preferredSkinToneSuffix)
                            }
                            val infoLabel = remember(item) { item.keywords.substringBefore(' ').ifBlank { item.emoji } }
                            Box(
                                modifier = Modifier
                                    .height(cellHeight)
                                    .clip(RoundedCornerShape(10.dp))
                                    .then(
                                        if (isWide) Modifier.background(colors.chipBg.copy(alpha = 0.42f))
                                        else Modifier
                                    )
                                    .combinedClickable(
                                        onClick = { safeInsertEmoji(displayGlyph) },
                                        onLongClick = { longPressedItem = item }
                                    )
                                    .padding(horizontal = if (isWide) 4.dp else 0.dp)
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "${item.entryType.label} $infoLabel"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = displayGlyph,
                                    fontSize = if (isWide && item.emoji.length >= 6) 12.5.sp else if (isWide) 15.5.sp else glyphSize,
                                    color = colors.keyText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // === Long-Press Enlarged Preview Popup ===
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = 54.dp, max = 96.dp)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.chipBg.copy(alpha = 0.55f))
                                        .clickable {
                                            safeInsertEmoji(activeGlyph)
                                            longPressedItem = null
                                        }
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = activeGlyph,
                                        fontSize = if (EmojiExpandedLibrary.isWideEntry(item)) 18.sp else 36.sp,
                                        color = colors.popupText,
                                        maxLines = 1
                                    )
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
                                        .clickable { onToggleFavorite(item.emoji) }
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

        // === 5. BOTTOM: Minimalist Liquid Glass Category Bar (ABC | Categories | Backspace) ===
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.6.dp)
                .background(colors.candidateDivider.copy(alpha = 0.55f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(colors.candidateBarBg.copy(alpha = 0.94f))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.specialKeyBg)
                    .clickable(onClick = onCloseToAlpha)
                    .padding(horizontal = 11.dp, vertical = 5.dp)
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
                    fontSize = 12.5.sp,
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
                    val active = cat == selectedCategory && searchQuery.isBlank() && activeCollection == EmojiCollection.ALL
                    val pillBg by animateColorAsState(
                        targetValue = if (active) colors.accent.copy(alpha = 0.14f) else Color.Transparent,
                        animationSpec = motion.keySpring(),
                        label = "emoji_cat_bg"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (active) colors.accent else colors.secondaryText.copy(alpha = 0.85f),
                        animationSpec = motion.keySpring(),
                        label = "emoji_cat_tint"
                    )
                    val catScale by animateFloatAsState(
                        targetValue = if (active && motion.isActive) (if (motion.isBoost) 1.08f else 1.04f) else 1f,
                        animationSpec = motion.panelSpring(),
                        label = "emoji_cat_scale"
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .graphicsLayer {
                                scaleX = catScale
                                scaleY = catScale
                            }
                            .clip(CircleShape)
                            .background(pillBg)
                            .clickable {
                                searchQuery = ""
                                activeCollection = EmojiCollection.ALL
                                selectedCategory = cat
                                onCategoryChanged(cat.id)
                            }
                            .testTag("emoji_cat_${cat.id}")
                            .semantics {
                                role = Role.Button
                                contentDescription = cat.title
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = categoryIcon(cat, active),
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(18.dp)
                            )
                            if (active) {
                                Spacer(modifier = Modifier.height(1.5.dp))
                                Box(
                                    modifier = Modifier
                                        .width(8.dp)
                                        .height(2.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(2.dp))

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(onClick = onBackspace)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Delete"
                    }
                    .testTag("emoji_backspace_button"),
                contentAlignment = Alignment.Center
            ) {
                BackspaceKeyIcon(color = colors.specialKeyText, filled = false, size = 19.dp)
            }
        }
    }
}

/**
 * Compact 3-group intelligent emoji bar without explanatory text clutter.
 * LEFT: Text Match | MIDDLE: Feeling & Thought Match | RIGHT: Aesthetic Match
 */
@Composable
fun ThreeTypeEmojiStrip(
    suggestions: ThreeTypeEmojiSuggestions,
    colors: IosKeyboardColors,
    modifier: Modifier = Modifier,
    slotTagPrefix: String = "emoji_tier",
    onEmojiClick: (String) -> Unit
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (colors.isDark) Color.White.copy(alpha = 0.055f)
                else Color.White.copy(alpha = 0.62f)
            )
            .border(
                width = 0.6.dp,
                color = if (colors.isDark) Color.White.copy(alpha = 0.12f)
                else Color.White.copy(alpha = 0.78f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmojiGroupSegment(
            emojis = suggestions.textMatch,
            label = "Text match emojis",
            tag = "${slotTagPrefix}_text",
            modifier = Modifier.weight(1f),
            onEmojiClick = onEmojiClick
        )
        Box(
            modifier = Modifier
                .width(0.8.dp)
                .height(18.dp)
                .background(colors.candidateDivider)
        )
        EmojiGroupSegment(
            emojis = suggestions.feelingMatch,
            label = "Feeling and thought emojis",
            tag = "${slotTagPrefix}_feeling",
            modifier = Modifier.weight(1f),
            onEmojiClick = onEmojiClick
        )
        Box(
            modifier = Modifier
                .width(0.8.dp)
                .height(18.dp)
                .background(colors.candidateDivider)
        )
        EmojiGroupSegment(
            emojis = suggestions.aestheticMatch,
            label = "Aesthetic emojis",
            tag = "${slotTagPrefix}_aesthetic",
            modifier = Modifier.weight(1f),
            onEmojiClick = onEmojiClick
        )
    }
}

@Composable
private fun EmojiGroupSegment(
    emojis: List<String>,
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    onEmojiClick: (String) -> Unit
) {
    Row(
        modifier = modifier
            .testTag(tag)
            .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        emojis.take(3).forEachIndexed { idx, glyph ->
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { onEmojiClick(glyph) }
                    .semantics {
                        role = Role.Button
                        contentDescription = "$label: $glyph"
                    }
                    .testTag("${tag}_$idx"),
                contentAlignment = Alignment.Center
            ) {
                Text(text = glyph, fontSize = 18.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MenuSectionLabel(text: String, colors: IosKeyboardColors) {
    Text(
        text = text,
        color = colors.secondaryText.copy(alpha = 0.85f),
        fontFamily = InterFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
    )
}

@Composable
private fun QuickFilterChip(
    label: String,
    selected: Boolean,
    colors: IosKeyboardColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.accent.copy(alpha = 0.16f) else colors.chipBg.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) colors.accent else colors.popupText,
            fontFamily = InterFontFamily,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun EmojiMenuRow(
    label: String,
    colors: IosKeyboardColors,
    icon: ImageVector? = null,
    trailingCheck: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.secondaryText,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            color = colors.popupText,
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingCheck) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = colors.accent,
                modifier = Modifier.size(16.dp)
            )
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
