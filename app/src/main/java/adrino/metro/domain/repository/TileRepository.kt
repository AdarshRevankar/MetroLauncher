package adrino.metro.domain.repository

import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize
import kotlinx.coroutines.flow.Flow

interface TileRepository {
  val pinnedTiles: Flow<List<PinnedTile>>

  suspend fun seedInitialLayoutIfEmpty(installedApps: List<InstalledApp>)
  suspend fun pinApp(app: InstalledApp, size: TileSize = TileSize.MEDIUM)
  suspend fun pinSystemTile(kind: TileKind, label: String, size: TileSize)
  suspend fun updateTile(tile: PinnedTile)
  suspend fun setTileSize(tileId: Long, newSize: TileSize)
  suspend fun compactGrid()
  suspend fun unpinTile(tileId: Long)
  suspend fun unpinPackage(packageName: String)
  suspend fun moveTileEarlier(tileId: Long)
  suspend fun moveTileLater(tileId: Long)
  suspend fun resetDefaultLayout(installedApps: List<InstalledApp>)
  suspend fun replaceAllTiles(tiles: List<PinnedTile>)
}
