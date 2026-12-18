package adrino.metro.data.local

import adrino.metro.model.InstalledApp
import adrino.metro.model.TileKind
import adrino.metro.model.TileSize
import kotlinx.coroutines.flow.Flow

class TileRepository(private val dao: PinnedTileDao) {
  val pinnedTiles: Flow<List<PinnedTileEntity>> = dao.observeAllTiles()

  suspend fun seedInitialLayoutIfEmpty(installedApps: List<InstalledApp>) {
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

    // Add first 2 installed apps as Small 1x1 tiles to sit crisply alongside Clock & Date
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

    // Add System Stats as Medium 2x2
    initialTiles += PinnedTileEntity(
      tileKind = TileKind.SYSTEM_STATS,
      customLabel = "Device",
      tileSize = TileSize.MEDIUM,
      useMonochromeIcon = true,
      enableLiveFlip = true,
      sortOrder = order++,
    )

    // Wide Live Gallery tile (4x2) showcasing real-time scenic preview
    initialTiles += PinnedTileEntity(
      tileKind = TileKind.LIVE_GALLERY,
      customLabel = "Photos",
      tileSize = TileSize.WIDE,
      useMonochromeIcon = true,
      enableLiveFlip = true,
      sortOrder = order++,
    )

    // Pin next 4 installed apps in varied Medium & Small Metro proportions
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

    // Metro Settings tile
    initialTiles += PinnedTileEntity(
      tileKind = TileKind.LAUNCHER_SETTINGS,
      customLabel = "Theme & Tiles",
      tileSize = TileSize.SMALL,
      useMonochromeIcon = true,
      enableLiveFlip = false,
      sortOrder = order++,
    )

    // One more installed app if available to pair neatly with Settings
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

  suspend fun pinApp(app: InstalledApp, size: TileSize = TileSize.MEDIUM) {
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

  suspend fun pinSystemTile(kind: TileKind, label: String, size: TileSize) {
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

  suspend fun updateTile(tile: PinnedTileEntity) {
    dao.updateTile(tile)
  }

  suspend fun setTileSize(tileId: Long, newSize: TileSize) {
    val current = dao.getAllTilesOnce().find { it.id == tileId } ?: return
    if (current.tileSize != newSize) {
      dao.updateTile(current.copy(tileSize = newSize))
    }
  }

  suspend fun compactGrid() {
    val current = dao.getAllTilesOnce()
    val compacted = MetroGridLayoutEngine.compactOrder(current)
    dao.updateTiles(compacted)
  }

  suspend fun unpinTile(tileId: Long) {
    dao.deleteTileById(tileId)
  }

  suspend fun unpinPackage(packageName: String) {
    dao.deleteByPackageName(packageName)
  }

  suspend fun moveTileEarlier(tileId: Long) {
    val list = dao.getAllTilesOnce()
    val index = list.indexOfFirst { it.id == tileId }
    if (index > 0) {
      dao.swapOrders(list[index], list[index - 1])
    }
  }

  suspend fun moveTileLater(tileId: Long) {
    val list = dao.getAllTilesOnce()
    val index = list.indexOfFirst { it.id == tileId }
    if (index in 0 until list.lastIndex) {
      dao.swapOrders(list[index], list[index + 1])
    }
  }

  suspend fun resetDefaultLayout(installedApps: List<InstalledApp>) {
    val current = dao.getAllTilesOnce()
    current.forEach { dao.deleteTileById(it.id) }
    seedInitialLayoutIfEmpty(installedApps)
  }
}
