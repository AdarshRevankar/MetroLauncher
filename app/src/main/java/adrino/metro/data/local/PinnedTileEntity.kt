package adrino.metro.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize

@Entity(tableName = "pinned_tiles")
data class PinnedTileEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val tileKind: TileKind,
  val packageName: String? = null,
  val activityName: String? = null,
  val customLabel: String,
  val tileSize: TileSize,
  val accentColorHex: Long? = null,
  val useMonochromeIcon: Boolean = true,
  val enableLiveFlip: Boolean = true,
  val sortOrder: Int,
)
