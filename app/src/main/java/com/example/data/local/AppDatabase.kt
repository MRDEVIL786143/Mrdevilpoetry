package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PoemEntity::class, FavoriteCollectionEntity::class, RecentSearchEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun poemDao(): PoemDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE poems ADD COLUMN source TEXT NOT NULL DEFAULT 'classic'")
                db.execSQL("ALTER TABLE poems ADD COLUMN normalizedUrdu TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE poems ADD COLUMN isHidden INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_poems_category ON poems(category)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_poems_type ON poems(type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_poems_source ON poems(source)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_poems_dateAdded ON poems(dateAdded)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_poems_isFavorite ON poems(isFavorite)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_poems_isHidden ON poems(isHidden)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_poems_normalizedUrdu ON poems(normalizedUrdu)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mr_devil_poetry.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
