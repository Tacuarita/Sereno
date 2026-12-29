package com.tacuarita.sereno.ui.components

import android.graphics.Rect
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.roundToInt

internal fun Modifier.launchBounds(update: (Rect?) -> Unit) = onGloballyPositioned {
  update(it.launchRect())
}

// Drawer cells need window coordinates only on tap, not on every animation frame.
internal fun LayoutCoordinates.launchRect(): Rect? {
  if (!isAttached) return null
  val box = boundsInWindow()
  return if (box.isEmpty) null else Rect(
    box.left.roundToInt(), box.top.roundToInt(), box.right.roundToInt(), box.bottom.roundToInt()
  )
}
