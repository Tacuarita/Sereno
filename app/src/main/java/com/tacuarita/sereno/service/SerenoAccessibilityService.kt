package com.tacuarita.sereno.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * Minimal AccessibilityService used strictly to trigger the system lock screen
 * on double-tap when the user opts in via Sereno Settings.
 */
class SerenoAccessibilityService : AccessibilityService() {

  override fun onServiceConnected() {
    super.onServiceConnected()
    instance = this
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

  override fun onInterrupt() = Unit

  override fun onUnbind(intent: Intent?): Boolean {
    if (instance === this) instance = null
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    if (instance === this) instance = null
    super.onDestroy()
  }

  fun performLockScreen(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
    } else {
      false
    }
  }

  companion object {
    @Volatile
    private var instance: SerenoAccessibilityService? = null

    fun isEnabled(context: Context): Boolean {
      if (instance != null) return true
      val enabledServices = runCatching {
        Settings.Secure.getString(
          context.contentResolver,
          Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        )
      }.getOrNull().orEmpty()
      val expected = "${context.packageName}/${SerenoAccessibilityService::class.java.name}"
      return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun lockScreen(): Boolean = instance?.performLockScreen() == true

    fun openAccessibilitySettingsIntent(): Intent =
      Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
  }
}
