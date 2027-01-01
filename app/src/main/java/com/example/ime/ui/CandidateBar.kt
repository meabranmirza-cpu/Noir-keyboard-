package com.example.ime.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.ClipboardItemEntity
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardLayoutMode
import com.example.ime.ThreeTypeEmojiSuggestions
import com.example.ime.UndoCorrection
import com.example.ime.VoiceState
import com.example.ui.theme.BanglaFontFamily
import com.example.ui.theme.InterFontFamily

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CandidateBar(
    colors: IosKeyboardColors,
    glass: GlassMaterialSpec,
    motion: KeyboardMotionSpec,
    suggestions: List<String>,
    leftSuggestion: String = "",
    middleSuggestion: String = "",
    emojiSuggestions: List<String> = emptyList(),
    threeTypeEmojiSuggestions: ThreeTypeEmojiSuggestions = ThreeTypeEmojiSuggestions.DEFAULT,
    threeTypeEmojiBarEnabled: Boolean = false,
    pasteSuggestion: ClipboardItemEntity? = null,
    currentWord: String = "",
    duplicateWord: String? = null,
    inlineHint: String?,
    language: KeyboardLanguage,
    layoutMode: KeyboardLayoutMode,
    undoCorrection: UndoCorrection?,
    voiceState: VoiceState,
    showToolbar: Boolean,
    showEmojiAction: Boolean,
    showClipboardAction: Boolean,
    showVoiceAction: Boolean,
    isPasswordField: Boolean,
    isCursorDragActive: Boolean,
    onSuggestionClick: (String) -> Unit,
    onThreeTypeEmojiClick: (String) -> Unit = onSuggestionClick,
    onPasteSuggestionClick: (ClipboardItemEntity) -> Unit = {},
    onDismissPasteSuggestion: () -> Unit = {},
    onRemoveDuplicateClick: () -> Unit = {},
    onUndoClick: () -> Unit,
    onEmojiClick: () -> Unit,
    onClipboardClick: () -> Unit,
    onTextEditClick: () -> Unit,
    onQuickSettingsClick: () -> Unit = {},
    onVoiceClick: () -> Unit,
    onOneHandedClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val barFont = if (language == KeyboardLanguage.BANGLA) BanglaFontFamily else InterFontFamily
    var showEmojiAlts by remember { mutableStateOf(false) }
    var showThreeTypeMode by remember { mutableStateOf(false) }

    // Resolve the strict 3-slot model:
    // Slot 0 (Left): Correct Word Sense
    // Slot 1 (Middle): Personal Writing Style / Banglish / Natural Alternative
    // Slot 2 (Right): Strictly emoji-only Emoji Sense
    val resolvedLeft = leftSuggestion.ifBlank { suggestions.getOrNull(0).orEmpty() }
    val resolvedMiddle = middleSuggestion.ifBlank {
        suggestions.getOrNull(1)?.takeUnless { it.isEmojiLike() }.orEmpty()
    }
    val resolvedEmojis = remember(emojiSuggestions, suggestions) {
        val explicit = emojiSuggestions.filter { it.isNotBlank() && it.isEmojiLike() }.distinct().take(3)
        if (explicit.isNotEmpty()) explicit
        else suggestions.filter { it.isNotBlank() && it.isEmojiLike() }.distinct().take(3)
    }
    val primaryEmoji = resolvedEmojis.firstOrNull().orEmpty()
    val hasSmartSlots = resolvedLeft.isNotBlank() || resolvedMiddle.isNotBlank() || primaryEmoji.isNotBlank()
    val showPasteChip = pasteSuggestion != null && !isPasswordField && layoutMode == KeyboardLayoutMode.ALPHA

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clipToBounds()
            .background(if (glass.isGlassActive) Color.Transparent else colors.candidateBarBg),
        contentAlignment = Alignment.Center
    ) {
        when {
            isCursorDragActive -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .liquidGlassCard(glass, RoundedCornerShape(16.dp), elevation = 2.dp)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "↔  Slide to move cursor",
                        color = colors.keyText,
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            voiceState is VoiceState.Listening -> {
                val pulseAlpha = if (motion.reduceMotion) 1f else {
                    val inf = rememberInfiniteTransition(label = "mic_pulse")
                    val a by inf.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
                        label = "mic_dot"
                    )
                    a
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.accent.copy(alpha = 0.16f))
                        .clickable(onClick = onVoiceClick)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Listening for voice dictation, tap to stop"
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(colors.accent)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (language == KeyboardLanguage.BANGLA) "শুনছি… বন্ধ করতে ট্যাপ করুন" else "Listening… tap to stop",
                        color = colors.accent,
                        fontFamily = barFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            voiceState is VoiceState.Error -> {
                Text(
                    text = voiceState.message,
                    color = colors.secondaryText,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            undoCorrection != null -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .liquidGlassCard(glass, RoundedCornerShape(14.dp), elevation = 1.dp)
                            .clickable(onClick = onUndoClick)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("undo_autocorrect_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo correction",
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = " Undo “${undoCorrection.corrected}” → “${undoCorrection.original}”",
                            color = colors.keyText,
                            fontFamily = barFont,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ToolbarIconButton("Text edit tools", onTextEditClick) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = colors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            duplicateWord != null && layoutMode == KeyboardLayoutMode.ALPHA -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.chipBg)
                            .clickable(onClick = onRemoveDuplicateClick)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("remove_duplicate_word_chip")
                    ) {
                        Text(
                            text = "Repeated “$duplicateWord”  ·  ",
                            color = colors.secondaryText,
                            fontFamily = barFont,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Remove duplicate",
                            color = colors.accent,
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            showThreeTypeMode && threeTypeEmojiBarEnabled && !isPasswordField && layoutMode == KeyboardLayoutMode.ALPHA -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ThreeTypeEmojiStrip(
                        suggestions = threeTypeEmojiSuggestions,
                        colors = colors,
                        slotTagPrefix = "candidate_tier",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onEmojiClick = onThreeTypeEmojiClick
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(colors.chipBg.copy(alpha = 0.72f))
                            .clickable { showThreeTypeMode = false }
                            .semantics {
                                role = Role.Button
                                contentDescription = "Switch back to word suggestions"
                            }
                            .testTag("toggle_three_type_emoji_bar"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = colors.keyText,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            (hasSmartSlots || showPasteChip) && layoutMode == KeyboardLayoutMode.ALPHA -> {
                val barKey = Triple(resolvedLeft, resolvedMiddle, resolvedEmojis)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (threeTypeEmojiBarEnabled && !isPasswordField && !showPasteChip) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(colors.chipBg.copy(alpha = 0.50f))
                                .clickable { showThreeTypeMode = true }
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "Show three-type emoji suggestions"
                                }
                                .testTag("toggle_three_type_emoji_bar"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEmotions,
                                contentDescription = null,
                                tint = colors.accent.copy(alpha = 0.90f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Strict 3-part suggestion capsule (always keeps Left / Middle / Right Emoji slots visible)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (glass.isDark) Color.White.copy(alpha = 0.055f)
                                else Color.White.copy(alpha = 0.54f)
                            )
                            .border(
                                width = 0.6.dp,
                                color = if (glass.isDark) Color.White.copy(alpha = 0.12f)
                                else Color.White.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(18.dp)
                            )
                    ) {
                        AnimatedContent(
                            targetState = barKey,
                            transitionSpec = {
                                if (!motion.isActive || motion.isLightweight) {
                                    fadeIn(motion.suggestionTween()) togetherWith fadeOut(motion.suggestionTween())
                                } else {
                                    (fadeIn(motion.suggestionTween()) +
                                        slideInHorizontally(motion.suggestionTween()) { it / 16 })
                                        .togetherWith(
                                            fadeOut(motion.suggestionTween()) +
                                                slideOutHorizontally(motion.suggestionTween()) { -it / 20 }
                                        )
                                }
                            },
                            label = "candidate_bar"
                        ) { (left, middle, emojis) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight()
                                    .padding(horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Slot 0 (Left): Correct Word Sense
                                val leftDisplay = if (
                                    currentWord.isNotEmpty() &&
                                    left == currentWord &&
                                    !left.startsWith("“")
                                ) "“$left”" else left
                                val isLeftInline = inlineHint != null && left == inlineHint && left.isNotBlank()
                                Box(
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = left.isNotBlank()) { onSuggestionClick(left) }
                                        .padding(horizontal = 5.dp)
                                        .testTag("suggestion_slot_0")
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = if (left.isNotBlank()) "Word fix suggestion $left" else "No word correction"
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = leftDisplay,
                                        color = if (isLeftInline) colors.accent else colors.keyText,
                                        fontFamily = barFont,
                                        fontSize = if (showPasteChip) 14.sp else 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(0.8.dp)
                                        .height(20.dp)
                                        .background(colors.candidateDivider)
                                )

                                // Slot 1 (Middle): Personal Writing Style / Banglish Sense
                                val isMidInline = inlineHint != null && middle == inlineHint && middle.isNotBlank()
                                Box(
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = middle.isNotBlank()) { onSuggestionClick(middle) }
                                        .padding(horizontal = 5.dp)
                                        .testTag("suggestion_slot_1")
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = if (middle.isNotBlank()) "Writing style suggestion $middle" else "No style suggestion"
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = middle,
                                        color = if (isMidInline) colors.accent else colors.keyText.copy(alpha = 0.90f),
                                        fontFamily = barFont,
                                        fontSize = if (showPasteChip) 13.5.sp else 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(0.8.dp)
                                        .height(20.dp)
                                        .background(colors.candidateDivider)
                                )

                                // Slot 2 (Right): Strictly Emoji-Only Emoji Sense (long-press for up to 3 alternates)
                                val topEmoji = emojis.firstOrNull().orEmpty()
                                Box(
                                    modifier = Modifier
                                        .weight(0.72f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(14.dp))
                                        .combinedClickable(
                                            enabled = topEmoji.isNotBlank(),
                                            onClick = { onSuggestionClick(topEmoji) },
                                            onLongClick = {
                                                if (emojis.size > 1) showEmojiAlts = true
                                            }
                                        )
                                        .testTag("suggestion_slot_2")
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = if (topEmoji.isNotBlank()) "Emoji suggestion $topEmoji" else "No emoji suggestion"
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (topEmoji.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = topEmoji,
                                                fontSize = if (showPasteChip) 18.sp else 20.sp,
                                                maxLines = 1
                                            )
                                            if (emojis.size > 1) {
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.secondaryText.copy(alpha = 0.55f))
                                                )
                                            }
                                        }
                                    }

                                    if (showEmojiAlts && emojis.size > 1) {
                                        Popup(
                                            alignment = Alignment.TopCenter,
                                            offset = IntOffset(0, -110),
                                            onDismissRequest = { showEmojiAlts = false },
                                            properties = PopupProperties(focusable = true)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .liquidGlassCard(glass, RoundedCornerShape(18.dp), elevation = 10.dp)
                                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                emojis.forEachIndexed { idx, emoji ->
                                                    Box(
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .size(38.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable {
                                                                showEmojiAlts = false
                                                                onSuggestionClick(emoji)
                                                            }
                                                            .testTag("emoji_alt_$idx"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(text = emoji, fontSize = 21.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Compact Smart Clipboard Paste chip alongside the 3 slots (never replaces them)
                    if (showPasteChip && pasteSuggestion != null) {
                        val preview = remember(pasteSuggestion.content) {
                            val singleLine = pasteSuggestion.content
                                .replace('\n', ' ')
                                .replace(Regex("\\s+"), " ")
                                .trim()
                            if (singleLine.length > 10) singleLine.take(9) + "…" else singleLine
                        }
                        Row(
                            modifier = Modifier
                                .height(34.dp)
                                .widthIn(max = 122.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(colors.accent.copy(alpha = if (glass.isDark) 0.24f else 0.14f))
                                .border(
                                    width = 0.7.dp,
                                    color = colors.accent.copy(alpha = 0.42f),
                                    shape = RoundedCornerShape(17.dp)
                                )
                                .padding(start = 8.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxHeight()
                                    .clickable { onPasteSuggestionClick(pasteSuggestion) }
                                    .testTag("smart_paste_chip")
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "Paste copied text $preview"
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPaste,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = preview,
                                    color = colors.accent,
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onDismissPasteSuggestion)
                                    .testTag("smart_paste_dismiss")
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "Dismiss paste suggestion"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = colors.accent.copy(alpha = 0.85f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            showToolbar -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isPasswordField) "Private Input" else language.displayName,
                        color = colors.secondaryText,
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ToolbarIconButton("Text editing", onTextEditClick) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = if (layoutMode == KeyboardLayoutMode.TEXT_EDIT) colors.accent else colors.secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (showEmojiAction) {
                            ToolbarIconButton("Emoji", onEmojiClick) {
                                Icon(
                                    imageVector = Icons.Outlined.EmojiEmotions,
                                    contentDescription = null,
                                    tint = if (layoutMode == KeyboardLayoutMode.EMOJI) colors.accent else colors.secondaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (showClipboardAction && !isPasswordField) {
                            ToolbarIconButton("Clipboard", onClipboardClick) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPaste,
                                    contentDescription = null,
                                    tint = if (layoutMode == KeyboardLayoutMode.CLIPBOARD) colors.accent else colors.secondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (showVoiceAction && !isPasswordField) {
                            ToolbarIconButton("Voice typing", onVoiceClick) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        ToolbarIconButton("One-handed mode", onOneHandedClick) {
                            Icon(
                                imageVector = Icons.Rounded.Smartphone,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        ToolbarIconButton("Quick settings", onQuickSettingsClick) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = if (layoutMode == KeyboardLayoutMode.QUICK_SETTINGS) colors.accent else colors.secondaryText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        ToolbarIconButton("Settings", onSettingsClick) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun String.isEmojiLike(): Boolean {
    if (isBlank()) return false
    var hasEmojiChar = false
    for (ch in this) {
        val type = Character.getType(ch)
        if (ch.isSurrogate() || type == Character.OTHER_SYMBOL.toInt()) {
            hasEmojiChar = true
        } else if (ch != '\uFE0F' && ch != '\u200D' && ch != '\uFE0E') {
            return false
        }
    }
    return hasEmojiChar
}

@Composable
private fun ToolbarIconButton(
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
