package com.tacuarita.sereno

import android.app.Activity
import android.content.Intent
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import com.tacuarita.sereno.data.AppItem
import com.tacuarita.sereno.data.IconPackManager
import com.tacuarita.sereno.data.LauncherUiState
import com.tacuarita.sereno.data.PlacedShortcut
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SwipeHomeTest {
  private val app = AppItem("test.app", "test.app.Main", "Test", "Test", 'T', false)
  private val pin = PlacedShortcut("pin", app.packageName, app.activityName, 0, 0)
  private val bounds = Rect(65, 230, 150, 315)

  @Suppress("DEPRECATION")
  private fun request(pinned: Boolean = true, hidden: Boolean = false, enabled: Boolean = true): RectF? {
    val controller = Robolectric.buildActivity(Activity::class.java).setup()
    val activity = controller.get()
    activity.window.decorView.layout(0, 0, 1080, 2424)
    val coordinator = SwipeHome(activity)
    coordinator.place(pin.id, bounds)
    coordinator.launched(app.componentName, if (pinned) pin.id else null)
    val state = LauncherUiState(
      allApps = listOf(app.copy(isHidden = hidden)),
      placedShortcuts = if (pinned) listOf(pin) else emptyList(),
    )
    var target: RectF? = null
    val callback = Message.obtain().apply {
      replyTo = Messenger(Handler(Looper.getMainLooper()) {
        target = it.data.getParcelable("gesture_nav_contract_icon_position")
        true
      })
    }
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
      .putExtra("gesture_nav_contract_v1", Bundle().apply {
        putParcelable(Intent.EXTRA_COMPONENT_NAME, app.componentName)
        putParcelable(Intent.EXTRA_USER, Process.myUserHandle())
        putParcelable("android.intent.extra.REMOTE_CALLBACK", callback)
        putBoolean("gesture_nav_contract_enable", enabled)
      })
    coordinator.receive(intent, state, IconPackManager(activity))
    shadowOf(Looper.getMainLooper()).idle()
    coordinator.clear()
    controller.pause().stop().destroy()
    return target
  }

  @Test fun pinnedShortcutGetsItsExactBounds() = assertEquals(RectF(bounds), request())

  @Test fun removedShortcutUsesBottomTarget() {
    val target = requireNotNull(request(pinned = false))
    assertTrue(target.top > bounds.bottom)
    assertEquals(540f, target.centerX(), 1f)
  }

  @Test fun hiddenAppsDoNotSendTargets() = assertNull(request(hidden = true))
  @Test fun disabledContractsAreIgnored() = assertNull(request(enabled = false))
}
