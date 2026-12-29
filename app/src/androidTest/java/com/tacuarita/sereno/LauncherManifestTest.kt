package com.tacuarita.sereno

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LauncherManifestTest {
  @Test
  fun homeIntentResolvesToSereno() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val home = Intent(Intent.ACTION_MAIN)
      .addCategory(Intent.CATEGORY_HOME)
      .setPackage(context.packageName)
    val activity = home.resolveActivity(context.packageManager)
    assertEquals(MainActivity::class.java.name, activity?.className)
  }
}
