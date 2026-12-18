package adrino.metro.domain.repository

import adrino.metro.domain.model.InstalledApp
import kotlinx.coroutines.flow.Flow

interface InstalledAppsRepository {
  val apps: Flow<List<InstalledApp>>

  suspend fun refreshInstalledApps(): List<InstalledApp>
  fun observePackageChanges(): Flow<Unit>
  fun launchApp(packageName: String, activityName: String?): Boolean
  fun openAppInfo(packageName: String)
  fun requestUninstall(packageName: String)
}
