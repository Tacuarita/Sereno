package com.tacuarita.sereno.ui

import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tacuarita.sereno.data.ActiveSheet
import com.tacuarita.sereno.data.AppItem
import com.tacuarita.sereno.data.AppRepository
import com.tacuarita.sereno.data.AppSection
import com.tacuarita.sereno.data.CustomIconOverride
import com.tacuarita.sereno.data.DrawerMode
import com.tacuarita.sereno.data.DrawerStyle
import com.tacuarita.sereno.data.HomeEditTarget
import com.tacuarita.sereno.data.IconPackManager
import com.tacuarita.sereno.data.LauncherGrid
import com.tacuarita.sereno.data.LauncherPreferencesRepository
import com.tacuarita.sereno.data.LauncherUiState
import com.tacuarita.sereno.data.PlacedShortcut
import com.tacuarita.sereno.data.PlacedWidget
import com.tacuarita.sereno.data.ThemeMode
import com.tacuarita.sereno.service.SerenoAccessibilityService
import com.tacuarita.sereno.service.SerenoNotificationListenerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

  val iconPackManager = IconPackManager(application)
  val appRepository = AppRepository(application, iconPackManager)
  private val prefsRepository = LauncherPreferencesRepository(application)

  private val _uiState = MutableStateFlow(LauncherUiState())
  val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

  private var rawApps: List<AppItem> = emptyList()
  private var hiddenPackages: Set<String> = emptySet()
  private var recentComponents: List<String> = emptyList()
  private var customLabels: Map<String, String> = emptyMap()
  private var customIcons: Map<String, CustomIconOverride> = emptyMap()
  private var clockJob: Job? = null
  private var preloadJob: Job? = null
  private var reloadJob: Job? = null

  private var preferredDropCell: Pair<Int, Int>? = null

  init {
    observePreferences()
    observeNotifications()
    refreshClock()
    startClockTicker()
    refreshSystemStatuses()
  }

  private fun observeNotifications() {
    viewModelScope.launch {
      SerenoNotificationListenerService.unreadCounts.collect { counts ->
        _uiState.update { state ->
          if (state.unreadCounts == counts) state else state.copy(unreadCounts = counts)
        }
      }
    }
  }

  private fun observePreferences() {
    viewModelScope.launch {
      var initialized = false
      prefsRepository.data.collect { stored ->
        val previousState = _uiState.value
        val previousPack = previousState.settings.selectedIconPackPackage
        val previousUse24 = previousState.settings.use24HourClock
        val previousHidden = hiddenPackages
        val previousRecents = recentComponents
        val previousLabels = customLabels
        val previousOverrides = customIcons

        hiddenPackages = stored.hiddenPackages
        recentComponents = stored.recentComponents
        customLabels = stored.customLabels
        customIcons = stored.customIcons

        val packChanged = !initialized || previousPack != stored.settings.selectedIconPackPackage
        val overridesChanged = !initialized || previousOverrides != customIcons
        val labelsChanged = !initialized || previousLabels != customLabels
        val hiddenOrRecentsChanged = !initialized ||
          previousHidden != hiddenPackages ||
          previousRecents != recentComponents

        if (overridesChanged) {
          iconPackManager.setCustomOverrides(customIcons)
        }

        val cols = stored.settings.homeGridColumns
        val rows = stored.settings.homeGridRows

        _uiState.update { state ->
          state.copy(
            settings = stored.settings,
            placedWidgets = clampWidgetsToGrid(stored.placedWidgets, cols, rows),
            placedShortcuts = clampShortcutsToGrid(stored.placedShortcuts, cols, rows),
          )
        }

        if (packChanged) {
          iconPackManager.applyIconPack(stored.settings.selectedIconPackPackage)
          _uiState.update { it.copy(iconCacheVersion = it.iconCacheVersion + 1) }
        } else if (overridesChanged && initialized) {
          _uiState.update { it.copy(iconCacheVersion = it.iconCacheVersion + 1) }
        }

        if (!initialized || previousUse24 != stored.settings.use24HourClock) {
          refreshClock()
        }

        when {
          !initialized || rawApps.isEmpty() || labelsChanged -> reloadApps(preloadIcons = true)
          hiddenOrRecentsChanged -> applyAppFilter()
        }

        if (packChanged && initialized && rawApps.isNotEmpty()) {
          scheduleIconPreload(rawApps)
        }

        initialized = true
      }
    }
  }

  private fun clampWidgetsToGrid(
    widgets: List<PlacedWidget>,
    cols: Int,
    rows: Int,
  ): List<PlacedWidget> = widgets.map { w ->
    val spanX = w.spanX.coerceIn(1, cols)
    val spanY = w.spanY.coerceIn(1, rows)
    val c = w.col.coerceIn(0, cols - spanX)
    val r = w.row.coerceIn(0, rows - spanY)
    if (c == w.col && r == w.row && spanX == w.spanX && spanY == w.spanY) w
    else w.copy(col = c, row = r, spanX = spanX, spanY = spanY)
  }

  private fun clampShortcutsToGrid(
    shortcuts: List<PlacedShortcut>,
    cols: Int,
    rows: Int,
  ): List<PlacedShortcut> = shortcuts.map { s ->
    val c = s.col.coerceIn(0, cols - 1)
    val r = s.row.coerceIn(0, rows - 1)
    if (c == s.col && r == s.row) s else s.copy(col = c, row = r)
  }

  fun refreshSystemStatuses() {
    val app = getApplication<Application>()
    val isDefault = appRepository.isDefaultLauncher()
    val isLockEnabled = SerenoAccessibilityService.isEnabled(app)
    val isNotifAccessEnabled = SerenoNotificationListenerService.isEnabled(app)
    if (isNotifAccessEnabled) {
      SerenoNotificationListenerService.refreshNow()
    }
    _uiState.update { state ->
      if (
        state.isDefaultLauncher == isDefault &&
        state.isAccessibilityLockEnabled == isLockEnabled &&
        state.isNotificationAccessEnabled == isNotifAccessEnabled
      ) {
        state
      } else {
        state.copy(
          isDefaultLauncher = isDefault,
          isAccessibilityLockEnabled = isLockEnabled,
          isNotificationAccessEnabled = isNotifAccessEnabled,
        )
      }
    }
  }

  fun reloadApps(preloadIcons: Boolean = true) {
    reloadJob?.cancel()
    reloadJob = viewModelScope.launch {
      if (rawApps.isEmpty()) {
        _uiState.update { it.copy(isLoadingApps = true) }
      }
      // PackageManager can fail partway through a multi-parcel response during updates.
      val loaded = loadWithRetry {
        appRepository.loadLaunchableApps(hiddenPackages, customLabels, customIcons)
      }
      if (loaded == null) {
        _uiState.update { it.copy(isLoadingApps = false) }
        return@launch
      }
      rawApps = loaded
      applyAppFilter()
      _uiState.update { it.copy(isLoadingApps = false) }
      if (preloadIcons) {
        scheduleIconPreload(loaded)
      }
    }
  }

  private fun scheduleIconPreload(apps: List<AppItem>) {
    preloadJob?.cancel()
    preloadJob = viewModelScope.launch {
      iconPackManager.preloadIcons(apps)
    }
  }

  fun onPackagesChanged() {
    iconPackManager.clearCache()
    reloadApps(preloadIcons = true)
    _uiState.update { it.copy(iconCacheVersion = it.iconCacheVersion + 1) }
    if (_uiState.value.activeSheet is ActiveSheet.IconPackPicker ||
      _uiState.value.activeSheet is ActiveSheet.AppIconPicker
    ) {
      loadIconPacks()
    }
    if (_uiState.value.activeSheet is ActiveSheet.WidgetPicker) {
      loadWidgetProviders()
    }
    pruneMissingWidgets()
  }

  private fun pruneMissingWidgets() {
    val current = _uiState.value.placedWidgets
    if (current.isEmpty()) return
    val valid = current.filter { widget ->
      appRepository.getWidgetProviderInfo(widget.appWidgetId) != null ||
        appRepository.findWidgetProvider(widget.providerComponent) != null
    }
    if (valid.size != current.size) {
      viewModelScope.launch { prefsRepository.savePlacedWidgets(valid) }
    }
  }

  private fun startClockTicker() {
    clockJob?.cancel()
    clockJob = viewModelScope.launch {
      while (isActive) {
        val now = Calendar.getInstance()
        val secondsRemaining = 60 - now.get(Calendar.SECOND)
        delay((secondsRemaining * 1000L).coerceAtLeast(1000L))
        refreshClock()
      }
    }
  }

  fun refreshClock() {
    val use24 = _uiState.value.settings.use24HourClock
    val now = Calendar.getInstance()
    val pattern = if (use24) "HH:mm" else "h:mm"
    val formatted = SimpleDateFormat(pattern, Locale.getDefault()).format(now.time)
    _uiState.update { if (it.formattedTime == formatted) it else it.copy(formattedTime = formatted) }
  }

  private fun applyAppFilter() {
    val snapshotRaw = rawApps
    val snapshotHidden = hiddenPackages
    val snapshotRecents = recentComponents
    val snapshotLabels = customLabels
    val snapshotIcons = customIcons
    val query = _uiState.value.searchQuery.trim().lowercase(Locale.getDefault())

    val updatedAll = snapshotRaw.map { app ->
      val hidden = !app.isSelf && snapshotHidden.contains(app.packageName)
      val hasLabel = snapshotLabels.containsKey(app.componentKey)
      val hasIcon = snapshotIcons.containsKey(app.componentKey)
      if (app.isHidden == hidden && app.hasCustomLabel == hasLabel && app.hasCustomIcon == hasIcon) {
        app
      } else {
        app.copy(isHidden = hidden, hasCustomLabel = hasLabel, hasCustomIcon = hasIcon)
      }
    }

    val byKey = updatedAll.associateBy { it.componentKey }
    val recents = snapshotRecents.mapNotNull { key ->
      byKey[key]?.takeIf { !it.isHidden && !it.isSelf }
    }.take(6)

    val hiddenCount = updatedAll.count { it.isHidden }

    val visibleApps = if (query.isEmpty()) {
      updatedAll.filter { !it.isHidden }
    } else {
      updatedAll.filter {
        !it.isHidden && (
          it.label.lowercase(Locale.getDefault()).contains(query) ||
            it.defaultLabel.lowercase(Locale.getDefault()).contains(query)
          )
      }
    }

    val hiddenApps = if (query.isEmpty()) {
      updatedAll.filter { it.isHidden }
    } else {
      updatedAll.filter {
        it.isHidden && (
          it.label.lowercase(Locale.getDefault()).contains(query) ||
            it.defaultLabel.lowercase(Locale.getDefault()).contains(query)
          )
      }
    }

    _uiState.update { state ->
      state.copy(
        allApps = updatedAll,
        recentApps = recents,
        visibleApps = visibleApps,
        hiddenApps = hiddenApps,
        visibleSections = groupAppsAlphabetically(visibleApps),
        hiddenSections = groupAppsAlphabetically(hiddenApps),
        hiddenCount = hiddenCount,
      )
    }
  }

  private fun groupAppsAlphabetically(apps: List<AppItem>): List<AppSection> {
    if (apps.isEmpty()) return emptyList()
    val grouped = LinkedHashMap<Char, MutableList<AppItem>>()
    for (app in apps) {
      grouped.getOrPut(app.sectionKey) { mutableListOf() }.add(app)
    }
    return grouped.entries.map { (letter, items) ->
      AppSection(letter = letter, apps = items)
    }
  }

  fun recordAppLaunch(componentKey: String) {
    val updated = (listOf(componentKey) + recentComponents.filterNot { it == componentKey })
      .take(LauncherPreferencesRepository.MAX_RECENT_APPS)
    if (updated == recentComponents) return
    recentComponents = updated
    applyAppFilter()
    viewModelScope.launch { prefsRepository.saveRecentComponents(updated) }
  }

  fun openDrawer(mode: DrawerMode = DrawerMode.VISIBLE) {
    _uiState.update {
      if (it.isDrawerOpen && it.drawerMode == mode && it.searchQuery.isEmpty() && it.editTarget == null) {
        it
      } else {
        it.copy(
          isDrawerOpen = true,
          drawerMode = mode,
          searchQuery = "",
          editTarget = null,
        )
      }
    }
    if (_uiState.value.searchQuery.isNotEmpty()) {
      applyAppFilter()
    }
  }

  fun closeDrawer() {
    val hadQuery = _uiState.value.searchQuery.isNotEmpty()
    _uiState.update {
      it.copy(
        isDrawerOpen = false,
        searchQuery = "",
        drawerMode = DrawerMode.VISIBLE,
      )
    }
    if (hadQuery) {
      applyAppFilter()
    }
  }

  fun setDrawerMode(mode: DrawerMode) {
    val hadQuery = _uiState.value.searchQuery.isNotEmpty()
    _uiState.update { it.copy(drawerMode = mode, searchQuery = "") }
    if (hadQuery) {
      applyAppFilter()
    }
  }

  fun updateSearchQuery(query: String) {
    if (_uiState.value.searchQuery == query) return
    _uiState.update { it.copy(searchQuery = query) }
    applyAppFilter()
  }

  fun setPreferredDropCell(col: Int, row: Int) {
    val cols = _uiState.value.settings.homeGridColumns
    val rows = _uiState.value.settings.homeGridRows
    preferredDropCell = col.coerceIn(0, cols - 1) to row.coerceIn(0, rows - 1)
  }

  fun openSheet(sheet: ActiveSheet) {
    _uiState.update { it.copy(activeSheet = sheet) }
    when (sheet) {
      is ActiveSheet.IconPackPicker,
      is ActiveSheet.AppIconPicker,
      -> loadIconPacks()
      is ActiveSheet.WidgetPicker -> {
        _uiState.update { it.copy(widgetSearchQuery = "") }
        loadWidgetProviders()
      }
      is ActiveSheet.Settings -> refreshSystemStatuses()
      else -> Unit
    }
  }

  fun dismissSheet() {
    _uiState.update { it.copy(activeSheet = ActiveSheet.None, widgetSearchQuery = "") }
  }

  fun loadIconPacks() {
    viewModelScope.launch {
      val packs = iconPackManager.discoverIconPacks()
      _uiState.update { it.copy(iconPacks = packs) }
    }
  }

  fun selectIconPack(packageName: String?) {
    viewModelScope.launch {
      prefsRepository.setSelectedIconPack(packageName)
    }
  }

  fun renameApp(componentKey: String, newName: String?) {
    val trimmed = newName?.trim().orEmpty()
    val updatedMap = customLabels.toMutableMap().apply {
      if (trimmed.isEmpty()) remove(componentKey) else put(componentKey, trimmed)
    }
    customLabels = updatedMap
    viewModelScope.launch {
      prefsRepository.setCustomLabel(componentKey, trimmed.ifEmpty { null })
      reloadApps(preloadIcons = false)
    }
  }

  fun setAppIconFromPack(componentKey: String, packPackage: String, drawableName: String) {
    val previous = customIcons[componentKey]
    val override = CustomIconOverride.PackDrawable(packPackage, drawableName)
    iconPackManager.deleteCustomIconFile(previous)
    val updatedMap = customIcons.toMutableMap().apply { put(componentKey, override) }
    customIcons = updatedMap
    iconPackManager.setCustomOverrides(customIcons)
    iconPackManager.invalidateComponent(componentKey)
    _uiState.update { it.copy(iconCacheVersion = it.iconCacheVersion + 1) }
    viewModelScope.launch {
      prefsRepository.setCustomIcon(componentKey, override)
      withContext(Dispatchers.IO) {
        rawApps.firstOrNull { it.componentKey == componentKey }?.let { app ->
          iconPackManager.loadIcon(app.componentKey, app.componentName)
        }
      }
      applyAppFilter()
    }
  }

  fun setAppIconFromPhoto(componentKey: String, uri: Uri, onComplete: (Boolean) -> Unit) {
    viewModelScope.launch {
      val previous = customIcons[componentKey]
      val saved = iconPackManager.saveCustomIconImage(componentKey, uri)
      if (saved != null) {
        if (previous != saved) iconPackManager.deleteCustomIconFile(previous)
        val updatedMap = customIcons.toMutableMap().apply { put(componentKey, saved) }
        customIcons = updatedMap
        iconPackManager.setCustomOverrides(customIcons)
        iconPackManager.invalidateComponent(componentKey)
        prefsRepository.setCustomIcon(componentKey, saved)
        rawApps.firstOrNull { it.componentKey == componentKey }?.let { app ->
          iconPackManager.loadIcon(app.componentKey, app.componentName)
        }
        applyAppFilter()
        _uiState.update { it.copy(iconCacheVersion = it.iconCacheVersion + 1) }
        onComplete(true)
      } else {
        onComplete(false)
      }
    }
  }

  fun resetAppIcon(componentKey: String) {
    val previous = customIcons[componentKey]
    iconPackManager.deleteCustomIconFile(previous)
    val updatedMap = customIcons.toMutableMap().apply { remove(componentKey) }
    customIcons = updatedMap
    iconPackManager.setCustomOverrides(customIcons)
    iconPackManager.invalidateComponent(componentKey)
    _uiState.update { it.copy(iconCacheVersion = it.iconCacheVersion + 1) }
    viewModelScope.launch {
      prefsRepository.setCustomIcon(componentKey, null)
      rawApps.firstOrNull { it.componentKey == componentKey }?.let { app ->
        iconPackManager.loadIcon(app.componentKey, app.componentName)
      }
      applyAppFilter()
    }
  }

  fun loadWidgetProviders() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingWidgets = true) }
      val groups = appRepository.loadInstalledWidgetGroups()
      _uiState.update { it.copy(widgetGroups = groups, isLoadingWidgets = false) }
    }
  }

  fun updateWidgetSearchQuery(query: String) {
    _uiState.update { it.copy(widgetSearchQuery = query) }
  }

  fun setAppHidden(packageName: String, hidden: Boolean) {
    if (packageName == getApplication<Application>().packageName) return
    val nextHidden = hiddenPackages.toMutableSet().apply {
      if (hidden) add(packageName) else remove(packageName)
    }
    hiddenPackages = nextHidden
    applyAppFilter()
    viewModelScope.launch {
      prefsRepository.setPackageHidden(packageName, hidden)
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { prefsRepository.setThemeMode(mode) }
  }

  fun setUse24HourClock(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setUse24HourClock(enabled) }
  }

  fun setShowClock(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setShowClock(enabled) }
  }

  fun setShowAppLabels(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setShowAppLabels(enabled) }
  }

  fun setDrawerSwipeThresholdDp(dp: Int) {
    viewModelScope.launch { prefsRepository.setDrawerSwipeThresholdDp(dp) }
  }

  fun setWallpaperScrimAlpha(alpha: Float) {
    viewModelScope.launch { prefsRepository.setWallpaperScrimAlpha(alpha) }
  }

  fun setHideStatusBarOnHome(hidden: Boolean) {
    viewModelScope.launch { prefsRepository.setHideStatusBarOnHome(hidden) }
  }

  fun setDrawerBlurRadiusDp(dp: Int) {
    viewModelScope.launch { prefsRepository.setDrawerBlurRadiusDp(dp) }
  }

  fun setDrawerBackgroundAlpha(alpha: Float) {
    viewModelScope.launch { prefsRepository.setDrawerBackgroundAlpha(alpha) }
  }

  fun setShowNotificationBadges(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setShowNotificationBadges(enabled) }
  }

  fun setShowBadgeCount(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setShowBadgeCount(enabled) }
  }

  fun setShowBadgesOnHome(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setShowBadgesOnHome(enabled) }
  }

  fun setShowBadgesInDrawer(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setShowBadgesInDrawer(enabled) }
  }

  fun setSwipeDownNotifications(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setSwipeDownNotifications(enabled) }
  }

  fun setDoubleTapToLock(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setDoubleTapToLock(enabled) }
  }

  fun setAutoOpenKeyboard(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setAutoOpenKeyboard(enabled) }
  }

  fun setShowRecentApps(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setShowRecentApps(enabled) }
  }

  fun setLockHiddenApps(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setLockHiddenApps(enabled) }
  }

  fun setHomeGridColumns(columns: Int) {
    val clamped = columns.coerceIn(LauncherGrid.MIN_COLUMNS, LauncherGrid.MAX_COLUMNS)
    viewModelScope.launch { prefsRepository.setHomeGridColumns(clamped) }
  }

  fun setHomeGridRows(rows: Int) {
    val clamped = rows.coerceIn(LauncherGrid.MIN_ROWS, LauncherGrid.MAX_ROWS)
    viewModelScope.launch { prefsRepository.setHomeGridRows(clamped) }
  }

  fun setDrawerGridColumns(columns: Int) {
    val clamped = columns.coerceIn(LauncherGrid.MIN_DRAWER_COLUMNS, LauncherGrid.MAX_DRAWER_COLUMNS)
    viewModelScope.launch { prefsRepository.setDrawerGridColumns(clamped) }
  }

  fun setDrawerStyle(style: DrawerStyle) {
    viewModelScope.launch { prefsRepository.setDrawerStyle(style) }
  }

  fun enterWidgetEditMode(appWidgetId: Int) {
    _uiState.update { it.copy(editTarget = HomeEditTarget.Widget(appWidgetId)) }
  }

  fun enterShortcutEditMode(shortcutId: String) {
    _uiState.update { it.copy(editTarget = HomeEditTarget.Shortcut(shortcutId)) }
  }

  fun exitHomeEditMode() {
    if (_uiState.value.editTarget == null) return
    _uiState.update { it.copy(editTarget = null) }
  }

  private fun isAreaOccupied(
    col: Int,
    row: Int,
    spanX: Int,
    spanY: Int,
    ignoreWidgetId: Int? = null,
    ignoreShortcutId: String? = null,
  ): Boolean {
    val hitsWidget = _uiState.value.placedWidgets
      .filterNot { it.appWidgetId == ignoreWidgetId }
      .any { it.overlaps(col, row, spanX, spanY) }
    if (hitsWidget) return true
    return _uiState.value.placedShortcuts
      .filterNot { it.id == ignoreShortcutId }
      .any { it.overlaps(col, row, spanX, spanY) }
  }

  fun canPlaceWidgetAt(
    appWidgetId: Int,
    col: Int,
    row: Int,
    spanX: Int,
    spanY: Int,
  ): Boolean {
    val cols = _uiState.value.settings.homeGridColumns
    val rows = _uiState.value.settings.homeGridRows
    if (col < 0 || row < 0 || spanX < 1 || spanY < 1) return false
    if (col + spanX > cols || row + spanY > rows) return false
    return !isAreaOccupied(col, row, spanX, spanY, ignoreWidgetId = appWidgetId)
  }

  fun canPlaceShortcutAt(shortcutId: String, col: Int, row: Int): Boolean {
    val cols = _uiState.value.settings.homeGridColumns
    val rows = _uiState.value.settings.homeGridRows
    if (col !in 0 until cols || row !in 0 until rows) return false
    return !isAreaOccupied(col, row, 1, 1, ignoreShortcutId = shortcutId)
  }

  fun addPlacedWidget(appWidgetId: Int, info: AppWidgetProviderInfo) {
    val current = _uiState.value.placedWidgets
    if (current.any { it.appWidgetId == appWidgetId }) return

    val cols = _uiState.value.settings.homeGridColumns
    val rows = _uiState.value.settings.homeGridRows
    val label = runCatching { info.loadLabel(getApplication<Application>().packageManager) }
      .getOrNull().orEmpty()
    val (rawSpanX, rawSpanY) = appRepository.estimateCellSpan(info)
    val spanX = rawSpanX.coerceIn(1, cols)
    val spanY = rawSpanY.coerceIn(1, rows)

    val preferred = preferredDropCell
    preferredDropCell = null

    val placement = findBestPlacement(
      cols = cols,
      rows = rows,
      spanX = spanX,
      spanY = spanY,
      preferredCol = (preferred?.first ?: 0).coerceIn(0, cols - 1),
      preferredRow = (preferred?.second ?: 0).coerceIn(0, rows - 1),
    )

    val updated = current + PlacedWidget(
      appWidgetId = appWidgetId,
      providerComponent = info.provider.flattenToString(),
      label = label,
      col = placement.col,
      row = placement.row,
      spanX = placement.spanX,
      spanY = placement.spanY,
    )
    _uiState.update { it.copy(placedWidgets = updated, activeSheet = ActiveSheet.None) }
    viewModelScope.launch { prefsRepository.savePlacedWidgets(updated) }
  }

  fun pinShortcutToHome(app: AppItem): Boolean {
    val cols = _uiState.value.settings.homeGridColumns
    val rows = _uiState.value.settings.homeGridRows
    val preferred = preferredDropCell
    preferredDropCell = null

    val freeCell = findFirstFreeSingleCell(
      cols = cols,
      rows = rows,
      preferredCol = (preferred?.first ?: 0).coerceIn(0, cols - 1),
      preferredRow = (preferred?.second ?: 0).coerceIn(0, rows - 1),
    ) ?: return false

    val shortcut = PlacedShortcut(
      id = UUID.randomUUID().toString(),
      packageName = app.packageName,
      activityName = app.activityName,
      col = freeCell.first,
      row = freeCell.second,
    )
    val updated = _uiState.value.placedShortcuts + shortcut
    _uiState.update { it.copy(placedShortcuts = updated) }
    viewModelScope.launch { prefsRepository.savePlacedShortcuts(updated) }
    return true
  }

  fun moveShortcut(shortcutId: String, col: Int, row: Int): Boolean {
    val cols = _uiState.value.settings.homeGridColumns
    val rows = _uiState.value.settings.homeGridRows
    val c = col.coerceIn(0, cols - 1)
    val r = row.coerceIn(0, rows - 1)
    if (!canPlaceShortcutAt(shortcutId, c, r)) return false
    val current = _uiState.value.placedShortcuts.firstOrNull { it.id == shortcutId } ?: return false
    if (current.col == c && current.row == r) return true
    val updated = _uiState.value.placedShortcuts.map { s ->
      if (s.id == shortcutId) s.copy(col = c, row = r) else s
    }
    _uiState.update { it.copy(placedShortcuts = updated) }
    viewModelScope.launch { prefsRepository.savePlacedShortcuts(updated) }
    return true
  }

  fun removeShortcut(shortcutId: String) {
    val updated = _uiState.value.placedShortcuts.filterNot { it.id == shortcutId }
    _uiState.update {
      it.copy(
        placedShortcuts = updated,
        editTarget = if (it.editingShortcutId == shortcutId) null else it.editTarget,
      )
    }
    viewModelScope.launch { prefsRepository.savePlacedShortcuts(updated) }
  }

  fun removePlacedWidget(appWidgetId: Int) {
    val updated = _uiState.value.placedWidgets.filterNot { it.appWidgetId == appWidgetId }
    _uiState.update {
      it.copy(
        placedWidgets = updated,
        editTarget = if (it.editingWidgetId == appWidgetId) null else it.editTarget,
      )
    }
    viewModelScope.launch { prefsRepository.savePlacedWidgets(updated) }
  }

  fun updateWidgetPlacement(
    appWidgetId: Int,
    col: Int,
    row: Int,
    spanX: Int,
    spanY: Int,
  ): Boolean {
    val cols = _uiState.value.settings.homeGridColumns
    val rows = _uiState.value.settings.homeGridRows
    val clampedSpanX = spanX.coerceIn(1, cols)
    val clampedSpanY = spanY.coerceIn(1, rows)
    val clampedCol = col.coerceIn(0, cols - clampedSpanX)
    val clampedRow = row.coerceIn(0, rows - clampedSpanY)

    if (!canPlaceWidgetAt(appWidgetId, clampedCol, clampedRow, clampedSpanX, clampedSpanY)) {
      return false
    }

    val current = _uiState.value.placedWidgets.firstOrNull { it.appWidgetId == appWidgetId } ?: return false
    if (current.col == clampedCol && current.row == clampedRow &&
      current.spanX == clampedSpanX && current.spanY == clampedSpanY
    ) {
      return true
    }

    val updated = _uiState.value.placedWidgets.map { w ->
      if (w.appWidgetId == appWidgetId) {
        w.copy(
          col = clampedCol,
          row = clampedRow,
          spanX = clampedSpanX,
          spanY = clampedSpanY,
        )
      } else {
        w
      }
    }
    _uiState.update { it.copy(placedWidgets = updated) }
    viewModelScope.launch { prefsRepository.savePlacedWidgets(updated) }
    return true
  }

  private data class GridRect(val col: Int, val row: Int, val spanX: Int, val spanY: Int)

  private fun findFirstFreeSingleCell(
    cols: Int,
    rows: Int,
    preferredCol: Int,
    preferredRow: Int,
  ): Pair<Int, Int>? {
    if (!isAreaOccupied(preferredCol, preferredRow, 1, 1)) {
      return preferredCol to preferredRow
    }
    val candidates = mutableListOf<Pair<Int, Int>>()
    for (r in 0 until rows) {
      for (c in 0 until cols) {
        if (!isAreaOccupied(c, r, 1, 1)) {
          candidates.add(c to r)
        }
      }
    }
    return candidates.minByOrNull {
      kotlin.math.abs(it.first - preferredCol) + kotlin.math.abs(it.second - preferredRow)
    }
  }

  private fun findBestPlacement(
    cols: Int,
    rows: Int,
    spanX: Int,
    spanY: Int,
    preferredCol: Int,
    preferredRow: Int,
  ): GridRect {
    val startCol = preferredCol.coerceIn(0, cols - spanX)
    val startRow = preferredRow.coerceIn(0, rows - spanY)
    if (!isAreaOccupied(startCol, startRow, spanX, spanY)) {
      return GridRect(startCol, startRow, spanX, spanY)
    }

    val candidates = mutableListOf<GridRect>()
    for (r in 0..(rows - spanY)) {
      for (c in 0..(cols - spanX)) {
        if (!isAreaOccupied(c, r, spanX, spanY)) {
          candidates.add(GridRect(c, r, spanX, spanY))
        }
      }
    }
    if (candidates.isNotEmpty()) {
      return candidates.minBy {
        kotlin.math.abs(it.col - preferredCol) + kotlin.math.abs(it.row - preferredRow)
      }
    }

    for (sy in spanY downTo 1) {
      for (sx in spanX downTo 1) {
        for (r in 0..(rows - sy)) {
          for (c in 0..(cols - sx)) {
            if (!isAreaOccupied(c, r, sx, sy)) {
              return GridRect(c, r, sx, sy)
            }
          }
        }
      }
    }

    return GridRect(startCol, startRow, spanX, spanY)
  }

  override fun onCleared() {
    clockJob?.cancel()
    preloadJob?.cancel()
    super.onCleared()
  }
}


internal suspend fun <T> loadWithRetry(load: suspend () -> T): T? {
  repeat(3) { attempt ->
    try {
      return load()
    } catch (failure: android.os.BadParcelableException) {
      if (attempt == 2) return null
      kotlinx.coroutines.delay(200L shl attempt)
    }
  }
  return null
}
