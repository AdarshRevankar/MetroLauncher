package adrino.metro.domain.model

enum class AllAppsGroupMode(val label: String) {
  ALPHABETICAL("a-z"),
  CATEGORIES("groups"),
  START_AND_LIVE("pinned"),
}

data class GroupedAppsResult(
  val filteredApps: List<InstalledApp> = emptyList(),
  val alphabeticalGroups: Map<Char, List<InstalledApp>> = emptyMap(),
  val categoryGroups: Map<AppCategory, List<InstalledApp>> = emptyMap(),
  val startLiveSections: List<Pair<String, List<InstalledApp>>> = emptyList(),
  val sectionIndexMap: Map<Char, Int> = emptyMap(),
  val categoryIndexMap: Map<AppCategory, Int> = emptyMap(),
)
