package adrino.metro.data.system

import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.View
import adrino.metro.model.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

class InstalledAppsRepository(private val context: Context) {

  private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
  val apps: Flow<List<InstalledApp>> = _apps.asStateFlow()

  suspend fun refreshInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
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
        InstalledApp(
          packageName = pkg,
          activityName = act,
          label = label,
          icon = icon,
        )
      }
      .distinctBy { "${it.packageName}/${it.activityName}" }
      .sortedBy { it.label.lowercase() }
      .toList()

    _apps.value = loaded
    loaded
  }

  fun observePackageChanges(): Flow<Unit> = callbackFlow {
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

  fun launchApp(
    packageName: String,
    activityName: String?,
    sourceView: View? = null,
    launchBounds: Rect? = null,
  ): Boolean {
    return runCatching {
      val intent = if (!activityName.isNullOrBlank()) {
        Intent(Intent.ACTION_MAIN).apply {
          addCategory(Intent.CATEGORY_LAUNCHER)
          component = ComponentName(packageName, activityName)
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
      } else {
        context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
      }
      if (intent != null) {
        val optionsBundle = if (sourceView != null && launchBounds != null) {
          ActivityOptions.makeClipRevealAnimation(
            sourceView,
            launchBounds.left,
            launchBounds.top,
            launchBounds.width().coerceAtLeast(1),
            launchBounds.height().coerceAtLeast(1),
          ).toBundle()
        } else {
          null
        }
        context.startActivity(intent, optionsBundle)
        true
      } else {
        false
      }
    }.getOrDefault(false)
  }

  fun openAppInfo(packageName: String) {
    runCatching {
      val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    }
  }

  fun requestUninstall(packageName: String) {
    runCatching {
      val intent = Intent(Intent.ACTION_DELETE).apply {
        data = Uri.parse("package:$packageName")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    }
  }
}
