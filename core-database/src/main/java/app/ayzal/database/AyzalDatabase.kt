package app.ayzal.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        LibraryEntity::class,
        ProgressEntity::class,
        HistoryEntity::class,
        SearchHistoryEntity::class,
        ProviderEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AyzalDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun libraryDao(): LibraryDao
    abstract fun progressDao(): ProgressDao
    abstract fun historyDao(): HistoryDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun providerDao(): ProviderDao

    companion object {
        fun build(context: Context): AyzalDatabase =
            Room.databaseBuilder(context.applicationContext, AyzalDatabase::class.java, "ayzal.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
