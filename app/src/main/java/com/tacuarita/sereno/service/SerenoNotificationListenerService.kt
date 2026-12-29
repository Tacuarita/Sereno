package com.tacuarita.sereno.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

class SerenoNotificationListenerService : NotificationListenerService() {

  override fun onListenerConnected() {
    super.onListenerConnected()
    activeInstance = WeakReference(this)
    recomputeCounts(this)
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    super.onNotificationPosted(sbn)
    recomputeCounts(this)
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    super.onNotificationRemoved(sbn)
    recomputeCounts(this)
  }

  override fun onListenerDisconnected() {
    activeInstance = null
    _unreadCounts.value = emptyMap()
    super.onListenerDisconnected()
  }

  companion object {
    private var activeInstance: WeakReference<SerenoNotificationListenerService>? = null

    private val _unreadCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val unreadCounts: StateFlow<Map<String, Int>> = _unreadCounts.asStateFlow()

    fun refreshNow() {
      activeInstance?.get()?.let { recomputeCounts(it) }
    }

    private fun recomputeCounts(service: NotificationListenerService) {
      val active = runCatching { service.activeNotifications }.getOrNull() ?: return
      val selfPkg = service.packageName
      val counts = HashMap<String, Int>()
      for (sbn in active) {
        if (sbn.packageName == selfPkg) continue
        val notification = sbn.notification ?: continue
        val flags = notification.flags
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) continue
        if ((flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) continue
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) continue
        val increment = notification.number.takeIf { it > 0 } ?: 1
        counts[sbn.packageName] = (counts[sbn.packageName] ?: 0) + increment
      }
      _unreadCounts.value = counts
    }

    fun isEnabled(context: Context): Boolean {
      val flat = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners",
      ) ?: return false
      val target = ComponentName(context, SerenoNotificationListenerService::class.java)
      return flat.split(':').any { entry ->
        ComponentName.unflattenFromString(entry) == target
      }
    }

    fun openSettingsIntent(): Intent {
      return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }
  }
}
