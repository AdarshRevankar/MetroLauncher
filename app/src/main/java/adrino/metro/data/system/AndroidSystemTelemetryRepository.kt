package adrino.metro.data.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import adrino.metro.R
import adrino.metro.domain.model.BatteryTelemetry
import adrino.metro.domain.model.ClockSnapshot
import adrino.metro.domain.model.GalleryPreset
import adrino.metro.domain.model.NetworkTelemetry
import adrino.metro.domain.model.StorageTelemetry
import adrino.metro.domain.repository.SystemTelemetryRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow

class AndroidSystemTelemetryRepository(
  private val context: Context,
) : SystemTelemetryRepository {

  override val galleryPresets: List<GalleryPreset> = listOf(
    GalleryPreset(
      id = "alpine",
      title = "Glacial Sunrise",
      location = "Alpine Ridge",
      drawableRes = R.drawable.img_gallery_alpine_1796581785654,
    ),
    GalleryPreset(
      id = "aurora",
      title = "Northern Lights",
      location = "Arctic Fjord",
      drawableRes = R.drawable.img_gallery_aurora_1796581785012,
    ),
    GalleryPreset(
      id = "coast",
      title = "Basalt Twilight",
      location = "Volcanic Coast",
      drawableRes = R.drawable.img_gallery_coast_1796581785763,
    ),
    GalleryPreset(
      id = "desert",
      title = "Amber Dunes",
      location = "Red Erg",
      drawableRes = R.drawable.img_gallery_desert_1796581786265,
    ),
  )

  override fun observeClock(): Flow<ClockSnapshot> = flow {
    val timeFmt = SimpleDateFormat("hh:mm", Locale.getDefault())
    val secFmt = SimpleDateFormat("ss", Locale.getDefault())
    val amPmFmt = SimpleDateFormat("a", Locale.getDefault())
    val dowFmt = SimpleDateFormat("EEEE", Locale.getDefault())
    val monthDayFmt = SimpleDateFormat("MMMM d", Locale.getDefault())
    val yearFmt = SimpleDateFormat("yyyy", Locale.getDefault())
    val dayNumFmt = SimpleDateFormat("d", Locale.getDefault())

    while (true) {
      val now = Calendar.getInstance().time
      emit(
        ClockSnapshot(
          timeFormatted = timeFmt.format(now),
          secondsFormatted = secFmt.format(now),
          amPm = amPmFmt.format(now),
          dayOfWeek = dowFmt.format(now),
          monthDay = monthDayFmt.format(now),
          year = yearFmt.format(now),
          dayNumber = dayNumFmt.format(now),
        )
      )
      delay(1000L)
    }
  }

  override fun observeBattery(): Flow<BatteryTelemetry> = callbackFlow {
    fun readBattery(intent: Intent?): BatteryTelemetry {
      if (intent == null) return BatteryTelemetry()
      val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
      val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
      val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
      val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
      val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
      val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 280)
      return BatteryTelemetry(
        levelPercent = pct,
        isCharging = charging,
        temperatureC = tempTenths / 10f,
      )
    }

    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        trySend(readBattery(intent))
      }
    }

    val initial = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    trySend(readBattery(initial))

    awaitClose {
      runCatching { context.unregisterReceiver(receiver) }
    }
  }

  override fun observeNetwork(): Flow<NetworkTelemetry> = callbackFlow {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun currentStatus(): NetworkTelemetry {
      val network = cm.activeNetwork ?: return NetworkTelemetry(false, "Offline", "No signal")
      val caps = cm.getNetworkCapabilities(network)
        ?: return NetworkTelemetry(false, "Offline", "No signal")
      return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
          NetworkTelemetry(true, "Wi-Fi", "Connected")
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
          NetworkTelemetry(true, "Cellular", "Active data")
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ->
          NetworkTelemetry(true, "Ethernet", "Wired link")
        else -> NetworkTelemetry(true, "Online", "Connected")
      }
    }

    trySend(currentStatus())

    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        trySend(currentStatus())
      }

      override fun onLost(network: Network) {
        trySend(currentStatus())
      }

      override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
        trySend(currentStatus())
      }
    }

    runCatching { cm.registerDefaultNetworkCallback(callback) }
    awaitClose {
      runCatching { cm.unregisterNetworkCallback(callback) }
    }
  }

  override fun observeStorage(): Flow<StorageTelemetry> = flow {
    while (true) {
      val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
      if (stat != null) {
        val totalBytes = stat.totalBytes.toDouble().coerceAtLeast(1.0)
        val freeBytes = stat.availableBytes.toDouble().coerceAtLeast(0.0)
        val gbDiv = 1024.0 * 1024.0 * 1024.0
        val totalGb = (totalBytes / gbDiv).toFloat()
        val freeGb = (freeBytes / gbDiv).toFloat()
        val usedPct = (((totalBytes - freeBytes) / totalBytes) * 100.0).toInt().coerceIn(0, 100)
        emit(StorageTelemetry(freeGb = freeGb, totalGb = totalGb, usedPercent = usedPct))
      } else {
        emit(StorageTelemetry())
      }
      delay(15_000L)
    }
  }
}
