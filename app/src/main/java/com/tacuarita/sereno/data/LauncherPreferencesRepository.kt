package com.tacuarita.sereno.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.serenoDataStore by preferencesDataStore(name = "sereno_launcher_prefs")

data class StoredLauncherData(
  val settings: LauncherSettings,
  val hiddenPackages: Set<String>,
  val placedWidgets: List<PlacedWidget>,
  val placedShortcuts: List<PlacedShortcut>,
  val recentComponents: List<String>,
  val customLabels: Map<String, String>,
  val customIcons: Map<String, CustomIconOverride>,
)

class LauncherPreferencesRepository(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
    val SHOW_CLOCK = booleanPreferencesKey("show_clock")
    val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
    val SELECTED_ICON_PACK = stringPreferencesKey("selected_icon_pack")
    val SWIPE_THRESHOLD_DP = intPreferencesKey("drawer_swipe_threshold_dp")
    val WALLPAPER_SCRIM_ALPHA = floatPreferencesKey("wallpaper_scrim_alpha")
    val HIDE_STATUS_BAR_ON_HOME = booleanPreferencesKey("hide_status_bar_on_home")
    val SWIPE_DOWN_NOTIFICATIONS = booleanPreferencesKey("swipe_down_notifications")
    val DOUBLE_TAP_LOCK = booleanPreferencesKey("double_tap_lock")
    val AUTO_OPEN_KEYBOARD = booleanPreferencesKey("auto_open_keyboard")
    val SHOW_RECENT_APPS = booleanPreferencesKey("show_recent_apps")
    val LOCK_HIDDEN_APPS = booleanPreferencesKey("lock_hidden_apps")
    val HOME_GRID_COLUMNS = intPreferencesKey("home_grid_columns")
    val HOME_GRID_ROWS = intPreferencesKey("home_grid_rows")
    val DRAWER_GRID_COLUMNS = intPreferencesKey("drawer_grid_columns")
    val DRAWER_STYLE = stringPreferencesKey("drawer_style")
    val DRAWER_BLUR_RADIUS_DP = intPreferencesKey("drawer_blur_radius_dp")
    val DRAWER_BACKGROUND_ALPHA = floatPreferencesKey("drawer_background_alpha")
    val SHOW_NOTIFICATION_BADGES = booleanPreferencesKey("show_notification_badges")
    val SHOW_BADGE_COUNT = booleanPreferencesKey("show_badge_count")
    val SHOW_BADGES_ON_HOME = booleanPreferencesKey("show_badges_on_home")
    val SHOW_BADGES_IN_DRAWER = booleanPreferencesKey("show_badges_in_drawer")
    val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
    val PLACED_WIDGETS_JSON = stringPreferencesKey("placed_widgets_json")
    val PLACED_SHORTCUTS_JSON = stringPreferencesKey("placed_shortcuts_json")
    val RECENT_APPS_JSON = stringPreferencesKey("recent_apps_json")
    val CUSTOM_LABELS_JSON = stringPreferencesKey("custom_labels_json")
    val CUSTOM_ICONS_JSON = stringPreferencesKey("custom_icons_json")
  }

  val data: Flow<StoredLauncherData> = context.serenoDataStore.data.map { prefs ->
    val homeCols = (prefs[Keys.HOME_GRID_COLUMNS] ?: LauncherGrid.DEFAULT_COLUMNS)
      .coerceIn(LauncherGrid.MIN_COLUMNS, LauncherGrid.MAX_COLUMNS)
    val homeRows = (prefs[Keys.HOME_GRID_ROWS] ?: LauncherGrid.DEFAULT_ROWS)
      .coerceIn(LauncherGrid.MIN_ROWS, LauncherGrid.MAX_ROWS)
    val drawerCols = (prefs[Keys.DRAWER_GRID_COLUMNS] ?: LauncherGrid.DEFAULT_DRAWER_COLUMNS)
      .coerceIn(LauncherGrid.MIN_DRAWER_COLUMNS, LauncherGrid.MAX_DRAWER_COLUMNS)
    val drawerStyle = prefs[Keys.DRAWER_STYLE]?.let { raw ->
      runCatching { DrawerStyle.valueOf(raw) }.getOrNull()
    } ?: DrawerStyle.GRID

    StoredLauncherData(
      settings = LauncherSettings(
        themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
          runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: ThemeMode.SYSTEM,
        use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: true,
        showClock = prefs[Keys.SHOW_CLOCK] ?: true,
        showAppLabels = prefs[Keys.SHOW_APP_LABELS] ?: true,
        selectedIconPackPackage = prefs[Keys.SELECTED_ICON_PACK]?.takeIf { it.isNotBlank() },
        drawerSwipeThresholdDp = (prefs[Keys.SWIPE_THRESHOLD_DP]
          ?: LauncherSettings.DEFAULT_SWIPE_THRESHOLD_DP)
          .coerceIn(
            LauncherSettings.MIN_SWIPE_THRESHOLD_DP,
            LauncherSettings.MAX_SWIPE_THRESHOLD_DP,
          ),
        wallpaperScrimAlpha = (prefs[Keys.WALLPAPER_SCRIM_ALPHA] ?: 0f).coerceIn(0f, 0.75f),
        hideStatusBarOnHome = prefs[Keys.HIDE_STATUS_BAR_ON_HOME] ?: false,
        swipeDownNotifications = prefs[Keys.SWIPE_DOWN_NOTIFICATIONS] ?: true,
        doubleTapToLock = prefs[Keys.DOUBLE_TAP_LOCK] ?: false,
        autoOpenKeyboard = prefs[Keys.AUTO_OPEN_KEYBOARD] ?: false,
        showRecentApps = prefs[Keys.SHOW_RECENT_APPS] ?: false,
        lockHiddenApps = prefs[Keys.LOCK_HIDDEN_APPS] ?: false,
        homeGridColumns = homeCols,
        homeGridRows = homeRows,
        drawerGridColumns = drawerCols,
        drawerStyle = drawerStyle,
        drawerBlurRadiusDp = (prefs[Keys.DRAWER_BLUR_RADIUS_DP]
          ?: LauncherSettings.DEFAULT_DRAWER_BLUR_DP)
          .coerceIn(LauncherSettings.MIN_DRAWER_BLUR_DP, LauncherSettings.MAX_DRAWER_BLUR_DP),
        drawerBackgroundAlpha = (prefs[Keys.DRAWER_BACKGROUND_ALPHA]
          ?: LauncherSettings.DEFAULT_DRAWER_ALPHA)
          .coerceIn(LauncherSettings.MIN_DRAWER_ALPHA, LauncherSettings.MAX_DRAWER_ALPHA),
        showNotificationBadges = prefs[Keys.SHOW_NOTIFICATION_BADGES] ?: false,
        showBadgeCount = prefs[Keys.SHOW_BADGE_COUNT] ?: true,
        showBadgesOnHome = prefs[Keys.SHOW_BADGES_ON_HOME] ?: true,
        showBadgesInDrawer = prefs[Keys.SHOW_BADGES_IN_DRAWER] ?: true,
      ),
      hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
      placedWidgets = parseWidgetsJson(prefs[Keys.PLACED_WIDGETS_JSON], homeCols, homeRows),
      placedShortcuts = parseShortcutsJson(prefs[Keys.PLACED_SHORTCUTS_JSON], homeCols, homeRows),
      recentComponents = parseStringListJson(prefs[Keys.RECENT_APPS_JSON]),
      customLabels = parseStringMapJson(prefs[Keys.CUSTOM_LABELS_JSON]),
      customIcons = parseCustomIconsJson(prefs[Keys.CUSTOM_ICONS_JSON]),
    )
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.serenoDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setUse24HourClock(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.USE_24H_CLOCK] = enabled }
  }

  suspend fun setShowClock(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.SHOW_CLOCK] = enabled }
  }

  suspend fun setShowAppLabels(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.SHOW_APP_LABELS] = enabled }
  }

  suspend fun setDrawerSwipeThresholdDp(dp: Int) {
    val clamped = dp.coerceIn(
      LauncherSettings.MIN_SWIPE_THRESHOLD_DP,
      LauncherSettings.MAX_SWIPE_THRESHOLD_DP,
    )
    context.serenoDataStore.edit { it[Keys.SWIPE_THRESHOLD_DP] = clamped }
  }

  suspend fun setWallpaperScrimAlpha(alpha: Float) {
    context.serenoDataStore.edit { it[Keys.WALLPAPER_SCRIM_ALPHA] = alpha.coerceIn(0f, 0.75f) }
  }

  suspend fun setHideStatusBarOnHome(hidden: Boolean) {
    context.serenoDataStore.edit { it[Keys.HIDE_STATUS_BAR_ON_HOME] = hidden }
  }

  suspend fun setDrawerBlurRadiusDp(dp: Int) {
    val clamped = dp.coerceIn(
      LauncherSettings.MIN_DRAWER_BLUR_DP,
      LauncherSettings.MAX_DRAWER_BLUR_DP,
    )
    context.serenoDataStore.edit { it[Keys.DRAWER_BLUR_RADIUS_DP] = clamped }
  }

  suspend fun setDrawerBackgroundAlpha(alpha: Float) {
    val clamped = alpha.coerceIn(
      LauncherSettings.MIN_DRAWER_ALPHA,
      LauncherSettings.MAX_DRAWER_ALPHA,
    )
    context.serenoDataStore.edit { it[Keys.DRAWER_BACKGROUND_ALPHA] = clamped }
  }

  suspend fun setShowNotificationBadges(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.SHOW_NOTIFICATION_BADGES] = enabled }
  }

  suspend fun setShowBadgeCount(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.SHOW_BADGE_COUNT] = enabled }
  }

  suspend fun setShowBadgesOnHome(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.SHOW_BADGES_ON_HOME] = enabled }
  }

  suspend fun setShowBadgesInDrawer(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.SHOW_BADGES_IN_DRAWER] = enabled }
  }

  suspend fun setSwipeDownNotifications(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.SWIPE_DOWN_NOTIFICATIONS] = enabled }
  }

  suspend fun setDoubleTapToLock(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.DOUBLE_TAP_LOCK] = enabled }
  }

  suspend fun setAutoOpenKeyboard(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.AUTO_OPEN_KEYBOARD] = enabled }
  }

  suspend fun setShowRecentApps(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.SHOW_RECENT_APPS] = enabled }
  }

  suspend fun setLockHiddenApps(enabled: Boolean) {
    context.serenoDataStore.edit { it[Keys.LOCK_HIDDEN_APPS] = enabled }
  }

  suspend fun setHomeGridColumns(columns: Int) {
    val clamped = columns.coerceIn(LauncherGrid.MIN_COLUMNS, LauncherGrid.MAX_COLUMNS)
    context.serenoDataStore.edit { it[Keys.HOME_GRID_COLUMNS] = clamped }
  }

  suspend fun setHomeGridRows(rows: Int) {
    val clamped = rows.coerceIn(LauncherGrid.MIN_ROWS, LauncherGrid.MAX_ROWS)
    context.serenoDataStore.edit { it[Keys.HOME_GRID_ROWS] = clamped }
  }

  suspend fun setDrawerGridColumns(columns: Int) {
    val clamped = columns.coerceIn(LauncherGrid.MIN_DRAWER_COLUMNS, LauncherGrid.MAX_DRAWER_COLUMNS)
    context.serenoDataStore.edit { it[Keys.DRAWER_GRID_COLUMNS] = clamped }
  }

  suspend fun setDrawerStyle(style: DrawerStyle) {
    context.serenoDataStore.edit { it[Keys.DRAWER_STYLE] = style.name }
  }

  suspend fun setSelectedIconPack(packageName: String?) {
    context.serenoDataStore.edit { prefs ->
      if (packageName.isNullOrBlank()) {
        prefs.remove(Keys.SELECTED_ICON_PACK)
      } else {
        prefs[Keys.SELECTED_ICON_PACK] = packageName
      }
    }
  }

  suspend fun setPackageHidden(packageName: String, hidden: Boolean) {
    context.serenoDataStore.edit { prefs ->
      val current = prefs[Keys.HIDDEN_PACKAGES]?.toMutableSet() ?: mutableSetOf()
      if (hidden) current.add(packageName) else current.remove(packageName)
      prefs[Keys.HIDDEN_PACKAGES] = current
    }
  }

  suspend fun savePlacedWidgets(widgets: List<PlacedWidget>) {
    context.serenoDataStore.edit { it[Keys.PLACED_WIDGETS_JSON] = encodeWidgetsJson(widgets) }
  }

  suspend fun savePlacedShortcuts(shortcuts: List<PlacedShortcut>) {
    context.serenoDataStore.edit { it[Keys.PLACED_SHORTCUTS_JSON] = encodeShortcutsJson(shortcuts) }
  }

  suspend fun saveRecentComponents(components: List<String>) {
    val array = JSONArray()
    components.take(MAX_RECENT_APPS).forEach { array.put(it) }
    context.serenoDataStore.edit { it[Keys.RECENT_APPS_JSON] = array.toString() }
  }

  suspend fun setCustomLabel(componentKey: String, customLabel: String?) {
    context.serenoDataStore.edit { prefs ->
      val map = parseStringMapJson(prefs[Keys.CUSTOM_LABELS_JSON]).toMutableMap()
      val trimmed = customLabel?.trim().orEmpty()
      if (trimmed.isEmpty()) map.remove(componentKey) else map[componentKey] = trimmed
      prefs[Keys.CUSTOM_LABELS_JSON] = encodeStringMapJson(map)
    }
  }

  suspend fun setCustomIcon(componentKey: String, override: CustomIconOverride?) {
    context.serenoDataStore.edit { prefs ->
      val map = parseCustomIconsJson(prefs[Keys.CUSTOM_ICONS_JSON]).toMutableMap()
      if (override == null) map.remove(componentKey) else map[componentKey] = override
      val obj = JSONObject()
      map.forEach { (k, v) -> obj.put(k, v.serialize()) }
      prefs[Keys.CUSTOM_ICONS_JSON] = obj.toString()
    }
  }

  private fun parseWidgetsJson(
    raw: String?,
    maxCols: Int,
    maxRows: Int,
  ): List<PlacedWidget> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          val spanX = obj.optInt("spanX", maxCols).coerceIn(1, maxCols)
          val spanY = obj.optInt("spanY", 2).coerceIn(1, maxRows)
          val col = obj.optInt("col", 0).coerceIn(0, maxCols - spanX)
          val row = obj.optInt("row", 0).coerceIn(0, maxRows - spanY)
          add(
            PlacedWidget(
              appWidgetId = obj.getInt("id"),
              providerComponent = obj.optString("provider", ""),
              label = obj.optString("label", ""),
              col = col,
              row = row,
              spanX = spanX,
              spanY = spanY,
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeWidgetsJson(widgets: List<PlacedWidget>): String {
    val array = JSONArray()
    widgets.forEach { w ->
      val spanX = w.spanX.coerceIn(1, LauncherGrid.MAX_COLUMNS)
      val spanY = w.spanY.coerceIn(1, LauncherGrid.MAX_ROWS)
      array.put(
        JSONObject().apply {
          put("id", w.appWidgetId)
          put("provider", w.providerComponent)
          put("label", w.label)
          put("col", w.col.coerceIn(0, LauncherGrid.MAX_COLUMNS - spanX))
          put("row", w.row.coerceIn(0, LauncherGrid.MAX_ROWS - spanY))
          put("spanX", spanX)
          put("spanY", spanY)
        }
      )
    }
    return array.toString()
  }

  private fun parseShortcutsJson(
    raw: String?,
    maxCols: Int,
    maxRows: Int,
  ): List<PlacedShortcut> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          add(
            PlacedShortcut(
              id = obj.getString("id"),
              packageName = obj.getString("pkg"),
              activityName = obj.getString("act"),
              col = obj.optInt("col", 0).coerceIn(0, maxCols - 1),
              row = obj.optInt("row", 0).coerceIn(0, maxRows - 1),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeShortcutsJson(shortcuts: List<PlacedShortcut>): String {
    val array = JSONArray()
    shortcuts.forEach { s ->
      array.put(
        JSONObject().apply {
          put("id", s.id)
          put("pkg", s.packageName)
          put("act", s.activityName)
          put("col", s.col.coerceIn(0, LauncherGrid.MAX_COLUMNS - 1))
          put("row", s.row.coerceIn(0, LauncherGrid.MAX_ROWS - 1))
        }
      )
    }
    return array.toString()
  }

  private fun parseStringListJson(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          val value = array.optString(i)
          if (value.isNotBlank()) add(value)
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun parseStringMapJson(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
      val obj = JSONObject(raw)
      val out = LinkedHashMap<String, String>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val v = obj.optString(k)
        if (v.isNotBlank()) out[k] = v
      }
      out
    }.getOrDefault(emptyMap())
  }

  private fun encodeStringMapJson(map: Map<String, String>): String {
    val obj = JSONObject()
    map.forEach { (k, v) -> obj.put(k, v) }
    return obj.toString()
  }

  private fun parseCustomIconsJson(raw: String?): Map<String, CustomIconOverride> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
      val obj = JSONObject(raw)
      val out = LinkedHashMap<String, CustomIconOverride>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        CustomIconOverride.deserialize(obj.optString(k))?.let { out[k] = it }
      }
      out
    }.getOrDefault(emptyMap())
  }

  companion object {
    const val MAX_RECENT_APPS = 8
  }
}
