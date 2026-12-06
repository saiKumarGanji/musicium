package com.musicium.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "overrides")
data class KindOverride(
    @PrimaryKey val contentKey: String,
    val kindName: String
)

@Entity(tableName = "favourites")
data class Favourite(
    @PrimaryKey val contentKey: String
)

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdSec: Long = System.currentTimeMillis() / 1000L
)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "contentKey"])
data class PlaylistTrack(
    val playlistId: Long,
    val contentKey: String,
    val position: Int
)

data class PlaylistWithCount(
    val id: Long,
    val name: String,
    val trackCount: Int
)

/** One song play with wall-clock bounds. endSec = 0 while still playing. */
@Entity(tableName = "play_log")
data class PlayLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: Long,
    val title: String,
    val artist: String,
    val startSec: Long,
    val endSec: Long = 0L
)

@Dao
interface LibraryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putOverride(o: KindOverride)

    @Query("SELECT * FROM overrides")
    suspend fun allOverrides(): List<KindOverride>

    @Query("DELETE FROM overrides")
    suspend fun clearOverrides()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavourite(f: Favourite)

    @Query("DELETE FROM favourites WHERE contentKey = :key")
    suspend fun removeFavourite(key: String)

    @Query("SELECT contentKey FROM favourites")
    suspend fun allFavourites(): List<String>

    @Insert
    suspend fun createPlaylist(p: Playlist): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id")
    suspend fun clearPlaylistTracks(id: Long)

    @Query("SELECT p.id AS id, p.name AS name, COUNT(t.contentKey) AS trackCount FROM playlists p LEFT JOIN playlist_tracks t ON t.playlistId = p.id GROUP BY p.id ORDER BY p.id")
    suspend fun playlistsWithCounts(): List<PlaylistWithCount>

    @Query("SELECT contentKey FROM playlist_tracks WHERE playlistId = :id ORDER BY position")
    suspend fun tracksOf(id: Long): List<String>

    @Query("SELECT playlistId FROM playlist_tracks WHERE contentKey = :key")
    suspend fun playlistsContaining(key: String): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrack(t: PlaylistTrack)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :id")
    suspend fun nextPosition(id: Long): Int

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id AND contentKey = :key")
    suspend fun removeTrack(id: Long, key: String)

    @Insert
    suspend fun insertPlay(p: PlayLog): Long

    @Query("UPDATE play_log SET endSec = :endSec WHERE id = :id")
    suspend fun closePlay(id: Long, endSec: Long)

    @Query("SELECT * FROM play_log WHERE startSec >= :sinceSec ORDER BY startSec DESC")
    suspend fun recentPlays(sinceSec: Long): List<PlayLog>
}
