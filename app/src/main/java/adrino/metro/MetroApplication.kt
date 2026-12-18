package adrino.metro

import android.app.Application
import adrino.metro.di.AppContainer
import adrino.metro.di.DefaultAppContainer

class MetroApplication : Application() {
  lateinit var appContainer: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    appContainer = DefaultAppContainer(this)
  }
}
