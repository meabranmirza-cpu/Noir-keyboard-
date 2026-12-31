package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.app.KeyflowViewModel
import com.example.app.screens.AppearanceScreen
import com.example.app.screens.ClipboardSettingsScreen
import com.example.app.screens.HomeScreen
import com.example.app.screens.LanguagesScreen
import com.example.app.screens.LiquidGlassScreen
import com.example.app.screens.PersonalDictionaryScreen
import com.example.app.screens.PrivacyScreen
import com.example.app.screens.SettingsScreen
import com.example.app.screens.TextReplacementScreen
import com.example.data.AppearanceMode
import com.example.data.KeyboardThemePreset
import com.example.ime.ui.KeyboardMotionSpec
import com.example.ime.ui.LocalGlassMaterial
import com.example.ime.ui.resolveGlassMaterial
import com.example.ui.theme.KeyflowTheme

private sealed class AppRoute {
    data object Home : AppRoute()
    data object Settings : AppRoute()
    data object LiquidGlass : AppRoute()
    data object Appearance : AppRoute()
    data object Languages : AppRoute()
    data object Dictionary : AppRoute()
    data object Replacements : AppRoute()
    data object Clipboard : AppRoute()
    data object Privacy : AppRoute()
}

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_SETTINGS = "extra_open_settings"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openSettingsOnLaunch = intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true

        setContent {
            val vm: KeyflowViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val imeStatus by vm.imeStatus.collectAsStateWithLifecycle()
            val personalWords by vm.personalWords.collectAsStateWithLifecycle()
            val replacements by vm.textReplacements.collectAsStateWithLifecycle()
            val clipboardItems by vm.clipboardItems.collectAsStateWithLifecycle()
            val personalPatterns by vm.personalPatterns.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        vm.refreshImeStatus()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val darkTheme = when (settings.appearanceMode) {
                AppearanceMode.LIGHT -> false
                AppearanceMode.DARK -> true
                AppearanceMode.AUTOMATIC -> isSystemInDarkTheme()
            }
            val glassMaterial = remember(settings, darkTheme) {
                resolveGlassMaterial(settings, darkTheme)
            }

            CompositionLocalProvider(LocalGlassMaterial provides glassMaterial) {
                KeyflowTheme(darkTheme = darkTheme) {
                    KeyflowCompanionApp(
                        initialRoute = if (openSettingsOnLaunch) AppRoute.Settings else AppRoute.Home,
                        vm = vm,
                        settings = settings,
                        imeStatus = imeStatus,
                        personalWords = personalWords,
                        replacements = replacements,
                        clipboardItems = clipboardItems,
                        personalPatterns = personalPatterns
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyflowCompanionApp(
    initialRoute: AppRoute,
    vm: KeyflowViewModel,
    settings: com.example.data.KeyboardSettings,
    imeStatus: com.example.app.ImeStatus,
    personalWords: List<com.example.data.PersonalWordEntity>,
    replacements: List<com.example.data.TextReplacementEntity>,
    clipboardItems: List<com.example.data.ClipboardItemEntity>,
    personalPatterns: List<com.example.data.UserPatternEntity>
) {
    var currentRoute by remember { mutableStateOf<AppRoute>(initialRoute) }
    var previousTab by remember { mutableStateOf<AppRoute>(AppRoute.Home) }

    val isTopLevel = currentRoute is AppRoute.Home || currentRoute is AppRoute.Settings
    if (!isTopLevel) {
        BackHandler { currentRoute = previousTab }
    } else if (currentRoute is AppRoute.Settings) {
        BackHandler { currentRoute = AppRoute.Home }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (isTopLevel) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute is AppRoute.Home,
                        onClick = {
                            previousTab = AppRoute.Home
                            currentRoute = AppRoute.Home
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute is AppRoute.Home) Icons.Rounded.Keyboard else Icons.Outlined.Keyboard,
                                contentDescription = "Keyboard"
                            )
                        },
                        label = { Text("Keyboard") },
                        modifier = Modifier.testTag("tab_keyboard")
                    )
                    NavigationBarItem(
                        selected = currentRoute is AppRoute.Settings,
                        onClick = {
                            previousTab = AppRoute.Settings
                            currentRoute = AppRoute.Settings
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute is AppRoute.Settings) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                contentDescription = "Settings"
                            )
                        },
                        label = { Text("Settings") },
                        modifier = Modifier.testTag("tab_settings")
                    )
                }
            }
        }
    ) { innerPadding ->
        val motion = remember(settings.animationMode, settings.reduceMotion, settings.animationIntensity) {
            KeyboardMotionSpec.from(settings)
        }
        Box(modifier = Modifier.fillMaxSize().padding(if (isTopLevel) innerPadding else PaddingValues())) {
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = {
                    val tweenSpec = motion.screenTween<androidx.compose.ui.unit.IntOffset>()
                    val fadeSpec = motion.screenTween<Float>()
                    val toSub = !(targetState is AppRoute.Home || targetState is AppRoute.Settings)
                    if (!motion.isActive) {
                        fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec)
                    } else if (toSub) {
                        (slideInHorizontally(tweenSpec) { it / 6 } + fadeIn(fadeSpec))
                            .togetherWith(fadeOut(fadeSpec))
                    } else {
                        fadeIn(fadeSpec)
                            .togetherWith(slideOutHorizontally(tweenSpec) { it / 6 } + fadeOut(fadeSpec))
                    }
                },
                label = "app_route_transition"
            ) { route ->
                when (route) {
                    AppRoute.Home -> HomeScreen(
                        settings = settings,
                        imeStatus = imeStatus,
                        personalWords = personalWords,
                        replacements = replacements,
                        clipboardItems = clipboardItems,
                        personalPatterns = personalPatterns,
                        onOpenSettingsTab = {
                            previousTab = AppRoute.Settings
                            currentRoute = AppRoute.Settings
                        },
                        onOpenLiquidGlass = {
                            previousTab = AppRoute.Home
                            currentRoute = AppRoute.LiquidGlass
                        },
                        onOpenAppearance = {
                            previousTab = AppRoute.Home
                            currentRoute = AppRoute.Appearance
                        },
                        onOpenLanguages = {
                            previousTab = AppRoute.Home
                            currentRoute = AppRoute.Languages
                        },
                        onOpenPrivacy = {
                            previousTab = AppRoute.Home
                            currentRoute = AppRoute.Privacy
                        },
                        onToggleLanguage = vm::toggleLanguage,
                        onSetOneHanded = vm::setOneHandedMode,
                        onSetTabletLayout = vm::setTabletLayoutMode,
                        onSetToggle = vm::setToggle,
                        onSetHeightScale = vm::setHeightScale,
                        onSetAnimationMode = vm::setAnimationMode,
                        onCycleThemePreset = {
                            val presets = KeyboardThemePreset.entries
                            val next = presets[(presets.indexOf(settings.activeThemePreset) + 1) % presets.size]
                            vm.applyThemePreset(next)
                        },
                        onRecordEmoji = vm::recordEmojiUsage,
                        onToggleFavoriteEmoji = vm::toggleFavoriteEmoji,
                        onClipboardPin = vm::toggleClipboardPin,
                        onClipboardPinBatch = vm::setClipboardPinnedBatch,
                        onClipboardDelete = { vm.deleteClipboardItem(it.id) },
                        onClipboardDeleteBatch = vm::deleteClipboardItems,
                        onClipboardClear = vm::clearUnpinnedClipboard,
                        onImportClipboardText = vm::importClipboardText,
                        onRefreshStatus = vm::refreshImeStatus
                    )

                    AppRoute.Settings -> SettingsScreen(
                        settings = settings,
                        personalWordCount = personalWords.size,
                        replacementCount = replacements.size,
                        clipboardCount = clipboardItems.size,
                        onSetToggle = vm::setToggle,
                        onSetAnimationMode = vm::setAnimationMode,
                        onSetFloat = vm::setFloat,
                        onSetHapticStrength = vm::setHapticStrength,
                        onSetHeightScale = vm::setHeightScale,
                        onSetTabletLayout = vm::setTabletLayoutMode,
                        onClearRecentEmojis = vm::clearRecentEmojis,
                        onResetDictionary = vm::resetDictionary,
                        onNavigateLiquidGlass = {
                            previousTab = AppRoute.Settings
                            currentRoute = AppRoute.LiquidGlass
                        },
                        onNavigateAppearance = {
                            previousTab = AppRoute.Settings
                            currentRoute = AppRoute.Appearance
                        },
                        onNavigateLanguages = {
                            previousTab = AppRoute.Settings
                            currentRoute = AppRoute.Languages
                        },
                        onNavigateDictionary = {
                            previousTab = AppRoute.Settings
                            currentRoute = AppRoute.Dictionary
                        },
                        onNavigateReplacements = {
                            previousTab = AppRoute.Settings
                            currentRoute = AppRoute.Replacements
                        },
                        onNavigateClipboard = {
                            previousTab = AppRoute.Settings
                            currentRoute = AppRoute.Clipboard
                        },
                        onNavigatePrivacy = {
                            previousTab = AppRoute.Settings
                            currentRoute = AppRoute.Privacy
                        },
                        onResetPreferences = vm::resetPreferences,
                        onResetTypingStats = vm::resetTypingStats
                    )

                    AppRoute.LiquidGlass -> LiquidGlassScreen(
                        settings = settings,
                        onSetAppearance = vm::setAppearance,
                        onSetGlassStyle = vm::setGlassStyle,
                        onApplyPreset = vm::applyThemePreset,
                        onSetGradientIndex = vm::setCustomGradientIndex,
                        onSaveCustomTheme = vm::saveCurrentAsCustomTheme,
                        onApplyCustomTheme = vm::applyCustomTheme,
                        onOverwriteCustomTheme = vm::overwriteCustomTheme,
                        onRenameCustomTheme = vm::renameCustomTheme,
                        onDuplicateCustomTheme = vm::duplicateCustomTheme,
                        onDeleteCustomTheme = vm::deleteCustomTheme,
                        onSetFloat = vm::setFloat,
                        onSetToggle = vm::setToggle,
                        onBack = { currentRoute = previousTab }
                    )

                AppRoute.Appearance -> AppearanceScreen(
                    settings = settings,
                    onSetAppearance = vm::setAppearance,
                    onSetHeight = vm::setHeightScale,
                    onSetOneHanded = vm::setOneHandedMode,
                    onBack = { currentRoute = previousTab }
                )

                AppRoute.Languages -> LanguagesScreen(
                    settings = settings,
                    onToggleLanguage = vm::toggleLanguage,
                    onSetActiveLanguage = vm::setActiveLanguage,
                    onBack = { currentRoute = previousTab }
                )

                AppRoute.Dictionary -> PersonalDictionaryScreen(
                    words = personalWords,
                    onAddWord = vm::addPersonalWord,
                    onDeleteWord = vm::deletePersonalWord,
                    onBack = { currentRoute = previousTab }
                )

                AppRoute.Replacements -> TextReplacementScreen(
                    replacements = replacements,
                    onAdd = vm::addTextReplacement,
                    onDelete = vm::deleteTextReplacement,
                    onBack = { currentRoute = previousTab }
                )

                AppRoute.Clipboard -> ClipboardSettingsScreen(
                    settings = settings,
                    items = clipboardItems,
                    onToggleEnabled = { vm.setToggle("clipboard", it) },
                    onSetMaxItems = vm::setClipboardMaxItems,
                    onTogglePin = vm::toggleClipboardPin,
                    onDeleteItem = vm::deleteClipboardItem,
                    onClearUnpinned = vm::clearUnpinnedClipboard,
                    onClearAll = vm::clearAllClipboard,
                    onBack = { currentRoute = previousTab }
                )

                    AppRoute.Privacy -> PrivacyScreen(
                        personalPatterns = personalPatterns,
                        onDeletePersonalPattern = vm::deletePersonalPattern,
                        onClearLearnedPatterns = vm::resetDictionary,
                        onClearAllLocalData = vm::clearAllData,
                        onBack = { currentRoute = previousTab }
                    )
                }
            }
        }
    }
}
