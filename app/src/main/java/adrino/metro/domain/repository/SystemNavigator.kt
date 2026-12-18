package adrino.metro.domain.repository

interface SystemNavigator {
  fun isDefaultLauncher(): Boolean
  fun openClockOrCalendar(): Boolean
  fun openBatterySettings(): Boolean
  fun openNotificationListenerSettings()
  fun openGalleryApp(): Boolean
  fun openUsageAccessSettings(): Boolean
  fun openUrl(url: String): Boolean
}
