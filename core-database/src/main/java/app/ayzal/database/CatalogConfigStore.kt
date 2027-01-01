package app.ayzal.database

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** One row on the Home screen: either an add-on catalogue or a CloudStream provider home row. */
@Serializable
data class HomeRowConfig(
    val key: String,
    val title: String,
    val providerId: String,
    val providerName: String,
    val ecosystem: String,
    val mediaType: String,
    val catalogId: String,
    val extras: Map<String, String> = emptyMap(),
    /** "addon" or "cloudstream_home" */
    val kind: String = KIND_ADDON,
    val enabled: Boolean = true,
    val order: Int = 0,
) {
    companion object {
        const val KIND_ADDON = "addon"
        const val KIND_CLOUDSTREAM = "cloudstream_home"

        fun keyOf(providerId: String, mediaType: String, catalogId: String): String =
            "$providerId|$mediaType|$catalogId"
    }
}

/** Persists the user's home catalogue selection and ordering. */
class CatalogConfigStore(private val context: Context) {
    private val store: DataStore<Preferences> get() = context.applicationContext.ayzalDataStore
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val rows: Flow<List<HomeRowConfig>> = store.data.map { p ->
        val raw = p[KEY] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<HomeRowConfig>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun current(): List<HomeRowConfig> = rows.first()

    suspend fun save(rows: List<HomeRowConfig>) {
        val ordered = rows.sortedBy { it.order }
        store.edit { it[KEY] = json.encodeToString(ordered) }
    }

    /**
     * Reconciles stored configuration with the currently installed home rows:
     * new rows are appended enabled, vanished rows are dropped, user choices are preserved.
     */
    suspend fun reconcile(available: List<HomeRowConfig>): List<HomeRowConfig> {
        val existing = current().associateBy { it.key }
        val merged = available.mapIndexed { index, row ->
            val old = existing[row.key]
            if (old == null) row.copy(enabled = true, order = existing.size + index)
            else row.copy(enabled = old.enabled, order = old.order)
        }.sortedBy { it.order }
        save(merged)
        return merged
    }

    suspend fun setEnabled(key: String, enabled: Boolean) {
        save(current().map { if (it.key == key) it.copy(enabled = enabled) else it })
    }

    suspend fun move(key: String, up: Boolean) {
        val list = current().sortedBy { it.order }.toMutableList()
        val idx = list.indexOfFirst { it.key == key }
        if (idx < 0) return
        val swapWith = if (up) idx - 1 else idx + 1
        if (swapWith !in list.indices) return
        val tmp = list[idx]
        list[idx] = list[swapWith]
        list[swapWith] = tmp
        save(list.mapIndexed { i, row -> row.copy(order = i) })
    }

    companion object {
        private val KEY = stringPreferencesKey("home_rows_json")
    }
}
