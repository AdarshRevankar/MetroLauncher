package adrino.metro.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroModelsTest {

  @Test
  fun `tile size cycles small to medium to wide to full to small`() {
    assertEquals(TileSize.MEDIUM, TileSize.SMALL.next())
    assertEquals(TileSize.WIDE, TileSize.MEDIUM.next())
    assertEquals(TileSize.FULL, TileSize.WIDE.next())
    assertEquals(TileSize.SMALL, TileSize.FULL.next())
  }

  @Test
  fun `installed app sectionKey handles uppercase, spaces, digits, and empty`() {
    assertEquals('m', InstalledApp("p", "a", "  Music").sectionKey)
    assertEquals('#', InstalledApp("p", "a", "1Password").sectionKey)
    assertEquals('#', InstalledApp("p", "a", "").sectionKey)
  }

  @Test
  fun `theme preferences reports isLightTheme accurately`() {
    assertFalse(ThemePreferences(themeMode = MetroThemeMode.DARK).isLightTheme)
    assertFalse(ThemePreferences(themeMode = MetroThemeMode.TRANSLUCENT).isLightTheme)
    assertTrue(ThemePreferences(themeMode = MetroThemeMode.LIGHT).isLightTheme)
  }

  @Test
  fun `gallery preset detects custom file paths and live folder uris`() {
    assertFalse(GalleryPreset("id", "T", "L", drawableRes = 1).isCustom)
    assertFalse(GalleryPreset("id", "T", "L", customFilePath = "   ").isCustom)
    assertTrue(GalleryPreset("id", "T", "L", customFilePath = "/files/gallery/x.jpg").isCustom)
    assertTrue(GalleryPreset("id", "T", "L", contentUriString = "content://tree/doc/1").isLiveFolderItem)
    assertFalse(GalleryPreset("id", "T", "L").isLiveFolderItem)
  }
}
