package adrino.metro.data.system

import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.View
import adrino.metro.model.AppCategory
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
        val category = resolveCategory(info.activityInfo.applicationInfo, pkg, label)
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

  private fun resolveCategory(
    appInfo: ApplicationInfo?,
    packageName: String,
    label: String,
  ): AppCategory {
    if (appInfo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      when (appInfo.category) {
        ApplicationInfo.CATEGORY_AUDIO -> return AppCategory.MUSIC_AUDIO
        ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.VIDEO_PHOTO
        ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
        ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
        ApplicationInfo.CATEGORY_PRODUCTIVITY, ApplicationInfo.CATEGORY_NEWS -> return AppCategory.PRODUCTIVITY
        ApplicationInfo.CATEGORY_MAPS -> return AppCategory.MAPS_TRAVEL
        ApplicationInfo.CATEGORY_ACCESSIBILITY -> return AppCategory.TOOLS
      }
    }
    @Suppress("DEPRECATION")
    if (appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0) {
      return AppCategory.GAMES
    }

    val haystack = "${packageName.lowercase()} ${label.lowercase()}"
    return when {
      haystack.containsAny("spotify", "music", "audio", "podcast", "sound", "radio", "tidal", "deezer", "pandora") ->
        AppCategory.MUSIC_AUDIO
      haystack.containsAny("whatsapp", "telegram", "signal", "discord", "slack", "messenger", "chat", "sms", "mms", "dialer", "phone", "contacts", "instagram", "twitter", "facebook", "threads", "snap") ->
        AppCategory.SOCIAL
      haystack.containsAny("youtube", "netflix", "video", "camera", "photos", "gallery", "vlc", "plex", "twitch", "tiktok") ->
        AppCategory.VIDEO_PHOTO
      haystack.containsAny("game", "play", "chess", "puzzle", "arcade") ->
        AppCategory.GAMES
      haystack.containsAny("maps", "uber", "lyft", "transit", "waze", "travel", "flight", "navigator", "gps") ->
        AppCategory.MAPS_TRAVEL
      haystack.containsAny("mail", "gmail", "outlook", "calendar", "notes", "keep", "docs", "sheets", "drive", "notion", "todo", "tasks", "office") ->
        AppCategory.PRODUCTIVITY
      haystack.containsAny("settings", "files", "clock", "alarm", "calc", "calculator", "browser", "chrome", "firefox", "weather", "terminal", "recorder") ->
        AppCategory.TOOLS
      else -> AppCategory.OTHER
    }
  }

  private fun String.containsAny(vararg tokens: String): Boolean = tokens.any { this.contains(it) }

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
        // Suppress system enter/exit window animation so MetroTile's expanding tile zoom is cleanly visible
        val optionsBundle = ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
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
