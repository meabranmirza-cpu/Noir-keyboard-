package com.example.ime.ui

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.ime.EmojiCatalog
import com.example.ime.EmojiCategory
import com.example.ime.EmojiItem
import com.example.ui.theme.InterFontFamily

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EmojiPanel(
    colors: IosKeyboardColors,
    motion: KeyboardMotionSpec = KeyboardMotionSpec(reduceMotion = false, intensity = 0.8f),
    recentEmojis: List<String>,
    frequentEmojis: List<String> = emptyList(),
    favoriteEmojis: List<String> = emptyList(),
    showSkinToneHints: Boolean,
    panelHeight: Dp,
    onEmojiSelected: (String) -> Unit,
    onToggleFavorite: (String) -> Unit = {},
    onBackspace: () -> Unit,
    onCloseToAlpha: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(EmojiCategory.SMILEYS) }
    var searchQuery by remember { mutableStateOf("") }
    var longPressedItem by remember { mutableStateOf<EmojiItem?>(null) }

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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(colors.background)
            .padding(top = 4.dp)
            .testTag("emoji_panel")
    ) {
        // Inline bilingual (English + Bangla) Emoji Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.panelSurface)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search emojis",
                tint = colors.secondaryText,
                modifier = Modifier.size(16.dp)
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search Emoji (English / বাংলা)",
                        color = colors.secondaryText,
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = colors.keyText,
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emoji_search_input")
                )
            }
            if (searchQuery.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = colors.secondaryText,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(18.dp)
                        .clickable { searchQuery = "" }
                )
            }
        }

        // Category title & count
        if (searchQuery.isBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedCategory.title.uppercase(),
                    color = colors.secondaryText,
                    fontFamily = InterFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (displayedItems.isNotEmpty()) {
                    Text(
                        text = "${displayedItems.size}",
                        color = colors.secondaryText.copy(alpha = 0.7f),
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Emoji Grid with smooth category fade transition
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = Triple(selectedCategory, searchQuery.isNotBlank(), displayedItems),
                transitionSpec = {
                    if (!motion.isActive || motion.isLightweight) {
                        fadeIn(motion.layoutTween()) togetherWith fadeOut(motion.layoutTween())
                    } else {
                        val dir = if (targetState.first.ordinal >= initialState.first.ordinal) 1 else -1
                        (fadeIn(motion.layoutTween()) +
                            slideInHorizontally(motion.layoutTween()) { (it / 10) * dir } +
                            scaleIn(motion.layoutTween(), initialScale = if (motion.isBoost) 0.96f else 0.985f))
                            .togetherWith(fadeOut(motion.layoutTween()))
                    }
                },
                label = "emoji_grid_switch"
            ) { (cat, isSearching, itemsList) ->
                if (itemsList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val emptyText = when {
                            isSearching -> "No matching emojis"
                            cat == EmojiCategory.FAVORITES -> "Long-press any emoji to add it to Favorites"
                            cat == EmojiCategory.RECENT || cat == EmojiCategory.FREQUENT -> "Emojis you use will appear here"
                            else -> "No emojis"
                        }
                        Text(
                            text = emptyText,
                            color = colors.secondaryText,
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 42.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(itemsList, key = { "${cat.id}_${if (isSearching) "s" else "b"}_${it.emoji}" }) { item ->
                            Box(
                                modifier = Modifier
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .combinedClickable(
                                        onClick = { onEmojiSelected(item.emoji) },
                                        onLongClick = { longPressedItem = item }
                                    )
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "Emoji ${item.emoji}"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = item.emoji, fontSize = 26.sp)
                            }
                        }
                    }
                }
            }

            // Long-press popup: skin tones + Favorite star toggle
            longPressedItem?.let { item ->
                val isFav = item.emoji in favoriteEmojis
                val hasTones = showSkinToneHints && item.skinTones.isNotEmpty()
                Popup(
                    alignment = Alignment.Center,
                    onDismissRequest = { longPressedItem = null },
                    properties = PopupProperties(focusable = true)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.popupBg,
                        shadowElevation = 10.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .wrapContentWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasTones) {
                                item.skinTones.forEach { variant ->
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                onEmojiSelected(variant)
                                                longPressedItem = null
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = variant, fontSize = 26.sp)
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onEmojiSelected(item.emoji)
                                            longPressedItem = null
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = item.emoji, fontSize = 26.sp)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.chipBg.copy(alpha = 0.65f))
                                    .clickable {
                                        onToggleFavorite(item.emoji)
                                        longPressedItem = null
                                    }
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = if (isFav) "Remove from favorites" else "Add to favorites"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = null,
                                    tint = if (isFav) colors.accent else colors.popupText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Emoji Category Bar (ABC | Categories | Backspace)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(colors.candidateBarBg)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.specialKeyBg)
                    .clickable(onClick = onCloseToAlpha)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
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

            LazyRow(
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(EmojiCategory.entries) { cat ->
                    val active = cat == selectedCategory && searchQuery.isBlank()
                    val pillBg by animateColorAsState(
                        targetValue = if (active) colors.chipBg else Color.Transparent,
                        animationSpec = motion.keySpring(),
                        label = "emoji_cat_bg"
                    )
                    val catScale by animateFloatAsState(
                        targetValue = if (active && motion.isActive) (if (motion.isBoost) 1.14f else 1.06f) else 1f,
                        animationSpec = motion.panelSpring(),
                        label = "emoji_cat_scale"
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer {
                                scaleX = catScale
                                scaleY = catScale
                            }
                            .clip(RoundedCornerShape(17.dp))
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
                        Text(text = cat.icon, fontSize = 16.sp)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onBackspace)
                    .testTag("emoji_backspace_button"),
                contentAlignment = Alignment.Center
            ) {
                BackspaceKeyIcon(color = colors.specialKeyText, filled = false, size = 20.dp)
            }
        }
    }
}
