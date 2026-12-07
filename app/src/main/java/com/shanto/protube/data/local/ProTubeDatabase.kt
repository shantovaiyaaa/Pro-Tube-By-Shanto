package com.shanto.protube.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WatchHistoryEntity::class,
        WatchLaterEntity::class,
        LikedVideoEntity::class,
        SubscriptionEntity::class,
        SearchHistoryEntity::class,
        PlaylistEntity::class,
        PlaylistVideoEntity::class,
        DownloadEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ProTubeDatabase : RoomDatabase() {
    abstract fun watchHistoryDao(): WatchHistoryDao
    abstract fun watchLaterDao(): WatchLaterDao
    abstract fun likedVideoDao(): LikedVideoDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        fun build(context: Context): ProTubeDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                ProTubeDatabase::class.java,
                "pro_tube_db"
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
