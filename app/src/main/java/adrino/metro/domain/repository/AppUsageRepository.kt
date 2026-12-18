package adrino.metro.domain.repository

/**
 * Provides optional per-app usage metrics from the device usage stats service.
 * Degrades cleanly when the user has not granted Usage Access in system settings.
 */
interface AppUsageRepository {
  fun isUsageAccessGranted(): Boolean

  /**
   * Returns a map of packageName -> Pair(foregroundTimeMs, lastTimeUsedMs)
   * over the trailing 7 days. Returns emptyMap() if permission is not granted.
   */
  suspend fun getWeeklyUsageMetrics(): Map<String, Pair<Long, Long>>
}
