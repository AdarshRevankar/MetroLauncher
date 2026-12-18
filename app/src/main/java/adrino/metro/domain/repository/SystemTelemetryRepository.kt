package adrino.metro.domain.repository

import adrino.metro.domain.model.BatteryTelemetry
import adrino.metro.domain.model.ClockSnapshot
import adrino.metro.domain.model.GalleryPreset
import adrino.metro.domain.model.NetworkTelemetry
import adrino.metro.domain.model.StorageTelemetry
import kotlinx.coroutines.flow.Flow

interface SystemTelemetryRepository {
  val galleryPresets: List<GalleryPreset>

  fun observeClock(): Flow<ClockSnapshot>
  fun observeBattery(): Flow<BatteryTelemetry>
  fun observeNetwork(): Flow<NetworkTelemetry>
  fun observeStorage(): Flow<StorageTelemetry>
}
