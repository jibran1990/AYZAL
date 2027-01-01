package app.ayzal.database

import app.ayzal.core.model.Ecosystem
import app.ayzal.core.model.MediaType
import app.ayzal.core.model.UnifiedEpisode
import app.ayzal.core.model.UnifiedMedia
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

/** My List, per profile. */
class LibraryRepository(private val db: AyzalDatabase) {
    private val dao = db.libraryDao()

    fun observe(profileId: Long): Flow<List<UnifiedMedia>> =
        dao.observe(profileId).map { list -> list.map { it.toUnified() } }

    suspend fun getAll(profileId: Long): List<UnifiedMedia> = dao.getAll(profileId).map { it.toUnified() }

    suspend fun contains(profileId: Long, mediaId: String): Boolean = dao.exists(profileId, mediaId)

    suspend fun add(profileId: Long, media: UnifiedMedia) {
        dao.upsert(media.toEntity(profileId))
    }

    suspend fun remove(profileId: Long, mediaId: String) = dao.delete(profileId, mediaId)

    /** Returns true when the title is now in My List. */
    suspend fun toggle(profileId: Long, media: UnifiedMedia): Boolean {
        if (dao.exists(profileId, media.id)) {
            dao.delete(profileId, media.id)
            return false
        }
        dao.upsert(media.toEntity(profileId))
        return true
    }

    suspend fun clear(profileId: Long) = dao.clear(profileId)
}

private fun UnifiedMedia.toEntity(profileId: Long) = LibraryEntity(
    profileId = profileId,
    mediaId = id,
    title = title,
    mediaType = mediaType.key,
    poster = poster,
    background = background,
    description = description,
    releaseInfo = releaseInfo ?: releaseYear?.toString(),
    genres = genres.joinToString(","),
    rating = rating,
    providerId = providerId,
    ecosystem = ecosystem.name,
    addedAt = System.currentTimeMillis(),
)

private fun LibraryEntity.toUnified() = UnifiedMedia(
    id = mediaId,
    title = title,
    poster = poster,
    background = background,
    description = description,
    releaseYear = app.ayzal.core.util.TextNormalizer.yearOf(releaseInfo),
    releaseInfo = releaseInfo,
    genres = genres.split(",").filter { it.isNotBlank() },
    rating = rating,
    mediaType = MediaType.fromKey(mediaType),
    providerId = providerId,
    ecosystem = runCatching { Ecosystem.valueOf(ecosystem) }.getOrDefault(Ecosystem.STREMIO),
)

/** One entry in the Continue Watching rail. */
data class ContinueItem(
    val mediaId: String,
    val title: String,
    val mediaType: MediaType,
    val poster: String?,
    val background: String?,
    val season: Int,
    val episode: Int,
    val episodeId: String?,
    val episodeTitle: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
    val providerId: String?,
    val progressFraction: Float,
) {
    fun asUnified(): UnifiedMedia = UnifiedMedia(
        id = mediaId,
        title = title,
        poster = poster,
        background = background,
        mediaType = mediaType,
        providerId = providerId.orEmpty(),
        ecosystem = Ecosystem.STREMIO,
    )
}

/** Watch progress, Continue Watching and history, per profile. */
class ProgressRepository(private val db: AyzalDatabase) {
    private val dao = db.progressDao()
    private val historyDao = db.historyDao()

    fun observeAll(profileId: Long): Flow<List<ProgressEntity>> = dao.observe(profileId)

    fun observeContinueWatching(profileId: Long): Flow<List<ContinueItem>> =
        dao.observe(profileId).map { rows -> rows.toContinueItems() }

    fun observeHistory(profileId: Long): Flow<List<HistoryEntity>> = historyDao.observe(profileId)

    suspend fun get(profileId: Long, mediaId: String, season: Int = 0, episode: Int = 0): ProgressEntity? =
        dao.get(profileId, mediaId, season, episode)

    suspend fun latestFor(profileId: Long, mediaId: String): ProgressEntity? = dao.latestFor(profileId, mediaId)

    suspend fun continueWatching(profileId: Long): List<ContinueItem> = dao.getAll(profileId).toContinueItems()

    /**
     * Saves progress. A position at/after 95% is marked watched which removes the item from
     * Continue Watching. Playback history is recorded on every save.
     */
    suspend fun saveProgress(
        profileId: Long,
        media: UnifiedMedia,
        episode: UnifiedEpisode?,
        positionMs: Long,
        durationMs: Long,
        providerId: String? = null,
        recordHistory: Boolean = false,
    ) {
        if (positionMs <= 0) return
        val season = episode?.season ?: 0
        val ep = episode?.episode ?: 0
        val watched = durationMs > 0 && positionMs >= (durationMs * 0.95).toLong()
        val now = System.currentTimeMillis()
        dao.upsert(
            ProgressEntity(
                profileId = profileId,
                mediaId = media.id,
                season = season,
                episode = ep,
                episodeId = episode?.id,
                episodeTitle = episode?.title,
                title = media.title,
                mediaType = media.mediaType.key,
                poster = media.poster,
                background = media.background,
                positionMs = positionMs,
                durationMs = durationMs,
                updatedAt = now,
                providerId = providerId,
                watched = watched,
            ),
        )
        if (recordHistory) {
            historyDao.insert(
                HistoryEntity(
                    profileId = profileId,
                    mediaId = media.id,
                    episodeId = episode?.id,
                    title = media.title,
                    episodeTitle = episode?.title,
                    mediaType = media.mediaType.key,
                    poster = media.poster,
                    providerId = providerId ?: media.providerId,
                    season = season,
                    episode = ep,
                    watchedAt = now,
                ),
            )
        }
    }

    suspend fun removeFromContinueWatching(profileId: Long, mediaId: String, season: Int, episode: Int) =
        dao.delete(profileId, mediaId, season, episode)

    suspend fun restart(profileId: Long, mediaId: String, season: Int, episode: Int) {
        val existing = dao.get(profileId, mediaId, season, episode) ?: return
        dao.upsert(existing.copy(positionMs = 0, watched = false, updatedAt = System.currentTimeMillis()))
    }

    suspend fun clearHistory(profileId: Long) = historyDao.clear(profileId)
}

private fun List<ProgressEntity>.toContinueItems(): List<ContinueItem> {
    val seen = HashSet<String>()
    val out = ArrayList<ContinueItem>()
    for (row in this) {
        if (row.watched) continue
        if (row.positionMs < 10_000L) continue
        if (row.durationMs > 0 && row.positionMs >= (row.durationMs * 0.95).toLong()) continue
        // One entry per title: the most recently watched episode (rows are ordered by updatedAt DESC).
        if (!seen.add(row.mediaId)) continue
        val fraction = if (row.durationMs > 0) (row.positionMs.toFloat() / row.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        out.add(
            ContinueItem(
                mediaId = row.mediaId,
                title = row.title,
                mediaType = MediaType.fromKey(row.mediaType),
                poster = row.poster,
                background = row.background,
                season = row.season,
                episode = row.episode,
                episodeId = row.episodeId,
                episodeTitle = row.episodeTitle,
                positionMs = row.positionMs,
                durationMs = row.durationMs,
                updatedAt = row.updatedAt,
                providerId = row.providerId,
                progressFraction = fraction,
            ),
        )
    }
    return out
}

/** Profiles and parental controls. */
class ProfileRepository(private val db: AyzalDatabase) {
    private val dao = db.profileDao()

    fun observeAll(): Flow<List<ProfileEntity>> = dao.observeAll()

    suspend fun getAll(): List<ProfileEntity> = dao.getAll()

    suspend fun get(id: Long): ProfileEntity? = dao.getById(id)

    /** Creates the default profile on first launch. */
    suspend fun ensureDefault(): ProfileEntity {
        val all = dao.getAll()
        if (all.isNotEmpty()) return all.first()
        val id = dao.insert(ProfileEntity(name = "You", avatar = "ayzal"))
        return dao.getById(id)!!
    }

    suspend fun add(name: String, avatar: String, isKids: Boolean = false, pin: String? = null): ProfileEntity {
        val cleanPin = pin?.trim()?.takeIf { it.length >= 4 }
        val id = dao.insert(ProfileEntity(name = name.trim(), avatar = avatar, isKids = isKids, pinHash = hashPin(cleanPin)))
        return dao.getById(id)!!
    }

    suspend fun update(profile: ProfileEntity) = dao.update(profile)

    suspend fun setPin(profileId: Long, pin: String?) {
        val p = dao.getById(profileId) ?: return
        dao.update(p.copy(pinHash = hashPin(pin?.trim()?.takeIf { it.length >= 4 })))
    }

    suspend fun delete(profileId: Long) {
        db.libraryDao().clear(profileId)
        db.progressDao().clear(profileId)
        db.historyDao().clear(profileId)
        db.searchHistoryDao().clear(profileId)
        dao.delete(profileId)
    }

    fun verifyPin(profile: ProfileEntity, pin: String): Boolean =
        profile.pinHash == null || profile.pinHash == hashPin(pin)

    companion object {
        private fun hashPin(pin: String?): String? {
            if (pin.isNullOrBlank()) return null
            val md = MessageDigest.getInstance("SHA-256")
            return md.digest("ayzal-pin:$pin".toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }
}

/** Recent searches, per profile. */
class SearchHistoryRepository(private val db: AyzalDatabase) {
    private val dao = db.searchHistoryDao()

    fun observe(profileId: Long): Flow<List<String>> =
        dao.observe(profileId).map { rows -> rows.map { it.query } }

    suspend fun add(profileId: Long, query: String) {
        val q = query.trim()
        if (q.length < 2) return
        dao.upsert(SearchHistoryEntity(profileId, q, System.currentTimeMillis()))
    }

    suspend fun remove(profileId: Long, query: String) = dao.delete(profileId, query)

    suspend fun clear(profileId: Long) = dao.clear(profileId)
}
