package com.celeste.musicplayer.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.celeste.musicplayer.model.NetworkProtocol
import com.celeste.musicplayer.model.NetworkSourceConfig
import com.celeste.musicplayer.model.TrackItem
import com.celeste.musicplayer.model.UserPlaylist
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val contentUri: String,
    val albumArtUri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String,
    val durationMs: Long,
    val trackNumber: Int,
    val discNumber: Int,
    val year: Int,
    val genre: String,
    val filePath: String,
    val folderPath: String,
    val codec: String,
    val bits: Int,
    val sampleRate: Int,
    val bitrate: Int,
    val isFavorite: Boolean,
    val rating: Int,
    val playCount: Int,
    val lastPlayedMs: Long,
    val dateAddedSec: Long,
    val sizeBytes: Long,
    val sourceId: String,
    val sourceName: String,
    val authHeader: String,
    val cueStartMs: Long,
    val cueEndMs: Long,
) {
    fun toModel(): TrackItem = TrackItem(
        id = id,
        contentUri = contentUri,
        albumArtUri = albumArtUri,
        title = title,
        artist = artist,
        album = album,
        albumArtist = albumArtist,
        durationMs = durationMs,
        trackNumber = trackNumber,
        discNumber = discNumber,
        year = year,
        genre = genre,
        filePath = filePath,
        folderPath = folderPath,
        codec = codec,
        bits = bits,
        sampleRate = sampleRate,
        bitrate = bitrate,
        isFavorite = isFavorite,
        rating = rating,
        playCount = playCount,
        lastPlayedMs = lastPlayedMs,
        dateAddedSec = dateAddedSec,
        sizeBytes = sizeBytes,
        sourceId = sourceId,
        sourceName = sourceName,
        authHeader = authHeader,
        cueStartMs = cueStartMs,
        cueEndMs = cueEndMs,
    )

    companion object {
        fun fromModel(t: TrackItem): TrackEntity = TrackEntity(
            id = t.id,
            contentUri = t.contentUri,
            albumArtUri = t.albumArtUri,
            title = t.title,
            artist = t.artist,
            album = t.album,
            albumArtist = t.albumArtist,
            durationMs = t.durationMs,
            trackNumber = t.trackNumber,
            discNumber = t.discNumber,
            year = t.year,
            genre = t.genre,
            filePath = t.filePath,
            folderPath = t.folderPath,
            codec = t.codec,
            bits = t.bits,
            sampleRate = t.sampleRate,
            bitrate = t.bitrate,
            isFavorite = t.isFavorite,
            rating = t.rating,
            playCount = t.playCount,
            lastPlayedMs = t.lastPlayedMs,
            dateAddedSec = t.dateAddedSec,
            sizeBytes = t.sizeBytes,
            sourceId = t.sourceId,
            sourceName = t.sourceName,
            authHeader = t.authHeader,
            cueStartMs = t.cueStartMs,
            cueEndMs = t.cueEndMs,
        )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val trackIdsJson: String,
    val createdAtMs: Long,
) {
    fun toModel(): UserPlaylist = UserPlaylist(
        id = id,
        name = name,
        trackIds = runCatching { Json.decodeFromString<List<String>>(trackIdsJson) }.getOrDefault(emptyList()),
        createdAtMs = createdAtMs,
    )

    companion object {
        fun fromModel(p: UserPlaylist): PlaylistEntity = PlaylistEntity(
            id = p.id,
            name = p.name,
            trackIdsJson = Json.encodeToString(p.trackIds),
            createdAtMs = p.createdAtMs,
        )
    }
}

@Entity(tableName = "network_sources")
data class NetworkSourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val protocol: String,
    val baseUrl: String,
    val username: String,
    val passwordOrToken: String,
    val rootPath: String,
    val lastSyncedMs: Long,
    val trackCount: Int,
) {
    fun toModel(): NetworkSourceConfig = NetworkSourceConfig(
        id = id,
        name = name,
        protocol = runCatching { NetworkProtocol.valueOf(protocol) }.getOrDefault(NetworkProtocol.WEBDAV),
        baseUrl = baseUrl,
        username = username,
        passwordOrToken = passwordOrToken,
        rootPath = rootPath,
        lastSyncedMs = lastSyncedMs,
        trackCount = trackCount,
    )

    companion object {
        fun fromModel(s: NetworkSourceConfig): NetworkSourceEntity = NetworkSourceEntity(
            id = s.id,
            name = s.name,
            protocol = s.protocol.name,
            baseUrl = s.baseUrl,
            username = s.username,
            passwordOrToken = s.passwordOrToken,
            rootPath = s.rootPath,
            lastSyncedMs = s.lastSyncedMs,
            trackCount = s.trackCount,
        )
    }
}

@Entity(tableName = "queue_snapshot")
data class QueueSnapshotEntity(
    @PrimaryKey val id: Int = 1,
    val trackIdsJson: String,
    val currentIndex: Int,
    val positionMs: Long,
)

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY dateAddedSec DESC")
    fun observeAll(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks")
    suspend fun getAll(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(track: TrackEntity)

    @Query("DELETE FROM tracks WHERE sourceId = :sourceId")
    suspend fun deleteBySource(sourceId: String)

    @Query("UPDATE tracks SET isFavorite = :favorite WHERE id = :trackId")
    suspend fun setFavorite(trackId: String, favorite: Boolean)

    @Query("UPDATE tracks SET rating = :rating WHERE id = :trackId")
    suspend fun setRating(trackId: String, rating: Int)

    @Query("UPDATE tracks SET playCount = playCount + 1, lastPlayedMs = :timestampMs WHERE id = :trackId")
    suspend fun incrementPlayCount(trackId: String, timestampMs: Long)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface NetworkSourceDao {
    @Query("SELECT * FROM network_sources ORDER BY name ASC")
    fun observeAll(): Flow<List<NetworkSourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(source: NetworkSourceEntity)

    @Query("DELETE FROM network_sources WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface QueueSnapshotDao {
    @Query("SELECT * FROM queue_snapshot WHERE id = 1 LIMIT 1")
    suspend fun load(): QueueSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(snapshot: QueueSnapshotEntity)
}

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        NetworkSourceEntity::class,
        QueueSnapshotEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class CelesteDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun networkSourceDao(): NetworkSourceDao
    abstract fun queueSnapshotDao(): QueueSnapshotDao

    companion object {
        @Volatile
        private var INSTANCE: CelesteDatabase? = null

        fun getInstance(context: Context): CelesteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CelesteDatabase::class.java,
                    "celeste_music_library.db",
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
