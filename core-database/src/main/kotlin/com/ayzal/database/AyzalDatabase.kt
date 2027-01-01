package com.ayzal.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLite
import com.ayzal.core.model.*
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonConfiguration

@Database(entities = [UnifiedMediaEntity::class, UnifiedEpisodeEntity::class, UnifiedStreamEntity::class, UnifiedSubtitleEntity::class], version = 1, exportSchemas = false)
abstract class AyzalDatabase : RoomDatabase() {

    abstract fun unifiedMediaDao(): UnifiedMediaDao
    abstract fun unifiedEpisodeDao(): UnifiedEpisodeDao
    abstract fun unifiedStreamDao(): UnifiedStreamDao
    abstract fun unifiedSubtitleDao(): UnifiedSubtitleDao

    companion object {
        @Volatile
        private var INSTANCE: AyzalDatabase? = null

        fun getDatabase(context: Context): AyzalDatabase {
            return INSTANCE ?: synchronized(this) {
                val database = Room.databaseBuilder(
                    context.applicationContext,
                    AyzalDatabase::class.java,
                    "ayzal-db"
                ).build()
                INSTANCE = database
                database
            }
        }
    }
}

/** Entity for UnifiedMedia, stored locally. */
@Entity(tableName = "unified_media")
data class UnifiedMediaEntity(
    val id: String,
    val title: String,
    val poster: String?,
    val background: String?,
    val description: String?,
    val releaseYear: Int?,
    val genres: String?,  // JSON array
    val rating: Float?,
    val mediaType: Int,   // 0=MOVIE, 1=TV_SHOW, etc.
    val providerId: String,
    val externalIds: String  // JSON object
) : UnifiedMedia(
    id = id,
    title = title,
    poster = poster,
    background = background,
    description = description,
    releaseYear = releaseYear,
    genres = if (genres != null) genres.split(",").toList() else emptyList(),
    rating = rating,
    mediaType = when (mediaType) {
        0 -> UnifiedMedia.MediaType.MOVIE
        1 -> UnifiedMedia.MediaType.TV_SHOW
        else -> UnifiedMedia.MediaType.MOVIE
    },
    providerId = providerId,
    externalIds = UnifiedMedia.ExternalIds(
        tmdb = null, // parsed from externalIds JSON
        imdb = null,
        tvdb = null,
        trakt = null
    )
)

/** Entity for UnifiedEpisode. */
@Entity(tableName = "unified_episode")
data class UnifiedEpisodeEntity(
    val id: String,
    val title: String,
    val season: Int,
    val episode: Int,
    val overview: String?,
    val thumbnail: String?
)

/** Entity for UnifiedStream. */
@Entity(tableName = "unified_stream")
data class UnifiedStreamEntity(
    val id: String,
    val providerId: String,
    val sourceName: String,
    val url: String,
    val requestHeaders: String?,  // JSON object
    val mimeType: String?,
    val quality: Int,  // 0=POOR, 1=FAIR, 2=GOOD, 3=HD, 4=FULL_HD, 5=UHD
    val streamType: Int,  // 0=HLS, 1=DASH, 2=MP4, 3=MKV, 4=WEBM
    val subtitles: String?,  // JSON
    val audioTracks: String?  // JSON
)

/** Entity for UnifiedSubtitle. */
@Entity(tableName = "unified_subtitle")
data class UnifiedSubtitleEntity(
    val language: String,
    val displayName: String?,
    val url: String,
    val mimeType: String?,
    val format: String?
)

interface UnifiedMediaDao {
    suspend fun insert(media: UnifiedMediaEntity): Unit
    suspend fun update(media: UnifiedMediaEntity): Unit
    suspend fun delete(media: UnifiedMediaEntity): Unit
    suspend fun insertAll(vararg media: UnifiedMediaEntity): Unit
    suspend fun getAll(): List<UnifiedMediaEntity>
    suspend fun getById(id: String): UnifiedMediaEntity?
    suspend fun searchByTitle(title: String): List<UnifiedMediaEntity>
}

interface UnifiedEpisodeDao {
    suspend fun insert(episode: UnifiedEpisodeEntity): Unit
    suspend fun update(episode: UnifiedEpisodeEntity): Unit
    suspend fun delete(episode: UnifiedEpisodeEntity): Unit
    suspend fun getAll(): List<UnifiedEpisodeEntity>
    suspend fun getById(id: String): UnifiedEpisodeEntity?
}

interface UnifiedStreamDao {
    suspend fun insert(stream: UnifiedStreamEntity): Unit
    suspend fun update(stream: UnifiedStreamEntity): Unit
    suspend fun delete(stream: UnifiedStreamEntity): Unit
    suspend fun insertAll(vararg stream: UnifiedStreamEntity): Unit
    suspend fun getAll(): List<UnifiedStreamEntity>
    suspend fun getById(id: String): UnifiedStreamEntity?
}

interface UnifiedSubtitleDao {
    suspend fun insert(subtitle: UnifiedSubtitleEntity): Unit
    suspend fun update(subtitle: UnifiedSubtitleEntity): Unit
    suspend fun delete(subtitle: UnifiedSubtitleEntity): Unit
    suspend fun getAll(): List<UnifiedSubtitleEntity>
    suspend fun getByLanguage(language: String): UnifiedSubtitleEntity?
}