package com.example.ime.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardLayoutMode
import com.example.ime.UndoCorrection
import com.example.ime.VoiceState
import com.example.ui.theme.BanglaFontFamily
import com.example.ui.theme.InterFontFamily

@Composable
fun CandidateBar(
    colors: IosKeyboardColors,
    glass: GlassMaterialSpec,
    motion: KeyboardMotionSpec,
    suggestions: List<String>,
    currentWord: String = "",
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
    onUndoClick: () -> Unit,
    onEmojiClick: () -> Unit,
    onClipboardClick: () -> Unit,
    onTextEditClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onOneHandedClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val barFont = if (language == KeyboardLanguage.BANGLA) BanglaFontFamily else InterFontFamily

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(colors.candidateBarBg),
        contentAlignment = Alignment.Center
    ) {
        when {
            isCursorDragActive -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .liquidGlassCard(glass, RoundedCornerShape(14.dp), elevation = 2.dp)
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
                            .liquidGlassCard(glass, RoundedCornerShape(10.dp), elevation = 1.dp)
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

            suggestions.isNotEmpty() && layoutMode == KeyboardLayoutMode.ALPHA -> {
                AnimatedContent(
                    targetState = suggestions,
                    transitionSpec = {
                        fadeIn(motion.layoutTween()) togetherWith fadeOut(motion.layoutTween())
                    },
                    label = "candidate_bar"
                ) { list ->
                    Row(
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        list.take(3).forEachIndexed { index, suggestion ->
                            if (index > 0) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(22.dp)
                                        .background(colors.candidateDivider)
                                )
                            }
                            val isQuoted = index == 0 &&
                                currentWord.isNotEmpty() &&
                                suggestion == currentWord &&
                                !suggestion.startsWith("“")
                            val displayText = if (isQuoted) "“$suggestion”" else suggestion
                            val isInlineMatch = inlineHint != null && suggestion == inlineHint && (index == 0 || index == 1)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { onSuggestionClick(suggestion) }
                                    .padding(horizontal = 4.dp)
                                    .testTag("suggestion_slot_$index")
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "Suggestion $suggestion"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = displayText,
                                    color = if (isInlineMatch) colors.accent else colors.keyText.copy(alpha = if (index == 1) 1f else 0.90f),
                                    fontFamily = barFont,
                                    fontSize = 15.sp,
                                    fontWeight = if (index == 1) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (showToolbar) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(22.dp)
                                    .background(colors.candidateDivider)
                            )
                            ToolbarIconButton(
                                contentDescription = "Text editing tools",
                                onClick = onTextEditClick
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            ToolbarIconButton(
                                contentDescription = if (isPasswordField) "Settings" else "Clipboard",
                                onClick = if (isPasswordField) onSettingsClick else onClipboardClick
                            ) {
                                Icon(
                                    imageVector = if (isPasswordField) Icons.Outlined.Settings else Icons.Outlined.ContentPaste,
                                    contentDescription = null,
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(18.dp)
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
