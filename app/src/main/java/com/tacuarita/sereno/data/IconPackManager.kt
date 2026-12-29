package com.tacuarita.sereno.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest

/**
 * Discovers installed third-party launcher icon packs (ADW/Nova/Apex/Go/Lawnchair compatible),
 * parses appfilter.xml mappings, manages per-app icon overrides (pack drawable or picked image),
 * and caches resolved bitmaps in memory with fast background pre-warming.
 */
class IconPackManager(private val context: Context) {

  private val packageManager: PackageManager = context.packageManager

  private val iconPackIntents = listOf(
    "org.adw.launcher.THEMES",
    "com.novalauncher.THEME",
    "com.anddoes.launcher.THEME",
    "com.gau.go.launcherex.theme",
  )

  @Volatile private var activePackPackage: String? = null
  @Volatile private var activePackResources: Resources? = null
  @Volatile private var componentToDrawable: Map<String, String> = emptyMap()
  @Volatile private var customOverrides: Map<String, CustomIconOverride> = emptyMap()

  private val iconCache = LruCache<String, ImageBitmap>(512)

  fun setCustomOverrides(overrides: Map<String, CustomIconOverride>) {
    val previous = customOverrides
    if (previous == overrides) return
    customOverrides = overrides
    val changedKeys = HashSet<String>(previous.keys.size + overrides.keys.size)
    previous.forEach { (k, v) -> if (overrides[k] != v) changedKeys.add(k) }
    overrides.forEach { (k, v) -> if (previous[k] != v) changedKeys.add(k) }
    changedKeys.forEach { iconCache.remove(it) }
  }

  suspend fun discoverIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
    val found = linkedMapOf<String, IconPackInfo>()
    for (action in iconPackIntents) {
      val intent = Intent(action)
      val resolveInfos = queryIntentActivitiesCompat(intent)
      for (info in resolveInfos) {
        val pkg = info.activityInfo?.packageName ?: continue
        if (pkg == context.packageName || found.containsKey(pkg)) continue
        val label = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
          .ifEmpty { pkg }
        val preview = runCatching {
          info.loadIcon(packageManager).toImageBitmap(ICON_SIZE_PX)
        }.getOrNull()
        found[pkg] = IconPackInfo(
          packageName = pkg,
          label = label,
          previewIcon = preview,
        )
      }
    }
    found.values.sortedBy { it.label.lowercase() }
  }

  suspend fun applyIconPack(packageName: String?) = withContext(Dispatchers.IO) {
    val normalized = packageName?.takeIf { it.isNotBlank() }
    if (activePackPackage == normalized) return@withContext
    iconCache.evictAll()
    componentToDrawable = emptyMap()
    activePackResources = null
    activePackPackage = normalized

    if (normalized == null) return@withContext

    runCatching {
      val res = packageManager.getResourcesForApplication(normalized)
      val map = parseAppFilter(res, normalized)
      activePackResources = res
      componentToDrawable = map
    }.onFailure {
      activePackPackage = null
      activePackResources = null
      componentToDrawable = emptyMap()
    }
  }

  /** Pre-warms app icons in memory in parallel batches so the drawer opens with zero pop-in. */
  suspend fun preloadIcons(apps: List<AppItem>) = withContext(Dispatchers.IO) {
    val missing = apps.filter { iconCache.get(it.componentKey) == null }
    if (missing.isEmpty()) return@withContext
    val chunkSize = 8
    coroutineScope {
      missing.chunked(chunkSize).forEach { chunk ->
        chunk.map { app ->
          async(Dispatchers.IO) {
            loadIconInternal(app.componentKey, app.componentName)
          }
        }.awaitAll()
      }
    }
  }

  /** Lists drawable names from an installed icon pack for per-app icon picking. */
  suspend fun listPackDrawableNames(packPackage: String): List<String> = withContext(Dispatchers.IO) {
    val res = runCatching { packageManager.getResourcesForApplication(packPackage) }
      .getOrNull() ?: return@withContext emptyList()
    val names = LinkedHashSet<String>()

    val drawableXmlId = res.getIdentifier("drawable", "xml", packPackage)
    if (drawableXmlId != 0) {
      runCatching {
        val parser = res.getXml(drawableXmlId)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
          if (event == XmlPullParser.START_TAG && parser.name == "item") {
            val d = parser.getAttributeValue(null, "drawable")
            if (!d.isNullOrBlank()) names.add(d)
          }
          event = parser.next()
        }
        parser.close()
      }
    }

    if (names.isEmpty()) {
      parseAppFilter(res, packPackage).values.forEach { names.add(it) }
    }

    names.sorted()
  }

  suspend fun loadPackDrawable(packPackage: String, drawableName: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
      val cacheKey = "pack::$packPackage::$drawableName"
      iconCache.get(cacheKey)?.let { return@withContext it }
      val bmp = resolveDrawableFromSpecificPack(packPackage, drawableName)
        ?.let { runCatching { it.toImageBitmap(ICON_SIZE_PX) }.getOrNull() }
      if (bmp != null) iconCache.put(cacheKey, bmp)
      bmp
    }

  /** Copies a user-picked image URI into internal app storage scaled to icon dimensions. */
  suspend fun saveCustomIconImage(componentKey: String, uri: Uri): CustomIconOverride.ImageFile? =
    withContext(Dispatchers.IO) {
      runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
        val decoded = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
        val scaled = scaleBitmapDown(decoded, ICON_SIZE_PX)

        val dir = File(context.filesDir, "custom_icons").apply { mkdirs() }
        val hash = sha256Short(componentKey)
        val outFile = File(dir, "$hash.png")
        FileOutputStream(outFile).use { fos ->
          scaled.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()

        CustomIconOverride.ImageFile(outFile.absolutePath)
      }.getOrNull()
    }

  fun deleteCustomIconFile(override: CustomIconOverride?) {
    if (override is CustomIconOverride.ImageFile) {
      runCatching { File(override.absolutePath).delete() }
    }
  }

  fun invalidateComponent(componentKey: String) {
    iconCache.remove(componentKey)
  }

  fun getCachedIcon(componentKey: String): ImageBitmap? = iconCache.get(componentKey)

  fun getCachedIcon(componentName: ComponentName): ImageBitmap? {
    return iconCache.get("${componentName.packageName}/${componentName.className}")
  }

  suspend fun loadIcon(componentName: ComponentName): ImageBitmap? {
    val compKey = "${componentName.packageName}/${componentName.className}"
    iconCache.get(compKey)?.let { return it }
    return withContext(Dispatchers.IO) {
      loadIconInternal(compKey, componentName)
    }
  }

  suspend fun loadIcon(componentKey: String, componentName: ComponentName): ImageBitmap? {
    iconCache.get(componentKey)?.let { return it }
    return withContext(Dispatchers.IO) {
      loadIconInternal(componentKey, componentName)
    }
  }

  private fun loadIconInternal(compKey: String, componentName: ComponentName): ImageBitmap? {
    iconCache.get(compKey)?.let { return it }

    val override = customOverrides[compKey]
    val overrideBitmap = when (override) {
      is CustomIconOverride.PackDrawable -> {
        resolveDrawableFromSpecificPack(override.packPackage, override.drawableName)
          ?.let { runCatching { it.toImageBitmap(ICON_SIZE_PX) }.getOrNull() }
      }
      is CustomIconOverride.ImageFile -> {
        runCatching {
          val file = File(override.absolutePath)
          if (file.exists()) {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
          } else null
        }.getOrNull()
      }
      null -> null
    }

    val finalBitmap = overrideBitmap ?: run {
      val themedDrawable = resolveIconFromPack(componentName)
      val drawable = themedDrawable ?: runCatching {
        packageManager.getActivityIcon(componentName)
      }.getOrElse {
        runCatching {
          packageManager.getApplicationIcon(componentName.packageName)
        }.getOrNull()
      }
      drawable?.let { runCatching { it.toImageBitmap(ICON_SIZE_PX) }.getOrNull() }
    }

    if (finalBitmap != null) {
      iconCache.put(compKey, finalBitmap)
    }
    return finalBitmap
  }

  fun clearCache() {
    iconCache.evictAll()
  }

  private fun resolveDrawableFromSpecificPack(packPkg: String, drawableName: String): Drawable? {
    val res = if (packPkg == activePackPackage && activePackResources != null) {
      activePackResources
    } else {
      runCatching { packageManager.getResourcesForApplication(packPkg) }.getOrNull()
    } ?: return null

    val resId = res.getIdentifier(drawableName, "drawable", packPkg)
    if (resId == 0) return null
    return runCatching { res.getDrawable(resId, null) }.getOrNull()
  }

  private fun resolveIconFromPack(componentName: ComponentName): Drawable? {
    val packPkg = activePackPackage ?: return null
    val res = activePackResources ?: return null
    val exactKey = "ComponentInfo{${componentName.packageName}/${componentName.className}}"
    val shortKey = "ComponentInfo{${componentName.packageName}/${componentName.shortClassName}}"
    val drawableName = componentToDrawable[exactKey]
      ?: componentToDrawable[shortKey]
      ?: return null

    val resId = res.getIdentifier(drawableName, "drawable", packPkg)
    if (resId == 0) return null
    return runCatching { res.getDrawable(resId, null) }.getOrNull()
  }

  private fun parseAppFilter(res: Resources, packageName: String): Map<String, String> {
    val mappings = HashMap<String, String>()
    val xmlResId = res.getIdentifier("appfilter", "xml", packageName)
    if (xmlResId != 0) {
      val parser = runCatching { res.getXml(xmlResId) }.getOrNull()
      if (parser != null) {
        readAppFilterParser(parser, mappings)
        parser.close()
        if (mappings.isNotEmpty()) return mappings
      }
    }

    var stream: InputStream? = null
    try {
      stream = res.assets.open("appfilter.xml")
      val factory = XmlPullParserFactory.newInstance()
      val parser = factory.newPullParser()
      parser.setInput(stream, "UTF-8")
      readAppFilterParser(parser, mappings)
    } catch (_: Exception) {
      // Icon pack may omit assets/appfilter.xml
    } finally {
      runCatching { stream?.close() }
    }
    return mappings
  }

  private fun readAppFilterParser(parser: XmlPullParser, target: MutableMap<String, String>) {
    try {
      var event = parser.eventType
      while (event != XmlPullParser.END_DOCUMENT) {
        if (event == XmlPullParser.START_TAG && parser.name == "item") {
          val component = parser.getAttributeValue(null, "component")
          val drawable = parser.getAttributeValue(null, "drawable")
          if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
            target[component] = drawable
          }
        }
        event = parser.next()
      }
    } catch (_: Exception) {
      // Tolerate malformed entries inside third-party icon packs
    }
  }

  private fun queryIntentActivitiesCompat(intent: Intent) =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      packageManager.queryIntentActivities(
        intent,
        PackageManager.ResolveInfoFlags.of(0L),
      )
    } else {
      @Suppress("DEPRECATION")
      packageManager.queryIntentActivities(intent, 0)
    }

  private fun scaleBitmapDown(src: Bitmap, maxSizePx: Int): Bitmap {
    if (src.width <= maxSizePx && src.height <= maxSizePx) return src
    val scale = minOf(maxSizePx.toFloat() / src.width, maxSizePx.toFloat() / src.height)
    val w = (src.width * scale).toInt().coerceAtLeast(1)
    val h = (src.height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, w, h, true)
  }

  private fun sha256Short(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
    return digest.take(10).joinToString("") { "%02x".format(it) }
  }

  companion object {
    const val ICON_SIZE_PX = 144
  }
}

fun Drawable.toImageBitmap(maxSizePx: Int): ImageBitmap {
  if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
    val src = bitmap
    if (src.width <= maxSizePx && src.height <= maxSizePx) {
      return src.asImageBitmap()
    }
    val scale = minOf(maxSizePx.toFloat() / src.width, maxSizePx.toFloat() / src.height)
    val w = (src.width * scale).toInt().coerceAtLeast(1)
    val h = (src.height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, w, h, true).asImageBitmap()
  }

  val targetW = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
  val targetH = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
  val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(out)
  setBounds(0, 0, canvas.width, canvas.height)
  draw(canvas)
  return out.asImageBitmap()
}
