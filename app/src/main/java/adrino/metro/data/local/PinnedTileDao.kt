package adrino.metro.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PinnedTileDao {
  @Query("SELECT * FROM pinned_tiles ORDER BY sortOrder ASC, id ASC")
  fun observeAllTiles(): Flow<List<PinnedTileEntity>>

  @Query("SELECT * FROM pinned_tiles ORDER BY sortOrder ASC, id ASC")
  suspend fun getAllTilesOnce(): List<PinnedTileEntity>

  @Query("SELECT COUNT(*) FROM pinned_tiles")
  suspend fun getTileCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTile(tile: PinnedTileEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTiles(tiles: List<PinnedTileEntity>)

  @Update
  suspend fun updateTile(tile: PinnedTileEntity)

  @Update
  suspend fun updateTiles(tiles: List<PinnedTileEntity>)

  @Query("DELETE FROM pinned_tiles WHERE id = :id")
  suspend fun deleteTileById(id: Long)

  @Query("DELETE FROM pinned_tiles WHERE packageName = :packageName")
  suspend fun deleteByPackageName(packageName: String)

  @Query("DELETE FROM pinned_tiles")
  suspend fun deleteAllTiles()

  @Transaction
  suspend fun swapOrders(first: PinnedTileEntity, second: PinnedTileEntity) {
    updateTile(first.copy(sortOrder = second.sortOrder))
    updateTile(second.copy(sortOrder = first.sortOrder))
  }

  @Transaction
  suspend fun replaceAllTiles(tiles: List<PinnedTileEntity>) {
    deleteAllTiles()
    if (tiles.isNotEmpty()) {
      insertTiles(tiles)
    }
  }
}
