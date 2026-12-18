package adrino.metro.domain.layout

import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroGridLayoutEngineTest {

  private fun tile(id: Long, size: TileSize, order: Int = id.toInt()) = PinnedTile(
    id = id,
    tileKind = TileKind.APP,
    customLabel = "Tile $id",
    tileSize = size,
    sortOrder = order,
  )

  @Test
  fun `empty tile list returns zero rows and no placements`() {
    val result = MetroGridLayoutEngine.layout(emptyList())
    assertTrue(result.placedTiles.isEmpty())
    assertEquals(0, result.totalRows)
  }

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

    assertNoOverlapAndInBounds(result)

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

    assertEquals(4, layout.placedTiles.size)
    assertNoOverlapAndInBounds(layout)
    assertEquals(4, layout.totalRows)
    assertEquals(listOf(0, 1, 2, 3), compacted.map { it.sortOrder })
  }

  @Test
  fun `compactOrder preserves single tile unchanged`() {
    val single = listOf(tile(42, TileSize.WIDE, order = 7))
    val compacted = MetroGridLayoutEngine.compactOrder(single)
    assertEquals(single, compacted)
  }

  @Test
  fun `all wide tiles stack vertically with two rows each`() {
    val tiles = listOf(
      tile(1, TileSize.WIDE),
      tile(2, TileSize.WIDE),
      tile(3, TileSize.WIDE),
    )

    val result = MetroGridLayoutEngine.layout(tiles)
    assertNoOverlapAndInBounds(result)
    assertEquals(listOf(0, 2, 4), result.placedTiles.map { it.row })
    assertEquals(listOf(0, 0, 0), result.placedTiles.map { it.col })
    assertEquals(6, result.totalRows)
  }

  private fun assertNoOverlapAndInBounds(result: MetroGridLayoutResult) {
    val usedCells = mutableSetOf<Pair<Int, Int>>()
    result.placedTiles.forEach { placed ->
      for (r in placed.row until placed.row + placed.tile.tileSize.rows) {
        for (c in placed.col until placed.col + placed.tile.tileSize.cols) {
          assertTrue("Column out of bounds: $c", c in 0 until MetroGridLayoutEngine.COLUMNS)
          assertTrue("Overlapping cell ($c, $r)", usedCells.add(c to r))
        }
      }
    }
  }
}
