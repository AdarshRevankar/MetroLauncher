package adrino.metro.domain.repository

import adrino.metro.domain.model.ActiveNotificationSummary
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
  val notificationsByPackage: Flow<Map<String, ActiveNotificationSummary>>

  fun isAccessEnabled(): Boolean
}
