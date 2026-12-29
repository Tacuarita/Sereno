package com.tacuarita.sereno.ui.components

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.widget.FrameLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.tacuarita.sereno.R
import com.tacuarita.sereno.data.AppItem
import com.tacuarita.sereno.data.IconPackManager
import com.tacuarita.sereno.data.LauncherGrid
import com.tacuarita.sereno.data.LauncherUiState
import com.tacuarita.sereno.data.PlacedShortcut
import com.tacuarita.sereno.data.PlacedWidget
import com.tacuarita.sereno.widget.SerenoAppWidgetHost
import com.tacuarita.sereno.widget.SerenoWidgetHostView
import kotlin.math.roundToInt

private enum class ResizeEdge {
  LEFT,
  RIGHT,
  TOP,
  BOTTOM,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
  uiState: LauncherUiState,
  widgetHost: SerenoAppWidgetHost,
  iconPackManager: IconPackManager,
  onOpenClock: () -> Unit,
  movingShortcut: String?,
  onShortcutBounds: (PlacedShortcut, android.graphics.Rect?) -> Unit,
  onLaunchShortcut: (PlacedShortcut, android.graphics.Rect?) -> Unit,
  onDoubleTapEmptySpace: () -> Unit,
  onSwipeDownNotifications: () -> Unit,
  onAddAppClick: (targetCol: Int, targetRow: Int) -> Unit,
  onAddWidgetClick: (targetCol: Int, targetRow: Int) -> Unit,
  onOpenWallpaperChooser: () -> Unit,
  onOpenSettings: () -> Unit,
  onEnterWidgetEdit: (Int) -> Unit,
  onEnterShortcutEdit: (String) -> Unit,
  onExitEdit: () -> Unit,
  onCanPlaceWidget: (widgetId: Int, col: Int, row: Int, spanX: Int, spanY: Int) -> Boolean,
  onCommitWidgetPlacement: (widgetId: Int, col: Int, row: Int, spanX: Int, spanY: Int) -> Boolean,
  onCanPlaceShortcut: (shortcutId: String, col: Int, row: Int) -> Boolean,
  onCommitShortcutPlacement: (shortcutId: String, col: Int, row: Int) -> Boolean,
  onConfigureWidget: (PlacedWidget) -> Unit,
  onRemoveWidget: (Int) -> Unit,
  onRemoveShortcut: (String) -> Unit,
  onDrawerDragDelta: (Float) -> Unit,
  onDrawerDragEnd: (velocityY: Float) -> Unit,
  onDrawerDragCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current

  var showHomeMenu by remember { mutableStateOf(false) }
  var gridOrigin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
  var menuAnchorOffset by remember { mutableStateOf(DpOffset.Zero) }
  var menuTargetCol by remember { mutableIntStateOf(0) }
  var menuTargetRow by remember { mutableIntStateOf(0) }

  // Live drag/resize preview state in grid coordinates (shared for widgets and shortcuts)
  var previewKey by remember { mutableStateOf<String?>(null) }
  var previewCol by remember { mutableIntStateOf(0) }
  var previewRow by remember { mutableIntStateOf(0) }
  var previewSpanX by remember { mutableIntStateOf(1) }
  var previewSpanY by remember { mutableIntStateOf(1) }
  var previewValid by remember { mutableStateOf(true) }

  val appsByKey = remember(uiState.allApps) {
    uiState.allApps.associateBy { it.componentKey }
  }
  val gridCols = uiState.settings.homeGridColumns
  val gridRows = uiState.settings.homeGridRows

  val homeBackdropColor = MaterialTheme.colorScheme.background.copy(
    alpha = uiState.settings.wallpaperScrimAlpha
  )
  val wallpaperTextShadow = remember {
    Shadow(
      color = Color.Black.copy(alpha = 0.85f),
      offset = Offset(0f, 2f),
      blurRadius = 8f,
    )
  }

  val swipeDownThresholdPx = with(density) { 42.dp.toPx() }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(homeBackdropColor)
      .pointerInput(uiState.isEditingHome, uiState.settings.swipeDownNotifications) {
        val velocityTracker = VelocityTracker()
        var startedOpening = false
        var startedPullingDown = false
        var downAccumPx = 0f
        var triggeredNotifications = false
        detectVerticalDragGestures(
          onDragStart = {
            velocityTracker.resetTracking()
            startedOpening = false
            startedPullingDown = false
            downAccumPx = 0f
            triggeredNotifications = false
          },
          onVerticalDrag = { change, dragAmount ->
            if (uiState.isEditingHome) return@detectVerticalDragGestures
            if (!startedOpening && !startedPullingDown) {
              if (dragAmount < 0f) {
                startedOpening = true
                velocityTracker.addPosition(
                  (change.uptimeMillis - 16L).coerceAtLeast(0L),
                  change.previousPosition,
                )
              } else if (dragAmount > 0f && uiState.settings.swipeDownNotifications) {
                startedPullingDown = true
              }
            }
            if (startedOpening) {
              velocityTracker.addPosition(change.uptimeMillis, change.position)
              change.consume()
              onDrawerDragDelta(dragAmount)
            } else if (startedPullingDown) {
              downAccumPx += dragAmount
              change.consume()
              if (!triggeredNotifications && downAccumPx >= swipeDownThresholdPx) {
                triggeredNotifications = true
                onSwipeDownNotifications()
              }
            }
          },
          onDragEnd = {
            if (startedOpening) {
              val vy = velocityTracker.calculateVelocity().y
              onDrawerDragEnd(vy)
            }
            startedOpening = false
            startedPullingDown = false
          },
          onDragCancel = {
            if (startedOpening) {
              onDrawerDragCancel()
            }
            startedOpening = false
            startedPullingDown = false
          },
        )
      }
      .pointerInput(uiState.isEditingHome, uiState.settings.doubleTapToLock) {
        detectTapGestures(
          onTap = {
            if (uiState.isEditingHome) onExitEdit()
          },
          onDoubleTap = {
            if (!uiState.isEditingHome && uiState.settings.doubleTapToLock) {
              onDoubleTapEmptySpace()
            }
          },
          onLongPress = { offset ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            menuAnchorOffset = with(density) {
              DpOffset(offset.x.toDp(), offset.y.toDp())
            }
            menuTargetCol = 0
            menuTargetRow = 0
            showHomeMenu = true
          },
        )
      },
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 560.dp),
      ) {
        Spacer(modifier = Modifier.height(22.dp))

        // Minimalist Clock Header
        if (uiState.settings.showClock) {
          val clockDesc = stringResource(R.string.cd_open_clock)
          Text(
            text = uiState.formattedTime,
            style = MaterialTheme.typography.displayLarge.copy(
              shadow = wallpaperTextShadow,
            ),
            color = Color.White,
            modifier = Modifier
              .clip(MaterialTheme.shapes.large)
              .clickable(onClick = onOpenClock)
              .padding(horizontal = 4.dp, vertical = 2.dp)
              .semantics { contentDescription = clockDesc }
              .testTag("home_clock_text"),
          )
          Spacer(modifier = Modifier.height(18.dp))
        } else {
          Spacer(modifier = Modifier.height(8.dp))
        }

        // True Free 2D Grid Canvas hosting BOTH widgets and pinned shortcuts
        BoxWithConstraints(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .onGloballyPositioned { gridOrigin = it.positionInRoot() }
            .pointerInput(uiState.isEditingHome, uiState.settings.doubleTapToLock, gridCols, gridRows) {
              detectTapGestures(
                onTap = {
                  if (uiState.isEditingHome) onExitEdit()
                },
                onDoubleTap = {
                  if (!uiState.isEditingHome && uiState.settings.doubleTapToLock) {
                    onDoubleTapEmptySpace()
                  }
                },
                onLongPress = { offset ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  val col = ((offset.x / size.width.coerceAtLeast(1)) * gridCols)
                    .toInt()
                    .coerceIn(0, gridCols - 1)
                  val row = ((offset.y / size.height.coerceAtLeast(1)) * gridRows)
                    .toInt()
                    .coerceIn(0, gridRows - 1)
                  menuTargetCol = col
                  menuTargetRow = row
                  menuAnchorOffset = with(density) {
                    DpOffset(
                      (offset.x + gridOrigin.x).toDp() - 26.dp,
                      (offset.y + gridOrigin.y).toDp() - 24.dp,
                    )
                  }
                  showHomeMenu = true
                },
              )
            }
            .testTag("home_free_grid"),
        ) {
          val gapDp = LauncherGrid.GAP_DP.dp
          val gapPx = with(density) { gapDp.toPx() }
          val totalWidthPx = with(density) { maxWidth.toPx() }
          val totalHeightPx = with(density) { maxHeight.toPx() }

          val cellWidthPx = ((totalWidthPx - gapPx * (gridCols - 1)) / gridCols)
            .coerceAtLeast(1f)
          val cellHeightPx = ((totalHeightPx - gapPx * (gridRows - 1)) / gridRows)
            .coerceAtLeast(1f)

          val stepXPx = cellWidthPx + gapPx
          val stepYPx = cellHeightPx + gapPx

          // Subtle grid slot overlay visible only while editing a widget or shortcut
          val gridOutlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
          androidx.compose.animation.AnimatedVisibility(
            visible = uiState.isEditingHome,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val corner = CornerRadius(18.dp.toPx(), 18.dp.toPx())
              val stroke = Stroke(
                width = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
              )
              for (r in 0 until gridRows) {
                for (c in 0 until gridCols) {
                  drawRoundRect(
                    color = gridOutlineColor,
                    topLeft = Offset(c * stepXPx, r * stepYPx),
                    size = Size(cellWidthPx, cellHeightPx),
                    cornerRadius = corner,
                    style = stroke,
                  )
                }
              }
            }
          }

          // Live snapping target slot highlight while dragging or resizing
          if (previewKey != null) {
            val targetColor = if (previewValid) {
              MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            } else {
              MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
            }
            val targetBorder = if (previewValid) {
              MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
              MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
            }
            val targetW = with(density) { (previewSpanX * cellWidthPx + (previewSpanX - 1) * gapPx).toDp() }
            val targetH = with(density) { (previewSpanY * cellHeightPx + (previewSpanY - 1) * gapPx).toDp() }
            Surface(
              shape = RoundedCornerShape(22.dp),
              color = targetColor,
              border = BorderStroke(1.5.dp, targetBorder),
              modifier = Modifier
                .offset {
                  IntOffset(
                    x = (previewCol * stepXPx).roundToInt(),
                    y = (previewRow * stepYPx).roundToInt(),
                  )
                }
                .width(targetW)
                .height(targetH)
                .zIndex(1f),
            ) {}
          }

          // Placed widgets rendered at their exact free-grid coordinates
          uiState.placedWidgets.forEach { widget ->
            key("w_${widget.appWidgetId}") {
              val itemKey = "w_${widget.appWidgetId}"
              val isEditing = uiState.editingWidgetId == widget.appWidgetId
              val isPreviewingThis = previewKey == itemKey

              FreeGridWidgetItem(
                widget = widget,
                gridCols = gridCols,
                gridRows = gridRows,
                cellWidthPx = cellWidthPx,
                cellHeightPx = cellHeightPx,
                gapPx = gapPx,
                stepXPx = stepXPx,
                stepYPx = stepYPx,
                widgetHost = widgetHost,
                isEditing = isEditing,
                isPreviewing = isPreviewingThis,
                onLongPress = { onEnterWidgetEdit(widget.appWidgetId) },
                onDoneEditing = onExitEdit,
                onConfigure = { onConfigureWidget(widget) },
                onRemove = { onRemoveWidget(widget.appWidgetId) },
                onPreviewChanged = { col, row, sx, sy ->
                  val changed = previewKey != itemKey ||
                    previewCol != col || previewRow != row ||
                    previewSpanX != sx || previewSpanY != sy
                  if (changed) {
                    val valid = onCanPlaceWidget(widget.appWidgetId, col, row, sx, sy)
                    if (previewKey == itemKey) {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    previewKey = itemKey
                    previewCol = col
                    previewRow = row
                    previewSpanX = sx
                    previewSpanY = sy
                    previewValid = valid
                  }
                },
                onCommitPreview = { col, row, sx, sy ->
                  previewKey = null
                  onCommitWidgetPlacement(widget.appWidgetId, col, row, sx, sy)
                },
                onCancelPreview = { previewKey = null },
              )
            }
          }

          // Pinned app shortcuts rendered cleanly on the same customizable free grid
          uiState.placedShortcuts.forEach { shortcut ->
            key("s_${shortcut.id}") {
              val itemKey = "s_${shortcut.id}"
              val appItem = appsByKey[shortcut.componentKey]
              val isEditing = uiState.editingShortcutId == shortcut.id
              val isPreviewingThis = previewKey == itemKey

              val badgeCount = if (
                uiState.settings.showNotificationBadges && uiState.settings.showBadgesOnHome
              ) {
                uiState.unreadCounts[shortcut.packageName] ?: 0
              } else {
                0
              }

              FreeGridShortcutItem(
                shortcut = shortcut,
                appItem = appItem,
                iconPackManager = iconPackManager,
                iconCacheVersion = uiState.iconCacheVersion,
                showLabel = uiState.settings.showAppLabels,
                badgeCount = badgeCount,
                showBadgeCount = uiState.settings.showBadgeCount,
                gridCols = gridCols,
                gridRows = gridRows,
                cellWidthPx = cellWidthPx,
                cellHeightPx = cellHeightPx,
                stepXPx = stepXPx,
                stepYPx = stepYPx,
                isEditing = isEditing,
                isPreviewing = isPreviewingThis,
                moving = movingShortcut == shortcut.id,
                onBounds = { onShortcutBounds(shortcut, it) },
                onLaunch = { onLaunchShortcut(shortcut, it) },
                onEnterEdit = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  onEnterShortcutEdit(shortcut.id)
                },
                onDoneEditing = onExitEdit,
                onRemove = { onRemoveShortcut(shortcut.id) },
                onPreviewChanged = { col, row ->
                  val changed = previewKey != itemKey || previewCol != col || previewRow != row
                  if (changed) {
                    val valid = onCanPlaceShortcut(shortcut.id, col, row)
                    if (previewKey == itemKey) {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    previewKey = itemKey
                    previewCol = col
                    previewRow = row
                    previewSpanX = 1
                    previewSpanY = 1
                    previewValid = valid
                  }
                },
                onCommitPreview = { col, row ->
                  previewKey = null
                  onCommitShortcutPlacement(shortcut.id, col, row)
                },
                onCancelPreview = { previewKey = null },
              )
            }
          }
        }
      }
    }

    // Long-press quick menu positioned cleanly near the user's touch point
    DropdownMenu(
      expanded = showHomeMenu,
      onDismissRequest = { showHomeMenu = false },
      offset = menuAnchorOffset,
      modifier = Modifier.width(216.dp),
      containerColor = MaterialTheme.colorScheme.surfaceContainer,
      shape = RoundedCornerShape(24.dp),
    ) {
      DropdownMenuItem(
        text = { Text(stringResource(R.string.menu_wallpaper), style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = {
          Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(20.dp))
        },
        onClick = {
          showHomeMenu = false
          onOpenWallpaperChooser()
        },
        modifier = Modifier.height(48.dp).testTag("home_menu_wallpaper"),
      )
      DropdownMenuItem(
        text = { Text(stringResource(R.string.home_widgets), style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = {
          Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(20.dp))
        },
        onClick = {
          showHomeMenu = false
          onAddWidgetClick(menuTargetCol, menuTargetRow)
        },
        modifier = Modifier.height(48.dp).testTag("home_menu_add_widget"),
      )
      DropdownMenuItem(
        text = { Text(stringResource(R.string.menu_add_app), style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = {
          Icon(Icons.Outlined.Apps, contentDescription = null, modifier = Modifier.size(20.dp))
        },
        onClick = {
          showHomeMenu = false
          onAddAppClick(menuTargetCol, menuTargetRow)
        },
        modifier = Modifier.height(48.dp).testTag("home_menu_add_app"),
      )
      DropdownMenuItem(
        text = { Text(stringResource(R.string.home_settings), style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = {
          Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(20.dp))
        },
        onClick = {
          showHomeMenu = false
          onOpenSettings()
        },
        modifier = Modifier.height(48.dp).testTag("home_menu_settings"),
      )
    }
  }
}

@Composable
private fun FreeGridShortcutItem(
  shortcut: PlacedShortcut,
  appItem: AppItem?,
  iconPackManager: IconPackManager,
  iconCacheVersion: Int,
  showLabel: Boolean,
  badgeCount: Int,
  showBadgeCount: Boolean,
  gridCols: Int,
  gridRows: Int,
  cellWidthPx: Float,
  cellHeightPx: Float,
  stepXPx: Float,
  stepYPx: Float,
  isEditing: Boolean,
  isPreviewing: Boolean,
  moving: Boolean,
  onBounds: (android.graphics.Rect?) -> Unit,
  onLaunch: (android.graphics.Rect?) -> Unit,
  onEnterEdit: () -> Unit,
  onDoneEditing: () -> Unit,
  onRemove: () -> Unit,
  onPreviewChanged: (col: Int, row: Int) -> Unit,
  onCommitPreview: (col: Int, row: Int) -> Unit,
  onCancelPreview: () -> Unit,
) {
  val density = LocalDensity.current
  val baseLeftPx = shortcut.col * stepXPx
  val baseTopPx = shortcut.row * stepYPx

  var dragOffsetX by remember { mutableFloatStateOf(0f) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(shortcut.col, shortcut.row, isEditing) {
    if (!isPreviewing) {
      dragOffsetX = 0f
      dragOffsetY = 0f
    }
  }

  val cached = remember(shortcut.componentKey, iconCacheVersion) {
    iconPackManager.getCachedIcon(shortcut.componentKey)
  }
  var iconBitmap by remember(shortcut.componentKey, iconCacheVersion) {
    mutableStateOf(cached)
  }
  if (iconBitmap == null) {
    LaunchedEffect(shortcut.componentKey, iconCacheVersion) {
      iconBitmap = iconPackManager.loadIcon(shortcut.componentKey, shortcut.componentName)
    }
  }

  val effectiveLeftPx = (baseLeftPx + dragOffsetX).coerceAtLeast(0f)
  val effectiveTopPx = (baseTopPx + dragOffsetY).coerceAtLeast(0f)
  val widthDp = with(density) { cellWidthPx.toDp() }
  val heightDp = with(density) { cellHeightPx.toDp() }

  val zOrder = when {
    isPreviewing -> 10f
    isEditing -> 8f
    else -> 3f
  }

  val iconSizeDp = when {
    gridCols >= 6 -> 38.dp
    gridCols == 5 -> 44.dp
    else -> 50.dp
  }

  var iconBounds by remember { mutableStateOf<android.graphics.Rect?>(null) }
  val labelText = appItem?.label ?: shortcut.packageName.substringAfterLast('.')

  Box(
    modifier = Modifier
      .offset { IntOffset(effectiveLeftPx.roundToInt(), effectiveTopPx.roundToInt()) }
      .width(widthDp)
      .height(heightDp)
      .zIndex(zOrder),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier
        .fillMaxSize()
        .clip(RoundedCornerShape(16.dp))
        .then(
          if (isEditing) {
            Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f))
          } else {
            Modifier
          }
        )
        .padding(horizontal = 2.dp, vertical = 4.dp)
        .testTag("home_shortcut_${shortcut.id}"),
    ) {
      val bmp: ImageBitmap? = iconBitmap
      Box(
        modifier = Modifier.size(iconSizeDp)
          .alpha(if (moving) 0f else 1f)
          .launchBounds {
            iconBounds = it
            onBounds(it)
          },
        contentAlignment = Alignment.Center,
      ) {
        if (bmp != null) {
          Image(
            bitmap = bmp,
            contentDescription = labelText,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Text(
            text = labelText.firstOrNull()?.uppercaseChar()?.toString().orEmpty(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        AppNotificationBadge(
          count = badgeCount,
          showCount = showBadgeCount,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 5.dp, y = (-4).dp),
        )
      }

      if (showLabel) {
        val labelShadow = remember {
          Shadow(
            color = Color.Black.copy(alpha = 0.9f),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = labelText,
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = if (gridCols >= 6) 10.sp else 11.5.sp,
            lineHeight = if (gridCols >= 6) 12.sp else 14.sp,
            letterSpacing = (-0.1).sp,
            shadow = labelShadow,
          ),
          color = Color.White,
          maxLines = 2,
          softWrap = true,
          overflow = TextOverflow.Visible,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }

    // Gesture layer: cleanly separated from Column so dragging never competes with click/longClick
    if (isEditing) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(shortcut.id, shortcut.col, shortcut.row, stepXPx, stepYPx, gridCols, gridRows) {
            detectTapGestures(onTap = { onDoneEditing() })
          }
          .pointerInput(shortcut.id, shortcut.col, shortcut.row, stepXPx, stepYPx, gridCols, gridRows) {
            detectDragGestures(
              onDragStart = {
                dragOffsetX = 0f
                dragOffsetY = 0f
                onPreviewChanged(shortcut.col, shortcut.row)
              },
              onDrag = { change, dragAmount ->
                change.consume()
                dragOffsetX += dragAmount.x
                dragOffsetY += dragAmount.y
                val targetCol = (shortcut.col + (dragOffsetX / stepXPx).roundToInt())
                  .coerceIn(0, gridCols - 1)
                val targetRow = (shortcut.row + (dragOffsetY / stepYPx).roundToInt())
                  .coerceIn(0, gridRows - 1)
                onPreviewChanged(targetCol, targetRow)
              },
              onDragEnd = {
                val targetCol = (shortcut.col + (dragOffsetX / stepXPx).roundToInt())
                  .coerceIn(0, gridCols - 1)
                val targetRow = (shortcut.row + (dragOffsetY / stepYPx).roundToInt())
                  .coerceIn(0, gridRows - 1)
                dragOffsetX = 0f
                dragOffsetY = 0f
                onCommitPreview(targetCol, targetRow)
              },
              onDragCancel = {
                dragOffsetX = 0f
                dragOffsetY = 0f
                onCancelPreview()
              },
            )
          },
      )
    } else {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(shortcut.id) {
            detectTapGestures(onTap = { onLaunch(iconBounds) })
          }
          .pointerInput(shortcut.id, shortcut.col, shortcut.row, stepXPx, stepYPx, gridCols, gridRows) {
            // One fluid gesture: press-and-hold enters edit mode and immediately lets you drag to a new cell
            detectDragGesturesAfterLongPress(
              onDragStart = {
                dragOffsetX = 0f
                dragOffsetY = 0f
                onEnterEdit()
                onPreviewChanged(shortcut.col, shortcut.row)
              },
              onDrag = { change, dragAmount ->
                change.consume()
                dragOffsetX += dragAmount.x
                dragOffsetY += dragAmount.y
                val targetCol = (shortcut.col + (dragOffsetX / stepXPx).roundToInt())
                  .coerceIn(0, gridCols - 1)
                val targetRow = (shortcut.row + (dragOffsetY / stepYPx).roundToInt())
                  .coerceIn(0, gridRows - 1)
                onPreviewChanged(targetCol, targetRow)
              },
              onDragEnd = {
                val targetCol = (shortcut.col + (dragOffsetX / stepXPx).roundToInt())
                  .coerceIn(0, gridCols - 1)
                val targetRow = (shortcut.row + (dragOffsetY / stepYPx).roundToInt())
                  .coerceIn(0, gridRows - 1)
                dragOffsetX = 0f
                dragOffsetY = 0f
                onCommitPreview(targetCol, targetRow)
              },
              onDragCancel = {
                dragOffsetX = 0f
                dragOffsetY = 0f
                onCancelPreview()
              },
            )
          },
      )
    }

    if (isEditing) {
      val placeAbove = shortcut.row > 0
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 6.dp,
        modifier = Modifier
          .align(if (placeAbove) Alignment.TopCenter else Alignment.BottomCenter)
          .offset(y = if (placeAbove) (-54).dp else 54.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onRemove,
            modifier = Modifier.testTag("shortcut_remove_${shortcut.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = stringResource(R.string.cd_remove_shortcut),
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onDoneEditing,
            modifier = Modifier.testTag("shortcut_done_${shortcut.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Check,
              contentDescription = stringResource(R.string.cd_done_editing),
              tint = MaterialTheme.colorScheme.onBackground,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FreeGridWidgetItem(
  widget: PlacedWidget,
  gridCols: Int,
  gridRows: Int,
  cellWidthPx: Float,
  cellHeightPx: Float,
  gapPx: Float,
  stepXPx: Float,
  stepYPx: Float,
  widgetHost: SerenoAppWidgetHost,
  isEditing: Boolean,
  isPreviewing: Boolean,
  onLongPress: () -> Unit,
  onDoneEditing: () -> Unit,
  onConfigure: () -> Unit,
  onRemove: () -> Unit,
  onPreviewChanged: (col: Int, row: Int, spanX: Int, spanY: Int) -> Unit,
  onCommitPreview: (col: Int, row: Int, spanX: Int, spanY: Int) -> Unit,
  onCancelPreview: () -> Unit,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }
  val info = remember(widget.appWidgetId) {
    runCatching { appWidgetManager.getAppWidgetInfo(widget.appWidgetId) }.getOrNull()
  }
  val hasConfigure = info?.configure != null

  val baseLeftPx = widget.col * stepXPx
  val baseTopPx = widget.row * stepYPx
  val baseWidthPx = widget.spanX * cellWidthPx + (widget.spanX - 1) * gapPx
  val baseHeightPx = widget.spanY * cellHeightPx + (widget.spanY - 1) * gapPx

  var dragOffsetX by remember { mutableFloatStateOf(0f) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }
  var resizeLeftDeltaPx by remember { mutableFloatStateOf(0f) }
  var resizeRightDeltaPx by remember { mutableFloatStateOf(0f) }
  var resizeTopDeltaPx by remember { mutableFloatStateOf(0f) }
  var resizeBottomDeltaPx by remember { mutableFloatStateOf(0f) }

  val effectiveLeftPx = (baseLeftPx + dragOffsetX + resizeLeftDeltaPx).coerceAtLeast(0f)
  val effectiveTopPx = (baseTopPx + dragOffsetY + resizeTopDeltaPx).coerceAtLeast(0f)
  val effectiveWidthPx = (baseWidthPx - resizeLeftDeltaPx + resizeRightDeltaPx)
    .coerceAtLeast(cellWidthPx * 0.7f)
  val effectiveHeightPx = (baseHeightPx - resizeTopDeltaPx + resizeBottomDeltaPx)
    .coerceAtLeast(cellHeightPx * 0.7f)

  val widthDp: Dp = with(density) { effectiveWidthPx.toDp() }
  val heightDp: Dp = with(density) { effectiveHeightPx.toDp() }

  val zOrder = when {
    isPreviewing -> 10f
    isEditing -> 8f
    else -> 2f
  }

  val borderColor = if (isEditing) {
    MaterialTheme.colorScheme.primary
  } else {
    MaterialTheme.colorScheme.outlineVariant
  }

  Box(
    modifier = Modifier
      .offset { IntOffset(effectiveLeftPx.roundToInt(), effectiveTopPx.roundToInt()) }
      .width(widthDp)
      .height(heightDp)
      .zIndex(zOrder),
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      border = BorderStroke(if (isEditing) 2.dp else 1.dp, borderColor),
      shadowElevation = if (isPreviewing) 8.dp else 0.dp,
      modifier = Modifier
        .fillMaxSize()
        .testTag("widget_card_${widget.appWidgetId}"),
    ) {
      if (info == null) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onLongPress)
            .padding(12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = stringResource(R.string.widget_unavailable),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        AndroidView(
          factory = { ctx ->
            val container = FrameLayout(ctx)
            val hostView = widgetHost.createView(ctx, widget.appWidgetId, info).apply {
              setAppWidget(widget.appWidgetId, info)
              layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
              )
            }
            if (hostView is SerenoWidgetHostView) {
              hostView.onLongPressWidget = onLongPress
              hostView.interceptAllTouches = isEditing
            }
            container.addView(hostView)
            container
          },
          update = { container ->
            val hostView = container.getChildAt(0) as? SerenoWidgetHostView ?: return@AndroidView
            hostView.onLongPressWidget = onLongPress
            hostView.interceptAllTouches = isEditing
            val wDp = with(density) { baseWidthPx.toDp().value.toInt().coerceAtLeast(60) }
            val hDp = with(density) { baseHeightPx.toDp().value.toInt().coerceAtLeast(60) }
            val sizeKey = wDp to hDp
            if (container.tag != sizeKey) {
              container.tag = sizeKey
              val opts = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, wDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, wDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, hDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, hDp)
              }
              runCatching { hostView.updateAppWidgetOptions(opts) }
            }
          },
          modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp)),
        )
      }
    }

    if (isEditing) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(widget.appWidgetId, widget.col, widget.row, widget.spanX, widget.spanY, stepXPx, stepYPx) {
            detectDragGestures(
              onDragStart = {
                dragOffsetX = 0f
                dragOffsetY = 0f
                onPreviewChanged(widget.col, widget.row, widget.spanX, widget.spanY)
              },
              onDrag = { change, dragAmount ->
                change.consume()
                dragOffsetX += dragAmount.x
                dragOffsetY += dragAmount.y
                val targetCol = (widget.col + (dragOffsetX / stepXPx).roundToInt())
                  .coerceIn(0, (gridCols - widget.spanX).coerceAtLeast(0))
                val targetRow = (widget.row + (dragOffsetY / stepYPx).roundToInt())
                  .coerceIn(0, (gridRows - widget.spanY).coerceAtLeast(0))
                onPreviewChanged(targetCol, targetRow, widget.spanX, widget.spanY)
              },
              onDragEnd = {
                val targetCol = (widget.col + (dragOffsetX / stepXPx).roundToInt())
                  .coerceIn(0, (gridCols - widget.spanX).coerceAtLeast(0))
                val targetRow = (widget.row + (dragOffsetY / stepYPx).roundToInt())
                  .coerceIn(0, (gridRows - widget.spanY).coerceAtLeast(0))
                dragOffsetX = 0f
                dragOffsetY = 0f
                onCommitPreview(targetCol, targetRow, widget.spanX, widget.spanY)
              },
              onDragCancel = {
                dragOffsetX = 0f
                dragOffsetY = 0f
                onCancelPreview()
              },
            )
          },
      )

      fun computeResizeRect(edge: ResizeEdge): IntArray {
        var col = widget.col
        var row = widget.row
        var spanX = widget.spanX
        var spanY = widget.spanY
        when (edge) {
          ResizeEdge.LEFT -> {
            val dCols = (resizeLeftDeltaPx / stepXPx).roundToInt()
            val shift = dCols.coerceIn(-widget.col, widget.spanX - 1)
            col = widget.col + shift
            spanX = widget.spanX - shift
          }
          ResizeEdge.RIGHT -> {
            val dCols = (resizeRightDeltaPx / stepXPx).roundToInt()
            spanX = (widget.spanX + dCols).coerceIn(1, (gridCols - widget.col).coerceAtLeast(1))
          }
          ResizeEdge.TOP -> {
            val dRows = (resizeTopDeltaPx / stepYPx).roundToInt()
            val shift = dRows.coerceIn(-widget.row, widget.spanY - 1)
            row = widget.row + shift
            spanY = widget.spanY - shift
          }
          ResizeEdge.BOTTOM -> {
            val dRows = (resizeBottomDeltaPx / stepYPx).roundToInt()
            spanY = (widget.spanY + dRows).coerceIn(1, (gridRows - widget.row).coerceAtLeast(1))
          }
        }
        return intArrayOf(col, row, spanX, spanY)
      }

      fun resetResizeDeltas() {
        resizeLeftDeltaPx = 0f
        resizeRightDeltaPx = 0f
        resizeTopDeltaPx = 0f
        resizeBottomDeltaPx = 0f
      }

      ResizeHandle(
        isHorizontal = false,
        modifier = Modifier
          .align(Alignment.CenterStart)
          .offset(x = (-24).dp)
          .pointerInput(widget, stepXPx, stepYPx) {
            detectDragGestures(
              onDragStart = {
                resetResizeDeltas()
                onPreviewChanged(widget.col, widget.row, widget.spanX, widget.spanY)
              },
              onDrag = { change, dragAmount ->
                change.consume()
                resizeLeftDeltaPx += dragAmount.x
                val r = computeResizeRect(ResizeEdge.LEFT)
                onPreviewChanged(r[0], r[1], r[2], r[3])
              },
              onDragEnd = {
                val r = computeResizeRect(ResizeEdge.LEFT)
                resetResizeDeltas()
                onCommitPreview(r[0], r[1], r[2], r[3])
              },
              onDragCancel = {
                resetResizeDeltas()
                onCancelPreview()
              },
            )
          }
          .testTag("widget_resize_left_${widget.appWidgetId}"),
      )
      ResizeHandle(
        isHorizontal = false,
        modifier = Modifier
          .align(Alignment.CenterEnd)
          .offset(x = 24.dp)
          .pointerInput(widget, stepXPx, stepYPx) {
            detectDragGestures(
              onDragStart = {
                resetResizeDeltas()
                onPreviewChanged(widget.col, widget.row, widget.spanX, widget.spanY)
              },
              onDrag = { change, dragAmount ->
                change.consume()
                resizeRightDeltaPx += dragAmount.x
                val r = computeResizeRect(ResizeEdge.RIGHT)
                onPreviewChanged(r[0], r[1], r[2], r[3])
              },
              onDragEnd = {
                val r = computeResizeRect(ResizeEdge.RIGHT)
                resetResizeDeltas()
                onCommitPreview(r[0], r[1], r[2], r[3])
              },
              onDragCancel = {
                resetResizeDeltas()
                onCancelPreview()
              },
            )
          }
          .testTag("widget_resize_right_${widget.appWidgetId}"),
      )
      ResizeHandle(
        isHorizontal = true,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .offset(y = (-24).dp)
          .pointerInput(widget, stepXPx, stepYPx) {
            detectDragGestures(
              onDragStart = {
                resetResizeDeltas()
                onPreviewChanged(widget.col, widget.row, widget.spanX, widget.spanY)
              },
              onDrag = { change, dragAmount ->
                change.consume()
                resizeTopDeltaPx += dragAmount.y
                val r = computeResizeRect(ResizeEdge.TOP)
                onPreviewChanged(r[0], r[1], r[2], r[3])
              },
              onDragEnd = {
                val r = computeResizeRect(ResizeEdge.TOP)
                resetResizeDeltas()
                onCommitPreview(r[0], r[1], r[2], r[3])
              },
              onDragCancel = {
                resetResizeDeltas()
                onCancelPreview()
              },
            )
          }
          .testTag("widget_resize_top_${widget.appWidgetId}"),
      )
      ResizeHandle(
        isHorizontal = true,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .offset(y = 24.dp)
          .pointerInput(widget, stepXPx, stepYPx) {
            detectDragGestures(
              onDragStart = {
                resetResizeDeltas()
                onPreviewChanged(widget.col, widget.row, widget.spanX, widget.spanY)
              },
              onDrag = { change, dragAmount ->
                change.consume()
                resizeBottomDeltaPx += dragAmount.y
                val r = computeResizeRect(ResizeEdge.BOTTOM)
                onPreviewChanged(r[0], r[1], r[2], r[3])
              },
              onDragEnd = {
                val r = computeResizeRect(ResizeEdge.BOTTOM)
                resetResizeDeltas()
                onCommitPreview(r[0], r[1], r[2], r[3])
              },
              onDragCancel = {
                resetResizeDeltas()
                onCancelPreview()
              },
            )
          }
          .testTag("widget_resize_bottom_${widget.appWidgetId}"),
      )

      val placeAbove = widget.row > 0
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 6.dp,
        modifier = Modifier
          .align(if (placeAbove) Alignment.TopCenter else Alignment.BottomCenter)
          .offset(y = if (placeAbove) (-58).dp else 58.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (hasConfigure) {
            IconButton(
              onClick = onConfigure,
              modifier = Modifier.testTag("widget_configure_${widget.appWidgetId}"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = stringResource(R.string.cd_configure_widget),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          IconButton(
            onClick = onRemove,
            modifier = Modifier.testTag("widget_remove_${widget.appWidgetId}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = stringResource(R.string.cd_remove_widget),
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onDoneEditing,
            modifier = Modifier.testTag("widget_done_${widget.appWidgetId}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Check,
              contentDescription = stringResource(R.string.cd_done_editing),
              tint = MaterialTheme.colorScheme.onBackground,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ResizeHandle(
  isHorizontal: Boolean,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.size(48.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primary,
      border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background),
      modifier = Modifier
        .width(if (isHorizontal) 26.dp else 10.dp)
        .height(if (isHorizontal) 10.dp else 26.dp),
    ) {}
  }
}
