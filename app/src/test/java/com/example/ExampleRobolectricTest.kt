package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.PoemDto
import com.example.domain.model.PoemCategories
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private val json = Json { ignoreUnknownKeys = true }

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("MR DEVIL Poetry", appName)
  }

  @Test
  fun `bundled poetry json has at least 150 poems and 10 per category`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val raw = context.assets.open("poetry.json").bufferedReader().use { it.readText() }
    val poems = json.decodeFromString<List<PoemDto>>(raw)
    assertTrue("Expected >= 150 poems, got ${poems.size}", poems.size >= 150)
    PoemCategories.all.forEach { category ->
      val count = poems.count { it.category == category }
      assertTrue("Category $category has $count poems (< 10)", count >= 10)
    }
  }
}
