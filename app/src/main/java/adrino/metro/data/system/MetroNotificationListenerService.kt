package adrino.metro.data.system

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import adrino.metro.domain.model.ActiveNotificationSummary
import adrino.metro.domain.model.MediaPlaybackSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationLiveStore {
  private val _notificationsByPackage =
    MutableStateFlow<Map<String, ActiveNotificationSummary>>(emptyMap())
  val notificationsByPackage: StateFlow<Map<String, ActiveNotificationSummary>> =
    _notificationsByPackage.asStateFlow()

  fun updateFromActiveNotifications(
    context: Context,
    notifications: Array<StatusBarNotification>?,
  ) {
    if (notifications == null) {
      _notificationsByPackage.value = emptyMap()
      return
    }

    val grouped = notifications
      .groupBy { it.packageName }
      .mapNotNull { (pkg, list) ->
        val regular = list.filter { !it.isOngoing && !isMediaNotification(it) }
          .sortedByDescending { it.postTime }
        val mediaSbn = list
          .filter { isMediaNotification(it) }
          .maxByOrNull { it.postTime }

        val mediaSummary = mediaSbn?.let { extractMediaSummary(context, it) }

        if (regular.isEmpty() && mediaSummary == null) {
          null
        } else {
          val latest = regular.firstOrNull()?.notification
          val extras = latest?.extras
          val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
          val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
          pkg to ActiveNotificationSummary(
            packageName = pkg,
            count = regular.size,
            latestTitle = title,
            latestText = text,
            mediaPlayback = mediaSummary,
          )
        }
      }
      .toMap()

    _notificationsByPackage.value = grouped
  }

  private fun isMediaNotification(sbn: StatusBarNotification): Boolean {
    val notif = sbn.notification
    val extras = notif.extras
    val template = extras?.getString(Notification.EXTRA_TEMPLATE).orEmpty()
    val hasMediaToken = extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
    return hasMediaToken ||
      notif.category == Notification.CATEGORY_TRANSPORT ||
      template.contains("MediaStyle", ignoreCase = true)
  }

  private fun extractMediaSummary(
    context: Context,
    sbn: StatusBarNotification,
  ): MediaPlaybackSummary? {
    val notif = sbn.notification
    val extras = notif.extras

    val token: MediaSession.Token? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      extras?.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
    } else {
      @Suppress("DEPRECATION")
      extras?.getParcelable(Notification.EXTRA_MEDIA_SESSION) as? MediaSession.Token
    }

    var trackTitle = ""
    var artist = ""
    var album = ""
    var albumArt: Bitmap? = null
    var isPlaying = true

    if (token != null) {
      runCatching {
        val controller = MediaController(context, token)
        val metadata = controller.metadata
        if (metadata != null) {
          trackTitle = metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: ""
          artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
          album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
          val metaBmp = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
          albumArt = scaleBitmapIfNeeded(metaBmp)
        }
        val state = controller.playbackState?.state
        if (state != null) {
          isPlaying = state == PlaybackState.STATE_PLAYING ||
            state == PlaybackState.STATE_BUFFERING
        }
      }
    }

    if (trackTitle.isBlank()) {
      trackTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
    }
    if (artist.isBlank()) {
      artist = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
    }
    if (album.isBlank()) {
      album = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
    }

    if (albumArt == null) {
      val notifBmp = extractNotificationBitmap(context, notif)
      albumArt = scaleBitmapIfNeeded(notifBmp)
    }

    if (trackTitle.isBlank() && albumArt == null) return null

    return MediaPlaybackSummary(
      trackTitle = trackTitle.ifBlank { "Now Playing" },
      artist = artist,
      albumTitle = album,
      albumArt = albumArt,
      isPlaying = isPlaying,
    )
  }

  private fun extractNotificationBitmap(context: Context, notif: Notification): Bitmap? {
    val extras = notif.extras
    val extraPicture: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      extras?.getParcelable(Notification.EXTRA_PICTURE, Bitmap::class.java)
    } else {
      @Suppress("DEPRECATION")
      extras?.getParcelable(Notification.EXTRA_PICTURE) as? Bitmap
    }
    if (extraPicture != null) return extraPicture

    val largeIcon = notif.getLargeIcon()
    if (largeIcon != null) {
      val drawable = runCatching { largeIcon.loadDrawable(context) }.getOrNull()
      if (drawable != null) {
        return drawableToBitmap(drawable)
      }
    }
    @Suppress("DEPRECATION")
    return notif.largeIcon
  }

  private fun drawableToBitmap(drawable: Drawable): Bitmap? {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
      return drawable.bitmap
    }
    return runCatching {
      val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(256) ?: 256
      val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(256) ?: 256
      val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bmp)
      drawable.setBounds(0, 0, canvas.width, canvas.height)
      drawable.draw(canvas)
      bmp
    }.getOrNull()
  }

  private fun scaleBitmapIfNeeded(src: Bitmap?): Bitmap? {
    if (src == null || src.isRecycled) return null
    val maxDim = 256
    val w = src.width
    val h = src.height
    if (w <= 0 || h <= 0) return null
    if (w <= maxDim && h <= maxDim) return src
    val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
    val targetW = (w * ratio).toInt().coerceAtLeast(1)
    val targetH = (h * ratio).toInt().coerceAtLeast(1)
    return runCatching { Bitmap.createScaledBitmap(src, targetW, targetH, true) }.getOrDefault(src)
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
      NotificationLiveStore.updateFromActiveNotifications(applicationContext, activeNotifications)
    }
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    super.onNotificationPosted(sbn)
    runCatching {
      NotificationLiveStore.updateFromActiveNotifications(applicationContext, activeNotifications)
    }
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    super.onNotificationRemoved(sbn)
    runCatching {
      NotificationLiveStore.updateFromActiveNotifications(applicationContext, activeNotifications)
    }
  }
}
