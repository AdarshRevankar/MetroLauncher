package adrino.metro.data.system

import android.content.Context
import adrino.metro.domain.model.ActiveNotificationSummary
import adrino.metro.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.Flow

class AndroidNotificationRepository(
  private val context: Context,
) : NotificationRepository {
  override val notificationsByPackage: Flow<Map<String, ActiveNotificationSummary>> =
    NotificationLiveStore.notificationsByPackage

  override fun isAccessEnabled(): Boolean = NotificationLiveStore.isAccessEnabled(context)
}
