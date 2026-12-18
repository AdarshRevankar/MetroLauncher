package adrino.metro.data.local

import adrino.metro.domain.model.PinnedTile

object TileEntityMapper {
  fun toDomain(entity: PinnedTileEntity): PinnedTile = PinnedTile(
    id = entity.id,
    tileKind = entity.tileKind,
    packageName = entity.packageName,
    activityName = entity.activityName,
    customLabel = entity.customLabel,
    tileSize = entity.tileSize,
    accentColorHex = entity.accentColorHex,
    useMonochromeIcon = entity.useMonochromeIcon,
    enableLiveFlip = entity.enableLiveFlip,
    sortOrder = entity.sortOrder,
  )

  fun toEntity(tile: PinnedTile): PinnedTileEntity = PinnedTileEntity(
    id = tile.id,
    tileKind = tile.tileKind,
    packageName = tile.packageName,
    activityName = tile.activityName,
    customLabel = tile.customLabel,
    tileSize = tile.tileSize,
    accentColorHex = tile.accentColorHex,
    useMonochromeIcon = tile.useMonochromeIcon,
    enableLiveFlip = tile.enableLiveFlip,
    sortOrder = tile.sortOrder,
  )
}
