package com.tacuarita.sereno.data

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import androidx.compose.ui.graphics.ImageBitmap

object LauncherGrid {
  const val DEFAULT_COLUMNS = 4
  const val DEFAULT_ROWS = 6
  const val MIN_COLUMNS = 3
  const val MAX_COLUMNS = 6
  const val MIN_ROWS = 4
  const val MAX_ROWS = 8
  const val GAP_DP = 10

  const val DEFAULT_DRAWER_COLUMNS = 5
  const val MIN_DRAWER_COLUMNS = 3
  const val MAX_DRAWER_COLUMNS = 6
}

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class DrawerMode {
  VISIBLE,
  HIDDEN,
}

enum class DrawerStyle {
  GRID,
  SECTIONED,
}

sealed interface ActiveSheet {
  data object None : ActiveSheet
  data object WidgetPicker : ActiveSheet
  data object HomeAppPicker : ActiveSheet
  data object IconPackPicker : ActiveSheet
  data object Settings : ActiveSheet
  data class AppActions(val app: AppItem) : ActiveSheet
  data class RenameApp(val app: AppItem) : ActiveSheet
  data class AppIconPicker(val app: AppItem) : ActiveSheet
}

sealed interface CustomIconOverride {
  data class PackDrawable(val packPackage: String, val drawableName: String) : CustomIconOverride
  data class ImageFile(val absolutePath: String) : CustomIconOverride

  fun serialize(): String = when (this) {
    is PackDrawable -> "pack:$packPackage:$drawableName"
    is ImageFile -> "file:$absolutePath"
  }

  companion object {
    fun deserialize(raw: String?): CustomIconOverride? {
      if (raw.isNullOrBlank()) return null
      return when {
        raw.startsWith("pack:") -> {
          val parts = raw.removePrefix("pack:").split(":", limit = 2)
          if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
            PackDrawable(parts[0], parts[1])
          } else null
        }
        raw.startsWith("file:") -> {
          val path = raw.removePrefix("file:")
          if (path.isNotBlank()) ImageFile(path) else null
        }
        else -> null
      }
    }
  }
}

data class IconPackDrawableOption(
  val packPackage: String,
  val drawableName: String,
  val bitmap: ImageBitmap? = null,
)

data class AppItem(
  val packageName: String,
  val activityName: String,
  val defaultLabel: String,
  val label: String,
  val sectionKey: Char,
  val isHidden: Boolean,
  val isSelf: Boolean = false,
  val hasCustomLabel: Boolean = false,
  val hasCustomIcon: Boolean = false,
) {
  val componentKey: String = "$packageName/$activityName"
  val componentName: ComponentName by lazy(LazyThreadSafetyMode.NONE) {
    ComponentName(packageName, activityName)
  }
}

data class AppSection(
  val letter: Char,
  val apps: List<AppItem>,
)

data class IconPackInfo(
  val packageName: String,
  val label: String,
  val previewIcon: ImageBitmap? = null,
)

data class PlacedWidget(
  val appWidgetId: Int,
  val providerComponent: String,
  val label: String,
  val col: Int,
  val row: Int,
  val spanX: Int,
  val spanY: Int,
) {
  fun occupies(c: Int, r: Int): Boolean =
    c in col until (col + spanX) && r in row until (row + spanY)

  fun overlaps(otherCol: Int, otherRow: Int, otherSpanX: Int, otherSpanY: Int): Boolean {
    return col < otherCol + otherSpanX &&
      col + spanX > otherCol &&
      row < otherRow + otherSpanY &&
      row + spanY > otherRow
  }
}

data class PlacedShortcut(
  val id: String,
  val packageName: String,
  val activityName: String,
  val col: Int,
  val row: Int,
) {
  val componentKey: String = "$packageName/$activityName"
  val componentName: ComponentName by lazy(LazyThreadSafetyMode.NONE) {
    ComponentName(packageName, activityName)
  }

  fun occupies(c: Int, r: Int): Boolean = c == col && r == row

  fun overlaps(otherCol: Int, otherRow: Int, otherSpanX: Int, otherSpanY: Int): Boolean {
    return col in otherCol until (otherCol + otherSpanX) &&
      row in otherRow until (otherRow + otherSpanY)
  }
}

sealed interface HomeEditTarget {
  data class Widget(val appWidgetId: Int) : HomeEditTarget
  data class Shortcut(val shortcutId: String) : HomeEditTarget
}

data class WidgetProviderOption(
  val appLabel: String,
  val providerLabel: String,
  val info: AppWidgetProviderInfo,
  val spanWidth: Int,
  val spanHeight: Int,
  val previewBitmap: ImageBitmap? = null,
  val appIconBitmap: ImageBitmap? = null,
) {
  val key: String get() = info.provider.flattenToString()
}

data class WidgetAppGroup(
  val appLabel: String,
  val appIconBitmap: ImageBitmap?,
  val providers: List<WidgetProviderOption>,
)

data class LauncherSettings(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val use24HourClock: Boolean = true,
  val showClock: Boolean = true,
  val showAppLabels: Boolean = true,
  val selectedIconPackPackage: String? = null,
  val drawerSwipeThresholdDp: Int = DEFAULT_SWIPE_THRESHOLD_DP,
  val wallpaperScrimAlpha: Float = 0f,
  val hideStatusBarOnHome: Boolean = false,
  val swipeDownNotifications: Boolean = true,
  val doubleTapToLock: Boolean = false,
  val autoOpenKeyboard: Boolean = false,
  val showRecentApps: Boolean = false,
  val lockHiddenApps: Boolean = false,
  val homeGridColumns: Int = LauncherGrid.DEFAULT_COLUMNS,
  val homeGridRows: Int = LauncherGrid.DEFAULT_ROWS,
  val drawerGridColumns: Int = LauncherGrid.DEFAULT_DRAWER_COLUMNS,
  val drawerStyle: DrawerStyle = DrawerStyle.GRID,
  val drawerBlurRadiusDp: Int = DEFAULT_DRAWER_BLUR_DP,
  val drawerBackgroundAlpha: Float = DEFAULT_DRAWER_ALPHA,
  val showNotificationBadges: Boolean = false,
  val showBadgeCount: Boolean = true,
  val showBadgesOnHome: Boolean = true,
  val showBadgesInDrawer: Boolean = true,
) {
  companion object {
    const val MIN_SWIPE_THRESHOLD_DP = 20
    const val MAX_SWIPE_THRESHOLD_DP = 120
    const val DEFAULT_SWIPE_THRESHOLD_DP = 42

    const val MIN_DRAWER_BLUR_DP = 0
    const val MAX_DRAWER_BLUR_DP = 40
    const val DEFAULT_DRAWER_BLUR_DP = 24

    const val MIN_DRAWER_ALPHA = 0.15f
    const val MAX_DRAWER_ALPHA = 1.0f
    const val DEFAULT_DRAWER_ALPHA = 0.8f
  }
}

data class LauncherUiState(
  val isLoadingApps: Boolean = true,
  val formattedTime: String = "00:00",
  val settings: LauncherSettings = LauncherSettings(),
  val allApps: List<AppItem> = emptyList(),
  val recentApps: List<AppItem> = emptyList(),
  val visibleApps: List<AppItem> = emptyList(),
  val hiddenApps: List<AppItem> = emptyList(),
  val visibleSections: List<AppSection> = emptyList(),
  val hiddenSections: List<AppSection> = emptyList(),
  val hiddenCount: Int = 0,
  val isDrawerOpen: Boolean = false,
  val drawerMode: DrawerMode = DrawerMode.VISIBLE,
  val searchQuery: String = "",
  val activeSheet: ActiveSheet = ActiveSheet.None,
  val placedWidgets: List<PlacedWidget> = emptyList(),
  val placedShortcuts: List<PlacedShortcut> = emptyList(),
  val editTarget: HomeEditTarget? = null,
  val iconPacks: List<IconPackInfo> = emptyList(),
  val widgetGroups: List<WidgetAppGroup> = emptyList(),
  val widgetSearchQuery: String = "",
  val isLoadingWidgets: Boolean = false,
  val isDefaultLauncher: Boolean = false,
  val isAccessibilityLockEnabled: Boolean = false,
  val isNotificationAccessEnabled: Boolean = false,
  val unreadCounts: Map<String, Int> = emptyMap(),
  val iconCacheVersion: Int = 0,
) {
  val activeApps: List<AppItem>
    get() = if (drawerMode == DrawerMode.HIDDEN) hiddenApps else visibleApps

  val activeSections: List<AppSection>
    get() = if (drawerMode == DrawerMode.HIDDEN) hiddenSections else visibleSections

  val activeIndexLetters: List<Char>
    get() = activeSections.map { it.letter }

  val isEditingHome: Boolean
    get() = editTarget != null

  val editingWidgetId: Int?
    get() = (editTarget as? HomeEditTarget.Widget)?.appWidgetId

  val editingShortcutId: String?
    get() = (editTarget as? HomeEditTarget.Shortcut)?.shortcutId
}
