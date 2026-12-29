package com.tacuarita.sereno.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tacuarita.sereno.R
import com.tacuarita.sereno.data.ActiveSheet
import com.tacuarita.sereno.data.AppItem
import com.tacuarita.sereno.data.DrawerMode
import com.tacuarita.sereno.data.DrawerStyle
import com.tacuarita.sereno.data.IconPackManager
import com.tacuarita.sereno.data.LauncherUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDrawerSheet(
  visible: Boolean,
  uiState: LauncherUiState,
  iconPackManager: IconPackManager,
  getDrawerProgress: () -> Float,
  onDragDelta: (Float) -> Unit,
  onDragEnd: (velocityY: Float) -> Unit,
  onDragCancel: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onToggleDrawerMode: () -> Unit,
  onLaunchApp: (AppItem, android.graphics.Rect?) -> Unit,
  onAppLongPress: (AppItem) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val searchFocusRequester = remember { FocusRequester() }
  val haptic = LocalHapticFeedback.current

  var searchFocused by remember { mutableStateOf(false) }
  var showMenu by remember { mutableStateOf(false) }
  var autoFocusTriggered by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.isDrawerOpen, uiState.settings.autoOpenKeyboard, uiState.activeSheet) {
    if (!uiState.isDrawerOpen) {
      autoFocusTriggered = false
      showMenu = false
      if (searchFocused) focusManager.clearFocus()
    } else if (uiState.activeSheet != ActiveSheet.None) {
      // Settings may change the preference while the drawer is underneath it.
      focusManager.clearFocus()
      autoFocusTriggered = true
    } else if (uiState.settings.autoOpenKeyboard && !autoFocusTriggered) {
      autoFocusTriggered = true
      kotlinx.coroutines.delay(140L)
      runCatching {
        searchFocusRequester.requestFocus()
        keyboardController?.show()
      }
    }
  }

  val currentGetProgress by rememberUpdatedState(getDrawerProgress)
  val currentOnDragDelta by rememberUpdatedState(onDragDelta)
  val currentOnDragEnd by rememberUpdatedState(onDragEnd)
  val currentOnDragCancel by rememberUpdatedState(onDragCancel)

  // Track whether the current touch gesture began while the list was already at the top.
  // This prevents fling momentum from scrolling down from the bottom from closing the drawer.
  val drawerGestureState = remember {
    object {
      var gestureStartedAtTop = false
      var isDraggingDrawer = false
    }
  }

  val drawerNestedScroll = remember {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        return if (drawerGestureState.isDraggingDrawer || currentGetProgress() < 0.999f) {
          drawerGestureState.isDraggingDrawer = true
          currentOnDragDelta(available.y)
          Offset(0f, available.y)
        } else {
          Offset.Zero
        }
      }

      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        return if (available.y > 0f && drawerGestureState.gestureStartedAtTop) {
          if (!drawerGestureState.isDraggingDrawer && searchFocused) focusManager.clearFocus()
          drawerGestureState.isDraggingDrawer = true
          currentOnDragDelta(available.y)
          Offset(0f, available.y)
        } else {
          Offset.Zero
        }
      }

      override suspend fun onPreFling(available: Velocity): Velocity {
        val wasDragging = drawerGestureState.isDraggingDrawer || currentGetProgress() < 0.999f
        drawerGestureState.isDraggingDrawer = false
        drawerGestureState.gestureStartedAtTop = false
        return if (wasDragging) {
          currentOnDragEnd(available.y)
          available
        } else {
          Velocity.Zero
        }
      }


    }
  }

  Surface(
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    color = lerp(
      MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceContainerLow, 0.5f
    ).copy(
      alpha = uiState.settings.drawerBackgroundAlpha
    ),
    modifier = modifier
      .then(if (visible) Modifier else Modifier.clearAndSetSemantics { })
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
      .imePadding()
      .nestedScroll(drawerNestedScroll),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.navigationBars),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxSize(),
      ) {
        // Top Header Bar (swipe down anywhere here to smoothly close the app drawer)
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
              val velocityTracker = VelocityTracker()
              var dragging = false
              detectVerticalDragGestures(
                onDragStart = {
                  velocityTracker.resetTracking()
                  dragging = false
                },
                onVerticalDrag = { change, dragAmount ->
                  velocityTracker.addPosition(change.uptimeMillis, change.position)
                  if (dragAmount > 0f || dragging) {
                    if (!dragging && searchFocused) focusManager.clearFocus()
                    dragging = true
                    change.consume()
                    currentOnDragDelta(dragAmount)
                  }
                },
                onDragEnd = {
                  if (dragging) {
                    val vy = velocityTracker.calculateVelocity().y
                    currentOnDragEnd(vy)
                    dragging = false
                  }
                },
                onDragCancel = {
                  if (dragging) {
                    currentOnDragCancel()
                    dragging = false
                  }
                },
              )
            }
            .padding(horizontal = 18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Spacer(Modifier.height(16.dp))
          Spacer(
            Modifier.width(32.dp).height(4.dp)
              .background(MaterialTheme.colorScheme.onSurface, CircleShape)
          )
          Spacer(Modifier.height(16.dp))
          val searchPlaceholder = if (uiState.drawerMode == DrawerMode.HIDDEN) {
            stringResource(R.string.search_hidden_apps_hint)
          } else {
            stringResource(R.string.search_apps_hint)
          }
          Surface(
            shape = CircleShape,
            color = lerp(
              MaterialTheme.colorScheme.surfaceContainerHigh,
              MaterialTheme.colorScheme.surfaceContainerHighest,
              0.55f,
            ),
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("drawer_search_bar"),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              // Eye Toggle (Normal <-> Hidden apps)
              val isHiddenMode = uiState.drawerMode == DrawerMode.HIDDEN
              IconButton(
                onClick = {
                  focusManager.clearFocus()
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onToggleDrawerMode()
                },
                modifier = Modifier.testTag("drawer_hidden_toggle"),
              ) {
                Icon(
                  imageVector = if (isHiddenMode) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                  contentDescription = stringResource(
                    if (isHiddenMode) R.string.cd_show_visible_apps else R.string.cd_show_hidden_apps
                  ),
                  tint = MaterialTheme.colorScheme.onBackground,
                  modifier = Modifier.size(22.dp),
                )
              }

              Box(modifier = Modifier.weight(1f)) {
                BasicTextField(
                  value = uiState.searchQuery,
                  onValueChange = onSearchQueryChange,
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                  ),
                  cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                  keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                  keyboardActions = KeyboardActions(
                    onSearch = {
                      val firstApp = uiState.activeApps.firstOrNull()
                      if (firstApp != null) {
                        focusManager.clearFocus()
                        onLaunchApp(firstApp, null)
                      } else {
                        focusManager.clearFocus()
                      }
                    }
                  ),
                  modifier = Modifier
                    .fillMaxSize()
                    .onFocusChanged { searchFocused = it.isFocused }
                    .focusProperties { canFocus = visible }
                    .focusRequester(searchFocusRequester)
                    .testTag("drawer_search_input"),
                  decorationBox = { input ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                      if (uiState.searchQuery.isEmpty() && !searchFocused) {
                        Row(
                          modifier = Modifier.align(Alignment.Center),
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp))
                          Text(
                            searchPlaceholder,
                            style = MaterialTheme.typography.bodyLarge.copy(letterSpacing = 0.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                      input()
                    }
                  },
                )
              }
              if (uiState.searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { onSearchQueryChange("") },
                  modifier = Modifier.testTag("drawer_clear_search"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_clear_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              // Overflow 3-dots menu (Settings only)
              Box {
                IconButton(
                  onClick = {
                    focusManager.clearFocus()
                    showMenu = true
                  },
                  modifier = Modifier.testTag("drawer_more_menu"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp),
                  )
                }

                DropdownMenu(
                  expanded = showMenu,
                  onDismissRequest = { showMenu = false },
                  containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                  shape = MaterialTheme.shapes.large,
                ) {
                  DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_settings)) },
                    leadingIcon = {
                      Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(20.dp))
                    },
                    onClick = {
                      showMenu = false
                      onOpenSettings()
                    },
                    modifier = Modifier.testTag("drawer_menu_settings"),
                  )
                }
              }
            }
          }
        }

        // Animated content crossfade between Visible and Hidden apps
        AnimatedContent(
          targetState = uiState.drawerMode,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "drawer_mode_transition",
          modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { mode ->
          val drawerStyle = uiState.settings.drawerStyle
          val columns = uiState.settings.drawerGridColumns
          val flatApps = if (mode == DrawerMode.HIDDEN) uiState.hiddenApps else uiState.visibleApps
          val sections = if (mode == DrawerMode.HIDDEN) uiState.hiddenSections else uiState.visibleSections
          val gridState = rememberLazyGridState()
          // Otherwise LazyGrid keeps the matched app at the top after clearing search.
          LaunchedEffect(uiState.searchQuery) { gridState.scrollToItem(0) }
          LaunchedEffect(visible) {
            if (!visible && gridState.canScrollBackward) gridState.scrollToItem(0)
          }

          val isEmpty = if (drawerStyle == DrawerStyle.GRID) flatApps.isEmpty() else sections.isEmpty()

          Box(modifier = Modifier.fillMaxSize()) {
            when {
              uiState.isLoadingApps -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    CircularProgressIndicator(
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onBackground,
                      modifier = Modifier.size(28.dp),
                    )
                    Text(
                      text = stringResource(R.string.loading_apps),
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              isEmpty -> {
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                      val velocityTracker = VelocityTracker()
                      var dragging = false
                      detectVerticalDragGestures(
                        onDragStart = {
                          velocityTracker.resetTracking()
                          dragging = false
                        },
                        onVerticalDrag = { change, dragAmount ->
                          velocityTracker.addPosition(change.uptimeMillis, change.position)
                          if (dragAmount > 0f || dragging) {
                            dragging = true
                            focusManager.clearFocus()
                            change.consume()
                            currentOnDragDelta(dragAmount)
                          }
                        },
                        onDragEnd = {
                          if (dragging) {
                            currentOnDragEnd(velocityTracker.calculateVelocity().y)
                            dragging = false
                          }
                        },
                        onDragCancel = {
                          if (dragging) {
                            currentOnDragCancel()
                            dragging = false
                          }
                        },
                      )
                    },
                ) {
                  EmptyDrawerState(
                    isHiddenMode = mode == DrawerMode.HIDDEN,
                    hasQuery = uiState.searchQuery.isNotBlank(),
                  )
                }
              }

              else -> {
                val displayedRecents = remember(
                  mode,
                  uiState.settings.showRecentApps,
                  uiState.searchQuery,
                  uiState.recentApps,
                  columns,
                ) {
                  if (
                    mode == DrawerMode.VISIBLE &&
                    uiState.settings.showRecentApps &&
                    uiState.searchQuery.isBlank() &&
                    uiState.recentApps.isNotEmpty()
                  ) {
                    uiState.recentApps.take(columns)
                  } else {
                    emptyList()
                  }
                }

                // Adapt icon size slightly when using denser column counts
                val iconSizeDp = when {
                  columns >= 6 -> 42.dp
                  columns == 5 -> 52.dp
                  else -> 52.dp
                }

                Box(modifier = Modifier.fillMaxSize()) {
                  LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(
                      start = 16.dp,
                      end = 16.dp,
                      top = if (drawerStyle == DrawerStyle.GRID) 48.dp else 16.dp,
                      bottom = 28.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (columns >= 5) 4.dp else 8.dp),
                    verticalArrangement = Arrangement.spacedBy(
                      if (drawerStyle == DrawerStyle.GRID && uiState.settings.showAppLabels) 68.dp else 24.dp
                    ),
                    modifier = Modifier
                      .fillMaxSize()
                      .pointerInput(gridState) {
                        awaitEachGesture {
                          awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial,
                          )
                          drawerGestureState.gestureStartedAtTop = !gridState.canScrollBackward
                          drawerGestureState.isDraggingDrawer = false
                        }
                      }
                      .testTag("drawer_apps_grid"),
                  ) {
                    if (displayedRecents.isNotEmpty()) {
                      item(
                        key = "recent_header",
                        contentType = "header",
                        span = { GridItemSpan(columns) },
                      ) {
                        Text(
                          text = stringResource(R.string.recent_apps_header),
                          style = MaterialTheme.typography.titleSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 2.dp),
                        )
                      }
                      items(
                        items = displayedRecents,
                        key = { app -> "recent_${app.componentKey}" },
                        contentType = { "app" },
                      ) { app ->
                        AppGridTile(
                          app = app,
                          iconPackManager = iconPackManager,
                          iconCacheVersion = uiState.iconCacheVersion,
                          iconSizeDp = iconSizeDp,
                          useSystemMask = uiState.settings.selectedIconPackPackage == null,
                          showLabel = uiState.settings.showAppLabels,
                          badgeCount = if (
                            uiState.settings.showNotificationBadges && uiState.settings.showBadgesInDrawer
                          ) {
                            uiState.unreadCounts[app.packageName] ?: 0
                          } else {
                            0
                          },
                          showBadgeCount = uiState.settings.showBadgeCount,
                          onClick = {
                            focusManager.clearFocus()
                            onLaunchApp(app, it)
                          },
                          onLongClick = {
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAppLongPress(app)
                          },
                        )
                      }
                    }

                    if (drawerStyle == DrawerStyle.GRID) {
                      items(
                        items = flatApps,
                        key = { app -> "${mode.name}_grid_${app.componentKey}" },
                        contentType = { "app" },
                      ) { app ->
                        AppGridTile(
                          app = app,
                          iconPackManager = iconPackManager,
                          iconCacheVersion = uiState.iconCacheVersion,
                          iconSizeDp = iconSizeDp,
                          useSystemMask = uiState.settings.selectedIconPackPackage == null,
                          showLabel = uiState.settings.showAppLabels,
                          badgeCount = if (
                            uiState.settings.showNotificationBadges && uiState.settings.showBadgesInDrawer
                          ) {
                            uiState.unreadCounts[app.packageName] ?: 0
                          } else {
                            0
                          },
                          showBadgeCount = uiState.settings.showBadgeCount,
                          onClick = {
                            focusManager.clearFocus()
                            onLaunchApp(app, it)
                          },
                          onLongClick = {
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAppLongPress(app)
                          },
                        )
                      }
                    } else {
                      sections.forEach { section ->
                        item(
                          key = "header_${mode.name}_${section.letter}",
                          contentType = "header",
                          span = { GridItemSpan(columns) },
                        ) {
                          Text(
                            text = section.letter.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 2.dp),
                          )
                        }

                        items(
                          items = section.apps,
                          key = { app -> "${mode.name}_${app.componentKey}" },
                          contentType = { "app" },
                        ) { app ->
                          AppGridTile(
                            app = app,
                            iconPackManager = iconPackManager,
                            iconCacheVersion = uiState.iconCacheVersion,
                            iconSizeDp = iconSizeDp,
                            useSystemMask = uiState.settings.selectedIconPackPackage == null,
                            showLabel = uiState.settings.showAppLabels,
                            badgeCount = if (
                              uiState.settings.showNotificationBadges && uiState.settings.showBadgesInDrawer
                            ) {
                              uiState.unreadCounts[app.packageName] ?: 0
                            } else {
                              0
                            },
                            showBadgeCount = uiState.settings.showBadgeCount,
                            onClick = {
                              focusManager.clearFocus()
                              onLaunchApp(app, it)
                            },
                            onLongClick = {
                              focusManager.clearFocus()
                              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                              onAppLongPress(app)
                            },
                          )
                        }
                      }
                    }
                  }

                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppGridTile(
  app: AppItem,
  iconPackManager: IconPackManager,
  iconCacheVersion: Int,
  iconSizeDp: androidx.compose.ui.unit.Dp,
  useSystemMask: Boolean,
  showLabel: Boolean,
  badgeCount: Int,
  showBadgeCount: Boolean,
  onClick: (android.graphics.Rect?) -> Unit,
  onLongClick: () -> Unit,
) {
  val cached = remember(app.componentKey, iconCacheVersion) {
    iconPackManager.getCachedIcon(app.componentKey)
  }
  var iconBitmap by remember(app.componentKey, iconCacheVersion) {
    mutableStateOf(cached)
  }

  if (iconBitmap == null) {
    LaunchedEffect(app.componentKey, iconCacheVersion) {
      iconBitmap = iconPackManager.loadIcon(app.componentKey, app.componentName)
    }
  }

  val iconPosition = remember { mutableStateOf<LayoutCoordinates?>(null) }
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .combinedClickable(
        onClick = { onClick(iconPosition.value?.launchRect()) },
        onLongClick = onLongClick,
      )
      .padding(horizontal = 2.dp, vertical = 4.dp)
      .testTag("app_tile_${app.packageName}"),
  ) {
    Box(
      modifier = Modifier.size(iconSizeDp).onPlaced { iconPosition.value = it },
      contentAlignment = Alignment.Center,
    ) {
      val bmp: ImageBitmap? = iconBitmap
      if (bmp != null) {
        Image(
          bitmap = bmp,
          contentDescription = app.label,
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize().then(
            if (useSystemMask && !app.hasCustomIcon) Modifier.clip(CircleShape) else Modifier
          ),
        )
      } else {
        Text(
          text = app.sectionKey.toString(),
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
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = app.label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = 12.sp,
          lineHeight = 14.sp,
          letterSpacing = 0.sp,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun EmptyDrawerState(
  isHiddenMode: Boolean,
  hasQuery: Boolean,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 32.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.size(56.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (hasQuery) {
              Icons.Outlined.Search
            } else if (isHiddenMode) {
              Icons.Outlined.VisibilityOff
            } else {
              Icons.Outlined.Apps
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
          )
        }
      }

      Text(
        text = when {
          hasQuery -> stringResource(R.string.no_apps_found)
          isHiddenMode -> stringResource(R.string.no_hidden_apps_title)
          else -> stringResource(R.string.no_apps_found)
        },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )

      if (isHiddenMode && !hasQuery) {
        Text(
          text = stringResource(R.string.no_hidden_apps_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}
