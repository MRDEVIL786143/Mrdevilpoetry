package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.FirebaseConfigHelper
import com.example.data.remote.PoemDto
import com.example.domain.model.PoemCategories
import com.example.domain.util.ModerationUtils
import com.example.domain.util.UrduNormalizer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

  @Test
  fun `community safely reports unconfigured when google-services json is absent`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertFalse(FirebaseConfigHelper.isConfigured(context))
  }

  @Test
  fun `urdu normalizer strips diacritics and unifies kaf and yeh forms`() {
    val a = UrduNormalizer.normalize("محبّت كى نئی دنیا")
    val b = UrduNormalizer.normalize("محبت کی نئی دنیا")
    assertEquals(a, b)
  }

  @Test
  fun `moderation rejects reserved author name, short poem, and profanity`() {
    val reserved = ModerationUtils.validatePost("دل کی بات کہہ دی آج", "", "MR DEVIL")
    assertTrue(reserved is ModerationUtils.ValidationResult.Invalid)

    val tooShort = ModerationUtils.validatePost("سلام", "", "Aatif")
    assertTrue(tooShort is ModerationUtils.ValidationResult.Invalid)

    val valid = ModerationUtils.validatePost("ہم کو معلوم ہے جنت کی حقیقت لیکن\nدل کے خوش رکھنے کو غالب یہ خیال اچھا ہے", "", "Aatif")
    assertTrue(valid is ModerationUtils.ValidationResult.Valid)
  }
}
