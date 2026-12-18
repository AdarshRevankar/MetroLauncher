package adrino.metro.data.system

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import adrino.metro.domain.repository.AppUsageRepository
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads trailing 7-day app usage statistics from [UsageStatsManager] when the user
 * grants Usage Access in Android system settings.
 */
class AndroidAppUsageRepository(
  private val context: Context,
) : AppUsageRepository {

  override fun isUsageAccessGranted(): Boolean {
    return runCatching {
      val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
      val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          Process.myUid(),
          context.packageName,
        )
      } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          Process.myUid(),
          context.packageName,
        )
      }
      mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)
  }

  override suspend fun getWeeklyUsageMetrics(): Map<String, Pair<Long, Long>> =
    withContext(Dispatchers.IO) {
      if (!isUsageAccessGranted()) return@withContext emptyMap()
      runCatching {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
          ?: return@withContext emptyMap()
        val endTime = System.currentTimeMillis()
        val startTime = endTime - TimeUnit.DAYS.toMillis(7)
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
          ?: return@withContext emptyMap()

        val totals = mutableMapOf<String, Pair<Long, Long>>()
        stats.forEach { stat ->
          val pkg = stat.packageName ?: return@forEach
          if (pkg == context.packageName) return@forEach
          val fg = stat.totalTimeInForeground.coerceAtLeast(0L)
          val last = stat.lastTimeUsed.coerceAtLeast(0L)
          if (fg <= 0L && last <= 0L) return@forEach
          val prev = totals[pkg]
          if (prev == null) {
            totals[pkg] = fg to last
          } else {
            totals[pkg] = (prev.first + fg) to maxOf(prev.second, last)
          }
        }
        totals
      }.getOrDefault(emptyMap())
    }
}
