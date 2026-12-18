package adrino.metro.domain.usecase

import adrino.metro.domain.model.AppCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategorizerTest {

  @Test
  fun `maps Android API category codes directly`() {
    assertEquals(AppCategory.MUSIC_AUDIO, AppCategorizer.classify("com.x", "App", apiCategory = AppCategorizer.CATEGORY_AUDIO))
    assertEquals(AppCategory.VIDEO_PHOTO, AppCategorizer.classify("com.x", "App", apiCategory = AppCategorizer.CATEGORY_VIDEO))
    assertEquals(AppCategory.VIDEO_PHOTO, AppCategorizer.classify("com.x", "App", apiCategory = AppCategorizer.CATEGORY_IMAGE))
    assertEquals(AppCategory.SOCIAL, AppCategorizer.classify("com.x", "App", apiCategory = AppCategorizer.CATEGORY_SOCIAL))
    assertEquals(AppCategory.GAMES, AppCategorizer.classify("com.x", "App", apiCategory = AppCategorizer.CATEGORY_GAME))
    assertEquals(AppCategory.PRODUCTIVITY, AppCategorizer.classify("com.x", "App", apiCategory = AppCategorizer.CATEGORY_PRODUCTIVITY))
    assertEquals(AppCategory.PRODUCTIVITY, AppCategorizer.classify("com.x", "App", apiCategory = AppCategorizer.CATEGORY_NEWS))
    assertEquals(AppCategory.MAPS_TRAVEL, AppCategorizer.classify("com.x", "App", apiCategory = AppCategorizer.CATEGORY_MAPS))
    assertEquals(AppCategory.TOOLS, AppCategorizer.classify("com.x", "App", apiCategory = AppCategorizer.CATEGORY_ACCESSIBILITY))
  }

  @Test
  fun `uses legacy game flag when API category is unavailable`() {
    assertEquals(
      AppCategory.GAMES,
      AppCategorizer.classify("com.example.runner", "Runner", apiCategory = null, isGameFlag = true),
    )
  }

  @Test
  fun `falls back to package and label keyword matching`() {
    assertEquals(AppCategory.MUSIC_AUDIO, AppCategorizer.classify("com.spotify.music", "Spotify"))
    assertEquals(AppCategory.SOCIAL, AppCategorizer.classify("org.telegram.messenger", "Telegram"))
    assertEquals(AppCategory.VIDEO_PHOTO, AppCategorizer.classify("com.google.android.youtube", "YouTube"))
    assertEquals(AppCategory.GAMES, AppCategorizer.classify("com.chess.app", "Chess"))
    assertEquals(AppCategory.MAPS_TRAVEL, AppCategorizer.classify("com.waze", "Waze"))
    assertEquals(AppCategory.PRODUCTIVITY, AppCategorizer.classify("com.microsoft.office.outlook", "Outlook"))
    assertEquals(AppCategory.TOOLS, AppCategorizer.classify("com.android.calculator2", "Calculator"))
  }

  @Test
  fun `classifies unrecognized apps as OTHER`() {
    assertEquals(AppCategory.OTHER, AppCategorizer.classify("com.acme.widget", "Zorb"))
  }
}
