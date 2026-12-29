package com.tacuarita.sereno.data

import android.app.KeyguardManager
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

class AppRepository(
  private val context: Context,
  val iconPackManager: IconPackManager,
) {
  private val packageManager: PackageManager = context.packageManager
  private val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)

  suspend fun loadLaunchableApps(
    hiddenPackages: Set<String>,
    customLabels: Map<String, String>,
    customIcons: Map<String, CustomIconOverride>,
  ): List<AppItem> = withContext(Dispatchers.IO) {
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      packageManager.queryIntentActivities(
        launcherIntent,
        PackageManager.ResolveInfoFlags.of(0L),
      )
    } else {
      @Suppress("DEPRECATION")
      packageManager.queryIntentActivities(launcherIntent, 0)
    }

    val collator = Collator.getInstance(Locale.getDefault()).apply {
      strength = Collator.PRIMARY
    }

    val seen = HashSet<String>()
    resolved.mapNotNull { info ->
      val actInfo = info.activityInfo ?: return@mapNotNull null
      val key = "${actInfo.packageName}/${actInfo.name}"
      if (!seen.add(key)) return@mapNotNull null

      val defaultLabel = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
        .ifEmpty { actInfo.packageName }
      val customLabel = customLabels[key]?.takeIf { it.isNotBlank() }
      val displayLabel = customLabel ?: defaultLabel

      val sectionChar = displayLabel.firstOrNull()?.uppercaseChar()?.let { ch ->
        if (ch in 'A'..'Z') ch else '#'
      } ?: '#'

      val isSelf = actInfo.packageName == context.packageName
      AppItem(
        packageName = actInfo.packageName,
        activityName = actInfo.name,
        defaultLabel = defaultLabel,
        label = displayLabel,
        sectionKey = sectionChar,
        isHidden = !isSelf && hiddenPackages.contains(actInfo.packageName),
        isSelf = isSelf,
        hasCustomLabel = customLabel != null,
        hasCustomIcon = customIcons.containsKey(key),
      )
    }.sortedWith { a, b ->
      when {
        a.sectionKey == '#' && b.sectionKey != '#' -> 1
        a.sectionKey != '#' && b.sectionKey == '#' -> -1
        else -> collator.compare(a.label, b.label)
      }
    }
  }

  suspend fun loadInstalledWidgetGroups(): List<WidgetAppGroup> = withContext(Dispatchers.IO) {
    val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())
    val grouped = LinkedHashMap<String, MutableList<WidgetProviderOption>>()
    val appIcons = HashMap<String, androidx.compose.ui.graphics.ImageBitmap?>()
    val appLabels = HashMap<String, String>()

    for (provider in providers) {
      val pkg = provider.provider.packageName
      if (pkg == context.packageName) continue

      val appLabel = appLabels.getOrPut(pkg) {
        runCatching {
          val appInfo = packageManager.getApplicationInfo(pkg, 0)
          packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(pkg)
      }

      val appIcon = appIcons.getOrPut(pkg) {
        runCatching {
          packageManager.getApplicationIcon(pkg).toImageBitmap(96)
        }.getOrNull()
      }

      val providerLabel = runCatching {
        provider.loadLabel(packageManager)
      }.getOrNull()?.takeIf { it.isNotBlank() } ?: appLabel

      val previewBitmap = runCatching {
        provider.loadPreviewImage(context, context.resources.displayMetrics.densityDpi)
          ?.toImageBitmap(420)
      }.getOrNull()

      val (spanW, spanH) = estimateCellSpan(provider)

      grouped.getOrPut(pkg) { mutableListOf() }.add(
        WidgetProviderOption(
          appLabel = appLabel,
          providerLabel = providerLabel,
          info = provider,
          spanWidth = spanW,
          spanHeight = spanH,
          previewBitmap = previewBitmap,
          appIconBitmap = appIcon,
        )
      )
    }

    grouped.entries
      .map { (pkg, options) ->
        WidgetAppGroup(
          appLabel = appLabels[pkg] ?: pkg,
          appIconBitmap = appIcons[pkg],
          providers = options.sortedBy { it.providerLabel.lowercase() },
        )
      }
      .sortedBy { it.appLabel.lowercase() }
  }

  fun findWidgetProvider(providerComponent: String): AppWidgetProviderInfo? {
    val component = ComponentName.unflattenFromString(providerComponent) ?: return null
    return runCatching {
      appWidgetManager.installedProviders.firstOrNull { it.provider == component }
    }.getOrNull()
  }

  fun getWidgetProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? =
    runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()

  fun estimateCellSpan(info: AppWidgetProviderInfo): Pair<Int, Int> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val w = info.targetCellWidth
      val h = info.targetCellHeight
      if (w > 0 && h > 0) return w to h
    }
    val w = ((info.minWidth + 30) / 70).coerceIn(1, 5)
    val h = ((info.minHeight + 30) / 70).coerceIn(1, 6)
    return w to h
  }

  fun launchComponent(
    componentName: ComponentName,
    activity: android.app.Activity,
    bounds: android.graphics.Rect?,
  ): Boolean {
    return runCatching {
      val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        component = componentName
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
      }
      intent.sourceBounds = bounds
      val options = bounds?.let {
        android.app.ActivityOptions.makeScaleUpAnimation(
          activity.window.decorView, it.left, it.top, it.width(), it.height(),
        ).toBundle()
      }
      activity.startActivity(intent, options)
      true
    }.getOrDefault(false)
  }

  fun openAppInfo(packageName: String) {
    runCatching {
      val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    }
  }

  fun requestUninstall(packageName: String) {
    runCatching {
      val intent = Intent(Intent.ACTION_DELETE).apply {
        data = Uri.fromParts("package", packageName, null)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    }
  }

  fun openClockApp() {
    runCatching {
      val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    }
  }

  fun openWallpaperChooser(title: String) {
    val picker = Intent(Intent.ACTION_SET_WALLPAPER)
    val chooser = Intent.createChooser(picker, title).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching {
      context.startActivity(chooser)
    }.onFailure {
      runCatching {
        context.startActivity(
          Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
          }
        )
      }
    }
  }

  @Suppress("WrongConstant", "PrivateApi")
  fun expandNotificationShade() {
    runCatching {
      val service = context.getSystemService("statusbar") ?: return
      val statusBarManager = Class.forName("android.app.StatusBarManager")
      val expand = statusBarManager.getMethod("expandNotificationsPanel")
      expand.invoke(service)
    }
  }

  fun isDeviceSecure(): Boolean {
    val km = context.getSystemService(KeyguardManager::class.java)
    return km?.isDeviceSecure == true
  }

  fun isDefaultLauncher(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
    } else {
      val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
      val resolve = packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
      resolve?.activityInfo?.packageName == context.packageName
    }
  }

  fun createDefaultLauncherIntent(): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
        roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
      } else {
        Intent(Settings.ACTION_HOME_SETTINGS)
      }
    } else {
      Intent(Settings.ACTION_HOME_SETTINGS)
    }
  }
}
