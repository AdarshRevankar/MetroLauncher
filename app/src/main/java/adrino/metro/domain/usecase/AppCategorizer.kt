package adrino.metro.domain.usecase

import adrino.metro.domain.model.AppCategory

/**
 * Pure Kotlin app classifier mapping Android ApplicationInfo category codes and
 * package/label tokens into Metro All Apps groups.
 */
object AppCategorizer {
  // Mirror android.content.pm.ApplicationInfo constants so this stays pure JVM-testable.
  const val CATEGORY_GAME = 0
  const val CATEGORY_AUDIO = 1
  const val CATEGORY_VIDEO = 2
  const val CATEGORY_IMAGE = 3
  const val CATEGORY_SOCIAL = 4
  const val CATEGORY_NEWS = 5
  const val CATEGORY_MAPS = 6
  const val CATEGORY_PRODUCTIVITY = 7
  const val CATEGORY_ACCESSIBILITY = 8

  fun classify(
    packageName: String,
    label: String,
    apiCategory: Int? = null,
    isGameFlag: Boolean = false,
  ): AppCategory {
    if (apiCategory != null) {
      when (apiCategory) {
        CATEGORY_AUDIO -> return AppCategory.MUSIC_AUDIO
        CATEGORY_VIDEO, CATEGORY_IMAGE -> return AppCategory.VIDEO_PHOTO
        CATEGORY_SOCIAL -> return AppCategory.SOCIAL
        CATEGORY_GAME -> return AppCategory.GAMES
        CATEGORY_PRODUCTIVITY, CATEGORY_NEWS -> return AppCategory.PRODUCTIVITY
        CATEGORY_MAPS -> return AppCategory.MAPS_TRAVEL
        CATEGORY_ACCESSIBILITY -> return AppCategory.TOOLS
      }
    }
    if (isGameFlag) return AppCategory.GAMES

    val haystack = "${packageName.lowercase()} ${label.lowercase()}"
    return when {
      haystack.containsAny(
        "spotify", "music", "audio", "podcast", "sound", "radio", "tidal", "deezer", "pandora",
      ) -> AppCategory.MUSIC_AUDIO

      haystack.containsAny(
        "whatsapp", "telegram", "signal", "discord", "slack", "messenger", "chat",
        "sms", "mms", "dialer", "phone", "contacts", "instagram", "twitter", "facebook",
        "threads", "snap",
      ) -> AppCategory.SOCIAL

      haystack.containsAny(
        "youtube", "netflix", "video", "camera", "photos", "gallery", "vlc", "plex",
        "twitch", "tiktok",
      ) -> AppCategory.VIDEO_PHOTO

      haystack.containsAny("game", "play", "chess", "puzzle", "arcade") -> AppCategory.GAMES

      haystack.containsAny(
        "maps", "uber", "lyft", "transit", "waze", "travel", "flight", "navigator", "gps",
      ) -> AppCategory.MAPS_TRAVEL

      haystack.containsAny(
        "mail", "gmail", "outlook", "calendar", "notes", "keep", "docs", "sheets",
        "drive", "notion", "todo", "tasks", "office",
      ) -> AppCategory.PRODUCTIVITY

      haystack.containsAny(
        "settings", "files", "clock", "alarm", "calc", "calculator", "browser",
        "chrome", "firefox", "weather", "terminal", "recorder",
      ) -> AppCategory.TOOLS

      else -> AppCategory.OTHER
    }
  }

  private fun String.containsAny(vararg tokens: String): Boolean = tokens.any { this.contains(it) }
}
