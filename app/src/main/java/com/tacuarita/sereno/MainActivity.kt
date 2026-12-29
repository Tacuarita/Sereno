package com.tacuarita.sereno

import android.app.Activity
import android.app.KeyguardManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tacuarita.sereno.data.ActiveSheet
import com.tacuarita.sereno.data.DrawerMode
import com.tacuarita.sereno.data.PlacedWidget
import com.tacuarita.sereno.data.ThemeMode
import com.tacuarita.sereno.service.SerenoAccessibilityService
import com.tacuarita.sereno.service.SerenoNotificationListenerService
import com.tacuarita.sereno.ui.LauncherViewModel
import com.tacuarita.sereno.ui.components.AppActionsBottomSheet
import com.tacuarita.sereno.ui.components.AppDrawerSheet
import com.tacuarita.sereno.ui.components.AppIconPickerBottomSheet
import com.tacuarita.sereno.ui.components.HomeAppPickerBottomSheet
import com.tacuarita.sereno.ui.components.HomeScreen
import com.tacuarita.sereno.ui.components.IconPackPickerBottomSheet
import com.tacuarita.sereno.ui.components.RenameAppDialog
import com.tacuarita.sereno.ui.components.SettingsBottomSheet
import com.tacuarita.sereno.ui.components.WidgetPickerBottomSheet
import com.tacuarita.sereno.ui.theme.SerenoTheme
import com.tacuarita.sereno.widget.SerenoAppWidgetHost
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private val swipeHome = SwipeHome(this)
  private val viewModel: LauncherViewModel by viewModels()
  private lateinit var widgetHost: SerenoAppWidgetHost
  private lateinit var appWidgetManager: AppWidgetManager

  private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
  private var pendingWidgetInfo: AppWidgetProviderInfo? = null
  private var isReconfiguringExistingWidget: Boolean = false
  private var pendingCredentialCallback: (() -> Unit)? = null
  private var activeBiometricCancellation: CancellationSignal? = null
  private var appCovered by mutableStateOf(false)
  private var launchedApp = false
  private var resetAfterLaunch by mutableStateOf(false)
  private var returningHome by mutableStateOf(false)

  private val packageReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      when (intent?.action) {
        Intent.ACTION_PACKAGE_ADDED,
        Intent.ACTION_PACKAGE_REMOVED,
        Intent.ACTION_PACKAGE_CHANGED,
        Intent.ACTION_PACKAGE_REPLACED,
        -> viewModel.onPackagesChanged()

        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED,
        Intent.ACTION_DATE_CHANGED,
        -> viewModel.refreshClock()
      }
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    appWidgetManager = AppWidgetManager.getInstance(this)
    widgetHost = SerenoAppWidgetHost(this)

    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_PACKAGE_ADDED)
      addAction(Intent.ACTION_PACKAGE_REMOVED)
      addAction(Intent.ACTION_PACKAGE_CHANGED)
      addAction(Intent.ACTION_PACKAGE_REPLACED)
      addDataScheme("package")
    }
    ContextCompat.registerReceiver(
      this,
      packageReceiver,
      filter,
      ContextCompat.RECEIVER_NOT_EXPORTED,
    )

    val timeFilter = IntentFilter().apply {
      addAction(Intent.ACTION_TIME_CHANGED)
      addAction(Intent.ACTION_TIMEZONE_CHANGED)
      addAction(Intent.ACTION_DATE_CHANGED)
    }
    ContextCompat.registerReceiver(
      this,
      packageReceiver,
      timeFilter,
      ContextCompat.RECEIVER_NOT_EXPORTED,
    )

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val darkTheme = when (uiState.settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
      }

      LaunchedEffect(darkTheme) {
        val style = if (darkTheme) {
          SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
          SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
      }

      val snackbarHostState = remember { SnackbarHostState() }
      val scope = rememberCoroutineScope()

      // Live gesture-driven drawer progress: 0f = closed (Home), 1f = fully open (App Drawer)
      val density = LocalDensity.current
      val drawerProgress = remember { Animatable(0f) }
      var containerHeightPx by remember { mutableFloatStateOf(1f) }
      var cumulativeDragPx by remember { mutableFloatStateOf(0f) }
      var pendingCustomIconComponentKey by remember { mutableStateOf<String?>(null) }

      val returnProgress = remember { Animatable(0f) }
      LaunchedEffect(returningHome) {
        if (returningHome) {
          returnProgress.snapTo(1f)
          appCovered = false
          returnProgress.animateTo(0f, androidx.compose.animation.core.tween(220))
          returningHome = false
        }
      }

      var releaseVelocity by remember { mutableFloatStateOf(0f) }
      val drawerSpring = remember {
        spring<Float>(
          dampingRatio = Spring.DampingRatioNoBouncy,
          stiffness = 600f,
        )
      }

      // Derived booleans prevent reading drawerProgress.value directly in MainActivity composition,
      // eliminating 60-120 full-tree recompositions per drawer swipe.
      val drawerVisible by remember {
        derivedStateOf { !resetAfterLaunch && (uiState.isDrawerOpen || drawerProgress.value > 0.001f) }
      }
      val isBackIntercepted by remember {
        derivedStateOf {
          uiState.isDrawerOpen || drawerProgress.value > 0.01f || uiState.isEditingHome
        }
      }

      // Start hiding during the final part of the slide instead of after the spring stops.
      val drawerNeedsBars by remember {
        derivedStateOf { !resetAfterLaunch && (uiState.isDrawerOpen || drawerProgress.value > 0.18f) }
      }
      val hideStatusBar = uiState.settings.hideStatusBarOnHome && !drawerNeedsBars &&
        uiState.activeSheet == ActiveSheet.None && !uiState.isEditingHome
      LaunchedEffect(hideStatusBar) {
        val bars = WindowInsetsControllerCompat(window, window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hideStatusBar) bars.hide(WindowInsetsCompat.Type.statusBars())
        else bars.show(WindowInsetsCompat.Type.statusBars())
      }

      // The wallpaper is outside Compose. Keep its blur in sync with finger travel.
      LaunchedEffect(uiState.settings.drawerBlurRadiusDp, density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val radius = with(density) { uiState.settings.drawerBlurRadiusDp.dp.toPx() }
          val effects = android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND or
            android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND
          androidx.compose.runtime.snapshotFlow {
            val opening = if (resetAfterLaunch) 0f else drawerProgress.value
            val fraction = (opening * 2f).coerceIn(0f, 1f)
            (fraction * radius).toInt()
          }.collect { pixels ->
            window.attributes = window.attributes.apply {
              blurBehindRadius = pixels
              dimAmount = if (pixels > 0) 0.08f * pixels / radius else 0f
              flags = if (pixels > 0) flags or effects else flags and effects.inv()
            }
          }
        }
      }

      // Sync programmatic drawer state changes (Home button, launching app, Back button)
      LaunchedEffect(uiState.isDrawerOpen, resetAfterLaunch) {
        if (resetAfterLaunch) {
          drawerProgress.snapTo(0f)
          resetAfterLaunch = false
          return@LaunchedEffect
        }
        val target = if (uiState.isDrawerOpen) 1f else 0f
        if (drawerProgress.value != target) {
          val velocity = releaseVelocity
          releaseVelocity = 0f
          drawerProgress.animateTo(target, drawerSpring, initialVelocity = velocity)
        } else {
          releaseVelocity = 0f
        }
      }

      // Match Launcher3's travel on the Pixel while leaving the gesture threshold in physical dp.
      fun dragDistance() = containerHeightPx * 0.70f

      fun dragDrawerBy(deltaY: Float) {
        if (containerHeightPx <= 1f) return
        cumulativeDragPx += deltaY
        val next = (drawerProgress.value - deltaY / dragDistance()).coerceIn(0f, 1f)
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
          drawerProgress.snapTo(next)
        }
      }

      fun settleDrawer(velocityY: Float) {
        val currentlyOpen = uiState.isDrawerOpen
        val draggedPx = cumulativeDragPx
        cumulativeDragPx = 0f

        val thresholdDp = uiState.settings.drawerSwipeThresholdDp
        val thresholdPx = with(density) { thresholdDp.dp.toPx() }
        // Fast short flick velocity scales gently with threshold (density-independent dp/s).
        val flickVelocityPx = with(density) {
          (110f + thresholdDp * 2.2f).dp.toPx()
        }

        val shouldOpen = if (currentlyOpen) {
          // Close on short downward drag OR downward flick
          when {
            velocityY > flickVelocityPx -> false
            draggedPx > thresholdPx -> false
            velocityY < -flickVelocityPx -> true
            else -> drawerProgress.value > 0.85f
          }
        } else {
          // Open on short upward drag OR upward flick
          when {
            velocityY < -flickVelocityPx -> true
            draggedPx < -thresholdPx -> true
            velocityY > flickVelocityPx -> false
            else -> drawerProgress.value > 0.15f
          }
        }

        val normalizedVelocity = if (containerHeightPx > 1f) {
          (-velocityY / dragDistance()).coerceIn(-8f, 8f)
        } else {
          0f
        }
        // A state change is animated by the effect above. Do not start a competing spring.
        if (shouldOpen != currentlyOpen) {
          releaseVelocity = normalizedVelocity
          if (shouldOpen) viewModel.openDrawer(DrawerMode.VISIBLE) else viewModel.closeDrawer()
        } else {
          scope.launch {
            drawerProgress.animateTo(if (shouldOpen) 1f else 0f, drawerSpring, initialVelocity = normalizedVelocity)
          }
        }
      }

      fun cancelDrawerDrag() {
        cumulativeDragPx = 0f
        val target = if (uiState.isDrawerOpen) 1f else 0f
        scope.launch { drawerProgress.animateTo(target, drawerSpring) }
      }

      val defaultLauncherPrompt = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
      ) {
        viewModel.refreshSystemStatuses()
      }

      val deviceCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
      ) { result ->
        val callback = pendingCredentialCallback
        pendingCredentialCallback = null
        if (result.resultCode == Activity.RESULT_OK) {
          callback?.invoke()
        }
      }

      val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
      ) { uri ->
        val key = pendingCustomIconComponentKey
        pendingCustomIconComponentKey = null
        if (uri != null && key != null) {
          viewModel.setAppIconFromPhoto(key, uri) { saved ->
            if (saved) {
              viewModel.dismissSheet()
              scope.launch {
                snackbarHostState.showSnackbar(
                  message = getString(R.string.app_icon_updated_snackbar),
                  duration = SnackbarDuration.Short,
                )
              }
            }
          }
        }
      }

      fun authenticateForHiddenApps(onSuccess: () -> Unit) {
        if (!viewModel.appRepository.isDeviceSecure()) {
          scope.launch {
            snackbarHostState.showSnackbar(
              message = getString(R.string.biometric_unavailable),
              duration = SnackbarDuration.Short,
            )
          }
          onSuccess()
          return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          activeBiometricCancellation?.cancel()
          val cancellation = CancellationSignal()
          activeBiometricCancellation = cancellation
          val builder = BiometricPrompt.Builder(this)
            .setTitle(getString(R.string.biometric_hidden_title))
            .setSubtitle(getString(R.string.biometric_hidden_subtitle))

          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
              BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
          } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
          }

          val prompt = builder.build()
          runCatching {
            prompt.authenticate(
              cancellation,
              ContextCompat.getMainExecutor(this),
              object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                  result: BiometricPrompt.AuthenticationResult?
                ) {
                  activeBiometricCancellation = null
                  onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                  activeBiometricCancellation = null
                }
              },
            )
          }.onFailure {
            activeBiometricCancellation = null
            launchKeyguardCredential(
              onSuccess = onSuccess,
              launch = { intent -> deviceCredentialLauncher.launch(intent) },
            )
          }
        } else {
          launchKeyguardCredential(
            onSuccess = onSuccess,
            launch = { intent -> deviceCredentialLauncher.launch(intent) },
          )
        }
      }

      val configureWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
      ) { result ->
        val widgetId = pendingWidgetId
        val info = pendingWidgetInfo
        val wasReconfiguring = isReconfiguringExistingWidget
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetInfo = null
        isReconfiguringExistingWidget = false

        if (wasReconfiguring) return@rememberLauncherForActivityResult

        if (result.resultCode == Activity.RESULT_OK &&
          widgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
          info != null
        ) {
          viewModel.addPlacedWidget(widgetId, info)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
          runCatching { widgetHost.deleteAppWidgetId(widgetId) }
        }
      }

      val bindWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
      ) { result ->
        val widgetId = pendingWidgetId
        val info = pendingWidgetInfo
        if (result.resultCode == Activity.RESULT_OK &&
          widgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
          info != null
        ) {
          if (info.configure != null) {
            launchWidgetConfigure(widgetId, info, isReconfigure = false) { intent ->
              configureWidgetLauncher.launch(intent)
            }
          } else {
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingWidgetInfo = null
            viewModel.addPlacedWidget(widgetId, info)
          }
        } else {
          if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { widgetHost.deleteAppWidgetId(widgetId) }
          }
          pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
          pendingWidgetInfo = null
        }
      }

      fun startAddWidgetFlow(info: AppWidgetProviderInfo) {
        viewModel.dismissSheet()
        val allocatedId = widgetHost.allocateAppWidgetId()
        pendingWidgetId = allocatedId
        pendingWidgetInfo = info
        isReconfiguringExistingWidget = false

        val bound = runCatching {
          appWidgetManager.bindAppWidgetIdIfAllowed(allocatedId, info.provider)
        }.getOrDefault(false)

        if (bound) {
          if (info.configure != null) {
            launchWidgetConfigure(allocatedId, info, isReconfigure = false) { intent ->
              configureWidgetLauncher.launch(intent)
            }
          } else {
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingWidgetInfo = null
            viewModel.addPlacedWidget(allocatedId, info)
          }
        } else {
          val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, allocatedId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
          }
          runCatching {
            bindWidgetLauncher.launch(bindIntent)
          }.onFailure {
            runCatching { widgetHost.deleteAppWidgetId(allocatedId) }
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingWidgetInfo = null
            scope.launch {
              snackbarHostState.showSnackbar(getString(R.string.widget_bind_failed))
            }
          }
        }
      }

      fun startReconfigureWidget(widget: PlacedWidget) {
        val info = appWidgetManager.getAppWidgetInfo(widget.appWidgetId) ?: return
        if (info.configure == null) return
        pendingWidgetId = widget.appWidgetId
        pendingWidgetInfo = info
        isReconfiguringExistingWidget = true
        launchWidgetConfigure(widget.appWidgetId, info, isReconfigure = true) { intent ->
          configureWidgetLauncher.launch(intent)
        }
      }

      PredictiveBackHandler(enabled = isBackIntercepted && uiState.activeSheet == ActiveSheet.None) { events ->
        val previewClose = uiState.isDrawerOpen && uiState.drawerMode == DrawerMode.VISIBLE
        try {
          events.collect { event ->
            if (previewClose) drawerProgress.snapTo(1f - 0.35f * event.progress)
          }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
          if (previewClose && uiState.isDrawerOpen) cancelDrawerDrag()
          throw cancelled
        }
        when {
          uiState.isDrawerOpen && uiState.drawerMode == DrawerMode.HIDDEN -> {
            viewModel.setDrawerMode(DrawerMode.VISIBLE)
          }
          drawerVisible -> {
            if (uiState.isDrawerOpen) viewModel.closeDrawer() else cancelDrawerDrag()
          }
          uiState.isEditingHome -> viewModel.exitHomeEditMode()
        }
      }

      SerenoTheme(darkTheme = darkTheme) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
              if (size.height > 0) containerHeightPx = size.height.toFloat()
            },
        ) {
          HomeScreen(
            uiState = uiState,
            widgetHost = widgetHost,
            iconPackManager = viewModel.iconPackManager,
            onOpenClock = { viewModel.appRepository.openClockApp() },
            movingShortcut = swipeHome.movingShortcut,
            onShortcutBounds = { shortcut, bounds ->
              if (!drawerVisible) swipeHome.place(shortcut.id, bounds)
            },
            onLaunchShortcut = { shortcut, bounds ->
              val launched = viewModel.appRepository.launchComponent(shortcut.componentName, this@MainActivity, bounds)
              if (launched) {
                swipeHome.launched(shortcut.componentName, shortcut.id)
                launchedApp = true
                viewModel.recordAppLaunch(shortcut.componentKey)
              } else {
                val label = uiState.allApps
                  .firstOrNull { it.componentKey == shortcut.componentKey }
                  ?.label
                  ?: shortcut.packageName
                scope.launch {
                  snackbarHostState.showSnackbar(getString(R.string.app_launch_error, label))
                }
              }
            },
            onDoubleTapEmptySpace = {
              if (!uiState.settings.doubleTapToLock) return@HomeScreen
              val locked = SerenoAccessibilityService.lockScreen()
              if (!locked) {
                scope.launch {
                  snackbarHostState.showSnackbar(
                    message = getString(R.string.lock_accessibility_needed),
                    duration = SnackbarDuration.Short,
                  )
                }
                runCatching {
                  startActivity(SerenoAccessibilityService.openAccessibilitySettingsIntent())
                }
              }
            },
            onSwipeDownNotifications = {
              if (uiState.settings.swipeDownNotifications) {
                viewModel.appRepository.expandNotificationShade()
              }
            },
            onAddAppClick = { col, row ->
              viewModel.setPreferredDropCell(col, row)
              viewModel.openSheet(ActiveSheet.HomeAppPicker)
            },
            onAddWidgetClick = { col, row ->
              viewModel.setPreferredDropCell(col, row)
              viewModel.openSheet(ActiveSheet.WidgetPicker)
            },
            onOpenWallpaperChooser = {
              viewModel.appRepository.openWallpaperChooser(getString(R.string.wallpaper_chooser_title))
            },
            onOpenSettings = { viewModel.openSheet(ActiveSheet.Settings) },
            onEnterWidgetEdit = { id -> viewModel.enterWidgetEditMode(id) },
            onEnterShortcutEdit = { id -> viewModel.enterShortcutEditMode(id) },
            onExitEdit = { viewModel.exitHomeEditMode() },
            onCanPlaceWidget = { id, col, row, sx, sy ->
              viewModel.canPlaceWidgetAt(id, col, row, sx, sy)
            },
            onCommitWidgetPlacement = { id, col, row, sx, sy ->
              viewModel.updateWidgetPlacement(id, col, row, sx, sy)
            },
            onCanPlaceShortcut = { id, col, row ->
              viewModel.canPlaceShortcutAt(id, col, row)
            },
            onCommitShortcutPlacement = { id, col, row ->
              viewModel.moveShortcut(id, col, row)
            },
            onConfigureWidget = { widget -> startReconfigureWidget(widget) },
            onRemoveWidget = { id ->
              runCatching { widgetHost.deleteAppWidgetId(id) }
              viewModel.removePlacedWidget(id)
              scope.launch {
                snackbarHostState.showSnackbar(
                  message = getString(R.string.widget_removed_snackbar),
                  duration = SnackbarDuration.Short,
                )
              }
            },
            onRemoveShortcut = { id ->
              viewModel.removeShortcut(id)
              scope.launch {
                snackbarHostState.showSnackbar(
                  message = getString(R.string.shortcut_removed_snackbar),
                  duration = SnackbarDuration.Short,
                )
              }
            },
            onDrawerDragDelta = { dragDrawerBy(it) },
            onDrawerDragEnd = { settleDrawer(it) },
            onDrawerDragCancel = { cancelDrawerDrag() },
            modifier = Modifier.graphicsLayer {
              val p = if (appCovered) 1f else maxOf(drawerProgress.value, returnProgress.value)
              alpha = 1f - (0.65f * p)
              val scale = 1f - (0.03f * drawerProgress.value)
              scaleX = scale
              scaleY = scale
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val blurPx = uiState.settings.drawerBlurRadiusDp * this.density * drawerProgress.value
                renderEffect = if (blurPx > 0.5f) {
                  RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
                } else {
                  null
                }
              }
            },
          )

          // Prepare once, after the first Home frame. Reopening only moves the existing layer.
          var drawerReady by remember { mutableStateOf(false) }
          LaunchedEffect(Unit) {
            androidx.compose.runtime.withFrameNanos { }
            drawerReady = true
          }
          if (drawerReady || drawerVisible) {
            AppDrawerSheet(
              visible = drawerVisible,
              uiState = uiState,
              iconPackManager = viewModel.iconPackManager,
              getDrawerProgress = { drawerProgress.value },
              onDragDelta = { dragDrawerBy(it) },
              onDragEnd = { settleDrawer(it) },
              onDragCancel = { cancelDrawerDrag() },
              onSearchQueryChange = { viewModel.updateSearchQuery(it) },
              onToggleDrawerMode = {
                if (uiState.drawerMode == DrawerMode.HIDDEN) {
                  viewModel.setDrawerMode(DrawerMode.VISIBLE)
                } else if (uiState.settings.lockHiddenApps && viewModel.appRepository.isDeviceSecure()) {
                  authenticateForHiddenApps {
                    viewModel.setDrawerMode(DrawerMode.HIDDEN)
                  }
                } else {
                  viewModel.setDrawerMode(DrawerMode.HIDDEN)
                }
              },
              onLaunchApp = { app, bounds ->
                val launched = viewModel.appRepository.launchComponent(app.componentName, this@MainActivity, bounds)
                if (launched && !app.isSelf) {
                  swipeHome.launched(app.componentName, null)
                  launchedApp = true
                  viewModel.recordAppLaunch(app.componentKey)
                } else if (!launched) {
                  scope.launch {
                    snackbarHostState.showSnackbar(
                      getString(R.string.app_launch_error, app.label)
                    )
                  }
                }
              },
              onAppLongPress = { app ->
                viewModel.openSheet(ActiveSheet.AppActions(app))
              },
              onOpenSettings = { viewModel.openSheet(ActiveSheet.Settings) },
              modifier = Modifier.graphicsLayer {
                val progress = if (resetAfterLaunch) 0f else drawerProgress.value
                translationY = (1f - progress) * size.height
                alpha = if (progress <= 0.001f) 0f else 1f
              },
            )
          }

          when (val sheet = uiState.activeSheet) {
            is ActiveSheet.None -> Unit

            is ActiveSheet.HomeAppPicker -> {
              HomeAppPickerBottomSheet(
                apps = uiState.allApps,
                iconPackManager = viewModel.iconPackManager,
                iconCacheVersion = uiState.iconCacheVersion,
                onPickApp = { app ->
                  viewModel.dismissSheet()
                  val added = viewModel.pinShortcutToHome(app)
                  val msg = if (added) {
                    getString(R.string.shortcut_added_snackbar, app.label)
                  } else {
                    getString(R.string.shortcut_grid_full)
                  }
                  scope.launch {
                    snackbarHostState.showSnackbar(
                      message = msg,
                      duration = SnackbarDuration.Short,
                    )
                  }
                },
                onDismiss = { viewModel.dismissSheet() },
              )
            }

            is ActiveSheet.AppActions -> {
              val app = sheet.app
              AppActionsBottomSheet(
                app = app,
                iconPackManager = viewModel.iconPackManager,
                iconCacheVersion = uiState.iconCacheVersion,
                onDismiss = { viewModel.dismissSheet() },
                onAddToHome = {
                  viewModel.dismissSheet()
                  val added = viewModel.pinShortcutToHome(app)
                  if (added) {
                    viewModel.closeDrawer()
                    scope.launch {
                      snackbarHostState.showSnackbar(
                        message = getString(R.string.shortcut_added_snackbar, app.label),
                        duration = SnackbarDuration.Short,
                      )
                    }
                  } else {
                    scope.launch {
                      snackbarHostState.showSnackbar(
                        message = getString(R.string.shortcut_grid_full),
                        duration = SnackbarDuration.Short,
                      )
                    }
                  }
                },
                onRename = { viewModel.openSheet(ActiveSheet.RenameApp(app)) },
                onChangeIcon = { viewModel.openSheet(ActiveSheet.AppIconPicker(app)) },
                onToggleHidden = {
                  viewModel.dismissSheet()
                  val targetHidden = !app.isHidden
                  viewModel.setAppHidden(app.packageName, targetHidden)
                  val msgRes = if (targetHidden) R.string.app_hidden_snackbar else R.string.app_unhidden_snackbar
                  scope.launch {
                    val result = snackbarHostState.showSnackbar(
                      message = getString(msgRes, app.label),
                      actionLabel = getString(R.string.action_undo),
                      duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                      viewModel.setAppHidden(app.packageName, !targetHidden)
                    }
                  }
                },
                onOpenAppInfo = {
                  viewModel.dismissSheet()
                  viewModel.appRepository.openAppInfo(app.packageName)
                },
                onUninstall = {
                  viewModel.dismissSheet()
                  viewModel.appRepository.requestUninstall(app.packageName)
                },
              )
            }

            is ActiveSheet.RenameApp -> {
              val app = sheet.app
              RenameAppDialog(
                app = app,
                onSave = { newName ->
                  viewModel.renameApp(app.componentKey, newName)
                  viewModel.dismissSheet()
                  val msg = if (newName.isBlank()) {
                    getString(R.string.app_name_reset_snackbar)
                  } else {
                    getString(R.string.app_renamed_snackbar, newName)
                  }
                  scope.launch {
                    snackbarHostState.showSnackbar(
                      message = msg,
                      duration = SnackbarDuration.Short,
                    )
                  }
                },
                onReset = {
                  viewModel.renameApp(app.componentKey, null)
                  viewModel.dismissSheet()
                  scope.launch {
                    snackbarHostState.showSnackbar(
                      message = getString(R.string.app_name_reset_snackbar),
                      duration = SnackbarDuration.Short,
                    )
                  }
                },
                onDismiss = { viewModel.dismissSheet() },
              )
            }

            is ActiveSheet.AppIconPicker -> {
              val app = sheet.app
              AppIconPickerBottomSheet(
                app = app,
                iconPacks = uiState.iconPacks,
                iconPackManager = viewModel.iconPackManager,
                onPickPhoto = {
                  pendingCustomIconComponentKey = app.componentKey
                  runCatching {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  }.onFailure {
                    pendingCustomIconComponentKey = null
                  }
                },
                onPickPackDrawable = { packPkg, drawableName ->
                  viewModel.setAppIconFromPack(app.componentKey, packPkg, drawableName)
                  viewModel.dismissSheet()
                  scope.launch {
                    snackbarHostState.showSnackbar(
                      message = getString(R.string.app_icon_updated_snackbar),
                      duration = SnackbarDuration.Short,
                    )
                  }
                },
                onResetIcon = {
                  viewModel.resetAppIcon(app.componentKey)
                  viewModel.dismissSheet()
                  scope.launch {
                    snackbarHostState.showSnackbar(
                      message = getString(R.string.app_icon_reset_snackbar),
                      duration = SnackbarDuration.Short,
                    )
                  }
                },
                onDismiss = { viewModel.dismissSheet() },
              )
            }

            is ActiveSheet.WidgetPicker -> {
              WidgetPickerBottomSheet(
                widgetGroups = uiState.widgetGroups,
                searchQuery = uiState.widgetSearchQuery,
                isLoading = uiState.isLoadingWidgets,
                onSearchQueryChange = { viewModel.updateWidgetSearchQuery(it) },
                onPickWidget = { option -> startAddWidgetFlow(option.info) },
                onDismiss = { viewModel.dismissSheet() },
              )
            }

            is ActiveSheet.IconPackPicker -> {
              IconPackPickerBottomSheet(
                iconPacks = uiState.iconPacks,
                selectedPackage = uiState.settings.selectedIconPackPackage,
                onSelectPack = { pkg ->
                  viewModel.selectIconPack(pkg)
                  viewModel.dismissSheet()
                  val packLabel = uiState.iconPacks.firstOrNull { it.packageName == pkg }?.label
                    ?: getString(R.string.icon_pack_system_default)
                  scope.launch {
                    snackbarHostState.showSnackbar(
                      getString(R.string.icon_pack_applied, packLabel),
                      duration = SnackbarDuration.Short,
                    )
                  }
                },
                onDismiss = { viewModel.dismissSheet() },
              )
            }

            is ActiveSheet.Settings -> {
              SettingsBottomSheet(
                settings = uiState.settings,
                isDefaultLauncher = uiState.isDefaultLauncher,
                isAccessibilityLockEnabled = uiState.isAccessibilityLockEnabled,
                isNotificationAccessEnabled = uiState.isNotificationAccessEnabled,
                onThemeModeChange = { viewModel.setThemeMode(it) },
                onOpenIconPacks = { viewModel.openSheet(ActiveSheet.IconPackPicker) },
                onOpenWallpaperChooser = {
                  viewModel.appRepository.openWallpaperChooser(
                    getString(R.string.wallpaper_chooser_title)
                  )
                },
                onWallpaperScrimChange = { viewModel.setWallpaperScrimAlpha(it) },
                onShowClockChange = { viewModel.setShowClock(it) },
                onUse24HourChange = { viewModel.setUse24HourClock(it) },
                onHideStatusBarChange = { viewModel.setHideStatusBarOnHome(it) },
                onHomeGridColumnsChange = { viewModel.setHomeGridColumns(it) },
                onHomeGridRowsChange = { viewModel.setHomeGridRows(it) },
                onSwipeThresholdChange = { viewModel.setDrawerSwipeThresholdDp(it) },
                onSwipeDownNotificationsChange = { viewModel.setSwipeDownNotifications(it) },
                onDoubleTapLockChange = { enabled ->
                  viewModel.setDoubleTapToLock(enabled)
                  if (enabled && !SerenoAccessibilityService.isEnabled(this@MainActivity)) {
                    scope.launch {
                      snackbarHostState.showSnackbar(
                        message = getString(R.string.lock_accessibility_needed),
                        duration = SnackbarDuration.Short,
                      )
                    }
                    runCatching {
                      startActivity(SerenoAccessibilityService.openAccessibilitySettingsIntent())
                    }
                  }
                },
                onDrawerStyleChange = { viewModel.setDrawerStyle(it) },
                onDrawerGridColumnsChange = { viewModel.setDrawerGridColumns(it) },
                onDrawerBlurChange = { viewModel.setDrawerBlurRadiusDp(it) },
                onDrawerOpacityChange = { viewModel.setDrawerBackgroundAlpha(it) },
                onShowAppLabelsChange = { viewModel.setShowAppLabels(it) },
                onShowRecentAppsChange = { viewModel.setShowRecentApps(it) },
                onAutoOpenKeyboardChange = { viewModel.setAutoOpenKeyboard(it) },
                onShowBadgesChange = { enabled ->
                  viewModel.setShowNotificationBadges(enabled)
                  if (enabled && !SerenoNotificationListenerService.isEnabled(this@MainActivity)) {
                    scope.launch {
                      snackbarHostState.showSnackbar(
                        message = getString(R.string.notification_access_needed),
                        duration = SnackbarDuration.Short,
                      )
                    }
                    runCatching {
                      startActivity(SerenoNotificationListenerService.openSettingsIntent())
                    }
                  }
                },
                onShowBadgeCountChange = { viewModel.setShowBadgeCount(it) },
                onShowBadgesOnHomeChange = { viewModel.setShowBadgesOnHome(it) },
                onShowBadgesInDrawerChange = { viewModel.setShowBadgesInDrawer(it) },
                onLockHiddenAppsChange = { enabled ->
                  if (enabled && !viewModel.appRepository.isDeviceSecure()) {
                    scope.launch {
                      snackbarHostState.showSnackbar(
                        message = getString(R.string.biometric_unavailable),
                        duration = SnackbarDuration.Short,
                      )
                    }
                  } else {
                    viewModel.setLockHiddenApps(enabled)
                  }
                },
                onSetDefaultLauncher = {
                  runCatching {
                    defaultLauncherPrompt.launch(viewModel.appRepository.createDefaultLauncherIntent())
                  }
                },
                onDismiss = { viewModel.dismissSheet() },
              )
            }
          }

          SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .navigationBarsPadding(),
          ) { data ->
            Snackbar(
              snackbarData = data,
              containerColor = MaterialTheme.colorScheme.inverseSurface,
              contentColor = MaterialTheme.colorScheme.inverseOnSurface,
              actionColor = MaterialTheme.colorScheme.inversePrimary,
            )
          }
        }
      }
    }
  }

  private fun launchKeyguardCredential(
    onSuccess: () -> Unit,
    launch: (Intent) -> Unit,
  ) {
    val km = getSystemService(KeyguardManager::class.java)
    @Suppress("DEPRECATION")
    val intent = km?.createConfirmDeviceCredentialIntent(
      getString(R.string.biometric_hidden_title),
      getString(R.string.biometric_hidden_subtitle),
    )
    if (intent != null) {
      pendingCredentialCallback = onSuccess
      runCatching {
        launch(intent)
      }.onFailure {
        pendingCredentialCallback = null
      }
    }
  }

  private fun launchWidgetConfigure(
    appWidgetId: Int,
    info: AppWidgetProviderInfo,
    isReconfigure: Boolean,
    launcher: (Intent) -> Unit,
  ) {
    val configIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
      component = info.configure
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    }
    runCatching {
      launcher(configIntent)
    }.onFailure {
      if (!isReconfigure) {
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetInfo = null
        viewModel.addPlacedWidget(appWidgetId, info)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    if (intent.hasCategory(Intent.CATEGORY_HOME)) {
      swipeHome.receive(intent, viewModel.uiState.value, viewModel.iconPackManager)
      viewModel.dismissSheet()
      viewModel.exitHomeEditMode()
      viewModel.closeDrawer()
    }
  }

  override fun onStart() {
    super.onStart()
    if (launchedApp) {
      returningHome = true
      launchedApp = false
    }
    runCatching { widgetHost.startListening() }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshClock()
    viewModel.refreshSystemStatuses()
  }

  override fun onStop() {
    swipeHome.clear()
    // Let Android cover the stationary drawer before removing it.
    if (launchedApp) {
      appCovered = true
      resetAfterLaunch = true
      viewModel.closeDrawer()
    }
    activeBiometricCancellation?.cancel()
    activeBiometricCancellation = null
    runCatching { widgetHost.stopListening() }
    super.onStop()
  }

  override fun onDestroy() {
    swipeHome.clear()
    activeBiometricCancellation?.cancel()
    activeBiometricCancellation = null
    runCatching { unregisterReceiver(packageReceiver) }
    super.onDestroy()
  }
}
