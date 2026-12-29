package com.tacuarita.sereno

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import android.os.UserHandle
import android.view.SurfaceControl
import android.view.View
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.asAndroidBitmap
import com.tacuarita.sereno.data.IconPackManager
import com.tacuarita.sereno.data.LauncherUiState

// Optional AOSP Launcher3 GestureNavContract v1. Other Home intents keep the platform transition.
internal class SwipeHome(private val activity: Activity) {
  var movingShortcut by mutableStateOf<String?>(null)
    private set
  private val positions = mutableMapOf<String, Rect>()
  private var lastApp: ComponentName? = null
  private var lastId: String? = null
  private var iconLayer: AutoCloseable? = null
  private val handler = Handler(Looper.getMainLooper())
  private val cleanup = Runnable { clear() }
  private var generation = 0

  fun place(id: String, bounds: Rect?) {
    if (bounds == null) positions.remove(id) else positions[id] = bounds
  }

  fun launched(app: ComponentName, shortcutId: String?) {
    clear()
    lastApp = app
    lastId = shortcutId
  }

  @Suppress("DEPRECATION")
  fun receive(intent: Intent, state: LauncherUiState, icons: IconPackManager) {
    if (Build.VERSION.SDK_INT < 30) return
    val app = lastApp ?: return
    lastApp = null
    runCatching {
      val request = intent.getBundleExtra("gesture_nav_contract_v1") ?: return
      intent.removeExtra("gesture_nav_contract_v1")
      val component = request.getParcelable<ComponentName>(Intent.EXTRA_COMPONENT_NAME) ?: return
      val enabled = request.getBoolean("gesture_nav_contract_enable", true)
      if (!enabled || component.packageName != app.packageName ||
          request.getParcelable<UserHandle>(Intent.EXTRA_USER) != Process.myUserHandle()) return
      val callback = request.getParcelable<Message>("android.intent.extra.REMOTE_CALLBACK") ?: return
      val remote = callback.replyTo ?: return
      val item = state.allApps.firstOrNull { it.componentName == app } ?: return
      if (item.isHidden) return
      val root = activity.window.decorView
      if (root.width <= 0 || root.height <= 0) return
      positions.keys.retainAll(state.placedShortcuts.map { it.id }.toSet())
      val pins = state.placedShortcuts.filter { it.componentName == app }
      val pin = pins.firstOrNull { it.id == lastId } ?: pins.firstOrNull()
      val pinned = positions[pin?.id]?.takeIf {
        !it.isEmpty && it.left >= 0 && it.top >= 0 && it.right <= root.width && it.bottom <= root.height
      }
      val density = root.resources.displayMetrics.density
      val size = (52 * density).toInt()
      val left = (root.width - size) / 2
      val bottom = root.height - (54 * density).toInt()
      val target = pinned ?: Rect(left, bottom - size, left + size, bottom)
      val token = ++generation
      val finish = Message.obtain().apply {
        replyTo = Messenger(Handler(Looper.getMainLooper()) {
          if (token == generation) clear()
          true
        })
      }
      fun send(surface: SurfaceControl?) {
        val reply = Message.obtain(callback)
        reply.data = Bundle().apply {
          putParcelable("gesture_nav_contract_icon_position", RectF(target))
          putParcelable("gesture_nav_contract_finish_callback", finish)
          if (surface != null) putParcelable("gesture_nav_contract_surface_control", surface)
        }
        remote.send(reply)
      }
      send(null)
      icons.getCachedIcon(app)?.let { image ->
        val content = activity.findViewById<FrameLayout>(android.R.id.content)
        iconLayer = IconLayer(content, target, image.asAndroidBitmap()) { control ->
          if (generation == token) {
            send(control)
            if (pinned != null) movingShortcut = pin?.id
          }
        }
      }
      handler.postDelayed(cleanup, 850)
    }.onFailure { clear() }
  }

  fun clear() {
    generation++
    movingShortcut = null
    handler.removeCallbacks(cleanup)
    iconLayer?.close()
    iconLayer = null
  }
}

// Only this disposable, icon-sized child layer is shared with the animation controller.
@RequiresApi(30)
private class IconLayer(
  private val parent: FrameLayout,
  bounds: Rect,
  private val bitmap: android.graphics.Bitmap,
  private val ready: (SurfaceControl) -> Unit,
) : AutoCloseable, SurfaceHolder.Callback {
  private val icon = SurfaceView(parent.context)

  init {
    icon.setZOrderOnTop(true)
    icon.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    icon.holder.setFormat(android.graphics.PixelFormat.TRANSLUCENT)
    icon.holder.addCallback(this)
    parent.addView(icon, FrameLayout.LayoutParams(
      bounds.width(), bounds.height(), android.view.Gravity.TOP or android.view.Gravity.LEFT,
    ).apply {
      leftMargin = bounds.left
      topMargin = bounds.top
    })
  }

  override fun surfaceCreated(holder: SurfaceHolder) {
    runCatching {
      val canvas = holder.lockHardwareCanvas() ?: return
      try {
        canvas.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        canvas.drawBitmap(bitmap, null, Rect(0, 0, canvas.width, canvas.height), null)
      } finally {
        holder.unlockCanvasAndPost(canvas)
      }
      ready(icon.surfaceControl)
    }.onFailure { icon.visibility = View.INVISIBLE }
  }

  override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) = Unit
  override fun surfaceDestroyed(holder: SurfaceHolder) = Unit

  override fun close() {
    icon.holder.removeCallback(this)
    parent.removeView(icon)
  }
}
