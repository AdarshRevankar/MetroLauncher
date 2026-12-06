package adrino.metro.data.local

data class PlacedTile(
  val tile: PinnedTileEntity,
  val col: Int,
  val row: Int,
)

data class MetroGridLayoutResult(
  val placedTiles: List<PlacedTile>,
  val totalRows: Int,
)

/**
 * Packs Windows Phone 8.1 tiles (Small 1x1, Medium 2x2, Wide 4x2) into a 4-column grid
 * using a deterministic top-left first-fit bin-packing algorithm so asymmetric square and
 * rectangular tiles fill gaps cleanly without overlap.
 */
object MetroGridLayoutEngine {
  const val COLUMNS = 4

  fun layout(tiles: List<PinnedTileEntity>): MetroGridLayoutResult {
    if (tiles.isEmpty()) return MetroGridLayoutResult(emptyList(), 0)

    val occupied = mutableListOf<BooleanArray>()
    val placed = mutableListOf<PlacedTile>()

    fun ensureRows(neededRows: Int) {
      while (occupied.size < neededRows) {
        occupied.add(BooleanArray(COLUMNS))
      }
    }

    fun canFit(startCol: Int, startRow: Int, width: Int, height: Int): Boolean {
      if (startCol + width > COLUMNS) return false
      ensureRows(startRow + height)
      for (r in startRow until startRow + height) {
        for (c in startCol until startCol + width) {
          if (occupied[r][c]) return false
        }
      }
      return true
    }

    fun markOccupied(startCol: Int, startRow: Int, width: Int, height: Int) {
      ensureRows(startRow + height)
      for (r in startRow until startRow + height) {
        for (c in startCol until startCol + width) {
          occupied[r][c] = true
        }
      }
    }

    for (tile in tiles) {
      val w = tile.tileSize.cols.coerceAtMost(COLUMNS)
      val h = tile.tileSize.rows
      var row = 0
      var found = false
      while (!found) {
        for (col in 0..(COLUMNS - w)) {
          if (canFit(col, row, w, h)) {
            markOccupied(col, row, w, h)
            placed += PlacedTile(tile = tile, col = col, row = row)
            found = true
            break
          }
        }
        if (!found) row++
      }
    }

    val maxRow = placed.maxOfOrNull { it.row + it.tile.tileSize.rows } ?: 0
    return MetroGridLayoutResult(placedTiles = placed, totalRows = maxRow)
  }
}
