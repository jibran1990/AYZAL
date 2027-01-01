package app.ayzal.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY createdAt ASC")
    suspend fun getAll(): List<ProfileEntity>

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun getById(id: Long): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: ProfileEntity): Long

    @Update
    suspend fun update(profile: ProfileEntity)

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface LibraryDao {
    @Query("SELECT * FROM library WHERE profileId = :profileId ORDER BY addedAt DESC")
    fun observe(profileId: Long): Flow<List<LibraryEntity>>

    @Query("SELECT * FROM library WHERE profileId = :profileId ORDER BY addedAt DESC")
    suspend fun getAll(profileId: Long): List<LibraryEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM library WHERE profileId = :profileId AND mediaId = :mediaId)")
    suspend fun exists(profileId: Long, mediaId: String): Boolean

    @Upsert
    suspend fun upsert(item: LibraryEntity)

    @Query("DELETE FROM library WHERE profileId = :profileId AND mediaId = :mediaId")
    suspend fun delete(profileId: Long, mediaId: String)

    @Query("DELETE FROM library WHERE profileId = :profileId")
    suspend fun clear(profileId: Long)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM progress WHERE profileId = :profileId ORDER BY updatedAt DESC")
    fun observe(profileId: Long): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM progress WHERE profileId = :profileId ORDER BY updatedAt DESC")
    suspend fun getAll(profileId: Long): List<ProgressEntity>

    @Query("SELECT * FROM progress WHERE profileId = :profileId AND mediaId = :mediaId AND season = :season AND episode = :episode")
    suspend fun get(profileId: Long, mediaId: String, season: Int, episode: Int): ProgressEntity?

    @Query("SELECT * FROM progress WHERE profileId = :profileId AND mediaId = :mediaId ORDER BY updatedAt DESC LIMIT 1")
    suspend fun latestFor(profileId: Long, mediaId: String): ProgressEntity?

    @Upsert
    suspend fun upsert(item: ProgressEntity)

    @Query("DELETE FROM progress WHERE profileId = :profileId AND mediaId = :mediaId AND season = :season AND episode = :episode")
    suspend fun delete(profileId: Long, mediaId: String, season: Int, episode: Int)

    @Query("DELETE FROM progress WHERE profileId = :profileId AND mediaId = :mediaId")
    suspend fun deleteMedia(profileId: Long, mediaId: String)

    @Query("DELETE FROM progress WHERE profileId = :profileId")
    suspend fun clear(profileId: Long)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history WHERE profileId = :profileId ORDER BY watchedAt DESC LIMIT :limit")
    fun observe(profileId: Long, limit: Int = 100): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: HistoryEntity)

    @Query("DELETE FROM history WHERE id NOT IN (SELECT id FROM history WHERE profileId = :profileId ORDER BY watchedAt DESC LIMIT 500)")
    suspend fun trim(profileId: Long): Int

    @Query("DELETE FROM history WHERE profileId = :profileId")
    suspend fun clear(profileId: Long)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history WHERE profileId = :profileId ORDER BY searchedAt DESC LIMIT :limit")
    fun observe(profileId: Long, limit: Int = 12): Flow<List<SearchHistoryEntity>>

    @Upsert
    suspend fun upsert(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE profileId = :profileId AND query = :query")
    suspend fun delete(profileId: Long, query: String)

    @Query("DELETE FROM search_history WHERE profileId = :profileId")
    suspend fun clear(profileId: Long)
}

@Dao
interface ProviderDao {
    @Query("SELECT * FROM providers ORDER BY orderIndex ASC, name ASC")
    fun observeAll(): Flow<List<ProviderEntity>>

    @Query("SELECT * FROM providers ORDER BY orderIndex ASC, name ASC")
    suspend fun getAll(): List<ProviderEntity>

    @Query("SELECT * FROM providers WHERE id = :id")
    suspend fun getById(id: String): ProviderEntity?

    @Upsert
    suspend fun upsert(item: ProviderEntity)

    @Upsert
    suspend fun upsertAll(items: List<ProviderEntity>)

    @Query("DELETE FROM providers WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE providers SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query(
        "UPDATE providers SET lastSuccessAt = :at, lastLatencyMs = :latencyMs, lastError = NULL, lastCheckedAt = :at WHERE id = :id",
    )
    suspend fun recordSuccess(id: String, at: Long, latencyMs: Long)

    @Query("UPDATE providers SET lastError = :error, lastCheckedAt = :at WHERE id = :id")
    suspend fun recordFailure(id: String, at: Long, error: String)

    @Query("UPDATE providers SET name = :name, version = :version, description = :description, logo = :logo, manifestJson = :manifestJson, capabilities = :capabilities, compatibility = :compatibility, lastCheckedAt = :checkedAt WHERE id = :id")
    suspend fun updateManifest(
        id: String,
        name: String,
        version: String,
        description: String?,
        logo: String?,
        manifestJson: String,
        capabilities: String,
        compatibility: String?,
        checkedAt: Long,
    )

    @Query("UPDATE providers SET remoteVersion = :remoteVersion, updateAvailable = :updateAvailable WHERE id = :id")
    suspend fun updateVersionInfo(id: String, remoteVersion: String?, updateAvailable: Boolean)

    @Query("UPDATE providers SET version = :version, sourceUrl = :sourceUrl, manifestJson = :manifestJson, remoteVersion = NULL, updateAvailable = 0, lastError = NULL WHERE id = :id")
    suspend fun updateAfterUpgrade(id: String, version: String, sourceUrl: String, manifestJson: String)
}
