package adrino.metro

import adrino.metro.data.local.MetroGridLayoutEngine
import adrino.metro.data.local.PinnedTileEntity
import adrino.metro.model.TileKind
import adrino.metro.model.TileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroGridLayoutEngineTest {

  private fun tile(id: Long, size: TileSize) = PinnedTileEntity(
    id = id,
    tileKind = TileKind.APP,
    customLabel = "Tile $id",
    tileSize = size,
    sortOrder = id.toInt(),
  )

  @Test
  fun `packs medium plus two small plus medium cleanly in 4 columns`() {
    val tiles = listOf(
      tile(1, TileSize.MEDIUM),
      tile(2, TileSize.SMALL),
      tile(3, TileSize.SMALL),
      tile(4, TileSize.MEDIUM),
      tile(5, TileSize.WIDE),
    )

    val result = MetroGridLayoutEngine.layout(tiles)
    assertEquals(5, result.placedTiles.size)

    // Verify no cell overlaps and all coordinates stay within 4 columns
    val usedCells = mutableSetOf<Pair<Int, Int>>()
    result.placedTiles.forEach { placed ->
      for (r in placed.row until placed.row + placed.tile.tileSize.rows) {
        for (c in placed.col until placed.col + placed.tile.tileSize.cols) {
          assertTrue("Column out of bounds: $c", c in 0 until MetroGridLayoutEngine.COLUMNS)
          assertTrue("Overlapping cell ($c, $r)", usedCells.add(c to r))
        }
      }
    }

    // Wide tile should start at col 0, row 3 (since Medium #4 tucks into col 2, row 1..2)
    val widePlaced = result.placedTiles.last()
    assertEquals(0, widePlaced.col)
    assertEquals(3, widePlaced.row)
    assertEquals(5, result.totalRows)
  }

  @Test
  fun `compactOrder fills wide gaps with trailing small tiles`() {
    val tiles = listOf(
      tile(1, TileSize.MEDIUM),
      tile(2, TileSize.WIDE),
      tile(3, TileSize.SMALL),
      tile(4, TileSize.SMALL),
    )

    val compacted = MetroGridLayoutEngine.compactOrder(tiles)
    val layout = MetroGridLayoutEngine.layout(compacted)

    // Small 3 and Small 4 should tuck into cols 2..3 beside Medium 1 before Wide 2
    assertEquals(4, layout.placedTiles.size)
    assertEquals(4, layout.totalRows)
  }
}
