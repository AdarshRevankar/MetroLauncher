package adrino.metro.di

import android.content.Context
import adrino.metro.data.local.DataStoreThemePreferencesRepository
import adrino.metro.data.local.MetroDatabase
import adrino.metro.data.local.RoomTileRepository
import adrino.metro.data.system.AndroidAppUsageRepository
import adrino.metro.data.system.AndroidGalleryMediaRepository
import adrino.metro.data.system.AndroidIconPackRepository
import adrino.metro.data.system.AndroidInstalledAppsRepository
import adrino.metro.data.system.AndroidNotificationRepository
import adrino.metro.data.system.AndroidSystemNavigator
import adrino.metro.data.system.AndroidSystemTelemetryRepository
import adrino.metro.domain.repository.AppUsageRepository
import adrino.metro.domain.repository.GalleryMediaRepository
import adrino.metro.domain.repository.IconPackRepository
import adrino.metro.domain.repository.InstalledAppsRepository
import adrino.metro.domain.repository.NotificationRepository
import adrino.metro.domain.repository.SystemNavigator
import adrino.metro.domain.repository.SystemTelemetryRepository
import adrino.metro.domain.repository.ThemePreferencesRepository
import adrino.metro.domain.repository.TileRepository
import adrino.metro.domain.usecase.BuildGallerySlidesUseCase
import adrino.metro.domain.usecase.GroupAppsUseCase
import adrino.metro.domain.usecase.SmartLayoutUseCase

/**
 * Dependency injection container supplying singleton repositories and pure domain use cases
 * to ViewModels and Activities without requiring runtime reflection or code-gen frameworks.
 */
interface AppContainer {
  val tileRepository: TileRepository
  val themePreferencesRepository: ThemePreferencesRepository
  val installedAppsRepository: InstalledAppsRepository
  val iconPackRepository: IconPackRepository
  val systemTelemetryRepository: SystemTelemetryRepository
  val notificationRepository: NotificationRepository
  val galleryMediaRepository: GalleryMediaRepository
  val appUsageRepository: AppUsageRepository
  val systemNavigator: SystemNavigator
  val androidSystemNavigator: AndroidSystemNavigator
  val groupAppsUseCase: GroupAppsUseCase
  val buildGallerySlidesUseCase: BuildGallerySlidesUseCase
  val smartLayoutUseCase: SmartLayoutUseCase
}

class DefaultAppContainer(context: Context) : AppContainer {
  private val appContext = context.applicationContext

  private val database: MetroDatabase by lazy {
    MetroDatabase.getInstance(appContext)
  }

  override val tileRepository: TileRepository by lazy {
    RoomTileRepository(database.pinnedTileDao())
  }

  override val themePreferencesRepository: ThemePreferencesRepository by lazy {
    DataStoreThemePreferencesRepository(appContext)
  }

  override val installedAppsRepository: InstalledAppsRepository by lazy {
    AndroidInstalledAppsRepository(appContext)
  }

  override val iconPackRepository: IconPackRepository by lazy {
    AndroidIconPackRepository(appContext)
  }

  override val systemTelemetryRepository: SystemTelemetryRepository by lazy {
    AndroidSystemTelemetryRepository(appContext)
  }

  override val notificationRepository: NotificationRepository by lazy {
    AndroidNotificationRepository(appContext)
  }

  override val galleryMediaRepository: GalleryMediaRepository by lazy {
    AndroidGalleryMediaRepository(appContext)
  }

  override val appUsageRepository: AppUsageRepository by lazy {
    AndroidAppUsageRepository(appContext)
  }

  override val androidSystemNavigator: AndroidSystemNavigator by lazy {
    AndroidSystemNavigator(appContext)
  }

  override val systemNavigator: SystemNavigator
    get() = androidSystemNavigator

  override val groupAppsUseCase: GroupAppsUseCase by lazy {
    GroupAppsUseCase()
  }

  override val buildGallerySlidesUseCase: BuildGallerySlidesUseCase by lazy {
    BuildGallerySlidesUseCase()
  }

  override val smartLayoutUseCase: SmartLayoutUseCase by lazy {
    SmartLayoutUseCase()
  }
}
