package com.example

import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.app.KeyflowViewModel
import com.example.app.components.noirAmbientBackdrop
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
import com.example.ime.ui.liquidGlassCapsule
import com.example.ime.ui.liquidGlassCard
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

            val context = LocalContext.current
            val clipEnabled by rememberUpdatedState(settings.clipboardHistoryEnabled)
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner, context) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                fun syncSystemClipboardIfAllowed() {
                    if (!clipEnabled) return
                    runCatching {
                        val clip = cm?.primaryClip ?: return@runCatching
                        if (clip.itemCount > 0) {
                            val text = clip.getItemAt(0).coerceToText(context)?.toString().orEmpty()
                            if (text.isNotBlank()) vm.importClipboardText(text)
                        }
                    }
                }
                val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
                    syncSystemClipboardIfAllowed()
                }
                runCatching { cm?.addPrimaryClipChangedListener(clipListener) }

                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        vm.refreshImeStatus()
                        vm.purgeExpiredClipboard()
                        syncSystemClipboardIfAllowed()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    runCatching { cm?.removePrimaryClipChangedListener(clipListener) }
                }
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

    val motion = remember(settings.animationMode, settings.reduceMotion, settings.animationIntensity) {
        KeyboardMotionSpec.from(settings)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .noirAmbientBackdrop()
    ) {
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
            label = "app_route_transition",
            modifier = Modifier.fillMaxSize()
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
                    onEmojiContextSelected = vm::recordEmojiContextSelection,
                    onRecordEmojiCombo = vm::recordEmojiCombo,
                    onToggleFavoriteEmoji = vm::toggleFavoriteEmoji,
                    onSetPreferredSkinTone = vm::setPreferredSkinTone,
                    onEmojiCategoryChanged = vm::setLastEmojiCategory,
                    onSetEmojiDensityMode = vm::setEmojiDensityMode,
                    onRecordEmojiSearch = vm::recordEmojiSearch,
                    onClearEmojiSearches = vm::clearEmojiSearches,
                    onClearRecentEmojis = vm::clearRecentEmojis,
                    onResetEmojiPersonalization = { vm.clearEmojiPersonalization(false) },
                    onClipboardPin = vm::toggleClipboardPin,
                    onClipboardPinBatch = vm::setClipboardPinnedBatch,
                    onClipboardDelete = { vm.deleteClipboardItem(it.id) },
                    onClipboardDeleteBatch = vm::deleteClipboardItems,
                    onClipboardClear = vm::clearUnpinnedClipboard,
                    onClearExpiredClipboard = vm::purgeExpiredClipboard,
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
                    onSetHapticProfile = vm::setHapticProfile,
                    onSetHeightScale = vm::setHeightScale,
                    onSetTabletLayout = vm::setTabletLayoutMode,
                    onClearRecentEmojis = vm::clearRecentEmojis,
                    onClearEmojiPersonalization = vm::clearEmojiPersonalization,
                    onSetEmojiDensityMode = vm::setEmojiDensityMode,
                    onSetEmojiStylePreference = vm::setEmojiStylePreference,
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
                    onSetPerAppGlassOverride = vm::setPerAppGlassOverride,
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
                    onSetRetentionHours = vm::setClipboardRetentionHours,
                    onClearExpired = vm::purgeExpiredClipboard,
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

        if (isTopLevel) {
            FloatingLiquidGlassCapsuleNav(
                selectedIndex = if (currentRoute is AppRoute.Home) 0 else 1,
                reduceMotion = motion.reduceMotion,
                onSelectHome = {
                    previousTab = AppRoute.Home
                    currentRoute = AppRoute.Home
                },
                onSelectSettings = {
                    previousTab = AppRoute.Settings
                    currentRoute = AppRoute.Settings
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 28.dp, vertical = 12.dp)
            )
        }
    }
}

/**
 * Floating iOS 27 Liquid Glass capsule navigation bar with animated active pill.
 */
@Composable
private fun FloatingLiquidGlassCapsuleNav(
    selectedIndex: Int,
    reduceMotion: Boolean,
    onSelectHome: () -> Unit,
    onSelectSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassMaterial.current

    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = 310.dp)
            .fillMaxWidth()
            .height(62.dp)
            .liquidGlassCapsule(glass, elevation = 18.dp)
            .padding(5.dp)
    ) {
        val tabWidth = maxWidth / 2
        val targetOffset = tabWidth * selectedIndex
        val indicatorOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = if (reduceMotion) {
                spring(stiffness = Spring.StiffnessHigh)
            } else {
                spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
            },
            label = "nav_capsule_indicator"
        )

        // Sliding active pill with translucent pearl fill & Fresnel hairline rim
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .fillMaxHeight()
                .then(
                    if (glass.isGlassActive) {
                        Modifier.shadow(3.dp, CircleShape, clip = false)
                    } else Modifier
                )
                .clip(CircleShape)
                .background(
                    if (glass.isDark) Color.White.copy(alpha = if (glass.isGlassActive) 0.16f else 0.14f)
                    else Color.White.copy(alpha = if (glass.isGlassActive) 0.78f else 0.94f)
                )
                .then(
                    if (glass.isGlassActive) {
                        Modifier.border(
                            width = 0.9.dp,
                            brush = glass.fresnelRimBrush,
                            shape = CircleShape
                        )
                    } else Modifier
                )
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CapsuleNavItem(
                label = "Keyboard",
                isSelected = selectedIndex == 0,
                selectedIcon = Icons.Rounded.Keyboard,
                unselectedIcon = Icons.Outlined.Keyboard,
                tag = "tab_keyboard",
                onClick = onSelectHome,
                modifier = Modifier.weight(1f)
            )
            CapsuleNavItem(
                label = "Settings",
                isSelected = selectedIndex == 1,
                selectedIcon = Icons.Rounded.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                tag = "tab_settings",
                onClick = onSelectSettings,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CapsuleNavItem(
    label: String,
    isSelected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "nav_item_color"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag(tag)
            .semantics {
                role = Role.Tab
                selected = isSelected
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isSelected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 13.5.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
