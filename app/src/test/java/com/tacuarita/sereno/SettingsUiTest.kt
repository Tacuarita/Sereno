package com.tacuarita.sereno

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.tacuarita.sereno.data.LauncherSettings
import com.tacuarita.sereno.ui.components.SettingsBottomSheet
import com.tacuarita.sereno.ui.theme.SerenoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsUiTest {
  @get:Rule val compose = createComposeRule()

  @Test fun darkSettings() = checkSettings(true)
  @Test fun lightSettings() = checkSettings(false)

  private fun checkSettings(dark: Boolean) {
    var dismissed = false
    compose.setContent {
      var settings by remember { mutableStateOf(LauncherSettings(showClock = true)) }
      SerenoTheme(darkTheme = dark) {
        SettingsBottomSheet(
          settings = settings,
          isDefaultLauncher = true,
          isAccessibilityLockEnabled = false,
          isNotificationAccessEnabled = false,
          onThemeModeChange = { settings = settings.copy(themeMode = it) },
          onOpenIconPacks = {},
          onOpenWallpaperChooser = {},
          onWallpaperScrimChange = {},
          onShowClockChange = { settings = settings.copy(showClock = it) },
          onUse24HourChange = {},
          onHideStatusBarChange = {},
          onHomeGridColumnsChange = {},
          onHomeGridRowsChange = {},
          onSwipeThresholdChange = {},
          onSwipeDownNotificationsChange = {},
          onDoubleTapLockChange = {},
          onDrawerStyleChange = { settings = settings.copy(drawerStyle = it) },
          onDrawerGridColumnsChange = {},
          onDrawerBlurChange = {},
          onDrawerOpacityChange = {},
          onShowAppLabelsChange = {},
          onShowRecentAppsChange = {},
          onAutoOpenKeyboardChange = {},
          onShowBadgesChange = {},
          onShowBadgeCountChange = {},
          onShowBadgesOnHomeChange = {},
          onShowBadgesInDrawerChange = {},
          onLockHiddenAppsChange = {},
          onSetDefaultLauncher = {},
          onDismiss = { dismissed = true },
        )
      }
    }
    compose.onNodeWithTag("settings_open_theme").performClick()
    compose.onNodeWithTag("settings_theme_dark").performClick().assertIsSelected()
    compose.onNodeWithTag("settings_back").performClick()
    val clock = compose.onNodeWithTag("settings_toggle_clock")
    clock.performScrollTo().assertIsOn().performClick()
    clock.assertIsOff()
    compose.onNodeWithTag("settings_open_drawer_style").performScrollTo().performClick()
    compose.onNodeWithTag("settings_drawer_style_sectioned").performClick().assertIsSelected()
    compose.onNodeWithTag("settings_back").performClick()
    compose.onNodeWithTag("settings_default_launcher_row").performScrollTo()
    compose.onNodeWithTag("settings_back").performClick()
    compose.runOnIdle { assertTrue(dismissed) }
  }
}
