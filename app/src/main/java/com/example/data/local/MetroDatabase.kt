package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.model.TileKind
import com.example.model.TileSize

class MetroTypeConverters {
  @TypeConverter fun fromTileKind(kind: TileKind): String = kind.name
  @TypeConverter fun toTileKind(raw: String): TileKind = TileKind.valueOf(raw)
  @TypeConverter fun fromTileSize(size: TileSize): String = size.name
  @TypeConverter fun toTileSize(raw: String): TileSize = TileSize.valueOf(raw)
}

@Database(entities = [PinnedTileEntity::class], version = 1, exportSchema = false)
@TypeConverters(MetroTypeConverters::class)
abstract class MetroDatabase : RoomDatabase() {
  abstract fun pinnedTileDao(): PinnedTileDao

  companion object {
    @Volatile private var INSTANCE: MetroDatabase? = null

    fun getInstance(context: Context): MetroDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          MetroDatabase::class.java,
          "metrotile_launcher.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
