package app.ayzal.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatar: String = "akira",
    val isKids: Boolean = false,
    val pinHash: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "library", primaryKeys = ["profileId", "mediaId"])
data class LibraryEntity(
    val profileId: Long,
    val mediaId: String,
    val title: String,
    val mediaType: String,
    val poster: String? = null,
    val background: String? = null,
    val description: String? = null,
    val releaseInfo: String? = null,
    val genres: String = "",
    val rating: Double? = null,
    val providerId: String,
    val ecosystem: String,
    val addedAt: Long,
)

@Entity(tableName = "progress", primaryKeys = ["profileId", "mediaId", "season", "episode"])
data class ProgressEntity(
    val profileId: Long,
    val mediaId: String,
    val season: Int = 0,
    val episode: Int = 0,
    val episodeId: String? = null,
    val episodeTitle: String? = null,
    val title: String,
    val mediaType: String,
    val poster: String? = null,
    val background: String? = null,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
    val providerId: String? = null,
    val watched: Boolean = false,
)

@Entity(tableName = "history", indices = [Index("profileId")])
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val mediaId: String,
    val episodeId: String? = null,
    val title: String,
    val episodeTitle: String? = null,
    val mediaType: String,
    val poster: String? = null,
    val providerId: String? = null,
    val season: Int = 0,
    val episode: Int = 0,
    val watchedAt: Long,
)

@Entity(tableName = "search_history", primaryKeys = ["profileId", "query"])
data class SearchHistoryEntity(
    val profileId: Long,
    val query: String,
    val searchedAt: Long,
)

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey val id: String,
    val ecosystem: String,
    /** "addon" or "cloudstream" */
    val kind: String,
    val name: String,
    val version: String,
    val description: String? = null,
    val logo: String? = null,
    /** Manifest URL for add-ons; download URL for CloudStream extensions. */
    val sourceUrl: String,
    val repoUrl: String? = null,
    val manifestJson: String = "",
    val enabled: Boolean = true,
    val orderIndex: Int = 0,
    val installedAt: Long = System.currentTimeMillis(),
    val lastCheckedAt: Long? = null,
    val lastSuccessAt: Long? = null,
    val lastLatencyMs: Long? = null,
    val lastError: String? = null,
    val remoteVersion: String? = null,
    val updateAvailable: Boolean = false,
    val capabilities: String = "",
    val compatibility: String? = null,
)
