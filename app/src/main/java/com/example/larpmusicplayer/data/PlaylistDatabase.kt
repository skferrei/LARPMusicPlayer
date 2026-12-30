package com.example.larpmusicplayer.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

const val FAVORITES_ID = 1L

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

// The primary key makes a song appear only once per playlist
@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [ForeignKey(
        entity = Playlist::class,
        parentColumns = ["id"],
        childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class PlaylistSong(
    val playlistId: Long,
    val songId: String, // the song uri
    val addedAt: Long = System.currentTimeMillis()
)

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists")
    fun playlists(): Flow<List<Playlist>>

    @Query("SELECT * FROM playlist_songs ORDER BY addedAt")
    fun entries(): Flow<List<PlaylistSong>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(playlist: Playlist): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(entries: List<PlaylistSong>)

    // Saves the new order of a playlist
    @Update
    suspend fun update(entries: List<PlaylistSong>)

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :id AND songId = :songId")
    suspend fun remove(id: Long, songId: String)

    @Query("DELETE FROM playlist_songs WHERE songId = :songId")
    suspend fun removeEverywhere(songId: String)
}

@Database(entities = [Playlist::class, PlaylistSong::class], version = 1, exportSchema = false)
abstract class PlaylistDatabase : RoomDatabase() {
    abstract fun dao(): PlaylistDao

    companion object {
        private var instance: PlaylistDatabase? = null

        fun get(context: Context) = instance ?: Room.databaseBuilder(
            context.applicationContext, PlaylistDatabase::class.java, "music.db"
        ).build().also { instance = it }
    }
}