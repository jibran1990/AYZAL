package app.ayzal.database

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.ayzalDataStore: DataStore<Preferences> by preferencesDataStore(name = "ayzal_settings")

data class AppSettings(
    val activeProfileId: Long = 0L,
    val autoPlayNext: Boolean = true,
    val defaultSubtitleLang: String = "en",
    val defaultAudioLang: String = "",
    val preferredQuality: String = "auto",
    val heroRotation: Boolean = true,
) {
    /** Preferred stream quality as a rank for StreamRanker (null = auto). */
    fun preferredQualityRank(): Int? = when (preferredQuality.uppercase()) {
        "4K" -> 2160
        "1440P" -> 1440
        "1080P" -> 1080
        "720P" -> 720
        "480P" -> 480
        else -> null
    }
}

class SettingsStore(private val context: Context) {
    private val store: DataStore<Preferences> get() = context.applicationContext.ayzalDataStore

    private object Keys {
        val activeProfileId = longPreferencesKey("active_profile_id")
        val autoPlayNext = booleanPreferencesKey("auto_play_next")
        val defaultSubtitleLang = stringPreferencesKey("default_subtitle_lang")
        val defaultAudioLang = stringPreferencesKey("default_audio_lang")
        val preferredQuality = stringPreferencesKey("preferred_quality")
        val heroRotation = booleanPreferencesKey("hero_rotation")
    }

    val settings: Flow<AppSettings> = store.data.map { p ->
        AppSettings(
            activeProfileId = p[Keys.activeProfileId] ?: 0L,
            autoPlayNext = p[Keys.autoPlayNext] ?: true,
            defaultSubtitleLang = p[Keys.defaultSubtitleLang] ?: "en",
            defaultAudioLang = p[Keys.defaultAudioLang] ?: "",
            preferredQuality = p[Keys.preferredQuality] ?: "auto",
            heroRotation = p[Keys.heroRotation] ?: true,
        )
    }

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        val current = current()
        val next = transform(current)
        store.edit { p ->
            p[Keys.activeProfileId] = next.activeProfileId
            p[Keys.autoPlayNext] = next.autoPlayNext
            p[Keys.defaultSubtitleLang] = next.defaultSubtitleLang
            p[Keys.defaultAudioLang] = next.defaultAudioLang
            p[Keys.preferredQuality] = next.preferredQuality
            p[Keys.heroRotation] = next.heroRotation
        }
    }

    suspend fun awaitActiveProfile(): Long {
        val stored = current().activeProfileId
        return stored
    }
}
