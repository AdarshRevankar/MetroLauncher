package adrino.metro.data.system

import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.repository.InstalledAppsRepository
import adrino.metro.domain.usecase.AppCategorizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

class AndroidInstalledAppsRepository(
  private val context: Context,
) : InstalledAppsRepository {

  private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
  override val apps: Flow<List<InstalledApp>> = _apps.asStateFlow()

  override suspend fun refreshInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_LAUNCHER)
    }

    val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
    } else {
      @Suppress("DEPRECATION")
      pm.queryIntentActivities(launcherIntent, 0)
    }

    val selfPackage = context.packageName
    val loaded = resolveInfos
      .asSequence()
      .filter { it.activityInfo != null && it.activityInfo.packageName != selfPackage }
      .map { info ->
        val pkg = info.activityInfo.packageName
        val act = info.activityInfo.name
        val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
        val icon = runCatching { info.loadIcon(pm) }.getOrNull()
        val appInfo = info.activityInfo.applicationInfo
        val apiCategory = if (appInfo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          appInfo.category
        } else {
          null
        }
        @Suppress("DEPRECATION")
        val isGameFlag = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        val category = AppCategorizer.classify(
          packageName = pkg,
          label = label,
          apiCategory = apiCategory,
          isGameFlag = isGameFlag,
        )
        InstalledApp(
          packageName = pkg,
          activityName = act,
          label = label,
          icon = icon,
          category = category,
        )
      }
      .distinctBy { "${it.packageName}/${it.activityName}" }
      .sortedBy { it.label.lowercase() }
      .toList()

    _apps.value = loaded
    loaded
  }

  override fun observePackageChanges(): Flow<Unit> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        trySend(Unit)
      }
    }
    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_PACKAGE_ADDED)
      addAction(Intent.ACTION_PACKAGE_REMOVED)
      addAction(Intent.ACTION_PACKAGE_CHANGED)
      addDataScheme("package")
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
    } else {
      context.registerReceiver(receiver, filter)
    }
    awaitClose {
      runCatching { context.unregisterReceiver(receiver) }
    }
  }

  override fun launchApp(packageName: String, activityName: String?): Boolean {
    return runCatching {
      val launchFlags = Intent.FLAG_ACTIVITY_NEW_TASK or
        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or
        Intent.FLAG_ACTIVITY_NO_ANIMATION
      val intent = if (!activityName.isNullOrBlank()) {
        Intent(Intent.ACTION_MAIN).apply {
          addCategory(Intent.CATEGORY_LAUNCHER)
          component = ComponentName(packageName, activityName)
          flags = launchFlags
        }
      } else {
        context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
          flags = launchFlags
        }
      }
      if (intent != null) {
        val optionsBundle = ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
        context.startActivity(intent, optionsBundle)
        true
      } else {
        false
      }
    }.getOrDefault(false)
  }

  override fun openAppInfo(packageName: String) {
    runCatching {
      val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    }
  }

  override fun requestUninstall(packageName: String) {
    runCatching {
      val intent = Intent(Intent.ACTION_DELETE).apply {
        data = Uri.parse("package:$packageName")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    }
  }
}
