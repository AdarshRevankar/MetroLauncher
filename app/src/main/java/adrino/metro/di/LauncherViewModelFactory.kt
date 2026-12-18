package adrino.metro.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import adrino.metro.ui.viewmodel.LauncherViewModel

class LauncherViewModelFactory(
  private val container: AppContainer,
) : ViewModelProvider.Factory {

  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(LauncherViewModel::class.java)) {
      return LauncherViewModel(
        tileRepo = container.tileRepository,
        themeRepo = container.themePreferencesRepository,
        appsRepo = container.installedAppsRepository,
        iconPackRepo = container.iconPackRepository,
        telemetryRepo = container.systemTelemetryRepository,
        notificationRepo = container.notificationRepository,
        galleryMediaRepo = container.galleryMediaRepository,
        appUsageRepo = container.appUsageRepository,
        systemNavigator = container.systemNavigator,
        buildGallerySlidesUseCase = container.buildGallerySlidesUseCase,
        smartLayoutUseCase = container.smartLayoutUseCase,
      ) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
  }
}
