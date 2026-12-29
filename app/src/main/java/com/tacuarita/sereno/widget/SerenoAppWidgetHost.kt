package com.tacuarita.sereno.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration

class SerenoAppWidgetHost(
  context: Context,
  hostId: Int = HOST_ID,
) : AppWidgetHost(context, hostId) {

  override fun onCreateView(
    context: Context,
    appWidgetId: Int,
    appWidget: AppWidgetProviderInfo?,
  ): AppWidgetHostView {
    return SerenoWidgetHostView(context)
  }

  companion object {
    const val HOST_ID = 0x5E2E
  }
}

/**
 * Custom AppWidgetHostView that cleanly supports long-press to enter edit mode
 * without breaking normal taps or internal scrolling inside interactive widgets.
 */
class SerenoWidgetHostView(context: Context) : AppWidgetHostView(context) {

  var onLongPressWidget: (() -> Unit)? = null
  var interceptAllTouches: Boolean = false

  private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
  private val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()
  private var downX = 0f
  private var downY = 0f
  private var longPressTriggered = false

  private val longPressRunnable = Runnable {
    longPressTriggered = true
    performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
    onLongPressWidget?.invoke()
  }

  override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
    if (interceptAllTouches) return true

    when (ev.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        downX = ev.x
        downY = ev.y
        longPressTriggered = false
        postDelayed(longPressRunnable, longPressTimeout)
      }

      MotionEvent.ACTION_MOVE -> {
        val dx = kotlin.math.abs(ev.x - downX)
        val dy = kotlin.math.abs(ev.y - downY)
        if (dx > touchSlop || dy > touchSlop) {
          removeCallbacks(longPressRunnable)
        }
      }

      MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
        removeCallbacks(longPressRunnable)
        if (longPressTriggered) {
          longPressTriggered = false
          return true
        }
      }
    }
    return super.onInterceptTouchEvent(ev)
  }

  override fun onDetachedFromWindow() {
    removeCallbacks(longPressRunnable)
    super.onDetachedFromWindow()
  }
}
