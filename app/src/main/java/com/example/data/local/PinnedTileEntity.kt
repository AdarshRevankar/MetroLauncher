package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.TileKind
import com.example.model.TileSize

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
