package adrino.metro.data.system

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import adrino.metro.model.ActiveNotificationSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationLiveStore {
  private val _notificationsByPackage =
    MutableStateFlow<Map<String, ActiveNotificationSummary>>(emptyMap())
  val notificationsByPackage: StateFlow<Map<String, ActiveNotificationSummary>> =
    _notificationsByPackage.asStateFlow()

  fun updateFromActiveNotifications(notifications: Array<StatusBarNotification>?) {
    if (notifications == null) {
      _notificationsByPackage.value = emptyMap()
      return
    }

    val grouped = notifications
      .filter { !it.isOngoing }
      .groupBy { it.packageName }
      .mapValues { (pkg, list) ->
        val sorted = list.sortedByDescending { it.postTime }
        val latest = sorted.firstOrNull()?.notification
        val extras = latest?.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        ActiveNotificationSummary(
          packageName = pkg,
          count = list.size,
          latestTitle = title,
          latestText = text,
        )
      }

    _notificationsByPackage.value = grouped
  }

  fun isAccessEnabled(context: Context): Boolean {
    return NotificationManagerCompat.getEnabledListenerPackages(context)
      .contains(context.packageName)
  }
}

class MetroNotificationListenerService : NotificationListenerService() {
  override fun onListenerConnected() {
    super.onListenerConnected()
    runCatching {
      NotificationLiveStore.updateFromActiveNotifications(activeNotifications)
    }
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    super.onNotificationPosted(sbn)
    runCatching {
      NotificationLiveStore.updateFromActiveNotifications(activeNotifications)
    }
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    super.onNotificationRemoved(sbn)
    runCatching {
      NotificationLiveStore.updateFromActiveNotifications(activeNotifications)
    }
  }
}
