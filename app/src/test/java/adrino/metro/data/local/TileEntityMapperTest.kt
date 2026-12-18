package adrino.metro.data.local

import adrino.metro.domain.model.PinnedTile
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize
import org.junit.Assert.assertEquals
import org.junit.Test

class TileEntityMapperTest {

  @Test
  fun `round trips PinnedTile and PinnedTileEntity without losing fields`() {
    val domain = PinnedTile(
      id = 12L,
      tileKind = TileKind.APP,
      packageName = "com.spotify.music",
      activityName = "com.spotify.music.MainActivity",
      customLabel = "Spotify",
      tileSize = TileSize.WIDE,
      accentColorHex = 0xFF008A00,
      useMonochromeIcon = false,
      enableLiveFlip = true,
      sortOrder = 4,
    )

    val entity = TileEntityMapper.toEntity(domain)
    val mappedBack = TileEntityMapper.toDomain(entity)

    assertEquals(domain, mappedBack)
  }
}
