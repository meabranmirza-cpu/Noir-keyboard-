package com.example.ime.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.KeyboardLanguage
import com.example.data.ShiftState
import com.example.ime.KeySpec
import com.example.ime.KeyType
import com.example.ime.NormalizedPoint
import com.example.ui.theme.BanglaFontFamily
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class KeyLayoutEntry(
    val key: KeySpec,
    val rowIndex: Int,
    val keyIndex: Int,
    val rowSize: Int,
    val bounds: Rect
)

@Composable
fun KeyboardGrid(
    rows: List<List<KeySpec>>,
    colors: IosKeyboardColors,
    glass: GlassMaterialSpec,
    motion: KeyboardMotionSpec,
    language: KeyboardLanguage,
    shiftState: ShiftState,
    banglaShifted: Boolean,
    characterPreviewEnabled: Boolean,
    longPressAlternatesEnabled: Boolean,
    swipeTypingEnabled: Boolean,
    keyHeight: Dp,
    rowSpacing: Dp,
    isIndentedSecondRow: Boolean,
    isNumberPad: Boolean = false,
    isSplitTablet: Boolean = false,
    onKeyPress: (KeySpec) -> Unit,
    onAlternateSelected: (String) -> Unit,
    onSwipeTrailCompleted: (List<NormalizedPoint>) -> Unit,
    onGlobeLongPress: () -> Unit,
    onSpaceDragStart: () -> Unit,
    onSpaceDragDelta: (Float) -> Unit,
    onSpaceDragEnd: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Always-fresh callback & state references inside long-lived pointerInput coroutine
    val currentRows by rememberUpdatedState(rows)
    val currentOnKeyPress by rememberUpdatedState(onKeyPress)
    val currentOnAlternate by rememberUpdatedState(onAlternateSelected)
    val currentOnSwipe by rememberUpdatedState(onSwipeTrailCompleted)
    val currentOnGlobeLong by rememberUpdatedState(onGlobeLongPress)
    val currentOnSpaceStart by rememberUpdatedState(onSpaceDragStart)
    val currentOnSpaceDelta by rememberUpdatedState(onSpaceDragDelta)
    val currentOnSpaceEnd by rememberUpdatedState(onSpaceDragEnd)
    val currentSwipeEnabled by rememberUpdatedState(
        swipeTypingEnabled && language == KeyboardLanguage.ENGLISH && !isNumberPad && rows.size == 4
    )
    val currentLongPressEnabled by rememberUpdatedState(longPressAlternatesEnabled)

    var gridCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val keyRects = remember { mutableStateMapOf<String, KeyLayoutEntry>() }

    // Visual interaction states (single source of truth, never stuck!)
    var pressedKeyId by remember { mutableStateOf<String?>(null) }
    var activeAltEntry by remember { mutableStateOf<KeyLayoutEntry?>(null) }
    var selectedAltIndex by remember { mutableIntStateOf(0) }
    val trailPoints = remember { mutableStateListOf<Offset>() }
    val trailFadePoints = remember { mutableStateListOf<Offset>() }
    val trailAlpha = remember { Animatable(0f) }

    val swipeStartSlopPx = with(density) { 26.dp.toPx() }
    val spaceDragSlopPx = with(density) { 10.dp.toPx() }
    val altWidthPx = with(density) { 38.dp.toPx() }
    val alphaZoneBottomPx = with(density) { ((keyHeight * 3) + (rowSpacing * 2) + 8.dp).toPx() }
    val gridPadHPx = with(density) { 3.dp.toPx() }
    val gridPadVPx = with(density) { 4.dp.toPx() }

    fun findKeyAt(pos: Offset): KeyLayoutEntry? {
        val freshKeys = buildMap {
            currentRows.forEachIndexed { rIdx, row ->
                row.forEachIndexed { kIdx, key ->
                    put(key.id, Triple(key, rIdx, kIdx to row.size))
                }
            }
        }
        val entries = keyRects.values.mapNotNull { entry ->
            val fresh = freshKeys[entry.key.id] ?: return@mapNotNull null
            entry.copy(
                key = fresh.first,
                rowIndex = fresh.second,
                keyIndex = fresh.third.first,
                rowSize = fresh.third.second
            )
        }
        // Exact hit first
        entries.firstOrNull { it.bounds.contains(pos) }?.let { return it }
        // Forgiving nearest key within small margin (prevents missed taps in 5.5dp inter-key gaps!)
        val maxGapPx = with(density) { 10.dp.toPx() }
        return entries.minByOrNull { entry ->
            val dx = when {
                pos.x < entry.bounds.left -> entry.bounds.left - pos.x
                pos.x > entry.bounds.right -> pos.x - entry.bounds.right
                else -> 0f
            }
            val dy = when {
                pos.y < entry.bounds.top -> entry.bounds.top - pos.y
                pos.y > entry.bounds.bottom -> pos.y - entry.bounds.bottom
                else -> 0f
            }
            hypot(dx, dy)
        }?.takeIf { entry ->
            val dx = when {
                pos.x < entry.bounds.left -> entry.bounds.left - pos.x
                pos.x > entry.bounds.right -> pos.x - entry.bounds.right
                else -> 0f
            }
            val dy = when {
                pos.y < entry.bounds.top -> entry.bounds.top - pos.y
                pos.y > entry.bounds.bottom -> pos.y - entry.bounds.bottom
                else -> 0f
            }
            hypot(dx, dy) <= maxGapPx
        }
    }

    // Unified single-surface gesture dispatcher — ZERO overlapping sibling hit-test blockers!
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { gridCoordinates = it }
            .drawWithContent {
                drawContent()
                val activePts = if (trailPoints.size >= 2) trailPoints else trailFadePoints
                val alphaFactor = if (trailPoints.size >= 2) 1f else trailAlpha.value
                if (activePts.size >= 2 && alphaFactor > 0.02f) {
                    val path = Path().apply {
                        moveTo(activePts.first().x, activePts.first().y)
                        for (i in 1 until activePts.size) {
                            lineTo(activePts[i].x, activePts[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = colors.accent.copy(alpha = 0.24f * alphaFactor),
                        style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = path,
                        color = colors.accent.copy(alpha = 0.80f * alphaFactor),
                        style = Stroke(width = 6.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()

                    val downEntry = findKeyAt(down.position)
                    if (downEntry == null) {
                        // Still allow starting nothing cleanly without leaking state
                        pressedKeyId = null
                        activeAltEntry = null
                        trailPoints.clear()
                        return@awaitEachGesture
                    }

                    val downKey = downEntry.key
                    pressedKeyId = downKey.id
                    activeAltEntry = null
                    selectedAltIndex = 0
                    trailPoints.clear()

                    var currentEntry: KeyLayoutEntry = downEntry
                    var didRepeatBackspace = false
                    var didLongPressGlobe = false
                    var didShowAlternates = false
                    var didDragSpace = false
                    var didSwipe = false
                    var didShiftSlide = false
                    var totalSpaceDrag = 0f
                    var lastSwipePos = down.position
                    val startPos = down.position

                    val longPressJob = when {
                        downKey.type == KeyType.BACKSPACE -> scope.launch {
                            delay(340L)
                            didRepeatBackspace = true
                            while (true) {
                                currentOnKeyPress(downKey)
                                delay(58L)
                            }
                        }

                        downKey.type == KeyType.GLOBE -> scope.launch {
                            delay(420L)
                            didLongPressGlobe = true
                            currentOnGlobeLong()
                        }

                        currentLongPressEnabled && downKey.alternates.isNotEmpty() && !didSwipe -> scope.launch {
                            delay(300L)
                            if (!didSwipe) {
                                didShowAlternates = true
                                activeAltEntry = downEntry
                                selectedAltIndex = 0
                            }
                        }

                        else -> null
                    }

                    var pointerActive = true
                    while (pointerActive) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            pointerActive = false
                            continue
                        }
                        val pos = change.position
                        val moveFromStart = hypot(pos.x - startPos.x, pos.y - startPos.y)

                        when {
                            // Mode A: Spacebar trackpad cursor drag
                            downKey.type == KeyType.SPACE -> {
                                val dx = change.positionChange().x
                                totalSpaceDrag += dx
                                if (!didDragSpace && abs(totalSpaceDrag) > spaceDragSlopPx) {
                                    didDragSpace = true
                                    currentOnSpaceStart()
                                }
                                if (didDragSpace) {
                                    change.consume()
                                    currentOnSpaceDelta(dx)
                                }
                            }

                            // Mode B: Long-press alternate character sliding selection
                            didShowAlternates -> {
                                val entry = activeAltEntry
                                if (entry != null) {
                                    val alts = entry.key.alternates
                                    val relX = pos.x - entry.bounds.center.x + (alts.size * altWidthPx / 2f)
                                    selectedAltIndex = (relX / altWidthPx).toInt().coerceIn(0, alts.lastIndex)
                                }
                                change.consume()
                            }

                            // Mode C: Shift-and-slide to uppercase letter
                            downKey.type == KeyType.SHIFT && moveFromStart > spaceDragSlopPx -> {
                                val hovered = findKeyAt(pos)
                                if (hovered != null && hovered.key.type == KeyType.CHAR) {
                                    didShiftSlide = true
                                    currentEntry = hovered
                                    pressedKeyId = hovered.key.id
                                }
                                change.consume()
                            }

                            // Mode D: QuickPath continuous swipe typing across English rows 0..2
                            currentSwipeEnabled &&
                                downKey.type == KeyType.CHAR &&
                                downEntry.rowIndex in 0..2 &&
                                (didSwipe || moveFromStart > swipeStartSlopPx) -> {
                                if (!didSwipe) {
                                    didSwipe = true
                                    longPressJob?.cancel()
                                    pressedKeyId = null
                                    trailPoints.add(startPos)
                                }
                                change.consume()
                                if (hypot(pos.x - lastSwipePos.x, pos.y - lastSwipePos.y) > 4f) {
                                    trailPoints.add(pos)
                                    lastSwipePos = pos
                                }
                            }

                            // Mode E: Slight finger drift while tapping -> keep pressed key responsive
                            else -> {
                                // Only switch pressed key on moderate tap drift if not swiping
                                if (!didRepeatBackspace && !didLongPressGlobe && moveFromStart > with(density) { 18.dp.toPx() }) {
                                    if (!currentSwipeEnabled || downKey.type != KeyType.CHAR) {
                                        val hovered = findKeyAt(pos)
                                        if (hovered != null && hovered.key.id != currentEntry.key.id) {
                                            longPressJob?.cancel()
                                            currentEntry = hovered
                                            pressedKeyId = hovered.key.id
                                        }
                                    }
                                }
                            }
                        }
                    }

                    longPressJob?.cancel()

                    // Resolve final gesture cleanly — guaranteed single emission!
                    when {
                        didDragSpace -> currentOnSpaceEnd()

                        didSwipe && trailPoints.size >= 4 -> {
                            val w = (size.width - gridPadHPx * 2).coerceAtLeast(1f)
                            val h = (alphaZoneBottomPx - gridPadVPx).coerceAtLeast(1f)
                            val normalized = trailPoints.map { pt ->
                                NormalizedPoint(
                                    x = ((pt.x - gridPadHPx) / w).coerceIn(0f, 1f),
                                    y = ((pt.y - gridPadVPx) / h).coerceIn(0f, 1f)
                                )
                            }
                            currentOnSwipe(normalized)
                        }

                        didShowAlternates -> {
                            val alts = activeAltEntry?.key?.alternates
                            if (!alts.isNullOrEmpty()) {
                                currentOnAlternate(alts[selectedAltIndex.coerceIn(0, alts.lastIndex)])
                            }
                        }

                        didShiftSlide -> {
                            currentOnKeyPress(currentEntry.key.copy(output = currentEntry.key.output.uppercase()))
                        }

                        didRepeatBackspace || didLongPressGlobe -> Unit

                        else -> currentOnKeyPress(currentEntry.key)
                    }

                    pressedKeyId = null
                    activeAltEntry = null
                    if (trailPoints.size >= 2) {
                        trailFadePoints.clear()
                        trailFadePoints.addAll(trailPoints)
                        trailPoints.clear()
                        scope.launch {
                            trailAlpha.snapTo(1f)
                            if (motion.isActive) {
                                trailAlpha.animateTo(0f, motion.layoutTween())
                            } else {
                                trailAlpha.snapTo(0f)
                            }
                            trailFadePoints.clear()
                        }
                    } else {
                        trailPoints.clear()
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            rows.forEachIndexed { rowIndex, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(keyHeight),
                    horizontalArrangement = Arrangement.spacedBy(if (isNumberPad) 6.dp else 5.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isIndentedSecondRow && rowIndex == 1 && row.size == 9) {
                        Spacer(modifier = Modifier.weight(0.48f))
                    }

                    val splitIndex = if (isSplitTablet && row.size >= 6) row.size / 2 else -1

                    row.forEachIndexed { keyIdx, key ->
                        if (keyIdx == splitIndex && rowIndex < 3) {
                            Spacer(modifier = Modifier.weight(2.2f))
                        }

                        val isPressed = pressedKeyId == key.id
                        val isAltOpen = activeAltEntry?.key?.id == key.id

                        IosKeyVisual(
                            key = key,
                            keyIndexInRow = keyIdx,
                            rowSize = row.size,
                            colors = colors,
                            glass = glass,
                            motion = motion,
                            language = language,
                            shiftState = shiftState,
                            banglaShifted = banglaShifted,
                            isPressed = isPressed,
                            showPreview = characterPreviewEnabled &&
                                !isNumberPad &&
                                isPressed &&
                                !isAltOpen &&
                                (key.type == KeyType.CHAR || key.type == KeyType.BANGLA_HASANTA),
                            showAlternates = isAltOpen,
                            selectedAltIndex = selectedAltIndex,
                            showAltHintDot = longPressAlternatesEnabled && !isNumberPad && key.type == KeyType.CHAR && key.alternates.isNotEmpty(),
                            keyHeight = keyHeight,
                            isNumberPad = isNumberPad,
                            modifier = Modifier
                                .weight(key.weight)
                                .onGloballyPositioned { coords ->
                                    val root = gridCoordinates
                                    if (root != null && root.isAttached && coords.isAttached) {
                                        val rect = root.localBoundingBoxOf(coords, clipBounds = false)
                                        keyRects[key.id] = KeyLayoutEntry(key, rowIndex, keyIdx, row.size, rect)
                                    }
                                },
                            onAccessibleClick = { currentOnKeyPress(key) }
                        )
                    }

                    if (isIndentedSecondRow && rowIndex == 1 && row.size == 9) {
                        Spacer(modifier = Modifier.weight(0.48f))
                    }
                }
            }
        }
    }
}

@Composable
private fun IosKeyVisual(
    key: KeySpec,
    keyIndexInRow: Int,
    rowSize: Int,
    colors: IosKeyboardColors,
    glass: GlassMaterialSpec,
    motion: KeyboardMotionSpec,
    language: KeyboardLanguage,
    shiftState: ShiftState,
    banglaShifted: Boolean,
    isPressed: Boolean,
    showPreview: Boolean,
    showAlternates: Boolean,
    selectedAltIndex: Int,
    showAltHintDot: Boolean,
    keyHeight: Dp,
    isNumberPad: Boolean,
    modifier: Modifier,
    onAccessibleClick: () -> Unit
) {
    val density = LocalDensity.current
    val isShiftKey = key.type == KeyType.SHIFT
    val isBanglaShift = key.type == KeyType.BANGLA_LAYER_SWITCH
    val isReturnBlue = key.type == KeyType.RETURN && !key.isDarkKey
    val isShiftActive = (isShiftKey && shiftState != ShiftState.OFF) || (isBanglaShift && banglaShifted)

    val targetBg = when {
        isReturnBlue -> if (isPressed) colors.primaryActionPressedBg else colors.primaryActionBg
        isShiftActive -> colors.shiftActiveBg
        key.isDarkKey -> if (isPressed) colors.specialKeyPressedBg else colors.specialKeyBg
        else -> if (isPressed) colors.keyPressedBg else colors.keyBg
    }
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = motion.keySpring(),
        label = "key_bg"
    )
    val pressScale by animateFloatAsState(
        targetValue = when {
            !isPressed -> 1f
            key.type != KeyType.CHAR -> 0.945f
            else -> 0.972f
        },
        animationSpec = motion.keySpring(),
        label = "key_scale"
    )
    val lipCompression by animateDpAsState(
        targetValue = if (isPressed) 0.4.dp else 1.5.dp,
        animationSpec = motion.keySpring(),
        label = "key_lip"
    )

    val glyphColor = when {
        isReturnBlue -> colors.primaryActionText
        isShiftActive -> colors.shiftActiveGlyph
        key.isDarkKey -> colors.specialKeyText
        else -> colors.keyText
    }

    val cornerDp = if (isNumberPad) glass.padCornerDp else glass.keyCornerDp
    val cornerPx = with(density) { cornerDp.toPx() }
    val shape = RoundedCornerShape(cornerDp)
    val fontFamily = if (language == KeyboardLanguage.BANGLA && key.type == KeyType.CHAR) {
        BanglaFontFamily
    } else {
        InterFontFamily
    }

    val previewOffsetXPx = remember(keyIndexInRow, rowSize, density) {
        when {
            keyIndexInRow == 0 -> with(density) { 10.dp.toPx().roundToInt() }
            keyIndexInRow == rowSize - 1 -> with(density) { (-10).dp.toPx().roundToInt() }
            else -> 0
        }
    }

    val talkBackDesc = when (key.type) {
        KeyType.SHIFT -> when (shiftState) {
            ShiftState.OFF -> "Shift"
            ShiftState.SHIFTED -> "Shift active"
            ShiftState.CAPS_LOCK -> "Caps Lock active"
        }
        KeyType.BANGLA_LAYER_SWITCH -> if (banglaShifted) "Bangla shifted layer active" else "Bangla shift"
        KeyType.BACKSPACE -> "Delete"
        KeyType.GLOBE -> "Switch language"
        KeyType.EMOJI -> "Emoji keyboard"
        KeyType.MIC -> "Voice typing"
        KeyType.SPACE -> "Space, slide to move cursor"
        KeyType.RETURN -> key.label.ifEmpty { "Return" }
        KeyType.BANGLA_HASANTA -> "Bangla conjunct hasanta"
        else -> key.label
    }

    Box(
        modifier = modifier
            .height(keyHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag("key_${key.id}")
            .semantics {
                role = Role.Button
                contentDescription = talkBackDesc
                onClick {
                    onAccessibleClick()
                    true
                }
            }
    ) {
        // Key bottom depth lip shadow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 1.dp)
                .clip(shape)
                .background(colors.keyShadow)
        )

        // Elevated Liquid Glass keycap face with directional lighting & press compression
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = lipCompression)
                .clip(shape)
                .background(bgColor)
                .liquidKeySheen(
                    material = glass,
                    cornerRadiusPx = cornerPx,
                    isPressed = isPressed,
                    isPrimaryBlue = isReturnBlue,
                    isSpecialKey = key.isDarkKey
                ),
            contentAlignment = Alignment.Center
        ) {
            // Whisper-quiet micro-dot hint for keys with long-press alternate characters
            if (showAltHintDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 3.5.dp, end = 3.5.dp)
                        .size(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.secondaryText.copy(alpha = if (colors.isDark) 0.42f else 0.30f))
                )
            }
            when (key.type) {
                KeyType.SHIFT -> ShiftKeyIcon(shiftState = shiftState, color = glyphColor)
                KeyType.BANGLA_LAYER_SWITCH -> ShiftKeyIcon(
                    shiftState = if (banglaShifted) ShiftState.CAPS_LOCK else ShiftState.OFF,
                    color = glyphColor
                )
                KeyType.BACKSPACE -> BackspaceKeyIcon(color = glyphColor, filled = isPressed)
                KeyType.GLOBE -> GlobeKeyIcon(color = glyphColor)
                KeyType.EMOJI -> Icon(
                    imageVector = Icons.Outlined.SentimentSatisfied,
                    contentDescription = null,
                    tint = glyphColor,
                    modifier = Modifier.size(20.dp)
                )
                KeyType.MIC -> Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = glyphColor,
                    modifier = Modifier.size(19.dp)
                )
                KeyType.SPACE -> Text(
                    text = key.label,
                    color = glyphColor.copy(alpha = 0.85f),
                    fontFamily = if (language == KeyboardLanguage.BANGLA) BanglaFontFamily else InterFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal
                )
                KeyType.RETURN, KeyType.MODE_SWITCH, KeyType.DOT_COM -> Text(
                    text = key.label,
                    color = glyphColor,
                    fontFamily = InterFontFamily,
                    fontSize = if (key.label.length > 4) 14.5.sp else 15.5.sp,
                    fontWeight = if (isReturnBlue) FontWeight.Medium else FontWeight.Normal
                )
                KeyType.CHAR, KeyType.BANGLA_HASANTA -> {
                    val isLower = key.label.length == 1 && key.label[0].isLowerCase()
                    Text(
                        text = if (key.type == KeyType.BANGLA_HASANTA) "◌্" else key.label,
                        color = glyphColor,
                        fontFamily = fontFamily,
                        fontSize = when {
                            isNumberPad -> 24.sp
                            language == KeyboardLanguage.BANGLA -> 20.sp
                            isLower -> 23.sp
                            else -> 21.sp
                        },
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.offset(y = if (isLower) (-1).dp else 0.dp)
                    )
                }
            }
        }

        // Edge-aware keycap popup preview balloon with spring bloom
        if (showPreview) {
            val offsetY = with(density) { -(keyHeight.toPx() + 10.dp.toPx()).roundToInt() }
            val popupScale = remember { Animatable(if (motion.isActive) 0.88f else 1f) }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                if (motion.isActive) popupScale.animateTo(1f, motion.popupSpring())
                else popupScale.snapTo(1f)
            }
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(previewOffsetXPx, offsetY),
                properties = PopupProperties(focusable = false, clippingEnabled = false)
            ) {
                Surface(
                    shape = RoundedCornerShape((glass.cornerRadiusDp + 5f).coerceAtMost(16f).dp),
                    color = colors.popupBg,
                    shadowElevation = if (glass.isGlassActive) 12.dp else 7.dp,
                    modifier = Modifier
                        .width(52.dp)
                        .height(keyHeight + 12.dp)
                        .graphicsLayer {
                            scaleX = popupScale.value
                            scaleY = popupScale.value
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (key.type == KeyType.BANGLA_HASANTA) "্" else key.label,
                            color = colors.popupText,
                            fontFamily = fontFamily,
                            fontSize = 31.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Edge-aware long-press alternate character selector
        if (showAlternates && key.alternates.isNotEmpty()) {
            val offsetY = with(density) { -(keyHeight.toPx() + 14.dp.toPx()).roundToInt() }
            val align = when {
                keyIndexInRow <= 1 -> Alignment.TopStart
                keyIndexInRow >= rowSize - 2 -> Alignment.TopEnd
                else -> Alignment.TopCenter
            }
            Popup(
                alignment = align,
                offset = IntOffset(0, offsetY),
                properties = PopupProperties(focusable = false, clippingEnabled = false)
            ) {
                Row(
                    modifier = Modifier
                        .shadow(12.dp, RoundedCornerShape(14.dp))
                        .liquidGlassCard(glass, RoundedCornerShape(14.dp), elevation = 10.dp)
                        .padding(horizontal = 5.dp, vertical = 5.dp)
                        .wrapContentWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    key.alternates.forEachIndexed { idx, alt ->
                        val selected = idx == selectedAltIndex
                        val pillColor by animateColorAsState(
                            targetValue = if (selected) colors.popupHighlightBg else Color.Transparent,
                            animationSpec = motion.keySpring(),
                            label = "alt_pill"
                        )
                        Box(
                            modifier = Modifier
                                .width(if (alt.length > 2) 48.dp else 36.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(pillColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = alt,
                                color = if (selected) colors.popupHighlightText else colors.popupText,
                                fontFamily = fontFamily,
                                fontSize = if (alt.length > 2) 13.sp else 20.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}
