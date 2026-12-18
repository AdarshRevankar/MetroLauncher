package adrino.metro.domain.layout

import adrino.metro.domain.model.PinnedTile

data class PlacedTile(
  val tile: PinnedTile,
  val col: Int,
  val row: Int,
)

data class MetroGridLayoutResult(
  val placedTiles: List<PlacedTile>,
  val totalRows: Int,
)

/**
 * Packs Windows Phone 8.1 tiles (Small 1x1, Medium 2x2, Wide 4x2, Full 6x2) into a 6-column grid
 * so three Medium tiles sit side-by-side in a single row (2 + 2 + 2 = 6), a Wide tile pairs
 * cleanly with one Medium tile (4 + 2 = 6), and Full banners span the entire width cleanly.
 */
object MetroGridLayoutEngine {
  const val COLUMNS = 6

  fun layout(tiles: List<PinnedTile>): MetroGridLayoutResult {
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

  /**
   * Reorders tiles minimally so smaller tiles (Small 1x1, Medium 2x2) fill orphaned holes
   * left after resizing or unpinning, producing a tighter Windows Phone 8.1 mosaic.
   */
  fun compactOrder(tiles: List<PinnedTile>): List<PinnedTile> {
    if (tiles.size <= 1) return tiles
    val remaining = tiles.toMutableList()
    val ordered = mutableListOf<PinnedTile>()
    val occupied = mutableListOf<BooleanArray>()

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

    var row = 0
    while (remaining.isNotEmpty()) {
      ensureRows(row + 1)
      var placedAnyInRow = false
      var col = 0
      while (col < COLUMNS && remaining.isNotEmpty()) {
        if (occupied[row][col]) {
          col++
          continue
        }
        val candidateIdx = remaining.indexOfFirst { candidate ->
          val w = candidate.tileSize.cols.coerceAtMost(COLUMNS)
          val h = candidate.tileSize.rows
          canFit(col, row, w, h)
        }
        if (candidateIdx >= 0) {
          val picked = remaining.removeAt(candidateIdx)
          val w = picked.tileSize.cols.coerceAtMost(COLUMNS)
          val h = picked.tileSize.rows
          markOccupied(col, row, w, h)
          ordered += picked.copy(sortOrder = ordered.size)
          placedAnyInRow = true
          col += w
        } else {
          col++
        }
      }
      if (!placedAnyInRow) {
        row++
      }
    }
    return ordered
  }
}
