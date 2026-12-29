package com.tacuarita.sereno.ui.theme

import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
internal fun systemColors(dark: Boolean) = when {
  Build.VERSION.SDK_INT < Build.VERSION_CODES.S ->
    if (dark) darkColorScheme() else lightColorScheme()
  dark -> dynamicDarkColorScheme(LocalContext.current)
  else -> dynamicLightColorScheme(LocalContext.current)
}
