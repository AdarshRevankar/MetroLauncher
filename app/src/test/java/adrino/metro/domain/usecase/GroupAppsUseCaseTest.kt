package adrino.metro.domain.usecase

import adrino.metro.domain.model.ActiveNotificationSummary
import adrino.metro.domain.model.AppCategory
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.MediaPlaybackSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupAppsUseCaseTest {

  private val useCase = GroupAppsUseCase()

  private val sampleApps = listOf(
    InstalledApp("com.seven", "Main", "7-Eleven", category = AppCategory.OTHER),
    InstalledApp("com.alpha", "Main", "Alpha", category = AppCategory.TOOLS),
    InstalledApp("com.atlas", "Main", "Atlas", category = AppCategory.MAPS_TRAVEL),
    InstalledApp("com.spotify", "Main", "Spotify", category = AppCategory.MUSIC_AUDIO),
    InstalledApp("com.telegram", "Main", "Telegram", category = AppCategory.SOCIAL),
  )

  @Test
  fun `groups alphabetically with hash section last and accurate jump indices`() {
    val result = useCase(
      apps = sampleApps,
      searchQuery = "",
      pinnedPackages = emptySet(),
      recentLaunchedPackages = emptyList(),
      notificationsByPackage = emptyMap(),
    )

    assertEquals(listOf('a', 's', 't', '#'), result.alphabeticalGroups.keys.toList())
    assertEquals(0, result.sectionIndexMap['a'])
    assertEquals(3, result.sectionIndexMap['s']) // 1 header + 2 apps under 'a'
    assertEquals(5, result.sectionIndexMap['t'])
    assertEquals(7, result.sectionIndexMap['#'])
  }

  @Test
  fun `filters apps case-insensitively and updates category index map`() {
    val result = useCase(
      apps = sampleApps,
      searchQuery = "  at ",
      pinnedPackages = emptySet(),
      recentLaunchedPackages = emptyList(),
      notificationsByPackage = emptyMap(),
    )

    assertEquals(listOf("Atlas"), result.filteredApps.map { it.label })
    assertEquals(listOf(AppCategory.MAPS_TRAVEL), result.categoryGroups.keys.toList())
    assertEquals(0, result.categoryIndexMap[AppCategory.MAPS_TRAVEL])
  }

  @Test
  fun `builds live, recent in recency order, and pinned sections`() {
    val notifications = mapOf(
      "com.spotify" to ActiveNotificationSummary(
        packageName = "com.spotify",
        count = 0,
        latestTitle = "",
        latestText = "",
        mediaPlayback = MediaPlaybackSummary(trackTitle = "Midnight", artist = "M83"),
      ),
      "com.telegram" to ActiveNotificationSummary(
        packageName = "com.telegram",
        count = 3,
        latestTitle = "Alex",
        latestText = "Hey!",
      ),
    )

    val result = useCase(
      apps = sampleApps,
      searchQuery = "",
      pinnedPackages = setOf("com.alpha", "com.spotify"),
      recentLaunchedPackages = listOf("com.telegram", "com.atlas"),
      notificationsByPackage = notifications,
    )

    assertEquals(3, result.startLiveSections.size)
    assertEquals("live & now playing", result.startLiveSections[0].first)
    assertEquals(listOf("com.spotify", "com.telegram"), result.startLiveSections[0].second.map { it.packageName })

    assertEquals("recently opened", result.startLiveSections[1].first)
    assertEquals(listOf("com.telegram", "com.atlas"), result.startLiveSections[1].second.map { it.packageName })

    assertEquals("pinned to start", result.startLiveSections[2].first)
    assertEquals(listOf("com.alpha", "com.spotify"), result.startLiveSections[2].second.map { it.packageName })
  }

  @Test
  fun `omits empty live recent and pinned sections`() {
    val result = useCase(
      apps = sampleApps,
      searchQuery = "",
      pinnedPackages = emptySet(),
      recentLaunchedPackages = emptyList(),
      notificationsByPackage = emptyMap(),
    )
    assertTrue(result.startLiveSections.isEmpty())
  }
}
