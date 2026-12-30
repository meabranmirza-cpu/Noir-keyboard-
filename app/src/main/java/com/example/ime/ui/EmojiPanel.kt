package com.example.ime.ui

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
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
    recentEmojis: List<String>,
    showSkinToneHints: Boolean,
    panelHeight: Dp,
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onCloseToAlpha: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(EmojiCategory.SMILEYS) }
    var searchQuery by remember { mutableStateOf("") }
    var skinToneItem by remember { mutableStateOf<EmojiItem?>(null) }

    val displayedItems = remember(selectedCategory, searchQuery, recentEmojis) {
        if (searchQuery.isNotBlank()) {
            EmojiCatalog.search(searchQuery)
        } else if (selectedCategory == EmojiCategory.RECENT) {
            recentEmojis.map { EmojiItem(it, "") }
        } else {
            EmojiCatalog.byCategory[selectedCategory].orEmpty()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(colors.background)
            .padding(top = 4.dp)
    ) {
        // Inline Emoji Search Bar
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
                        text = "Search Emoji",
                        color = colors.secondaryText,
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp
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
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchQuery.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = colors.secondaryText,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { searchQuery = "" }
                )
            }
        }

        // Category title
        if (searchQuery.isBlank()) {
            Text(
                text = selectedCategory.title.uppercase(),
                color = colors.secondaryText,
                fontFamily = InterFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
            )
        }

        // Emoji Grid
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (displayedItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching emojis",
                        color = colors.secondaryText,
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 44.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(displayedItems, key = { "${selectedCategory.id}_${it.emoji}" }) { item ->
                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .combinedClickable(
                                    onClick = { onEmojiSelected(item.emoji) },
                                    onLongClick = {
                                        if (showSkinToneHints && item.skinTones.isNotEmpty()) {
                                            skinToneItem = item
                                        } else {
                                            onEmojiSelected(item.emoji)
                                        }
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = item.emoji, fontSize = 27.sp)
                        }
                    }
                }
            }

            // Skin-tone selector popup
            skinToneItem?.let { item ->
                Popup(
                    alignment = Alignment.Center,
                    onDismissRequest = { skinToneItem = null },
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
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            item.skinTones.forEach { variant ->
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onEmojiSelected(variant)
                                            skinToneItem = null
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = variant, fontSize = 26.sp)
                                }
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
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.specialKeyBg)
                    .clickable(onClick = onCloseToAlpha)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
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
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(EmojiCategory.entries) { cat ->
                    val active = cat == selectedCategory && searchQuery.isBlank()
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(if (active) colors.chipBg else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable {
                                searchQuery = ""
                                selectedCategory = cat
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = cat.icon, fontSize = 16.sp)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onBackspace),
                contentAlignment = Alignment.Center
            ) {
                BackspaceKeyIcon(color = colors.specialKeyText, filled = false, size = 20.dp)
            }
        }
    }
}
