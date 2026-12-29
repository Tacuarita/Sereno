package com.tacuarita.sereno.ui.theme

import androidx.compose.material3.Typography

// Keep the platform sans-serif family, user font scaling and Material type ramp.
private val systemType = Typography()
val Typography = systemType.copy(
  displayLarge = systemType.displayLarge.copy(fontFeatureSettings = "tnum"),
)
