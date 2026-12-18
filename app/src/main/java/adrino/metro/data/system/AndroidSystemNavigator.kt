package adrino.metro.data.system

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import adrino.metro.domain.repository.SystemNavigator

class AndroidSystemNavigator(
  private val context: Context,
) : SystemNavigator {

  override fun isDefaultLauncher(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
        return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
      }
    }
    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
    }
    val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      context.packageManager.resolveActivity(
        homeIntent,
        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
      )
    } else {
      @Suppress("DEPRECATION")
      context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
    }
    return resolved?.activityInfo?.packageName == context.packageName
  }

  override fun openClockOrCalendar(): Boolean {
    val clockIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_APP_CALENDAR)
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
    }
    val launched = runCatching {
      context.startActivity(clockIntent)
      true
    }.getOrDefault(false)
    if (launched) return true

    val alarmIntent = Intent("android.intent.action.SHOW_ALARMS").apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
    }
    return runCatching {
      context.startActivity(alarmIntent)
      true
    }.getOrDefault(false)
  }

  override fun openBatterySettings(): Boolean {
    val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
    }
    return runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  override fun openNotificationListenerSettings() {
    runCatching {
      val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    }
  }

  override fun openGalleryApp(): Boolean {
    val categoryIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_APP_GALLERY)
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
    }
    if (runCatching { context.startActivity(categoryIntent); true }.getOrDefault(false)) {
      return true
    }

    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
      type = "image/*"
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
    }
    return runCatching { context.startActivity(viewIntent); true }.getOrDefault(false)
  }

  override fun openUsageAccessSettings(): Boolean {
    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    return runCatching { context.startActivity(intent); true }.getOrDefault(false)
  }

  override fun openUrl(url: String): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    return runCatching { context.startActivity(intent); true }.getOrDefault(false)
  }

  fun createDefaultLauncherRequestIntent(): Intent {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
        return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
      }
    }
    return Intent(Settings.ACTION_HOME_SETTINGS)
  }
}
