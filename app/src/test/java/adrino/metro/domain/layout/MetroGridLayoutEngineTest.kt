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
  fun `places three medium tiles side by side in a single 6-column row`() {
    val tiles = listOf(
      tile(1, TileSize.MEDIUM),
      tile(2, TileSize.MEDIUM),
      tile(3, TileSize.MEDIUM),
      tile(4, TileSize.FULL),
    )

    val result = MetroGridLayoutEngine.layout(tiles)
    assertNoOverlapAndInBounds(result)
    assertEquals(listOf(0, 2, 4, 0), result.placedTiles.map { it.col })
    assertEquals(listOf(0, 0, 0, 2), result.placedTiles.map { it.row })
    assertEquals(4, result.totalRows)
  }

  @Test
  fun `pairs wide 4x2 tile beside medium 2x2 tile on the same 6-column row`() {
    val tiles = listOf(
      tile(1, TileSize.WIDE),
      tile(2, TileSize.MEDIUM),
    )

    val result = MetroGridLayoutEngine.layout(tiles)
    assertNoOverlapAndInBounds(result)
    assertEquals(listOf(0, 4), result.placedTiles.map { it.col })
    assertEquals(listOf(0, 0), result.placedTiles.map { it.row })
    assertEquals(2, result.totalRows)
  }

  @Test
  fun `compactOrder fills trailing 2x2 gap beside wide tile`() {
    val tiles = listOf(
      tile(1, TileSize.WIDE),
      tile(2, TileSize.FULL),
      tile(3, TileSize.MEDIUM),
    )

    val compacted = MetroGridLayoutEngine.compactOrder(tiles)
    val layout = MetroGridLayoutEngine.layout(compacted)

    assertNoOverlapAndInBounds(layout)
    assertEquals(4, layout.totalRows)
    assertEquals(listOf(0, 1, 2), compacted.map { it.sortOrder })
  }

  @Test
  fun `compactOrder preserves single tile unchanged`() {
    val single = listOf(tile(42, TileSize.FULL, order = 7))
    val compacted = MetroGridLayoutEngine.compactOrder(single)
    assertEquals(single, compacted)
  }

  @Test
  fun `all full tiles stack vertically with two rows each`() {
    val tiles = listOf(
      tile(1, TileSize.FULL),
      tile(2, TileSize.FULL),
      tile(3, TileSize.FULL),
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
