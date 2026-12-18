package adrino.metro.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import adrino.metro.domain.model.TileKind
import adrino.metro.domain.model.TileSize

class MetroTypeConverters {
  @TypeConverter fun fromTileKind(kind: TileKind): String = kind.name
  @TypeConverter fun toTileKind(raw: String): TileKind = TileKind.valueOf(raw)
  @TypeConverter fun fromTileSize(size: TileSize): String = size.name
  @TypeConverter fun toTileSize(raw: String): TileSize = TileSize.valueOf(raw)
}

@Database(entities = [PinnedTileEntity::class], version = 2, exportSchema = false)
@TypeConverters(MetroTypeConverters::class)
abstract class MetroDatabase : RoomDatabase() {
  abstract fun pinnedTileDao(): PinnedTileDao

  companion object {
    @Volatile private var INSTANCE: MetroDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE pinned_tiles SET useMonochromeIcon = 0 WHERE tileKind = 'APP'")
      }
    }

    fun getInstance(context: Context): MetroDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          MetroDatabase::class.java,
          "metrotile_launcher.db",
        )
          .addMigrations(MIGRATION_1_2)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
