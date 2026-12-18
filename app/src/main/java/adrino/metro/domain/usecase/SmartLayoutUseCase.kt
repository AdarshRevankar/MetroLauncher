package adrino.metro.domain.usecase

import adrino.metro.domain.model.ActiveNotificationSummary
import adrino.metro.domain.model.AppUsageMetric
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize

/**
 * Pure Kotlin helper that ranks apps from real UsageStatsManager foreground time,
 * in-app launch counts, and live notification/media signals, then computes dynamic
 * Windows Phone 8.1 6-column tile sizes & positions.
 */
class SmartLayoutUseCase {

  fun rankApps(
    apps: List<InstalledApp>,
    foregroundTimeByPackage: Map<String, Long>,
    lastUsedByPackage: Map<String, Long>,
    inAppLaunchCounts: Map<String, Int>,
    notificationsByPackage: Map<String, ActiveNotificationSummary>,
  ): List<AppUsageMetric> {
    if (apps.isEmpty()) return emptyList()

    val maxForeground = foregroundTimeByPackage.values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val maxLaunches = inAppLaunchCounts.values.maxOrNull()?.coerceAtLeast(1) ?: 1

    return apps.map { app ->
      val fgMs = foregroundTimeByPackage[app.packageName] ?: 0L
      val lastUsed = lastUsedByPackage[app.packageName] ?: 0L
      val launches = inAppLaunchCounts[app.packageName] ?: 0
      val notif = notificationsByPackage[app.packageName]

      val fgScore = if (foregroundTimeByPackage.isNotEmpty()) {
        ((fgMs.toDouble() / maxForeground.toDouble()) * 65.0).toInt()
      } else {
        0
      }
      val launchScore = ((launches.toDouble() / maxLaunches.toDouble()) * 25.0).toInt()
      val liveBonus = when {
        notif?.mediaPlayback != null -> 15
        (notif?.count ?: 0) > 0 -> 8
        else -> 0
      }
      val totalScore = (fgScore + launchScore + liveBonus).coerceIn(0, 100)

      val (tier, suggestedSize) = when {
        totalScore >= 60 -> "High" to TileSize.MEDIUM
        totalScore >= 25 -> "Active" to TileSize.MEDIUM
        else -> "Light" to TileSize.SMALL
      }

      AppUsageMetric(
        packageName = app.packageName,
        foregroundTimeMs = fgMs,
        lastTimeUsedMs = lastUsed,
        inAppLaunchCount = launches,
        usageScore = totalScore,
        tierLabel = tier,
        suggestedSize = suggestedSize,
      )
    }.sortedWith(
      compareByDescending<AppUsageMetric> { it.usageScore }
        .thenByDescending { it.foregroundTimeMs }
        .thenByDescending { it.inAppLaunchCount }
        .thenBy { it.packageName }
    )
  }

  /**
   * Builds a fresh 6-column Start screen arrangement with 3 Medium tiles across the top row
   * (Clock & Date + Top App #1 + Top App #2), a Full-width Live Gallery banner, and remaining
   * apps sized and ordered by real usage score.
   */
  fun buildSmartMosaic(
    installedApps: List<InstalledApp>,
    rankedMetrics: List<AppUsageMetric>,
  ): List<PinnedTile> {
    val appsByPkg = installedApps.associateBy { it.packageName }
    val orderedApps = buildList {
      val seen = mutableSetOf<String>()
      rankedMetrics.forEach { m ->
        val app = appsByPkg[m.packageName]
        if (app != null && seen.add(app.packageName)) add(app to m)
      }
      installedApps.forEach { app ->
        if (seen.add(app.packageName)) add(app to AppUsageMetric(app.packageName))
      }
    }

    val tiles = mutableListOf<PinnedTile>()
    var order = 0

    // Top row: 3 Medium (2x2) tiles side-by-side (2 + 2 + 2 = 6 columns)
    tiles += PinnedTile(
      tileKind = TileKind.CLOCK_CALENDAR,
      customLabel = "Clock & Date",
      tileSize = TileSize.MEDIUM,
      useMonochromeIcon = true,
      enableLiveFlip = true,
      sortOrder = order++,
    )

    orderedApps.take(2).forEach { (app, _) ->
      tiles += PinnedTile(
        tileKind = TileKind.APP,
        packageName = app.packageName,
        activityName = app.activityName,
        customLabel = app.label,
        tileSize = TileSize.MEDIUM,
        useMonochromeIcon = false,
        enableLiveFlip = true,
        sortOrder = order++,
      )
    }

    // Second row: Full-width Live Gallery banner (6x2)
    tiles += PinnedTile(
      tileKind = TileKind.LIVE_GALLERY,
      customLabel = "Photos",
      tileSize = TileSize.FULL,
      useMonochromeIcon = true,
      enableLiveFlip = true,
      sortOrder = order++,
    )

    // Third row: Device Stats (Medium 2x2) + 3rd most-used app (Wide 4x2 or Medium 2x2)
    val rest = orderedApps.drop(2)
    tiles += PinnedTile(
      tileKind = TileKind.SYSTEM_STATS,
      customLabel = "Device",
      tileSize = TileSize.MEDIUM,
      useMonochromeIcon = true,
      enableLiveFlip = true,
      sortOrder = order++,
    )

    if (rest.isNotEmpty()) {
      val (topRest, metric) = rest.first()
      tiles += PinnedTile(
        tileKind = TileKind.APP,
        packageName = topRest.packageName,
        activityName = topRest.activityName,
        customLabel = topRest.label,
        tileSize = if (metric.usageScore >= 50) TileSize.WIDE else TileSize.MEDIUM,
        useMonochromeIcon = false,
        enableLiveFlip = true,
        sortOrder = order++,
      )
    }

    // Remaining top apps dynamically sized by usage tier
    rest.drop(1).take(7).forEachIndexed { idx, (app, metric) ->
      val size = when {
        metric.usageScore >= 60 -> TileSize.MEDIUM
        metric.usageScore >= 25 && idx < 4 -> TileSize.MEDIUM
        idx < 2 -> TileSize.MEDIUM
        else -> TileSize.SMALL
      }
      tiles += PinnedTile(
        tileKind = TileKind.APP,
        packageName = app.packageName,
        activityName = app.activityName,
        customLabel = app.label,
        tileSize = size,
        useMonochromeIcon = false,
        enableLiveFlip = true,
        sortOrder = order++,
      )
    }

    // Settings tile
    tiles += PinnedTile(
      tileKind = TileKind.LAUNCHER_SETTINGS,
      customLabel = "Settings",
      tileSize = TileSize.MEDIUM,
      useMonochromeIcon = true,
      enableLiveFlip = false,
      sortOrder = order++,
    )

    return tiles
  }

  /**
   * Re-sizes and re-orders existing pinned app tiles based on current usage ranking
   * without removing the user's chosen tiles.
   */
  fun resizeAndReorderExisting(
    existingTiles: List<PinnedTile>,
    rankedMetrics: List<AppUsageMetric>,
  ): List<PinnedTile> {
    if (existingTiles.isEmpty()) return emptyList()
    val scoreMap = rankedMetrics.associateBy { it.packageName }

    val systemTiles = existingTiles.filter { it.tileKind != TileKind.APP }
    val appTiles = existingTiles
      .filter { it.tileKind == TileKind.APP }
      .sortedByDescending { scoreMap[it.packageName]?.usageScore ?: 0 }

    val resizedApps = appTiles.mapIndexed { idx, tile ->
      val score = scoreMap[tile.packageName]?.usageScore ?: 0
      val nextSize = when {
        idx == 0 && score >= 45 -> TileSize.WIDE
        idx < 4 || score >= 25 -> TileSize.MEDIUM
        else -> TileSize.SMALL
      }
      tile.copy(tileSize = nextSize)
    }

    val combined = buildList {
      val clock = systemTiles.firstOrNull { it.tileKind == TileKind.CLOCK_CALENDAR }
      val gallery = systemTiles.firstOrNull { it.tileKind == TileKind.LIVE_GALLERY }
      val stats = systemTiles.firstOrNull { it.tileKind == TileKind.SYSTEM_STATS }
      val otherSystem = systemTiles.filter {
        it != clock && it != gallery && it != stats
      }

      // Row 1: Clock + 2 top apps = 3 Medium tiles across!
      clock?.let { add(it.copy(tileSize = TileSize.MEDIUM)) }
      resizedApps.take(2).forEach { add(it.copy(tileSize = TileSize.MEDIUM)) }
      // Row 2: Live Gallery full banner
      gallery?.let { add(it.copy(tileSize = TileSize.FULL)) }
      // Row 3+: Stats + remaining ranked apps + Settings/other
      stats?.let { add(it.copy(tileSize = TileSize.MEDIUM)) }
      addAll(resizedApps.drop(2))
      addAll(otherSystem)
    }

    return combined.mapIndexed { index, tile -> tile.copy(sortOrder = index) }
  }
}
