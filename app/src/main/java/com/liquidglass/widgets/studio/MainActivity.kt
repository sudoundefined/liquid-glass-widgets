package com.liquidglass.widgets.studio

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.liquidglass.widgets.core.data.AppAppearance
import com.liquidglass.widgets.core.data.AppearanceSnapshot
import com.liquidglass.widgets.core.data.GlassPreferencesRepository
import com.liquidglass.widgets.core.data.GlassPresetSnapshot
import com.liquidglass.widgets.core.data.OnboardingChoices
import com.liquidglass.widgets.core.data.SavedGlassPreset
import com.liquidglass.widgets.core.data.StudioUiPrefs
import com.liquidglass.widgets.core.data.SyncWorkers
import com.liquidglass.widgets.core.data.UnitsConfig
import com.liquidglass.widgets.core.data.WeatherRepository
import com.liquidglass.widgets.core.data.WidgetPickerPreview
import com.liquidglass.widgets.core.data.WidgetPinReceiver
import com.liquidglass.widgets.core.glass.GlassMaterial
import com.liquidglass.widgets.core.glass.GlassStyleConfig
import com.liquidglass.widgets.core.glass.ProceduralWallpaperGenerator
import com.liquidglass.widgets.core.glass.SurfaceFinish
import com.liquidglass.widgets.studio.components.AmbientGlassBackdrop
import com.liquidglass.widgets.studio.components.MainNavDestination
import com.liquidglass.widgets.studio.components.PresetModalHost
import com.liquidglass.widgets.studio.components.PresetModalState
import com.liquidglass.widgets.studio.components.StudioNavBar
import com.liquidglass.widgets.studio.components.rememberReducedMotion
import kotlinx.coroutines.launch

private enum class AppRoute {
    ONBOARDING,
    HOME,
    WIDGETS,
    WIDGET_DETAIL,
    SMART_STACK,
    COMPOSER,
    CUSTOM_BUILDER,
    MY_WIDGETS,
    COLLECTIONS,
    WALLPAPER_STUDIO,
    GLASORA_PRO,
    STUDIO,
    WALLPAPERS,
    THEMES,
    SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = GlassPreferencesRepository(applicationContext)
        setContent {
            val loadedUiPrefs by prefs.uiPrefsFlow.collectAsStateWithLifecycle(initialValue = null)
            val uiPrefs = loadedUiPrefs ?: StudioUiPrefs()
            val systemDark = isSystemInDarkTheme()
            val useDark = when (uiPrefs.appearance) {
                AppAppearance.SYSTEM -> systemDark
                AppAppearance.DARK -> true
                AppAppearance.LIGHT -> false
            }

            LaunchedEffect(useDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                )
            }

            LiquidGlassStudioTheme(
                appearance = uiPrefs.appearance,
                dynamicColor = uiPrefs.dynamicColor,
                uiStyle = uiPrefs.uiStyle,
                activeThemeKey = uiPrefs.appliedThemeKey
            ) {
                val readyPrefs = loadedUiPrefs
                if (readyPrefs == null) {
                    GlasoraSplash()
                } else {
                    LiquidGlassAppRoot(prefs, uiPrefs)
                }
            }
        }
    }
}

@Composable
private fun GlasoraSplash() {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrismaticColors.Dark.ambientBase),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.liquidglass.widgets.R.drawable.ic_glascend_foreground),
            contentDescription = null,
            modifier = Modifier.size(120.dp)
        )
        androidx.compose.material3.Text(
            text = com.liquidglass.widgets.core.GlasoraBrand.APP_NAME,
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = PrismaticColors.Dark.onBackground
        )
        androidx.compose.material3.Text(
            text = com.liquidglass.widgets.core.GlasoraBrand.TAGLINE,
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = PrismaticColors.Dark.onSurfaceVariant
        )
    }
}

@Composable
private fun LiquidGlassAppRoot(
    prefs: GlassPreferencesRepository,
    uiPrefs: StudioUiPrefs
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = LocalStudioColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    val loadedGlass by prefs.glassConfigFlow.collectAsStateWithLifecycle(initialValue = null)
    val glassConfig = loadedGlass
    if (glassConfig == null) {
        GlasoraSplash()
        return
    }
    var setup by rememberSaveable { mutableStateOf(OnboardingChoices()) }
    var savingSetup by remember { mutableStateOf(false) }
    val unitsConfig by prefs.unitsConfigFlow.collectAsStateWithLifecycle(initialValue = UnitsConfig())
    val savedPresets by prefs.savedPresetsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val appearancePrev by prefs.appearancePreviousFlow.collectAsStateWithLifecycle(initialValue = AppearanceSnapshot())
    val studioVm: StudioViewModel = viewModel()
    val studioState by studioVm.state.collectAsStateWithLifecycle()

    LaunchedEffect(glassConfig) {
        studioVm.syncPersistedBaseline(glassConfig)
    }

    var route by remember { mutableStateOf(if (uiPrefs.onboardingDone) AppRoute.HOME else AppRoute.ONBOARDING) }
    var settingsBackRoute by remember { mutableStateOf(AppRoute.HOME) }
    var settingsInitialGroup by remember { mutableStateOf<String?>(null) }
    var detailBackRoute by remember { mutableStateOf(AppRoute.WIDGETS) }
    var pendingInstanceStyle by remember { mutableStateOf<GlassStyleConfig?>(null) }
    var selectedWidgetDetail by remember { mutableStateOf<com.liquidglass.widgets.core.data.WidgetCatalogEntry?>(null) }
    var showInstalledSheet by remember { mutableStateOf(false) }
    var studioTab by remember { mutableStateOf(StudioEditorTab.MATERIAL) }
    var modalState by remember { mutableStateOf<PresetModalState?>(null) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateTo(target: AppRoute, group: String? = null) {
        if (target == AppRoute.SETTINGS) {
            settingsInitialGroup = group
            settingsBackRoute = if (route == AppRoute.ONBOARDING || route == AppRoute.SETTINGS) AppRoute.HOME else route
        } else {
            settingsInitialGroup = null
        }
        route = target
    }

    fun openWidgetDetail(entry: com.liquidglass.widgets.core.data.WidgetCatalogEntry) {
        detailBackRoute = if (route == AppRoute.WIDGET_DETAIL) detailBackRoute else route
        selectedWidgetDetail = entry
        route = AppRoute.WIDGET_DETAIL
    }

    fun recordUndo() {
        studioVm.pushUndoCheckpoint()
    }

    fun applyThemeKey(key: String, updateMaterialForTheme: Boolean) {
        recordUndo()
        val preset = ProceduralWallpaperGenerator.findByKey(key)
        val nextMaterial = if (updateMaterialForTheme) {
            if (preset.isLight) GlassMaterial.CLEAR else GlassMaterial.SMOKED
        } else {
            glassConfig.glassMaterial
        }
        val nextFinish = if (updateMaterialForTheme) {
            if (preset.isLight) SurfaceFinish.CRYSTAL else SurfaceFinish.FROSTED
        } else {
            glassConfig.finish
        }
        val updatedGlass = glassConfig.copy(
            proceduralWallpaperId = preset.id,
            wallpaperUri = null,
            customMeshSpecId = null,
            customMeshSignature = null,
            wallpaperBlurEnabled = true,
            glassMaterial = nextMaterial,
            preset = nextMaterial.toLegacyPreset(),
            finish = nextFinish
        )
        scope.launch {
            prefs.saveGlassConfig(updatedGlass)
            studioVm.markApplied(updatedGlass)
            prefs.saveUiPrefs(uiPrefs.copy(appliedThemeKey = preset.collectionKey))
            SyncWorkers.refreshAllWidgets(context)
            showMessage("${preset.name} applied")
        }
    }

    fun pinWidget(cls: Class<*>, widgetId: String? = null, duplicateFromWidgetId: Int? = null, customTemplateId: String? = null) {
        val mgr = AppWidgetManager.getInstance(context)
        if (mgr.isRequestPinAppWidgetSupported) {
            val component = ComponentName(context, cls)
            val existingIds = runCatching { mgr.getAppWidgetIds(component) }.getOrDefault(IntArray(0))
            val callbackIntent = Intent(context, WidgetPinReceiver::class.java).apply {
                action = WidgetPinReceiver.ACTION_WIDGET_PINNED
                // Unique identity + one shot; explicit private receiver permits the launcher to supply the ID.
                data = android.net.Uri.parse("glasora://pin/${java.util.UUID.randomUUID()}")
                putExtra(WidgetPinReceiver.EXTRA_CREATED_ELAPSED, android.os.SystemClock.elapsedRealtime())
                if (!widgetId.isNullOrBlank()) {
                    putExtra(WidgetPinReceiver.EXTRA_WIDGET_CATALOG_ID, widgetId)
                }
                putExtra(WidgetPinReceiver.EXTRA_EXISTING_WIDGET_IDS, existingIds)
                if (customTemplateId != null) putExtra(WidgetPinReceiver.EXTRA_CUSTOM_TEMPLATE_ID, customTemplateId)
                if (duplicateFromWidgetId != null && com.liquidglass.widgets.core.data.WidgetOwnershipValidator.isValidId(duplicateFromWidgetId)) {
                    putExtra(WidgetPinReceiver.EXTRA_SOURCE_WIDGET_ID, duplicateFromWidgetId)
                }
            }
            val reqCode = ((cls.name.hashCode() and 0x3FFF) shl 1) xor (duplicateFromWidgetId ?: 0)
            val successCallback = PendingIntent.getBroadcast(
                context,
                reqCode,
                callbackIntent,
                PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_MUTABLE
            )
            runCatching {
                mgr.requestPinAppWidget(component, WidgetPickerPreview.extras(context, cls), successCallback)
            }.onSuccess { requested ->
                if (requested) {
                    val msg = if (duplicateFromWidgetId != null) {
                        "Confirm placement to copy this widget's configuration"
                    } else {
                        "Follow the launcher prompt to place this widget"
                    }
                    showMessage(msg)
                } else {
                    showMessage("Long-press your home screen, open Widgets and choose Glascend.")
                }
            }.onFailure {
                Toast.makeText(context, "Add from launcher widget picker", Toast.LENGTH_SHORT).show()
            }
        } else {
            showMessage("Long-press your home screen, open Widgets and choose Glascend.")
        }
    }

    fun saveSetup(finish: Boolean, afterSave: () -> Unit) {
        if (savingSetup) return
        savingSetup = true
        scope.launch {
            try {
                prefs.saveOnboarding(setup, finish)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                showMessage("Could not save setup. Please try again.")
                return@launch
            } finally {
                savingSetup = false
            }
            afterSave()
        }
    }

    BackHandler(enabled = route != AppRoute.HOME && route != AppRoute.ONBOARDING) {
        route = when (route) {
            AppRoute.SETTINGS -> settingsBackRoute
            AppRoute.WIDGET_DETAIL -> detailBackRoute
            AppRoute.WALLPAPER_STUDIO -> AppRoute.WALLPAPERS
            AppRoute.WALLPAPERS -> AppRoute.THEMES
            else -> AppRoute.HOME
        }
    }

    val showBottomNav = route in setOf(
        AppRoute.HOME,
        AppRoute.WIDGETS,
        AppRoute.STUDIO,
        AppRoute.THEMES,
        AppRoute.SETTINGS
    )

    val activeNavDestination = when (route) {
        AppRoute.HOME -> MainNavDestination.HOME
        AppRoute.WIDGETS, AppRoute.WIDGET_DETAIL -> MainNavDestination.WIDGETS
        AppRoute.STUDIO -> MainNavDestination.STUDIO
        AppRoute.THEMES, AppRoute.WALLPAPERS -> MainNavDestination.THEMES
        AppRoute.SETTINGS -> MainNavDestination.SETTINGS
        else -> MainNavDestination.HOME
    }

    AmbientGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding()
        ) {
            // The dock takes its measured height, including scaled labels. Clip the page during transitions.
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                val reducedMotion = rememberReducedMotion()
                AnimatedContent(
                    targetState = route,
                    transitionSpec = {
                        if (reducedMotion || uiPrefs.batterySaver) {
                            fadeIn(snap()) togetherWith fadeOut(snap())
                        } else {
                            fadeIn(tween(PrismaticMotion.shortMs)) togetherWith fadeOut(tween(PrismaticMotion.shortMs / 2))
                        }
                    },
                    label = "appRoute"
                ) { current ->
                    when (current) {
                        AppRoute.ONBOARDING -> OnboardingScreen(
                            glassConfig = setup.glass(glassConfig),
                            uiPrefs = uiPrefs,
                            prefs = prefs,
                            onChoices = { if (!savingSetup) setup = it },
                            onPinFirstWidget = { cls, id ->
                                saveSetup(finish = false) { pinWidget(cls, id) }
                            },
                            onFinish = {
                                saveSetup(finish = true) {
                                    route = AppRoute.HOME
                                    SyncWorkers.refreshAllWidgets(context)
                                }
                            },
                            onMessage = ::showMessage,
                            feedback = {
                                if (route == AppRoute.ONBOARDING) SnackbarHost(snackbarHostState)
                            }
                        )

                        AppRoute.HOME -> HomePreviewScreen(
                            glassConfig = glassConfig,
                            uiPrefs = uiPrefs,
                            prefs = prefs,
                            onUpdateAppearance = { mode ->
                                scope.launch { prefs.saveUiPrefs(uiPrefs.copy(appearance = mode)) }
                            },
                            onRefreshAll = {
                                SyncWorkers.refreshAllWidgets(context)
                                showMessage("Refreshed all ${com.liquidglass.widgets.core.data.WidgetRegistry.count} widget providers")
                            },
                            onPinWidget = { cls -> pinWidget(cls) },
                            onOpenDetail = ::openWidgetDetail,
                            onOpenInstalled = { navigateTo(AppRoute.MY_WIDGETS) },
                            onOpenSmartStack = { navigateTo(AppRoute.SMART_STACK) },
                            onOpenComposer = { navigateTo(AppRoute.COMPOSER) },
                            onOpenCustomBuilder = { navigateTo(AppRoute.CUSTOM_BUILDER) },
                            onOpenPro = { navigateTo(AppRoute.GLASORA_PRO) },
                            onOpenCollections = { navigateTo(AppRoute.COLLECTIONS) },
                            onOpenWallpaperStudio = { navigateTo(AppRoute.WALLPAPER_STUDIO) },
                            onOpenWidgets = { navigateTo(AppRoute.WIDGETS) },
                            onOpenStudio = { navigateTo(AppRoute.STUDIO) },
                            onOpenWallpapers = { navigateTo(AppRoute.WALLPAPERS) },
                            onOpenPermissions = {
                                navigateTo(AppRoute.SETTINGS, group = "Permissions")
                            },
                            onDismissPermissionsBanner = {
                                scope.launch { prefs.saveUiPrefs(uiPrefs.copy(permissionsBannerDismissed = true)) }
                            },
                            onOpenSettings = {
                                navigateTo(AppRoute.SETTINGS)
                            }
                        )

                    AppRoute.MY_WIDGETS -> MyWidgetsScreen(
                        prefs = prefs,
                        glassConfig = glassConfig,
                        pendingStyle = pendingInstanceStyle,
                        onStyleApplied = { pendingInstanceStyle = null; route = AppRoute.STUDIO },
                        onBack = { route = if (pendingInstanceStyle != null) AppRoute.STUDIO else AppRoute.HOME; pendingInstanceStyle = null },
                        onOpenLibrary = { pendingInstanceStyle = null; navigateTo(AppRoute.WIDGETS) },
                        onPinWidget = { entry -> pinWidget(entry.providerClass, entry.id) },
                        onDuplicatePinWidget = { entry, sourceId ->
                            pinWidget(entry.providerClass, entry.id, duplicateFromWidgetId = sourceId)
                        },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) },
                        onToast = ::showMessage
                    )

                    AppRoute.COLLECTIONS -> CollectionsScreen(
                        prefs = prefs,
                        glassConfig = glassConfig,
                        onApplyCollectionAppearance = { col ->
                            val updated = col.toGlassStyleConfig(studioState.draft)
                            scope.launch {
                                prefs.saveGlassConfig(updated)
                                studioVm.markApplied(updated)
                                prefs.saveUiPrefs(uiPrefs.copy(appliedThemeKey = col.wallpaperKey))
                                SyncWorkers.refreshAllWidgets(context)
                            }
                        },
                        onPinWidget = { entry -> pinWidget(entry.providerClass, entry.id) },
                        onBack = { route = AppRoute.HOME },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) },
                        onToast = ::showMessage
                    )

                    AppRoute.WALLPAPER_STUDIO -> WallpaperStudioScreen(
                        prefs = prefs,
                        glassConfig = glassConfig,
                        onApplyCoordinatedTheme = { updated ->
                            scope.launch {
                                prefs.saveGlassConfig(updated)
                                studioVm.markApplied(updated)
                                SyncWorkers.refreshAllWidgets(context)
                            }
                        },
                        onBack = { route = AppRoute.WALLPAPERS },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) },
                        onToast = ::showMessage
                    )

                    AppRoute.CUSTOM_BUILDER -> CustomBuilderScreen(
                        prefs = prefs,
                        glassConfig = glassConfig,
                        onBack = { route = AppRoute.HOME },
                        onPinBuilderWidget = { templateId ->
                            pinWidget(
                                com.liquidglass.widgets.widgets.custom.CustomBuilderWidget::class.java,
                                "custom_builder", customTemplateId = templateId
                            )
                        },
                        onRefreshBuilder = {
                            SyncWorkers.refreshProviders(
                                context,
                                listOf(com.liquidglass.widgets.widgets.custom.CustomBuilderWidget::class.java)
                            )
                        },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) },
                        onToast = ::showMessage
                    )

                    AppRoute.GLASORA_PRO -> GlasoraProScreen(
                        onBack = { route = AppRoute.HOME },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) },
                        onToast = ::showMessage
                    )

                    AppRoute.WIDGETS -> WidgetLibraryScreen(
                        glassConfig = glassConfig,
                        uiPrefs = uiPrefs,
                        onToggleFavorite = { widgetId ->
                            val next = if (widgetId in uiPrefs.favoriteWidgetIds) {
                                uiPrefs.favoriteWidgetIds - widgetId
                            } else {
                                uiPrefs.favoriteWidgetIds + widgetId
                            }
                            scope.launch { prefs.saveUiPrefs(uiPrefs.copy(favoriteWidgetIds = next)) }
                        },
                        onAddWidget = { entry -> pinWidget(entry.providerClass, entry.id) },
                        onOpenDetail = ::openWidgetDetail,
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) }
                    )

                    AppRoute.WIDGET_DETAIL -> {
                        val detailEntry = selectedWidgetDetail ?: com.liquidglass.widgets.core.data.WidgetRegistry.catalog.first()
                        WidgetDetailScreen(
                            entry = detailEntry,
                            glassConfig = glassConfig,
                            isFavorite = detailEntry.id in uiPrefs.favoriteWidgetIds,
                            onBack = { route = detailBackRoute },
                            onToggleFavorite = {
                                val next = if (detailEntry.id in uiPrefs.favoriteWidgetIds) {
                                    uiPrefs.favoriteWidgetIds - detailEntry.id
                                } else {
                                    uiPrefs.favoriteWidgetIds + detailEntry.id
                                }
                                scope.launch { prefs.saveUiPrefs(uiPrefs.copy(favoriteWidgetIds = next)) }
                            },
                            onPinWidget = { pinWidget(detailEntry.providerClass, detailEntry.id) },
                            onOpenStudio = { navigateTo(AppRoute.STUDIO) },
                            onOpenInstalled = { showInstalledSheet = true },
                            onOpenSettings = { navigateTo(AppRoute.SETTINGS) }
                        )
                    }

                    AppRoute.SMART_STACK -> SmartStackScreen(
                        prefs = prefs,
                        glassConfig = glassConfig,
                        onBack = { route = AppRoute.HOME },
                        onPinStack = {
                            pinWidget(com.liquidglass.widgets.widgets.smart.SmartStackWidget::class.java, "smart_stack")
                        },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) },
                        onToast = ::showMessage
                    )

                    AppRoute.COMPOSER -> ComposerScreen(
                        prefs = prefs,
                        glassConfig = glassConfig,
                        onBack = { route = AppRoute.HOME },
                        onPinWidget = { entry -> pinWidget(entry.providerClass, entry.id) },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) },
                        onToast = ::showMessage
                    )

                    AppRoute.STUDIO -> GlassStudioScreen(
                        glassConfig = studioState.draft,
                        uiPrefs = uiPrefs,
                        savedPresets = savedPresets,
                        activeTab = studioTab,
                        isDirty = studioState.isDirty,
                        onDiscard = {
                            studioVm.discardDraft()
                            showMessage("Draft discarded")
                        },
                        onSelectTab = { studioTab = it },
                        onUpdateGlass = { updated, _ -> studioVm.updateDraft(updated, recordUndo = false) },
                        onRecordUndo = ::recordUndo,
                        onUndo = {
                            if (studioVm.undo()) {
                                showMessage("Change undone")
                            } else {
                                showMessage("No changes to undo")
                            }
                        },
                        hasRedo = studioState.canRedo,
                        onRedo = {
                            if (studioVm.redo()) {
                                showMessage("Change redone")
                            } else {
                                showMessage("Nothing to redo")
                            }
                        },
                        previousSnapshot = studioState.previousSnapshot,
                        onReset = {
                            studioVm.resetDraftToDefaults()
                            showMessage("Draft reset (tap Apply to update widgets)")
                        },
                        onApplyAll = {
                            val toCommit = studioState.draft
                            scope.launch {
                                prefs.saveGlassConfig(toCommit)
                                studioVm.markApplied(toCommit)
                                SyncWorkers.refreshAllWidgets(context)
                                showMessage("Global appearance applied; individual overrides retained")
                            }
                        },
                        onApplyToWidget = {
                            pendingInstanceStyle = studioState.draft
                            navigateTo(AppRoute.MY_WIDGETS)
                        },
                        onOpenSaveModal = { modalState = PresetModalState.Save },
                        onOpenImportModal = { modalState = PresetModalState.Import },
                        onOpenThemeManager = { navigateTo(AppRoute.THEMES) },
                        onApplyPreset = { preset ->
                            recordUndo()
                            val updated = preset.state.applyTo(studioState.draft)
                            scope.launch {
                                prefs.saveGlassConfig(updated)
                                studioVm.markApplied(updated)
                                prefs.saveUiPrefs(uiPrefs.copy(appliedThemeKey = preset.state.theme))
                                SyncWorkers.refreshAllWidgets(context)
                                showMessage("Applied “${preset.name}”")
                            }
                        },
                        onRenamePreset = { modalState = PresetModalState.Rename(it) },
                        onDuplicatePreset = { preset ->
                            val dup = preset.copy(
                                id = "preset_${System.currentTimeMillis()}_${(100..999).random()}",
                                name = "${preset.name} copy".take(60)
                            )
                            scope.launch {
                                prefs.saveSavedPresets(savedPresets + dup)
                                showMessage("Preset duplicated")
                            }
                        },
                        onSharePreset = { modalState = PresetModalState.Share(it) },
                        onDeletePreset = { modalState = PresetModalState.Delete(it) },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) }
                    )

                    AppRoute.WALLPAPERS -> WallpaperGalleryScreen(
                        activeId = glassConfig.proceduralWallpaperId ?: "midnight_glass",
                        uiPrefs = uiPrefs,
                        onSelectForBlur = { id -> applyThemeKey(id, updateMaterialForTheme = false) },
                        onToggleFavorite = { key ->
                            val next = if (key in uiPrefs.favoriteWallpaperKeys) {
                                uiPrefs.favoriteWallpaperKeys - key
                            } else {
                                uiPrefs.favoriteWallpaperKeys + key
                            }
                            scope.launch { prefs.saveUiPrefs(uiPrefs.copy(favoriteWallpaperKeys = next)) }
                        },
                        onOpenThemes = { navigateTo(AppRoute.THEMES) },
                        onOpenWallpaperStudio = { navigateTo(AppRoute.WALLPAPER_STUDIO) },
                        onOpenSettings = { navigateTo(AppRoute.SETTINGS) }
                    )

                    AppRoute.THEMES -> ThemeManagerScreen(
                        uiPrefs = uiPrefs,
                        savedPresets = savedPresets,
                        onBack = { route = AppRoute.HOME },
                        onOpenWallpapers = { navigateTo(AppRoute.WALLPAPERS) },
                        onApplyTheme = { key -> applyThemeKey(key, updateMaterialForTheme = true) },
                        onToggleFavoriteWallpaper = { key ->
                            val next = if (key in uiPrefs.favoriteWallpaperKeys) {
                                uiPrefs.favoriteWallpaperKeys - key
                            } else {
                                uiPrefs.favoriteWallpaperKeys + key
                            }
                            scope.launch { prefs.saveUiPrefs(uiPrefs.copy(favoriteWallpaperKeys = next)) }
                        },
                        onOpenSaveModal = { modalState = PresetModalState.Save },
                        onApplyPreset = { preset ->
                            recordUndo()
                            val updated = preset.state.applyTo(glassConfig)
                            scope.launch {
                                prefs.saveGlassConfig(updated)
                                prefs.saveUiPrefs(uiPrefs.copy(appliedThemeKey = preset.state.theme))
                                SyncWorkers.refreshAllWidgets(context)
                                showMessage("Applied “${preset.name}”")
                            }
                        },
                        onRenamePreset = { modalState = PresetModalState.Rename(it) },
                        onDuplicatePreset = { preset ->
                            val dup = preset.copy(
                                id = "preset_${System.currentTimeMillis()}_${(100..999).random()}",
                                name = "${preset.name} copy".take(60)
                            )
                            scope.launch {
                                prefs.saveSavedPresets(savedPresets + dup)
                                showMessage("Preset duplicated")
                            }
                        },
                        onSharePreset = { modalState = PresetModalState.Share(it) },
                        onDeletePreset = { modalState = PresetModalState.Delete(it) }
                    )

                    AppRoute.SETTINGS -> SettingsScreen(
                        glassConfig = glassConfig,
                        unitsConfig = unitsConfig,
                        uiPrefs = uiPrefs,
                        prefs = prefs,
                        initialOpenGroup = settingsInitialGroup,
                        onBack = { route = settingsBackRoute },
                        onOpenStudio = { navigateTo(AppRoute.STUDIO) },
                        onUpdatePrefs = { updated ->
                            scope.launch {
                                prefs.saveUiPrefs(updated)
                                if (updated.refreshMinutes != uiPrefs.refreshMinutes || updated.batterySaver != uiPrefs.batterySaver) {
                                    SyncWorkers.scheduleAll(context, replace = true)
                                }
                            }
                        },
                        onUpdateUnits = { updated ->
                            scope.launch {
                                prefs.saveUnitsConfig(updated)
                                SyncWorkers.enqueueOneTimeWeatherSync(context)
                                SyncWorkers.enqueueOneTimeCurrencySync(context)
                                SyncWorkers.refreshAllWidgets(context)
                            }
                        },
                        onRecordAppearanceChange = { nextAppearance, nextDynamic ->
                            scope.launch {
                                prefs.saveAppearancePrevious(AppearanceSnapshot(uiPrefs.appearance, uiPrefs.dynamicColor))
                                prefs.saveUiPrefs(uiPrefs.copy(appearance = nextAppearance, dynamicColor = nextDynamic))
                            }
                        },
                        onRestoreAppearance = {
                            val currentSnap = AppearanceSnapshot(uiPrefs.appearance, uiPrefs.dynamicColor)
                            scope.launch {
                                prefs.saveUiPrefs(
                                    uiPrefs.copy(
                                        appearance = appearancePrev.appearance,
                                        dynamicColor = appearancePrev.dynamicColor
                                    )
                                )
                                prefs.saveAppearancePrevious(currentSnap)
                                showMessage("Previous appearance restored")
                            }
                        },
                        onRefreshAll = {
                            SyncWorkers.refreshAllWidgets(context)
                            showMessage("Refreshed all ${com.liquidglass.widgets.core.data.WidgetRegistry.count} widget providers")
                        },
                        onRefreshWeather = {
                            scope.launch {
                                val repo = WeatherRepository(context, prefs)
                                val res = repo.getWeather(forceRefresh = true)
                                repo.getSecondaryWeather(forceRefresh = true)
                                SyncWorkers.refreshAllWidgets(context)
                                showMessage(if (res.lastError == null) "Weather refreshed" else "Offline — showing cached data")
                            }
                        },
                        onOpenImportModal = { modalState = PresetModalState.Import },
                        onToast = ::showMessage
                    )
                    }
                }
                if (route != AppRoute.ONBOARDING) SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = PrismaticSpace.md)
                )
            }
            if (showBottomNav) {
                StudioNavBar(
                    active = activeNavDestination,
                    onSelect = { dest ->
                        when (dest) {
                            MainNavDestination.HOME -> route = AppRoute.HOME
                            MainNavDestination.WIDGETS -> route = AppRoute.WIDGETS
                            MainNavDestination.STUDIO -> route = AppRoute.STUDIO
                            MainNavDestination.THEMES -> route = AppRoute.THEMES
                            MainNavDestination.SETTINGS -> navigateTo(AppRoute.SETTINGS)
                        }
                    }
                )
            }
        }
    }

    PresetModalHost(
        state = modalState,
        onDismiss = { modalState = null },
        onSaveNew = { name ->
            val created = SavedGlassPreset(
                id = "preset_${System.currentTimeMillis()}_${(100..999).random()}",
                name = name,
                state = GlassPresetSnapshot.fromConfig(glassConfig)
            )
            scope.launch {
                prefs.saveSavedPresets(savedPresets + created)
                modalState = null
                showMessage("Preset saved")
            }
        },
        onRename = { target, newName ->
            val updatedList = savedPresets.map { if (it.id == target.id) it.copy(name = newName) else it }
            scope.launch {
                prefs.saveSavedPresets(updatedList)
                modalState = null
                showMessage("Preset saved")
            }
        },
        onImport = { imported ->
            scope.launch {
                prefs.saveSavedPresets(savedPresets + imported)
                modalState = null
                showMessage("Preset imported")
            }
        },
        onShareCopied = {
            modalState = null
            showMessage("Code copied")
        },
        onDelete = { target ->
            val remaining = savedPresets.filterNot { it.id == target.id }
            scope.launch {
                prefs.saveSavedPresets(remaining)
                modalState = null
                showMessage("Preset deleted")
            }
        }
    )

    if (showInstalledSheet) {
        InstalledWidgetsSheet(
            prefs = prefs,
            glassConfig = glassConfig,
            onDismiss = { showInstalledSheet = false },
            onToast = ::showMessage
        )
    }
}
