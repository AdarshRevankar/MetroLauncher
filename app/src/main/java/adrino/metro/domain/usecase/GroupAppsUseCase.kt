package adrino.metro.domain.usecase

import adrino.metro.domain.model.ActiveNotificationSummary
import adrino.metro.domain.model.AppCategory
import adrino.metro.domain.model.GroupedAppsResult
import adrino.metro.domain.model.InstalledApp

/**
 * Computes filtered, grouped, and jump-index structures for the All Apps screen.
 */
class GroupAppsUseCase {
  operator fun invoke(
    apps: List<InstalledApp>,
    searchQuery: String,
    pinnedPackages: Set<String>,
    recentLaunchedPackages: List<String>,
    notificationsByPackage: Map<String, ActiveNotificationSummary>,
  ): GroupedAppsResult {
    val q = searchQuery.trim().lowercase()
    val filteredApps = if (q.isEmpty()) {
      apps
    } else {
      apps.filter { it.label.lowercase().contains(q) }
    }

    val alphabeticalGroups = filteredApps
      .groupBy { it.sectionKey }
      .toSortedMap(compareBy { if (it == '#') 'z' + 1 else it })

    val categoryGroups = filteredApps
      .groupBy { it.category }
      .toSortedMap(compareBy { it.ordinal })

    val activeLive = filteredApps.filter {
      val notif = notificationsByPackage[it.packageName]
      notif != null && (notif.count > 0 || notif.mediaPlayback != null)
    }
    val recentMap = recentLaunchedPackages.withIndex().associate { it.value to it.index }
    val recentApps = filteredApps
      .filter { it.packageName in recentMap }
      .sortedBy { recentMap[it.packageName] ?: Int.MAX_VALUE }
    val pinnedApps = filteredApps.filter { it.packageName in pinnedPackages }

    val startLiveSections = buildList {
      if (activeLive.isNotEmpty()) add("live & now playing" to activeLive)
      if (recentApps.isNotEmpty()) add("recently opened" to recentApps)
      if (pinnedApps.isNotEmpty()) add("pinned to start" to pinnedApps)
    }

    val sectionIndexMap = mutableMapOf<Char, Int>()
    var azIdx = 0
    alphabeticalGroups.forEach { (letter, sectionApps) ->
      sectionIndexMap[letter] = azIdx
      azIdx += 1 + sectionApps.size
    }

    val categoryIndexMap = mutableMapOf<AppCategory, Int>()
    var catIdx = 0
    categoryGroups.forEach { (cat, sectionApps) ->
      categoryIndexMap[cat] = catIdx
      catIdx += 1 + sectionApps.size
    }

    return GroupedAppsResult(
      filteredApps = filteredApps,
      alphabeticalGroups = alphabeticalGroups,
      categoryGroups = categoryGroups,
      startLiveSections = startLiveSections,
      sectionIndexMap = sectionIndexMap,
      categoryIndexMap = categoryIndexMap,
    )
  }
}
