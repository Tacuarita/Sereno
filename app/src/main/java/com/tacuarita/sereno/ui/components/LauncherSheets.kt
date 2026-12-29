package com.tacuarita.sereno.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tacuarita.sereno.BuildConfig
import com.tacuarita.sereno.R
import com.tacuarita.sereno.data.AppItem
import com.tacuarita.sereno.data.DrawerStyle
import com.tacuarita.sereno.data.IconPackInfo
import com.tacuarita.sereno.data.IconPackManager
import com.tacuarita.sereno.data.LauncherGrid
import com.tacuarita.sereno.data.LauncherSettings
import com.tacuarita.sereno.data.ThemeMode
import com.tacuarita.sereno.data.WidgetAppGroup
import com.tacuarita.sereno.data.WidgetProviderOption
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionsBottomSheet(
  app: AppItem,
  iconPackManager: IconPackManager,
  iconCacheVersion: Int,
  onDismiss: () -> Unit,
  onAddToHome: () -> Unit,
  onRename: () -> Unit,
  onChangeIcon: () -> Unit,
  onToggleHidden: () -> Unit,
  onOpenAppInfo: () -> Unit,
  onUninstall: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var iconBitmap by remember(app.componentKey, iconCacheVersion) {
    mutableStateOf(iconPackManager.getCachedIcon(app.componentName))
  }
  LaunchedEffect(app.componentKey, iconCacheVersion) {
    iconBitmap = iconPackManager.loadIcon(app.componentName)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    dragHandle = { SerenoSheetDragHandle() },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier.size(48.dp),
          contentAlignment = Alignment.Center,
        ) {
          val bmp = iconBitmap
          if (bmp != null) {
            Image(
              bitmap = bmp,
              contentDescription = app.label,
              modifier = Modifier.size(42.dp),
              contentScale = ContentScale.Fit,
            )
          } else {
            Text(app.sectionKey.toString(), style = MaterialTheme.typography.headlineSmall)
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = app.label,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = if (app.hasCustomLabel) app.defaultLabel else app.packageName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          if (!app.isSelf && !app.isHidden) {
            SheetActionRow(
              icon = Icons.Outlined.AddToHomeScreen,
              label = stringResource(R.string.action_add_to_home),
              onClick = onAddToHome,
              testTag = "app_action_add_to_home",
            )
            SettingsGap(MaterialTheme.colorScheme.surfaceContainerLow)
          }
          SheetActionRow(
            icon = Icons.Outlined.DriveFileRenameOutline,
            label = stringResource(R.string.action_rename_app),
            onClick = onRename,
            testTag = "app_action_rename",
          )
          SettingsGap(MaterialTheme.colorScheme.surfaceContainerLow)
          SheetActionRow(
            icon = Icons.Outlined.Image,
            label = stringResource(R.string.action_change_icon),
            onClick = onChangeIcon,
            testTag = "app_action_change_icon",
          )
          if (!app.isSelf) {
            SettingsGap(MaterialTheme.colorScheme.surfaceContainerLow)
            SheetActionRow(
              icon = if (app.isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
              label = stringResource(
                if (app.isHidden) R.string.action_unhide_app else R.string.action_hide_app
              ),
              onClick = onToggleHidden,
              testTag = "app_action_toggle_hidden",
            )
          }
          SettingsGap(MaterialTheme.colorScheme.surfaceContainerLow)
          SheetActionRow(
            icon = Icons.Outlined.Info,
            label = stringResource(R.string.action_app_info),
            onClick = onOpenAppInfo,
            testTag = "app_action_info",
          )
          if (!app.isSelf) {
            SettingsGap(MaterialTheme.colorScheme.surfaceContainerLow)
            SheetActionRow(
              icon = Icons.Outlined.DeleteOutline,
              label = stringResource(R.string.action_uninstall),
              isDestructive = true,
              onClick = onUninstall,
              testTag = "app_action_uninstall",
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerBottomSheet(
  widgetGroups: List<WidgetAppGroup>,
  searchQuery: String,
  isLoading: Boolean,
  onSearchQueryChange: (String) -> Unit,
  onPickWidget: (WidgetProviderOption) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val filteredGroups = remember(widgetGroups, searchQuery) {
    val q = searchQuery.trim().lowercase(Locale.getDefault())
    if (q.isEmpty()) {
      widgetGroups
    } else {
      widgetGroups.mapNotNull { group ->
        val matchesApp = group.appLabel.lowercase(Locale.getDefault()).contains(q)
        val matchingProviders = if (matchesApp) {
          group.providers
        } else {
          group.providers.filter {
            it.providerLabel.lowercase(Locale.getDefault()).contains(q)
          }
        }
        if (matchingProviders.isEmpty()) null else group.copy(providers = matchingProviders)
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    dragHandle = { SerenoSheetDragHandle() },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.82f)
        .navigationBarsPadding()
        .padding(horizontal = 20.dp),
    ) {
      Text(
        text = stringResource(R.string.widget_picker_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 12.dp),
      )

      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp)
          .height(56.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
          Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (searchQuery.isEmpty()) {
              Text(
                text = stringResource(R.string.widget_picker_search_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            BasicTextField(
              value = searchQuery,
              onValueChange = onSearchQueryChange,
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
              ),
              cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("widget_picker_search_input"),
            )
          }
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.cd_clear_search),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      when {
        isLoading -> {
          Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(28.dp),
            )
          }
        }

        filteredGroups.isEmpty() -> {
          Box(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Widgets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp),
              )
              Text(
                text = stringResource(R.string.widget_picker_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        else -> {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
          ) {
            items(
              items = filteredGroups,
              key = { it.appLabel + it.providers.firstOrNull()?.key.orEmpty() },
            ) { group ->
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  val icon = group.appIconBitmap
                  if (icon != null) {
                    Image(
                      bitmap = icon,
                      contentDescription = group.appLabel,
                      modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    )
                  }
                  Text(
                    text = group.appLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                group.providers.forEach { option ->
                  Surface(
                    onClick = { onPickWidget(option) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("widget_option_${option.info.provider.className}"),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                      verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = option.providerLabel,
                          style = MaterialTheme.typography.titleMedium,
                          color = MaterialTheme.colorScheme.onSurface,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                          shape = RoundedCornerShape(8.dp),
                          color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                          Text(
                            text = stringResource(
                              R.string.widget_picker_size_format,
                              option.spanWidth,
                              option.spanHeight,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                          )
                        }
                      }

                      val preview = option.previewBitmap
                      if (preview != null) {
                        Image(
                          bitmap = preview,
                          contentDescription = option.providerLabel,
                          contentScale = ContentScale.Fit,
                          modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 120.dp)
                            .clip(RoundedCornerShape(12.dp)),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPackPickerBottomSheet(
  iconPacks: List<IconPackInfo>,
  selectedPackage: String?,
  onSelectPack: (String?) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    dragHandle = { SerenoSheetDragHandle() },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.icon_pack_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 4.dp),
      )

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          IconPackRow(
            title = stringResource(R.string.icon_pack_system_default),
            subtitle = stringResource(R.string.icon_pack_system_subtitle),
            preview = null,
            selected = selectedPackage == null,
            onClick = { onSelectPack(null) },
            testTag = "icon_pack_default",
          )

          iconPacks.forEach { pack ->
            SettingsGap(MaterialTheme.colorScheme.surfaceContainerLow)
            IconPackRow(
              title = pack.label,
              subtitle = pack.packageName,
              preview = pack.previewIcon,
              selected = selectedPackage == pack.packageName,
              onClick = { onSelectPack(pack.packageName) },
              testTag = "icon_pack_${pack.packageName}",
            )
          }
        }
      }

      if (iconPacks.isEmpty()) {
        Text(
          text = stringResource(R.string.icon_pack_none_installed),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun IconPackRow(
  title: String,
  subtitle: String,
  preview: androidx.compose.ui.graphics.ImageBitmap?,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 60.dp)
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 12.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
      contentAlignment = Alignment.Center,
    ) {
      if (preview != null) {
        Image(
          bitmap = preview,
          contentDescription = title,
          modifier = Modifier.size(28.dp),
          contentScale = ContentScale.Fit,
        )
      } else {
        Icon(
          imageVector = Icons.Outlined.Apps,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (selected) {
      Icon(
        imageVector = Icons.Outlined.Check,
        contentDescription = stringResource(R.string.cd_selected_icon_pack),
        tint = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsBottomSheet(
  settings: LauncherSettings,
  isDefaultLauncher: Boolean,
  isAccessibilityLockEnabled: Boolean,
  isNotificationAccessEnabled: Boolean,
  onThemeModeChange: (ThemeMode) -> Unit,
  onOpenIconPacks: () -> Unit,
  onOpenWallpaperChooser: () -> Unit,
  onWallpaperScrimChange: (Float) -> Unit,
  onShowClockChange: (Boolean) -> Unit,
  onUse24HourChange: (Boolean) -> Unit,
  onHideStatusBarChange: (Boolean) -> Unit,
  onHomeGridColumnsChange: (Int) -> Unit,
  onHomeGridRowsChange: (Int) -> Unit,
  onSwipeThresholdChange: (Int) -> Unit,
  onSwipeDownNotificationsChange: (Boolean) -> Unit,
  onDoubleTapLockChange: (Boolean) -> Unit,
  onDrawerStyleChange: (DrawerStyle) -> Unit,
  onDrawerGridColumnsChange: (Int) -> Unit,
  onDrawerBlurChange: (Int) -> Unit,
  onDrawerOpacityChange: (Float) -> Unit,
  onShowAppLabelsChange: (Boolean) -> Unit,
  onShowRecentAppsChange: (Boolean) -> Unit,
  onAutoOpenKeyboardChange: (Boolean) -> Unit,
  onShowBadgesChange: (Boolean) -> Unit,
  onShowBadgeCountChange: (Boolean) -> Unit,
  onShowBadgesOnHomeChange: (Boolean) -> Unit,
  onShowBadgesInDrawerChange: (Boolean) -> Unit,
  onLockHiddenAppsChange: (Boolean) -> Unit,
  onSetDefaultLauncher: () -> Unit,
  onDismiss: () -> Unit,
) {
  var choicePage by remember { mutableStateOf<Int?>(null) }
  val goBack: () -> Unit = { if (choicePage != null) choicePage = null else onDismiss() }
  BackHandler(enabled = true, onBack = goBack)
  val themeOptions = listOf(
    ThemeMode.SYSTEM to stringResource(R.string.theme_system),
    ThemeMode.LIGHT to stringResource(R.string.theme_light),
    ThemeMode.DARK to stringResource(R.string.theme_dark),
  )
  val styleOptions = listOf(
    DrawerStyle.GRID to stringResource(R.string.drawer_style_grid),
    DrawerStyle.SECTIONED to stringResource(R.string.drawer_style_sectioned),
  )
  val pageScroll = rememberScrollState()
  val entrance = remember { Animatable(0f) }
  LaunchedEffect(entrance) {
    entrance.animateTo(1f, spring(dampingRatio = 1f, stiffness = 520f))
  }

  var scrimDraft by remember(settings.wallpaperScrimAlpha) {
    mutableStateOf(settings.wallpaperScrimAlpha)
  }
  var swipeThresholdDraft by remember(settings.drawerSwipeThresholdDp) {
    mutableStateOf(settings.drawerSwipeThresholdDp.toFloat())
  }
  var drawerBlurDraft by remember(settings.drawerBlurRadiusDp) {
    mutableStateOf(settings.drawerBlurRadiusDp.toFloat())
  }
  var drawerOpacityDraft by remember(settings.drawerBackgroundAlpha) {
    mutableStateOf(settings.drawerBackgroundAlpha)
  }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    modifier = Modifier
      .fillMaxSize()
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {},
      )
      .pointerInput(Unit) {
        // Consume drags on non-scrollable gaps so nothing slides the page or drawer beneath.
        detectVerticalDragGestures { _, _ -> }
      }
      .graphicsLayer {
        alpha = entrance.value
        translationY = (1f - entrance.value) * 24.dp.toPx()
      }
      .testTag("settings_page"),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
        .windowInsetsPadding(WindowInsets.navigationBars),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          IconButton(
            onClick = goBack,
            modifier = Modifier.testTag("settings_back"),
          ) {
            Box(
              modifier = Modifier.size(40.dp).background(
                MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape,
              ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.cd_close_sheet),
              )
            }
          }
          Text(
            text = stringResource(choicePage ?: R.string.settings_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        if (choicePage != null) {
          if (choicePage == R.string.settings_theme_label) {
            ChoiceList(themeOptions, settings.themeMode, "settings_theme", onThemeModeChange)
          } else {
            ChoiceList(styleOptions, settings.drawerStyle, "settings_drawer_style", onDrawerStyleChange)
          }
          return@Column
        }
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(pageScroll)
            .padding(horizontal = 16.dp)
            .padding(top = 24.dp, bottom = 32.dp),
          verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
          // Appearance
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = stringResource(R.string.settings_section_appearance),
              modifier = Modifier.padding(start = 8.dp),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceBright,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column {
                ChoiceRow(
                  title = stringResource(R.string.settings_theme_label),
                  summary = themeOptions.first { it.first == settings.themeMode }.second,
                  tag = "settings_open_theme",
                  onClick = { choicePage = R.string.settings_theme_label },
                )
                SettingsGap()
                ChoiceRow(
                  title = stringResource(R.string.menu_icon_pack),
                  summary = settings.selectedIconPackPackage?.let { pkg ->
                    val context = androidx.compose.ui.platform.LocalContext.current
                    remember(pkg) {
                      runCatching {
                        val pm = context.packageManager
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                      }.getOrDefault(pkg)
                    }
                  } ?: stringResource(R.string.icon_pack_system_default),
                  tag = "settings_open_icon_packs",
                  onClick = onOpenIconPacks,
                )
                SettingsGap()
                ChoiceRow(
                  title = stringResource(R.string.menu_wallpaper),
                  tag = "settings_open_wallpaper",
                  onClick = onOpenWallpaperChooser,
                )
                SettingsGap()
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = stringResource(R.string.settings_wallpaper_scrim),
                      style = MaterialTheme.typography.bodyLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = stringResource(
                        R.string.settings_wallpaper_scrim_value,
                        (scrimDraft * 100).roundToInt(),
                      ),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Slider(
                    value = scrimDraft,
                    onValueChange = { scrimDraft = it },
                    onValueChangeFinished = { onWallpaperScrimChange(scrimDraft) },
                    valueRange = 0f..0.75f,
                    colors = SliderDefaults.colors(
                      thumbColor = MaterialTheme.colorScheme.primary,
                      activeTrackColor = MaterialTheme.colorScheme.primary,
                      inactiveTickColor = MaterialTheme.colorScheme.secondaryContainer,
                      inactiveTrackColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                    modifier = Modifier.testTag("settings_wallpaper_scrim_slider"),
                  )
                }
              }
            }
          }

          // Home screen toggles
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = stringResource(R.string.settings_section_home),
              modifier = Modifier.padding(start = 8.dp),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceBright,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column {
                SheetToggleRow(
                  title = stringResource(R.string.settings_show_clock),
                  subtitle = stringResource(R.string.settings_show_clock_subtitle),
                  checked = settings.showClock,
                  onCheckedChange = onShowClockChange,
                  testTag = "settings_toggle_clock",
                )
                SettingsGap()
                SheetToggleRow(
                  title = stringResource(R.string.settings_use_24h),
                  subtitle = null,
                  checked = settings.use24HourClock,
                  onCheckedChange = onUse24HourChange,
                  testTag = "settings_toggle_24h",
                )
                SettingsGap()
                SheetToggleRow(
                  title = stringResource(R.string.settings_hide_status_bar),
                  subtitle = stringResource(R.string.settings_hide_status_bar_subtitle),
                  checked = settings.hideStatusBarOnHome,
                  onCheckedChange = onHideStatusBarChange,
                  testTag = "settings_toggle_hide_status_bar",
                )
                SettingsGap()
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = stringResource(R.string.settings_home_grid),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = stringResource(
                      R.string.settings_grid_size_format,
                      settings.homeGridColumns,
                      settings.homeGridRows,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                SheetStepperRow(
                  label = stringResource(R.string.settings_columns_label),
                  value = settings.homeGridColumns,
                  minValue = LauncherGrid.MIN_COLUMNS,
                  maxValue = LauncherGrid.MAX_COLUMNS,
                  onValueChange = onHomeGridColumnsChange,
                  testTagPrefix = "settings_home_cols",
                )
                SettingsGap()
                SheetStepperRow(
                  label = stringResource(R.string.settings_rows_label),
                  value = settings.homeGridRows,
                  minValue = LauncherGrid.MIN_ROWS,
                  maxValue = LauncherGrid.MAX_ROWS,
                  onValueChange = onHomeGridRowsChange,
                  testTagPrefix = "settings_home_rows",
                )
              }
            }
          }

          // Gestures
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = stringResource(R.string.settings_section_gestures),
              modifier = Modifier.padding(start = 8.dp),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceBright,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = stringResource(R.string.settings_swipe_sensitivity),
                      style = MaterialTheme.typography.bodyLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = stringResource(
                        R.string.settings_swipe_distance_value,
                        swipeThresholdDraft.roundToInt(),
                      ),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Slider(
                    value = swipeThresholdDraft,
                    onValueChange = { swipeThresholdDraft = it },
                    onValueChangeFinished = {
                      onSwipeThresholdChange(swipeThresholdDraft.roundToInt())
                    },
                    valueRange = LauncherSettings.MIN_SWIPE_THRESHOLD_DP.toFloat()..
                      LauncherSettings.MAX_SWIPE_THRESHOLD_DP.toFloat(),
                    colors = SliderDefaults.colors(
                      thumbColor = MaterialTheme.colorScheme.primary,
                      activeTrackColor = MaterialTheme.colorScheme.primary,
                      inactiveTickColor = MaterialTheme.colorScheme.secondaryContainer,
                      inactiveTrackColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                    modifier = Modifier.testTag("settings_swipe_threshold_slider"),
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = stringResource(R.string.settings_swipe_short),
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = stringResource(R.string.settings_swipe_medium),
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = stringResource(R.string.settings_swipe_long),
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                SettingsGap()
                SheetToggleRow(
                  title = stringResource(R.string.settings_swipe_down_notifications),
                  subtitle = stringResource(R.string.settings_swipe_down_notifications_subtitle),
                  checked = settings.swipeDownNotifications,
                  onCheckedChange = onSwipeDownNotificationsChange,
                  testTag = "settings_toggle_swipe_notifications",
                )
                SettingsGap()
                SheetToggleRow(
                  title = stringResource(R.string.settings_double_tap_lock),
                  subtitle = stringResource(
                    if (settings.doubleTapToLock && isAccessibilityLockEnabled) {
                      R.string.settings_double_tap_lock_active
                    } else {
                      R.string.settings_double_tap_lock_subtitle
                    }
                  ),
                  checked = settings.doubleTapToLock,
                  onCheckedChange = onDoubleTapLockChange,
                  testTag = "settings_toggle_double_tap_lock",
                )
              }
            }
          }

          // App drawer style, grid size, and toggles
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = stringResource(R.string.settings_section_drawer),
              modifier = Modifier.padding(start = 8.dp),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceBright,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column {
                ChoiceRow(
                  title = stringResource(R.string.settings_drawer_style),
                  summary = styleOptions.first { it.first == settings.drawerStyle }.second,
                  tag = "settings_open_drawer_style",
                  onClick = { choicePage = R.string.settings_drawer_style },
                )
                SettingsGap()
                SheetStepperRow(
                  label = stringResource(R.string.settings_drawer_columns),
                  value = settings.drawerGridColumns,
                  minValue = LauncherGrid.MIN_DRAWER_COLUMNS,
                  maxValue = LauncherGrid.MAX_DRAWER_COLUMNS,
                  onValueChange = onDrawerGridColumnsChange,
                  testTagPrefix = "settings_drawer_cols",
                )
                SettingsGap()
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = stringResource(R.string.settings_drawer_blur),
                      style = MaterialTheme.typography.bodyLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = stringResource(
                        R.string.settings_drawer_blur_value,
                        drawerBlurDraft.roundToInt(),
                      ),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Slider(
                    value = drawerBlurDraft,
                    onValueChange = { drawerBlurDraft = it },
                    onValueChangeFinished = { onDrawerBlurChange(drawerBlurDraft.roundToInt()) },
                    valueRange = LauncherSettings.MIN_DRAWER_BLUR_DP.toFloat()..
                      LauncherSettings.MAX_DRAWER_BLUR_DP.toFloat(),
                    colors = SliderDefaults.colors(
                      thumbColor = MaterialTheme.colorScheme.primary,
                      activeTrackColor = MaterialTheme.colorScheme.primary,
                      inactiveTickColor = MaterialTheme.colorScheme.secondaryContainer,
                      inactiveTrackColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                    modifier = Modifier.testTag("settings_drawer_blur_slider"),
                  )
                }
                SettingsGap()
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = stringResource(R.string.settings_drawer_opacity),
                      style = MaterialTheme.typography.bodyLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = stringResource(
                        R.string.settings_drawer_opacity_value,
                        (drawerOpacityDraft * 100).roundToInt(),
                      ),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Slider(
                    value = drawerOpacityDraft,
                    onValueChange = { drawerOpacityDraft = it },
                    onValueChangeFinished = { onDrawerOpacityChange(drawerOpacityDraft) },
                    valueRange = LauncherSettings.MIN_DRAWER_ALPHA..LauncherSettings.MAX_DRAWER_ALPHA,
                    colors = SliderDefaults.colors(
                      thumbColor = MaterialTheme.colorScheme.primary,
                      activeTrackColor = MaterialTheme.colorScheme.primary,
                      inactiveTickColor = MaterialTheme.colorScheme.secondaryContainer,
                      inactiveTrackColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                    modifier = Modifier.testTag("settings_drawer_opacity_slider"),
                  )
                }
                SettingsGap()
                SheetToggleRow(
                  title = stringResource(R.string.settings_show_labels),
                  subtitle = stringResource(R.string.settings_show_labels_subtitle),
                  checked = settings.showAppLabels,
                  onCheckedChange = onShowAppLabelsChange,
                  testTag = "settings_toggle_labels",
                )
                SettingsGap()
                SheetToggleRow(
                  title = stringResource(R.string.settings_show_recent_apps),
                  subtitle = stringResource(R.string.settings_show_recent_apps_subtitle),
                  checked = settings.showRecentApps,
                  onCheckedChange = onShowRecentAppsChange,
                  testTag = "settings_toggle_recent_apps",
                )
                SettingsGap()
                SheetToggleRow(
                  title = stringResource(R.string.settings_auto_open_keyboard),
                  subtitle = stringResource(R.string.settings_auto_open_keyboard_subtitle),
                  checked = settings.autoOpenKeyboard,
                  onCheckedChange = onAutoOpenKeyboardChange,
                  testTag = "settings_toggle_auto_keyboard",
                )
              }
            }
          }

          // Notification badges
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = stringResource(R.string.settings_section_badges),
              modifier = Modifier.padding(start = 8.dp),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceBright,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column {
                SheetToggleRow(
                  title = stringResource(R.string.settings_show_badges),
                  subtitle = stringResource(
                    if (settings.showNotificationBadges && isNotificationAccessEnabled) {
                      R.string.settings_show_badges_active
                    } else {
                      R.string.settings_show_badges_subtitle
                    }
                  ),
                  checked = settings.showNotificationBadges,
                  onCheckedChange = onShowBadgesChange,
                  testTag = "settings_toggle_badges",
                )
                if (settings.showNotificationBadges) {
                  SettingsGap()
                  SheetToggleRow(
                    title = stringResource(R.string.settings_show_badge_count),
                    subtitle = stringResource(R.string.settings_show_badge_count_subtitle),
                    checked = settings.showBadgeCount,
                    onCheckedChange = onShowBadgeCountChange,
                    testTag = "settings_toggle_badge_count",
                  )
                  SettingsGap()
                  SheetToggleRow(
                    title = stringResource(R.string.settings_badges_home),
                    subtitle = null,
                    checked = settings.showBadgesOnHome,
                    onCheckedChange = onShowBadgesOnHomeChange,
                    testTag = "settings_toggle_badges_home",
                  )
                  SettingsGap()
                  SheetToggleRow(
                    title = stringResource(R.string.settings_badges_drawer),
                    subtitle = null,
                    checked = settings.showBadgesInDrawer,
                    onCheckedChange = onShowBadgesInDrawerChange,
                    testTag = "settings_toggle_badges_drawer",
                  )
                }
              }
            }
          }

          // Privacy
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = stringResource(R.string.settings_section_privacy),
              modifier = Modifier.padding(start = 8.dp),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceBright,
              modifier = Modifier.fillMaxWidth(),
            ) {
              SheetToggleRow(
                title = stringResource(R.string.settings_lock_hidden_apps),
                subtitle = stringResource(R.string.settings_lock_hidden_apps_subtitle),
                checked = settings.lockHiddenApps,
                onCheckedChange = onLockHiddenAppsChange,
                testTag = "settings_toggle_lock_hidden",
              )
            }
          }

          // System
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = stringResource(R.string.settings_section_system),
              modifier = Modifier.padding(start = 8.dp),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              onClick = onSetDefaultLauncher,
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceBright,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_default_launcher_row"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 72.dp)
                  .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Home,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.settings_default_launcher),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = stringResource(
                      if (isDefaultLauncher) R.string.settings_default_launcher_active
                      else R.string.settings_default_launcher_inactive
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          Text(
            text = stringResource(R.string.settings_version_format, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
              .align(Alignment.CenterHorizontally)
              .padding(top = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SettingsGap(color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainer) {
  // Round the inner corners of connected preferences without widening the gap.
  Spacer(Modifier.fillMaxWidth().height(2.dp).drawBehind {
    val r = 4.dp.toPx()
    val w = size.width
    val h = size.height
    val gap = Path().apply {
      moveTo(0f, -r)
      quadraticTo(0f, 0f, r, 0f)
      lineTo(w - r, 0f)
      quadraticTo(w, 0f, w, -r)
      lineTo(w, h + r)
      quadraticTo(w, h, w - r, h)
      lineTo(r, h)
      quadraticTo(0f, h, 0f, h + r)
      close()
    }
    drawPath(gap, color)
  })
}

@Composable
private fun SheetActionRow(
  icon: ImageVector,
  label: String,
  isDestructive: Boolean = false,
  onClick: () -> Unit,
  testTag: String,
) {
  val contentColor = if (isDestructive) {
    MaterialTheme.colorScheme.error
  } else {
    MaterialTheme.colorScheme.onSurface
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 72.dp)
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 14.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = contentColor,
      modifier = Modifier.size(20.dp),
    )
    Text(
      text = label,
      modifier = Modifier.weight(1f),
      style = MaterialTheme.typography.bodyLarge,
      color = contentColor,
    )
  }
}

@Composable
private fun SheetToggleRow(
  title: String,
  subtitle: String?,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 72.dp)
      .testTag(testTag)
      .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp, letterSpacing = 0.sp),
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 16.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = null,
      thumbContent = {
        Icon(
          imageVector = if (checked) Icons.Outlined.Check else Icons.Outlined.Close,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
      },
      colors = SwitchDefaults.colors(
        checkedIconColor = MaterialTheme.colorScheme.primary,
        uncheckedIconColor = MaterialTheme.colorScheme.surface,
        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
        checkedTrackColor = MaterialTheme.colorScheme.primary,
        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceBright,
        uncheckedBorderColor = MaterialTheme.colorScheme.outline,
      ),
    )
  }
}

@Composable
private fun ChoiceRow(title: String, summary: String? = null, tag: String, onClick: () -> Unit) {
  Column(
    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)
      .testTag(tag).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.Center,
  ) {
    Text(title, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp, letterSpacing = 0.sp))
    if (summary != null) {
      Text(summary, style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 16.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun <T : Enum<T>> ChoiceList(
  options: List<Pair<T, String>>,
  selected: T,
  tag: String,
  onSelect: (T) -> Unit,
) {
  Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceBright) {
      Column(Modifier.selectableGroup()) {
        options.forEachIndexed { index, (option, label) ->
          if (index > 0) SettingsGap()
          Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)
              .testTag("${tag}_${option.name.lowercase()}")
              .selectable(selected == option, role = Role.RadioButton) { onSelect(option) }
              .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(selected = selected == option, onClick = null)
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp, letterSpacing = 0.sp))
          }
        }
      }
    }
  }
}

@Composable
private fun SheetStepperRow(
  label: String,
  value: Int,
  minValue: Int,
  maxValue: Int,
  onValueChange: (Int) -> Unit,
  testTagPrefix: String,
) {
  var draft by remember(value) { mutableStateOf(value.toFloat()) }
  Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp, letterSpacing = 0.sp), modifier = Modifier.weight(1f))
      Text(draft.roundToInt().toString(), style = MaterialTheme.typography.bodyMedium)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = { if (value > minValue) onValueChange(value - 1) },
        enabled = value > minValue,
        modifier = Modifier.testTag("${testTagPrefix}_minus"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Remove,
          contentDescription = stringResource(R.string.cd_decrease, label),
          modifier = Modifier.size(18.dp),
        )
      }
      Slider(
        value = draft,
        onValueChange = { draft = it },
        onValueChangeFinished = { onValueChange(draft.roundToInt()) },
        valueRange = minValue.toFloat()..maxValue.toFloat(),
        steps = maxValue - minValue - 1,
        modifier = Modifier.weight(1f).testTag("${testTagPrefix}_slider"),
      )
      IconButton(
        onClick = { if (value < maxValue) onValueChange(value + 1) },
        enabled = value < maxValue,
        modifier = Modifier.testTag("${testTagPrefix}_plus"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Add,
          contentDescription = stringResource(R.string.cd_increase, label),
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun SerenoSheetDragHandle() {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 12.dp, bottom = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .width(36.dp)
        .height(4.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.outline),
    )
  }
}
