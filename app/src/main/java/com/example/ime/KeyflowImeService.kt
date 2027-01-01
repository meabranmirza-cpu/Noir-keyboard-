package com.example.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.data.KeyflowRepository
import com.example.ime.ui.KeyboardSurface

class KeyflowImeService : InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private lateinit var controller: KeyboardController
    private lateinit var perfMonitor: AdaptivePerformanceMonitor
    private var clipboardManager: ClipboardManager? = null
    private var rootComposeView: ComposeView? = null

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        val clip = clipboardManager?.primaryClip ?: return@OnPrimaryClipChangedListener
        if (clip.itemCount > 0) {
            val text = clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
            if (text.isNotBlank()) {
                controller.onSystemClipboardChanged(text)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        val repository = KeyflowRepository.getInstance(applicationContext)
        controller = KeyboardController(
            context = applicationContext,
            repository = repository,
            inputConnectionProvider = { currentInputConnection },
            rootViewProvider = { rootComposeView },
            onSwitchSystemIme = { showSystemInputMethodPicker() },
            onOpenSettings = { launchSettingsActivity() }
        )

        perfMonitor = AdaptivePerformanceMonitor(applicationContext).apply { start() }
        controller.setPerformanceTier(perfMonitor.tier.value)

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        runCatching { clipboardManager?.addPrimaryClipChangedListener(clipListener) }
    }

    private fun moveToLifecycleState(target: Lifecycle.State) {
        var current = lifecycleRegistry.currentState
        if (current == Lifecycle.State.DESTROYED) return
        while (current.ordinal < target.ordinal) {
            val next = when (current) {
                Lifecycle.State.INITIALIZED -> Lifecycle.Event.ON_CREATE
                Lifecycle.State.CREATED -> Lifecycle.Event.ON_START
                Lifecycle.State.STARTED -> Lifecycle.Event.ON_RESUME
                else -> return
            }
            lifecycleRegistry.handleLifecycleEvent(next)
            current = lifecycleRegistry.currentState
        }
        while (current.ordinal > target.ordinal) {
            val next = when (current) {
                Lifecycle.State.RESUMED -> Lifecycle.Event.ON_PAUSE
                Lifecycle.State.STARTED -> Lifecycle.Event.ON_STOP
                Lifecycle.State.CREATED -> Lifecycle.Event.ON_DESTROY
                else -> return
            }
            lifecycleRegistry.handleLifecycleEvent(next)
            current = lifecycleRegistry.currentState
        }
    }

    override fun onCreateInputView(): View {
        moveToLifecycleState(Lifecycle.State.RESUMED)

        // Ensure outer IME window pixels outside rounded tray corners stay transparent
        // while the Compose keyboard tray itself renders with opaque anti-ghosting surfaces.
        window?.window?.let { win ->
            win.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            win.decorView.let { decor ->
                decor.setViewTreeLifecycleOwner(this)
                decor.setViewTreeViewModelStoreOwner(this)
                decor.setViewTreeSavedStateRegistryOwner(this)
            }
        }

        val view = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(this@KeyflowImeService)
            setViewTreeViewModelStoreOwner(this@KeyflowImeService)
            setViewTreeSavedStateRegistryOwner(this@KeyflowImeService)
            setContent {
                val state by controller.uiState.collectAsStateWithLifecycle()
                KeyboardSurface(
                    state = state,
                    onKeyPress = controller::onKeyPress,
                    onAlternateSelected = controller::onAlternateSelected,
                    onSwipeTrailCompleted = controller::onSwipeTrailCompleted,
                    onSuggestionSelected = controller::onSuggestionSelected,
                    onRemoveDuplicateWord = controller::onRemoveDuplicateWord,
                    onPasteSuggestionClick = controller::onPasteSuggestionClick,
                    onDismissPasteSuggestion = controller::onDismissPasteSuggestion,
                    onUndoCorrection = controller::onUndoAutoCorrection,
                    onEmojiSelected = controller::onEmojiSelected,
                    onEmojiWithContextSelected = controller::onEmojiWithContextSelected,
                    onEmojiComboSelected = controller::onEmojiComboSelected,
                    onToggleFavoriteEmoji = controller::toggleFavoriteEmoji,
                    onSetPreferredSkinTone = controller::setPreferredSkinTone,
                    onEmojiCategoryChanged = controller::setEmojiCategory,
                    onRecordEmojiSearch = controller::recordEmojiSearch,
                    onClearEmojiSearches = controller::clearEmojiSearches,
                    onClearRecentEmojis = controller::clearRecentEmojis,
                    onResetEmojiPersonalization = controller::resetEmojiPersonalization,
                    onToggleEmoji = controller::toggleEmojiPanel,
                    onToggleClipboard = controller::toggleClipboardPanel,
                    onToggleTextEdit = controller::toggleTextEditPanel,
                    onToggleQuickSettings = controller::toggleQuickSettingsPanel,
                    onTextEditAction = controller::onTextEditAction,
                    onCloseOverlay = controller::closeOverlayToAlpha,
                    onClipboardPaste = controller::onClipboardItemPaste,
                    onClipboardPin = controller::toggleClipboardPin,
                    onClipboardPinBatch = controller::setClipboardPinnedBatch,
                    onClipboardDelete = controller::deleteClipboardItem,
                    onClipboardDeleteBatch = controller::deleteClipboardItems,
                    onClipboardClear = controller::clearUnpinnedClipboard,
                    onClearExpiredClipboard = controller::purgeExpiredClipboard,
                    onClipboardCopyAgain = { text -> copyToSystemClipboard(text) },
                    onImportSystemClipboard = { importPrimaryClipNow() },
                    onVoiceClick = controller::triggerVoiceTyping,
                    onToggleOneHanded = controller::toggleOneHandedMode,
                    onSetOneHanded = controller::setOneHandedMode,
                    onSetTabletLayout = controller::setTabletLayoutMode,
                    onQuickToggle = controller::setQuickToggle,
                    onQuickHeightScale = controller::setQuickHeightScale,
                    onQuickAnimationMode = controller::setQuickAnimationMode,
                    onQuickCycleTheme = controller::cycleThemePreset,
                    onOpenSettings = controller::openSettings,
                    onSwitchLanguageLongPress = { controller.toggleLanguageMenu(true) },
                    onSelectLanguage = controller::selectLanguage,
                    onDismissLanguageMenu = { controller.toggleLanguageMenu(false) },
                    onSpaceDragStart = controller::onSpaceDragStart,
                    onSpaceDragDelta = controller::onSpaceDragDelta,
                    onSpaceDragEnd = controller::onSpaceDragEnd,
                    onBackspaceSwipeDeleteWord = controller::onBackspaceSwipeDeleteWord,
                    applyNavigationBarInsets = true
                )
            }
        }
        rootComposeView = view
        return view
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        controller.onStartInput(attribute)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        window?.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        moveToLifecycleState(Lifecycle.State.RESUMED)
        controller.onStartInput(info)
        controller.purgeExpiredClipboard()
        importPrimaryClipNow()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        perfMonitor.refresh()
        controller.setPerformanceTier(perfMonitor.tier.value)
        controller.purgeExpiredClipboard()
        importPrimaryClipNow()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        controller.onSelectionChanged()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        moveToLifecycleState(Lifecycle.State.STARTED)
        controller.onFinishInput()
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        moveToLifecycleState(Lifecycle.State.STARTED)
        controller.pauseBackgroundWork()
        controller.onFinishInput()
    }

    override fun onEvaluateFullscreenMode(): Boolean {
        // Keep modern non-fullscreen IME overlay even in landscape on phones
        return false
    }

    override fun onDestroy() {
        runCatching { clipboardManager?.removePrimaryClipChangedListener(clipListener) }
        runCatching { perfMonitor.stop() }
        controller.release()
        rootComposeView = null
        moveToLifecycleState(Lifecycle.State.DESTROYED)
        store.clear()
        super.onDestroy()
    }

    private fun showSystemInputMethodPicker() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val switched = switchToNextInputMethod(false)
            if (switched) return
        }
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    private fun copyToSystemClipboard(text: String) {
        runCatching {
            clipboardManager?.setPrimaryClip(ClipData.newPlainText("NOIR Clipboard", text))
        }
    }

    private fun importPrimaryClipNow(): Boolean {
        if (controller.uiState.value.editorContext.isPasswordOrSensitive) return false
        return runCatching {
            val clip = clipboardManager?.primaryClip ?: return@runCatching false
            if (clip.itemCount <= 0) return@runCatching false
            val text = clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
            if (text.isBlank()) return@runCatching false
            controller.onSystemClipboardChanged(text)
            true
        }.getOrDefault(false)
    }

    private fun launchSettingsActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
        }
        startActivity(intent)
    }
}
