package adrino.metro.domain.usecase

import adrino.metro.domain.model.ActiveNotificationSummary
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartLayoutUseCaseTest {

  private val useCase = SmartLayoutUseCase()
  private val apps = listOf(
    InstalledApp("com.app.chat", "Main", "Chat"),
    InstalledApp("com.app.music", "Main", "Music"),
    InstalledApp("com.app.notes", "Main", "Notes"),
    InstalledApp("com.app.calc", "Main", "Calc"),
  )

  @Test
  fun `rankApps prioritizes foreground usage, launch count, and active notifications`() {
    val ranked = useCase.rankApps(
      apps = apps,
      foregroundTimeByPackage = mapOf(
        "com.app.music" to 3_600_000L,
        "com.app.chat" to 1_800_000L,
      ),
      lastUsedByPackage = emptyMap(),
      inAppLaunchCounts = mapOf("com.app.music" to 10, "com.app.notes" to 3),
      notificationsByPackage = mapOf(
        "com.app.chat" to ActiveNotificationSummary("com.app.chat", count = 2, latestTitle = "Hi", latestText = "Ping"),
      ),
    )

    assertEquals("com.app.music", ranked.first().packageName)
    assertEquals("High", ranked.first().tierLabel)
    assertEquals("com.app.chat", ranked[1].packageName)
    assertTrue(ranked.first().usageScore > ranked.last().usageScore)
  }

  @Test
  fun `buildSmartMosaic puts 3 medium tiles across row 0 and full gallery banner next`() {
    val ranked = useCase.rankApps(
      apps = apps,
      foregroundTimeByPackage = mapOf("com.app.music" to 5_000_000L, "com.app.chat" to 4_000_000L),
      lastUsedByPackage = emptyMap(),
      inAppLaunchCounts = emptyMap(),
      notificationsByPackage = emptyMap(),
    )

    val mosaic = useCase.buildSmartMosaic(apps, ranked)
    assertEquals(TileKind.CLOCK_CALENDAR, mosaic[0].tileKind)
    assertEquals(TileSize.MEDIUM, mosaic[0].tileSize)
    assertEquals("com.app.music", mosaic[1].packageName)
    assertEquals(TileSize.MEDIUM, mosaic[1].tileSize)
    assertEquals("com.app.chat", mosaic[2].packageName)
    assertEquals(TileSize.MEDIUM, mosaic[2].tileSize)
    assertEquals(TileKind.LIVE_GALLERY, mosaic[3].tileKind)
    assertEquals(TileSize.FULL, mosaic[3].tileSize)
  }

  @Test
  fun `resizeAndReorderExisting promotes highest used apps without dropping tiles`() {
    val existing = listOf(
      PinnedTile(1, TileKind.CLOCK_CALENDAR, customLabel = "Clock", tileSize = TileSize.WIDE, sortOrder = 0),
      PinnedTile(2, TileKind.LIVE_GALLERY, customLabel = "Photos", tileSize = TileSize.MEDIUM, sortOrder = 1),
      PinnedTile(3, TileKind.APP, "com.app.calc", customLabel = "Calc", tileSize = TileSize.SMALL, sortOrder = 2),
      PinnedTile(4, TileKind.APP, "com.app.music", customLabel = "Music", tileSize = TileSize.SMALL, sortOrder = 3),
      PinnedTile(5, TileKind.APP, "com.app.notes", customLabel = "Notes", tileSize = TileSize.MEDIUM, sortOrder = 4),
    )
    val ranked = useCase.rankApps(
      apps = apps,
      foregroundTimeByPackage = mapOf("com.app.music" to 6_000_000L, "com.app.notes" to 3_000_000L),
      lastUsedByPackage = emptyMap(),
      inAppLaunchCounts = emptyMap(),
      notificationsByPackage = emptyMap(),
    )

    val rearranged = useCase.resizeAndReorderExisting(existing, ranked)
    assertEquals(existing.size, rearranged.size)
    assertEquals(TileKind.CLOCK_CALENDAR, rearranged[0].tileKind)
    assertEquals(TileSize.MEDIUM, rearranged[0].tileSize)
    assertEquals("com.app.music", rearranged[1].packageName)
    assertEquals(TileSize.MEDIUM, rearranged[1].tileSize)
    assertEquals("com.app.notes", rearranged[2].packageName)
    assertEquals(TileSize.MEDIUM, rearranged[2].tileSize)
    assertEquals(TileKind.LIVE_GALLERY, rearranged[3].tileKind)
    assertEquals(TileSize.FULL, rearranged[3].tileSize)
  }
}
