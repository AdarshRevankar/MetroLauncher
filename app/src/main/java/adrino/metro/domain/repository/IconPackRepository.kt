package adrino.metro.domain.repository

import adrino.metro.domain.model.IconPackInfo
import adrino.metro.domain.model.InstalledApp

interface IconPackRepository {
  suspend fun discoverIconPacks(): List<IconPackInfo>
  suspend fun applyIconPack(apps: List<InstalledApp>, packageName: String?): List<InstalledApp>
}
