package adrino.metro.data.local

import adrino.metro.domain.layout.MetroGridLayoutEngine
import adrino.metro.domain.model.InstalledApp
import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize
import adrino.metro.domain.repository.TileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomTileRepository(private val dao: PinnedTileDao) : TileRepository {

  override val pinnedTiles: Flow<List<PinnedTile>> = dao.observeAllTiles().map { list ->
    list.map(TileEntityMapper::toDomain)
  }

  override suspend fun seedInitialLayoutIfEmpty(installedApps: List<InstalledApp>) {
    if (dao.getTileCount() > 0) return

    val initialTiles = mutableListOf<PinnedTileEntity>()
    var order = 0

    // Classic WP 8.1 top mosaic: Clock & Date (2x2) + two Small installed apps + System Stats (2x2) + Wide Live Gallery (4x2)
    initialTiles += PinnedTileEntity(
      tileKind = TileKind.CLOCK_CALENDAR,
      customLabel = "Clock & Date",
      tileSize = TileSize.MEDIUM,
      useMonochromeIcon = true,
      enableLiveFlip = true,
      sortOrder = order++,
    )

    val appsIterator = installedApps.iterator()

    repeat(2) {
      if (appsIterator.hasNext()) {
        val app = appsIterator.next()
        initialTiles += PinnedTileEntity(
          tileKind = TileKind.APP,
          packageName = app.packageName,
          activityName = app.activityName,
          customLabel = app.label,
          tileSize = TileSize.SMALL,
          useMonochromeIcon = false,
          enableLiveFlip = true,
          sortOrder = order++,
        )
      }
    }

    initialTiles += PinnedTileEntity(
      tileKind = TileKind.SYSTEM_STATS,
      customLabel = "Device",
      tileSize = TileSize.MEDIUM,
      useMonochromeIcon = true,
      enableLiveFlip = true,
      sortOrder = order++,
    )

    initialTiles += PinnedTileEntity(
      tileKind = TileKind.LIVE_GALLERY,
      customLabel = "Photos",
      tileSize = TileSize.WIDE,
      useMonochromeIcon = true,
      enableLiveFlip = true,
      sortOrder = order++,
    )

    val pattern = listOf(TileSize.MEDIUM, TileSize.SMALL, TileSize.SMALL, TileSize.MEDIUM)
    var idx = 0
    while (appsIterator.hasNext() && idx < pattern.size) {
      val app = appsIterator.next()
      initialTiles += PinnedTileEntity(
        tileKind = TileKind.APP,
        packageName = app.packageName,
        activityName = app.activityName,
        customLabel = app.label,
        tileSize = pattern[idx],
        useMonochromeIcon = false,
        enableLiveFlip = true,
        sortOrder = order++,
      )
      idx++
    }

    initialTiles += PinnedTileEntity(
      tileKind = TileKind.LAUNCHER_SETTINGS,
      customLabel = "Theme & Tiles",
      tileSize = TileSize.SMALL,
      useMonochromeIcon = true,
      enableLiveFlip = false,
      sortOrder = order++,
    )

    if (appsIterator.hasNext()) {
      val app = appsIterator.next()
      initialTiles += PinnedTileEntity(
        tileKind = TileKind.APP,
        packageName = app.packageName,
        activityName = app.activityName,
        customLabel = app.label,
        tileSize = TileSize.SMALL,
        useMonochromeIcon = false,
        enableLiveFlip = true,
        sortOrder = order++,
      )
    }

    dao.insertTiles(initialTiles)
  }

  override suspend fun pinApp(app: InstalledApp, size: TileSize) {
    val existing = dao.getAllTilesOnce()
    val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
    dao.insertTile(
      PinnedTileEntity(
        tileKind = TileKind.APP,
        packageName = app.packageName,
        activityName = app.activityName,
        customLabel = app.label,
        tileSize = size,
        useMonochromeIcon = false,
        enableLiveFlip = true,
        sortOrder = nextOrder,
      )
    )
  }

  override suspend fun pinSystemTile(kind: TileKind, label: String, size: TileSize) {
    val existing = dao.getAllTilesOnce()
    val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
    dao.insertTile(
      PinnedTileEntity(
        tileKind = kind,
        customLabel = label,
        tileSize = size,
        useMonochromeIcon = true,
        enableLiveFlip = true,
        sortOrder = nextOrder,
      )
    )
  }

  override suspend fun updateTile(tile: PinnedTile) {
    dao.updateTile(TileEntityMapper.toEntity(tile))
  }

  override suspend fun setTileSize(tileId: Long, newSize: TileSize) {
    val current = dao.getAllTilesOnce().find { it.id == tileId } ?: return
    if (current.tileSize != newSize) {
      dao.updateTile(current.copy(tileSize = newSize))
    }
  }

  override suspend fun compactGrid() {
    val current = dao.getAllTilesOnce().map(TileEntityMapper::toDomain)
    val compacted = MetroGridLayoutEngine.compactOrder(current).map(TileEntityMapper::toEntity)
    dao.updateTiles(compacted)
  }

  override suspend fun unpinTile(tileId: Long) {
    dao.deleteTileById(tileId)
  }

  override suspend fun unpinPackage(packageName: String) {
    dao.deleteByPackageName(packageName)
  }

  override suspend fun moveTileEarlier(tileId: Long) {
    val list = dao.getAllTilesOnce()
    val index = list.indexOfFirst { it.id == tileId }
    if (index > 0) {
      dao.swapOrders(list[index], list[index - 1])
    }
  }

  override suspend fun moveTileLater(tileId: Long) {
    val list = dao.getAllTilesOnce()
    val index = list.indexOfFirst { it.id == tileId }
    if (index in 0 until list.lastIndex) {
      dao.swapOrders(list[index], list[index + 1])
    }
  }

  override suspend fun resetDefaultLayout(installedApps: List<InstalledApp>) {
    val current = dao.getAllTilesOnce()
    current.forEach { dao.deleteTileById(it.id) }
    seedInitialLayoutIfEmpty(installedApps)
  }
}
