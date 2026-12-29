package com.tacuarita.sereno

import android.os.BadParcelableException
import com.tacuarita.sereno.ui.loadWithRetry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PackageLoadTest {
  @Test fun incompleteResponseRetries() = runTest {
    var calls = 0
    val result = loadWithRetry {
      if (++calls < 3) throw BadParcelableException("Incomplete")
      listOf("Calculator")
    }
    assertEquals(listOf("Calculator"), result)
  }

  @Test fun persistentFailureDoesNotReplaceTheList() = runTest {
    var calls = 0
    val result = loadWithRetry<List<String>> {
      calls++
      throw BadParcelableException("Incomplete")
    }
    assertNull(result)
    assertEquals(3, calls)
  }
}
