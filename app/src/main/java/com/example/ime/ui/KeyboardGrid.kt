package com.example.ime.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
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
import kotlinx.coroutines.Job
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

private class ActivePointer(
    val id: PointerId,
    val startPos: Offset,
    var currentEntry: KeyLayoutEntry,
    var committed: Boolean = false,
    var didRepeatBackspace: Boolean = false,
    var didSwipeBackspace: Boolean = false,
    var backspaceSwipeAccumPx: Float = 0f,
    var didLongPressGlobe: Boolean = false,
    var didLongPressSpace: Boolean = false,
    var didShowAlternates: Boolean = false,
    var didDragSpace: Boolean = false,
    var didSwipe: Boolean = false,
    var didShiftSlide: Boolean = false,
    var totalSpaceDrag: Float = 0f,
    var lastSwipePos: Offset = startPos,
    var longPressJob: Job? = null
)

private const val SPACE_LONG_PRESS_MS = 400L
private const val BACKSPACE_REPEAT_INITIAL_MS = 320L
private const val BACKSPACE_REPEAT_INTERVAL_MS = 52L
private const val ALTERNATES_LONG_PRESS_MS = 285L
private const val GLOBE_LONG_PRESS_MS = 400L

@Composable
fun KeyboardGrid(
    rows: List<List<KeySpec>>,
    colors: IosKeyboardColors,
    glass: GlassMaterialSpec,
    motion: KeyboardMotionSpec,
    language: KeyboardLanguage,
    enabledLanguages: List<KeyboardLanguage> = listOf(KeyboardLanguage.ENGLISH, KeyboardLanguage.BANGLA),
    shiftState: ShiftState,
    banglaShifted: Boolean,
    characterPreviewEnabled: Boolean,
    longPressAlternatesEnabled: Boolean,
    swipeTypingEnabled: Boolean,
    backspaceSwipeDeleteEnabled: Boolean = true,
    keyHeight: Dp,
    rowSpacing: Dp,
    keySpacingDp: Float = 5.5f,
    isIndentedSecondRow: Boolean,
    indentedRowIndex: Int = if (isIndentedSecondRow) 1 else -1,
    isNumberPad: Boolean = false,
    isSplitTablet: Boolean = false,
    popupState: FastKeyPopupState? = null,
    surfaceCoordsProvider: () -> LayoutCoordinates? = { null },
    onKeyPress: (KeySpec) -> Unit,
    onAlternateSelected: (String) -> Unit,
    onSwipeTrailCompleted: (List<NormalizedPoint>) -> Unit,
    onGlobeLongPress: () -> Unit,
    onSelectLanguage: (KeyboardLanguage) -> Unit = {},
    onSpaceDragStart: () -> Unit,
    onSpaceDragDelta: (Float) -> Unit,
    onSpaceDragEnd: () -> Unit,
    onBackspaceSwipeDeleteWord: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Always-fresh state & callback references inside the single long-lived pointerInput loop
    val currentRows by rememberUpdatedState(rows)
    val currentEnabledLanguages by rememberUpdatedState(enabledLanguages)
    val currentLanguage by rememberUpdatedState(language)
    val currentOnKeyPress by rememberUpdatedState(onKeyPress)
    val currentOnAlternate by rememberUpdatedState(onAlternateSelected)
    val currentOnSwipe by rememberUpdatedState(onSwipeTrailCompleted)
    val currentOnGlobeLong by rememberUpdatedState(onGlobeLongPress)
    val currentOnSelectLanguage by rememberUpdatedState(onSelectLanguage)
    val currentOnSpaceStart by rememberUpdatedState(onSpaceDragStart)
    val currentOnSpaceDelta by rememberUpdatedState(onSpaceDragDelta)
    val currentOnSpaceEnd by rememberUpdatedState(onSpaceDragEnd)
    val currentOnBackspaceSwipeWord by rememberUpdatedState(onBackspaceSwipeDeleteWord)
    val currentBackspaceSwipeEnabled by rememberUpdatedState(backspaceSwipeDeleteEnabled && !isNumberPad)
    val currentSwipeEnabled by rememberUpdatedState(
        swipeTypingEnabled && language == KeyboardLanguage.ENGLISH && !isNumberPad && rows.size == 4
    )
    val currentLongPressEnabled by rememberUpdatedState(longPressAlternatesEnabled)
    val currentCharPreviewEnabled by rememberUpdatedState(characterPreviewEnabled && !isNumberPad)
    val currentMotion by rememberUpdatedState(motion)

    // Pre-indexed key metadata (rebuilt only when rows change, zero allocation per touch event)
    val keyLookup = remember(rows) {
        HashMap<String, Triple<KeySpec, Int, Pair<Int, Int>>>(rows.size * 10).apply {
            rows.forEachIndexed { rIdx, row ->
                row.forEachIndexed { kIdx, key ->
                    put(key.id, Triple(key, rIdx, kIdx to row.size))
                }
            }
        }
    }
    val currentKeyLookup by rememberUpdatedState(keyLookup)

    var gridCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var gridWidthPx by remember { mutableIntStateOf(0) }
    val keyRects = remember { HashMap<String, KeyLayoutEntry>(40) }
    val activePointers = remember { LinkedHashMap<PointerId, ActivePointer>(4) }
    val liveIdsCache = remember { HashSet<PointerId>(8) }
    val staleIdsCache = remember { ArrayList<PointerId>(4) }

    // Independent per-key pressed counts so concurrent touches & animations never block each other
    val pressedKeyCounts = remember { mutableStateMapOf<String, Int>() }

    // Track pointer currently driving the hoisted zero-IPC FastKeyPopupOverlay
    var previewPointerId by remember { mutableStateOf<PointerId?>(null) }

    // Long-press alternate character selector state
    var activeAltEntry by remember { mutableStateOf<KeyLayoutEntry?>(null) }
    var selectedAltIndex by remember { mutableIntStateOf(0) }

    // Spacebar long-press floating Liquid Glass language selector state
    var spaceLangEntry by remember { mutableStateOf<KeyLayoutEntry?>(null) }
    var selectedSpaceLangIdx by remember { mutableIntStateOf(0) }

    // Reusable path & trail points for QuickPath swipe ribbon
    val trailPath = remember { Path() }
    val trailPoints = remember { mutableStateListOf<Offset>() }
    val trailFadePoints = remember { mutableStateListOf<Offset>() }
    val trailAlpha = remember { Animatable(0f) }

    val swipeStartSlopPx = with(density) { 26.dp.toPx() }
    val spaceDragSlopPx = with(density) { 10.dp.toPx() }
    val tapDriftSlopPx = with(density) { 18.dp.toPx() }
    val maxGapPx = with(density) { 10.dp.toPx() }
    val altWidthPx = with(density) { 38.dp.toPx() }
    val langRowHeightPx = with(density) { 42.dp.toPx() }
    val alphaZoneBottomPx = with(density) { ((keyHeight * 3) + (rowSpacing * 2) + 8.dp).toPx() }
    val gridPadHPx = with(density) { 3.dp.toPx() }
    val gridPadVPx = with(density) { 4.dp.toPx() }
    val minPopupWidthPx = with(density) { 38.dp.toPx() }
    val maxPopupWidthPx = with(density) { 52.dp.toPx() }
    val minPopupHeightPx = with(density) { 40.dp.toPx() }
    val maxPopupHeightPx = with(density) { 48.dp.toPx() }
    val previewGapPx = with(density) { 2.dp.toPx() }
    val previewEdgeMarginPx = with(density) { 3.dp.toPx() }
    val previewLiftPx = with(density) { 3.5.dp.toPx() }
    val backspaceSwipeStepPx = with(density) { 34.dp.toPx() }

    val currentPopupState by rememberUpdatedState(popupState)
    val currentSurfaceCoords by rememberUpdatedState(surfaceCoordsProvider)

    fun showFastPopup(entry: KeyLayoutEntry, ptrId: PointerId) {
        val ps = currentPopupState ?: return
        val freshKey = currentKeyLookup[entry.key.id]?.first ?: entry.key
        val text = if (freshKey.type == KeyType.BANGLA_HASANTA) "্" else freshKey.label
        if (text.isEmpty()) return
        val gCoords = gridCoordinates
        val sCoords = currentSurfaceCoords()
        // Scale popup proportionally to the pressed key so it never looks oversized or detached
        val dynWidthPx = (entry.bounds.width * 1.18f).coerceIn(minPopupWidthPx, maxPopupWidthPx)
        val dynHeightPx = (entry.bounds.height * 0.96f).coerceIn(minPopupHeightPx, maxPopupHeightPx)
        val rawX = entry.bounds.center.x - (dynWidthPx / 2f)
        val clampedGridX = rawX.coerceIn(
            previewEdgeMarginPx,
            (gridWidthPx - dynWidthPx - previewEdgeMarginPx).coerceAtLeast(previewEdgeMarginPx)
        )
        val rawY = entry.bounds.top - dynHeightPx - previewGapPx
        val finalPos = if (gCoords != null && sCoords != null && gCoords.isAttached && sCoords.isAttached) {
            val local = sCoords.localPositionOf(gCoords, Offset(clampedGridX, rawY))
            val maxX = (sCoords.size.width - dynWidthPx - previewEdgeMarginPx).coerceAtLeast(previewEdgeMarginPx)
            Offset(
                x = local.x.coerceIn(previewEdgeMarginPx, maxX),
                y = local.y.coerceAtLeast(0f)
            )
        } else {
            Offset(clampedGridX, rawY.coerceAtLeast(0f))
        }
        previewPointerId = ptrId
        ps.show(
            scope = scope,
            id = freshKey.id,
            text = text,
            bangla = currentLanguage == KeyboardLanguage.BANGLA && freshKey.type == KeyType.CHAR,
            xPx = finalPos.x,
            yPx = finalPos.y,
            liftDistancePx = previewLiftPx,
            motion = currentMotion,
            popupWidthPx = dynWidthPx,
            popupHeightPx = dynHeightPx
        )
    }

    fun hideFastPopup(ptrId: PointerId, keyId: String? = null) {
        if (previewPointerId == ptrId) {
            previewPointerId = null
            currentPopupState?.hide(scope, keyId, currentMotion)
        }
    }

    fun incrementPress(keyId: String) {
        pressedKeyCounts[keyId] = (pressedKeyCounts[keyId] ?: 0) + 1
    }

    fun decrementPress(keyId: String) {
        val next = (pressedKeyCounts[keyId] ?: 0) - 1
        if (next <= 0) pressedKeyCounts.remove(keyId) else pressedKeyCounts[keyId] = next
    }

    fun clearAllActiveState() {
        activePointers.values.forEach { it.longPressJob?.cancel() }
        activePointers.clear()
        pressedKeyCounts.clear()
        previewPointerId = null
        currentPopupState?.hideImmediately()
        activeAltEntry = null
        trailPoints.clear()
    }

    // Cancel stale jobs & prevent stuck keys if KeyboardGrid leaves composition or switches mode
    DisposableEffect(Unit) {
        onDispose {
            clearAllActiveState()
            spaceLangEntry = null
        }
    }
    LaunchedEffect(rows.size, language) {
        // Refresh keyRects entries against new rows without keeping stale key IDs
        val validIds = currentKeyLookup.keys
        keyRects.keys.retainAll(validIds)
        val ps = currentPopupState
        if (ps != null && ps.isVisible && ps.keyId !in validIds) {
            previewPointerId = null
            ps.hideImmediately()
        }
    }

    fun findKeyAt(pos: Offset): KeyLayoutEntry? {
        val lookup = currentKeyLookup
        var exact: KeyLayoutEntry? = null
        var bestEntry: KeyLayoutEntry? = null
        var bestScore = Float.MAX_VALUE

        for (raw in keyRects.values) {
            val fresh = lookup[raw.key.id] ?: continue
            val b = raw.bounds
            if (b.contains(pos)) {
                exact = raw.copy(
                    key = fresh.first,
                    rowIndex = fresh.second,
                    keyIndex = fresh.third.first,
                    rowSize = fresh.third.second
                )
                break
            }
            val dx = when {
                pos.x < b.left -> b.left - pos.x
                pos.x > b.right -> pos.x - b.right
                else -> 0f
            }
            val dy = when {
                pos.y < b.top -> b.top - pos.y
                pos.y > b.bottom -> pos.y - b.bottom
                else -> 0f
            }
            val d = hypot(dx, dy)
            if (d <= maxGapPx) {
                val centerDist = hypot(pos.x - b.center.x, pos.y - b.center.y)
                val score = d + centerDist * 0.04f
                if (score < bestScore) {
                    bestScore = score
                    bestEntry = raw.copy(
                        key = fresh.first,
                        rowIndex = fresh.second,
                        keyIndex = fresh.third.first,
                        rowSize = fresh.third.second
                    )
                }
            }
        }
        return exact ?: bestEntry
    }

    fun isPreviewable(key: KeySpec): Boolean =
        currentCharPreviewEnabled && (key.type == KeyType.CHAR || key.type == KeyType.BANGLA_HASANTA)

    fun freshKeyOf(entry: KeyLayoutEntry): KeySpec =
        currentKeyLookup[entry.key.id]?.first ?: entry.key

    val canSwipeCurrent by rememberUpdatedState(currentSwipeEnabled)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned {
                gridCoordinates = it
                gridWidthPx = it.size.width
            }
            .drawWithContent {
                drawContent()
                val activePts = if (trailPoints.size >= 2) trailPoints else trailFadePoints
                val alphaFactor = if (trailPoints.size >= 2) 1f else trailAlpha.value
                if (activePts.size >= 2 && alphaFactor > 0.02f) {
                    trailPath.reset()
                    trailPath.moveTo(activePts[0].x, activePts[0].y)
                    for (i in 1 until activePts.size) {
                        trailPath.lineTo(activePts[i].x, activePts[i].y)
                    }
                    drawPath(
                        path = trailPath,
                        color = colors.accent.copy(alpha = 0.24f * alphaFactor),
                        style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = trailPath,
                        color = colors.accent.copy(alpha = 0.80f * alphaFactor),
                        style = Stroke(width = 6.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val changes = event.changes

                        for (change in changes) {
                            when {
                                // === ACTION_DOWN / ACTION_POINTER_DOWN ===
                                change.changedToDownIgnoreConsumed() -> {
                                    // Dismiss open spacebar language popup if user taps outside onto a key
                                    if (spaceLangEntry != null && activePointers.isEmpty()) {
                                        spaceLangEntry = null
                                    }

                                    val entry = findKeyAt(change.position) ?: continue
                                    change.consume()

                                    // Chronological iOS two-thumb rollover:
                                    // When a new CHAR key goes down while an earlier CHAR pointer is still
                                    // resting (not swiping / not showing alternates), commit the earlier one
                                    // right now in exact tap order so fast typing never transposes or drops keys!
                                    if (entry.key.type == KeyType.CHAR || entry.key.type == KeyType.SPACE || entry.key.type == KeyType.BACKSPACE) {
                                        for (prev in activePointers.values) {
                                            if (!prev.committed &&
                                                !prev.didSwipe &&
                                                !prev.didShowAlternates &&
                                                !prev.didLongPressSpace &&
                                                !prev.didDragSpace &&
                                                !prev.didRepeatBackspace &&
                                                (prev.currentEntry.key.type == KeyType.CHAR ||
                                                    prev.currentEntry.key.type == KeyType.BANGLA_HASANTA)
                                            ) {
                                                prev.longPressJob?.cancel()
                                                prev.committed = true
                                                currentOnKeyPress(freshKeyOf(prev.currentEntry))
                                            }
                                        }
                                    }

                                    val ptr = ActivePointer(
                                        id = change.id,
                                        startPos = change.position,
                                        currentEntry = entry
                                    )
                                    activePointers[change.id] = ptr
                                    incrementPress(entry.key.id)

                                    if (isPreviewable(entry.key)) {
                                        showFastPopup(entry, change.id)
                                    }

                                    val downKey = entry.key
                                    ptr.longPressJob = when {
                                        downKey.type == KeyType.BACKSPACE -> scope.launch {
                                            delay(BACKSPACE_REPEAT_INITIAL_MS)
                                            if (activePointers[change.id] === ptr && !ptr.committed && !ptr.didSwipeBackspace) {
                                                ptr.didRepeatBackspace = true
                                                while (activePointers[change.id] === ptr && !ptr.didSwipeBackspace) {
                                                    currentOnKeyPress(freshKeyOf(ptr.currentEntry))
                                                    delay(BACKSPACE_REPEAT_INTERVAL_MS)
                                                }
                                            }
                                        }

                                        downKey.type == KeyType.SPACE && currentEnabledLanguages.size > 1 -> scope.launch {
                                            delay(SPACE_LONG_PRESS_MS)
                                            if (activePointers[change.id] === ptr && !ptr.didDragSpace && !ptr.committed) {
                                                ptr.didLongPressSpace = true
                                                val langs = currentEnabledLanguages
                                                selectedSpaceLangIdx = langs.indexOf(currentLanguage).coerceAtLeast(0)
                                                spaceLangEntry = ptr.currentEntry
                                            }
                                        }

                                        downKey.type == KeyType.GLOBE -> scope.launch {
                                            delay(GLOBE_LONG_PRESS_MS)
                                            if (activePointers[change.id] === ptr && !ptr.committed) {
                                                ptr.didLongPressGlobe = true
                                                currentOnGlobeLong()
                                            }
                                        }

                                        currentLongPressEnabled && downKey.alternates.isNotEmpty() -> scope.launch {
                                            delay(ALTERNATES_LONG_PRESS_MS)
                                            if (activePointers[change.id] === ptr && !ptr.didSwipe && !ptr.committed && activePointers.size == 1) {
                                                ptr.didShowAlternates = true
                                                hideFastPopup(change.id, ptr.currentEntry.key.id)
                                                activeAltEntry = ptr.currentEntry
                                                selectedAltIndex = 0
                                            }
                                        }

                                        else -> null
                                    }
                                }

                                // === ACTION_UP / ACTION_POINTER_UP / CANCEL ===
                                change.changedToUpIgnoreConsumed() -> {
                                    val ptr = activePointers.remove(change.id) ?: continue
                                    ptr.longPressJob?.cancel()
                                    decrementPress(ptr.currentEntry.key.id)

                                    hideFastPopup(change.id, ptr.currentEntry.key.id)

                                    when {
                                        ptr.didLongPressSpace -> {
                                            // If user slid inside the popup onto a different language, switch immediately;
                                            // otherwise leave popup open so they can tap any language cleanly.
                                            val langs = currentEnabledLanguages
                                            val picked = langs.getOrNull(selectedSpaceLangIdx)
                                            if (picked != null && picked != currentLanguage) {
                                                currentOnSelectLanguage(picked)
                                                spaceLangEntry = null
                                            }
                                        }

                                        ptr.didDragSpace -> currentOnSpaceEnd()

                                        ptr.didSwipe && trailPoints.size >= 4 -> {
                                            val w = (gridWidthPx - gridPadHPx * 2).coerceAtLeast(1f)
                                            val h = (alphaZoneBottomPx - gridPadVPx).coerceAtLeast(1f)
                                            val normalized = ArrayList<NormalizedPoint>(trailPoints.size)
                                            for (i in 0 until trailPoints.size) {
                                                val pt = trailPoints[i]
                                                normalized.add(
                                                    NormalizedPoint(
                                                        x = ((pt.x - gridPadHPx) / w).coerceIn(0f, 1f),
                                                        y = ((pt.y - gridPadVPx) / h).coerceIn(0f, 1f)
                                                    )
                                                )
                                            }
                                            currentOnSwipe(normalized)
                                        }

                                        ptr.didShowAlternates -> {
                                            val alts = activeAltEntry?.key?.alternates
                                            if (!alts.isNullOrEmpty()) {
                                                currentOnAlternate(alts[selectedAltIndex.coerceIn(0, alts.lastIndex)])
                                            }
                                            activeAltEntry = null
                                        }

                                        ptr.didShiftSlide -> {
                                            val fresh = freshKeyOf(ptr.currentEntry)
                                            currentOnKeyPress(fresh.copy(output = fresh.output.uppercase()))
                                        }

                                        ptr.didRepeatBackspace || ptr.didSwipeBackspace || ptr.didLongPressGlobe || ptr.committed -> Unit

                                        else -> {
                                            currentOnKeyPress(freshKeyOf(ptr.currentEntry))
                                        }
                                    }

                                    if (ptr.didSwipe) {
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

                                // === ACTION_MOVE ===
                                change.pressed -> {
                                    val ptr = activePointers[change.id] ?: continue
                                    val pos = change.position
                                    val moveFromStart = hypot(pos.x - ptr.startPos.x, pos.y - ptr.startPos.y)
                                    val initialKey = ptr.currentEntry.key

                                    when {
                                        // Mode A: Spacebar long-press language selector slide-to-select
                                        ptr.didLongPressSpace -> {
                                            val entry = spaceLangEntry
                                            val langs = currentEnabledLanguages
                                            if (entry != null && langs.isNotEmpty()) {
                                                val popupBottom = entry.bounds.top - with(density) { 12.dp.toPx() }
                                                val popupTop = popupBottom - (langs.size * langRowHeightPx)
                                                if (pos.y <= popupBottom + with(density) { 24.dp.toPx() } && pos.y >= popupTop - with(density) { 24.dp.toPx() }) {
                                                    val idx = ((pos.y - popupTop) / langRowHeightPx).toInt().coerceIn(0, langs.lastIndex)
                                                    selectedSpaceLangIdx = idx
                                                } else if (abs(pos.x - ptr.startPos.x) > with(density) { 36.dp.toPx() }) {
                                                    val dir = if (pos.x > ptr.startPos.x) 1 else -1
                                                    val base = langs.indexOf(currentLanguage).coerceAtLeast(0)
                                                    selectedSpaceLangIdx = (base + dir).coerceIn(0, langs.lastIndex)
                                                }
                                            }
                                            change.consume()
                                        }

                                        // Mode B: Spacebar trackpad cursor drag (cancels long-press timer cleanly!)
                                        initialKey.type == KeyType.SPACE && !ptr.didLongPressSpace -> {
                                            val dx = change.positionChange().x
                                            ptr.totalSpaceDrag += dx
                                            if (!ptr.didDragSpace && abs(ptr.totalSpaceDrag) > spaceDragSlopPx) {
                                                ptr.longPressJob?.cancel()
                                                ptr.didDragSpace = true
                                                currentOnSpaceStart()
                                            }
                                            if (ptr.didDragSpace) {
                                                change.consume()
                                                currentOnSpaceDelta(dx)
                                            }
                                        }

                                        // Mode B2: Backspace swipe-left whole-word delete
                                        initialKey.type == KeyType.BACKSPACE && currentBackspaceSwipeEnabled -> {
                                            val dx = change.positionChange().x
                                            if (dx < 0f || ptr.didSwipeBackspace) {
                                                ptr.backspaceSwipeAccumPx += -dx
                                                if (!ptr.didSwipeBackspace && ptr.backspaceSwipeAccumPx >= backspaceSwipeStepPx * 0.72f) {
                                                    ptr.longPressJob?.cancel()
                                                    ptr.didSwipeBackspace = true
                                                    ptr.backspaceSwipeAccumPx = 0f
                                                    currentOnBackspaceSwipeWord()
                                                    change.consume()
                                                } else if (ptr.didSwipeBackspace && ptr.backspaceSwipeAccumPx >= backspaceSwipeStepPx) {
                                                    ptr.backspaceSwipeAccumPx -= backspaceSwipeStepPx
                                                    currentOnBackspaceSwipeWord()
                                                    change.consume()
                                                }
                                            }
                                        }

                                        // Mode C: Long-press alternate character sliding selection
                                        ptr.didShowAlternates -> {
                                            val entry = activeAltEntry
                                            if (entry != null) {
                                                val alts = entry.key.alternates
                                                val relX = pos.x - entry.bounds.center.x + (alts.size * altWidthPx / 2f)
                                                selectedAltIndex = (relX / altWidthPx).toInt().coerceIn(0, alts.lastIndex)
                                            }
                                            change.consume()
                                        }

                                        // Mode D: Shift-and-slide to uppercase letter
                                        initialKey.type == KeyType.SHIFT && moveFromStart > spaceDragSlopPx -> {
                                            val hovered = findKeyAt(pos)
                                            if (hovered != null && hovered.key.type == KeyType.CHAR && hovered.key.id != ptr.currentEntry.key.id) {
                                                decrementPress(ptr.currentEntry.key.id)
                                                ptr.didShiftSlide = true
                                                ptr.currentEntry = hovered
                                                incrementPress(hovered.key.id)
                                                if (isPreviewable(hovered.key)) {
                                                    showFastPopup(hovered, change.id)
                                                }
                                            }
                                            change.consume()
                                        }

                                        // Mode E: QuickPath continuous swipe typing (single pointer only!)
                                        activePointers.size == 1 &&
                                            canSwipeCurrent &&
                                            initialKey.type == KeyType.CHAR &&
                                            ptr.currentEntry.rowIndex in 0..2 &&
                                            !ptr.committed &&
                                            (ptr.didSwipe || moveFromStart > swipeStartSlopPx) -> {
                                            if (!ptr.didSwipe) {
                                                ptr.didSwipe = true
                                                ptr.longPressJob?.cancel()
                                                decrementPress(ptr.currentEntry.key.id)
                                                hideFastPopup(change.id, ptr.currentEntry.key.id)
                                                trailPoints.clear()
                                                trailPoints.add(ptr.startPos)
                                            }
                                            change.consume()
                                            if (hypot(pos.x - ptr.lastSwipePos.x, pos.y - ptr.lastSwipePos.y) > 4f) {
                                                trailPoints.add(pos)
                                                ptr.lastSwipePos = pos
                                            }
                                        }

                                        // Mode F: Finger drift to adjacent key during non-swipe press
                                        !ptr.didRepeatBackspace &&
                                            !ptr.didLongPressGlobe &&
                                            !ptr.committed &&
                                            moveFromStart > tapDriftSlopPx &&
                                            (!canSwipeCurrent || initialKey.type != KeyType.CHAR) -> {
                                            val hovered = findKeyAt(pos)
                                            if (hovered != null && hovered.key.id != ptr.currentEntry.key.id) {
                                                ptr.longPressJob?.cancel()
                                                decrementPress(ptr.currentEntry.key.id)
                                                ptr.currentEntry = hovered
                                                incrementPress(hovered.key.id)
                                                if (isPreviewable(hovered.key)) {
                                                    showFastPopup(hovered, change.id)
                                                } else {
                                                    hideFastPopup(change.id)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Guard against silently cancelled/dropped pointers (zero per-event allocation!)
                        liveIdsCache.clear()
                        for (c in changes) if (c.pressed) liveIdsCache.add(c.id)
                        staleIdsCache.clear()
                        for (id in activePointers.keys) {
                            if (id !in liveIdsCache) staleIdsCache.add(id)
                        }
                        for (i in 0 until staleIdsCache.size) {
                            val staleId = staleIdsCache[i]
                            val ptr = activePointers.remove(staleId) ?: continue
                            ptr.longPressJob?.cancel()
                            decrementPress(ptr.currentEntry.key.id)
                            hideFastPopup(staleId, ptr.currentEntry.key.id)
                            if (ptr.didDragSpace) currentOnSpaceEnd()
                            if (ptr.didShowAlternates) activeAltEntry = null
                        }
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
                val baseGap = keySpacingDp.coerceIn(3f, 9f)
                val rowGap = when {
                    isNumberPad -> (baseGap + 0.5f).dp
                    row.size >= 12 -> (baseGap * 0.55f).coerceAtLeast(2f).dp
                    row.size >= 11 -> (baseGap * 0.65f).coerceAtLeast(2.5f).dp
                    else -> baseGap.dp
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(keyHeight),
                    horizontalArrangement = Arrangement.spacedBy(rowGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (indentedRowIndex >= 0 && rowIndex == indentedRowIndex && row.size == 9) {
                        Spacer(modifier = Modifier.weight(0.48f))
                    }

                    val splitIndex = if (isSplitTablet && row.size >= 6) row.size / 2 else -1

                    row.forEachIndexed { keyIdx, key ->
                        if (keyIdx == splitIndex && rowIndex < 3) {
                            Spacer(modifier = Modifier.weight(2.2f))
                        }

                        val isPressed = (pressedKeyCounts[key.id] ?: 0) > 0
                        val isAltOpen = activeAltEntry?.key?.id == key.id

                        IosKeyVisual(
                            key = key,
                            colors = colors,
                            glass = glass,
                            motion = motion,
                            language = language,
                            shiftState = shiftState,
                            banglaShifted = banglaShifted,
                            isPressed = isPressed,
                            showAltHintDot = longPressAlternatesEnabled && !isNumberPad &&
                                (key.type == KeyType.CHAR || key.type == KeyType.BANGLA_HASANTA) &&
                                key.alternates.isNotEmpty(),
                            showSpaceLangDot = key.type == KeyType.SPACE && enabledLanguages.size > 1,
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

                    if (indentedRowIndex >= 0 && rowIndex == indentedRowIndex && row.size == 9) {
                        Spacer(modifier = Modifier.weight(0.48f))
                    }
                }
            }
        }

        // Character preview is rendered instantaneously in KeyboardSurface via hoisted FastKeyPopupOverlay.

        // === Edge-aware long-press alternate character selector ===
        val altEntry = activeAltEntry
        if (altEntry != null && altEntry.key.alternates.isNotEmpty()) {
            val fontFamily = if (language == KeyboardLanguage.BANGLA && altEntry.key.type == KeyType.CHAR) {
                BanglaFontFamily
            } else {
                InterFontFamily
            }
            val alts = altEntry.key.alternates
            val totalEstPx = with(density) { ((alts.size * 38) + 12).dp.toPx() }
            val rawX = altEntry.bounds.center.x - (totalEstPx / 2f)
            val clampedX = rawX.coerceIn(
                with(density) { 4.dp.toPx() },
                (gridWidthPx - totalEstPx - with(density) { 4.dp.toPx() }).coerceAtLeast(4f)
            ).roundToInt()
            val popupY = (altEntry.bounds.top - with(density) { 58.dp.toPx() }).roundToInt()

            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(clampedX, popupY),
                properties = PopupProperties(
                    focusable = false,
                    clippingEnabled = false,
                    dismissOnClickOutside = false,
                    dismissOnBackPress = false
                )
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
                    alts.forEachIndexed { idx, alt ->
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

        // === Spacebar Long-Press Floating Liquid Glass Language Selector ===
        val spEntry = spaceLangEntry
        if (spEntry != null && enabledLanguages.size > 1) {
            val popupWidthDp = 216.dp
            val popupWidthPx = with(density) { popupWidthDp.toPx() }
            val popupHeightPx = (enabledLanguages.size * langRowHeightPx) + with(density) { 12.dp.toPx() }
            val rawX = spEntry.bounds.center.x - (popupWidthPx / 2f)
            val clampedX = rawX.coerceIn(
                with(density) { 8.dp.toPx() },
                (gridWidthPx - popupWidthPx - with(density) { 8.dp.toPx() }).coerceAtLeast(8f)
            ).roundToInt()
            val popupY = (spEntry.bounds.top - popupHeightPx - with(density) { 12.dp.toPx() }).roundToInt()

            val popScale = remember { Animatable(if (motion.isActive) 0.86f else 1f) }
            LaunchedEffect(Unit) {
                if (motion.isActive) popScale.animateTo(1f, motion.panelSpring()) else popScale.snapTo(1f)
            }

            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(clampedX, popupY),
                onDismissRequest = { spaceLangEntry = null },
                properties = PopupProperties(
                    focusable = false,
                    clippingEnabled = false,
                    dismissOnClickOutside = true,
                    dismissOnBackPress = true
                )
            ) {
                Column(
                    modifier = Modifier
                        .width(popupWidthDp)
                        .graphicsLayer {
                            scaleX = popScale.value
                            scaleY = popScale.value
                        }
                        .shadow(14.dp, RoundedCornerShape(16.dp))
                        .liquidGlassCard(glass, RoundedCornerShape(16.dp), elevation = 12.dp)
                        .padding(vertical = 6.dp, horizontal = 6.dp)
                        .testTag("spacebar_language_popup"),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    enabledLanguages.forEachIndexed { idx, lang ->
                        val isHighlighted = idx == selectedSpaceLangIdx
                        val isActive = lang == language
                        val rowBg by animateColorAsState(
                            targetValue = when {
                                isHighlighted -> colors.popupHighlightBg.copy(alpha = if (colors.isDark) 0.30f else 0.14f)
                                else -> Color.Transparent
                            },
                            animationSpec = motion.keySpring(),
                            label = "space_lang_bg"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(rowBg)
                                .clickable {
                                    currentOnSelectLanguage(lang)
                                    spaceLangEntry = null
                                }
                                .padding(horizontal = 12.dp)
                                .testTag("space_lang_option_${lang.code}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${lang.displayName}  ·  ${lang.nativeName}",
                                color = if (isHighlighted && colors.isDark) Color.White else colors.popupText,
                                fontFamily = if (lang == KeyboardLanguage.BANGLA) BanglaFontFamily else InterFontFamily,
                                fontSize = 14.sp,
                                fontWeight = if (isActive || isHighlighted) FontWeight.SemiBold else FontWeight.Normal
                            )
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Active language",
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IosKeyVisual(
    key: KeySpec,
    colors: IosKeyboardColors,
    glass: GlassMaterialSpec,
    motion: KeyboardMotionSpec,
    language: KeyboardLanguage,
    shiftState: ShiftState,
    banglaShifted: Boolean,
    isPressed: Boolean,
    showAltHintDot: Boolean,
    showSpaceLangDot: Boolean,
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
    val keyAnimSpec = motion.keySpringFor<Color>(key)
    val floatAnimSpec = motion.keySpringFor<Float>(key)
    val dpAnimSpec = motion.keySpringFor<Dp>(key)
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = keyAnimSpec,
        label = "key_bg"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) motion.pressedScaleFor(key) else 1f,
        animationSpec = floatAnimSpec,
        label = "key_scale"
    )
    val pressDipPx by animateFloatAsState(
        targetValue = if (isPressed) with(density) { motion.pressedDipDpFor(key).dp.toPx() } else 0f,
        animationSpec = floatAnimSpec,
        label = "key_dip"
    )
    val lipCompression by animateDpAsState(
        targetValue = if (isPressed) 0.35.dp else 1.5.dp,
        animationSpec = dpAnimSpec,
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
    val shape = remember(cornerDp) { RoundedCornerShape(cornerDp) }
    val fontFamily = if (language == KeyboardLanguage.BANGLA && key.type == KeyType.CHAR) {
        BanglaFontFamily
    } else {
        InterFontFamily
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
        KeyType.SPACE -> if (showSpaceLangDot) "Space. Slide to move cursor, hold to switch language" else "Space, slide to move cursor"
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
                translationY = pressDipPx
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
                .fillMaxWidth()
                .height(keyHeight)
                .padding(top = 1.dp)
                .clip(shape)
                .background(colors.keyShadow)
        )

        // Elevated Liquid Glass keycap face with directional lighting & press compression
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyHeight)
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
                    modifier = Modifier.size(21.dp)
                )
                KeyType.MIC -> Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = glyphColor,
                    modifier = Modifier.size(19.dp)
                )
                KeyType.SPACE -> Box(modifier = Modifier.fillMaxWidth().height(keyHeight)) {
                    if (key.label.isNotEmpty() && !key.label.equals("space", ignoreCase = true)) {
                        Text(
                            text = key.label,
                            color = glyphColor.copy(alpha = 0.72f),
                            fontFamily = if (language == KeyboardLanguage.BANGLA) BanglaFontFamily else InterFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    // Subtle Minimal Pearl language badge in bottom-right corner of Spacebar
                    Text(
                        text = if (language == KeyboardLanguage.BANGLA) "অ" else "A",
                        color = glyphColor.copy(alpha = 0.65f),
                        fontFamily = if (language == KeyboardLanguage.BANGLA) BanglaFontFamily else InterFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 9.dp, bottom = 5.dp)
                    )
                }
                KeyType.RETURN -> {
                    val useArrow = key.label.isEmpty() ||
                        key.label.equals("return", ignoreCase = true) ||
                        key.label == "↵" || key.label == "↩"
                    if (useArrow) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                            contentDescription = null,
                            tint = glyphColor,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = key.label,
                            color = glyphColor,
                            fontFamily = InterFontFamily,
                            fontSize = if (key.label.length > 4) 13.5.sp else 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                KeyType.MODE_SWITCH, KeyType.DOT_COM -> Text(
                    text = key.label,
                    color = glyphColor,
                    fontFamily = InterFontFamily,
                    fontSize = if (key.label.length > 4) 13.5.sp else 16.sp,
                    fontWeight = FontWeight.Bold
                )
                KeyType.CHAR, KeyType.BANGLA_HASANTA -> {
                    val isLower = key.label.length == 1 && key.label[0].isLowerCase()
                    Text(
                        text = if (key.type == KeyType.BANGLA_HASANTA) "◌্" else key.label,
                        color = glyphColor,
                        fontFamily = fontFamily,
                        fontSize = when {
                            isNumberPad -> 24.sp
                            language == KeyboardLanguage.BANGLA -> 18.5.sp
                            isLower -> 23.sp
                            else -> 22.sp
                        },
                        fontWeight = if (language == KeyboardLanguage.BANGLA) FontWeight.SemiBold else FontWeight.Bold,
                        modifier = Modifier.offset(y = if (isLower) (-0.5).dp else 0.dp)
                    )
                }
            }
        }
    }
}
