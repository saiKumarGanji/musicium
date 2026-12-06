package com.musicium.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [KindOverride::class, Favourite::class, Playlist::class, PlaylistTrack::class, PlayLog::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
}
