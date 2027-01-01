package app.ayzal.provider.manager

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

data class ProviderLogEntry(
    val at: Long,
    val providerId: String,
    val providerName: String,
    val action: String,
    val success: Boolean,
    val durationMs: Long,
    val message: String? = null,
) {
    fun format(): String {
        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(at))
        val status = if (success) "OK" else "FAIL"
        return "$time  [$status]  $providerName  $action  ${durationMs}ms" + (message?.takeIf { it.isNotBlank() }?.let { "  — $it" } ?: "")
    }
}

/** In-memory ring buffer of provider requests for the diagnostics screen. */
class ProviderLogger(private val maxEntries: Int = 400) {
    private val buffer = CopyOnWriteArrayList<ProviderLogEntry>()
    private val _entries = MutableStateFlow<List<ProviderLogEntry>>(emptyList())
    val entries: StateFlow<List<ProviderLogEntry>> = _entries

    fun log(entry: ProviderLogEntry) {
        buffer.add(entry)
        while (buffer.size > maxEntries) {
            try {
                buffer.removeAt(0)
            } catch (_: Throwable) {
                break
            }
        }
        _entries.value = buffer.toList().reversed()
    }

    fun clear() {
        buffer.clear()
        _entries.value = emptyList()
    }
}
