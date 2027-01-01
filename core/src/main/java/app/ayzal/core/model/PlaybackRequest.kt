package app.ayzal.core.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Everything the player needs to start playback of one movie or episode. */
data class PlaybackRequest(
    val media: UnifiedMedia,
    val episode: UnifiedEpisode? = null,
    /** Known episodes of the series (used for Next Episode). May be completed by the player. */
    val episodes: List<UnifiedEpisode> = emptyList(),
    val preferredStreamId: String? = null,
    val startOver: Boolean = false,
    val autoPlay: Boolean = true,
)

/**
 * In-memory hand-off between the Details/Home/Library screens and the player. The player route
 * itself takes no arguments; it always reads the latest request.
 */
object PlaybackRequestStore {
    private val _current = MutableStateFlow<PlaybackRequest?>(null)
    val current: StateFlow<PlaybackRequest?> = _current

    fun set(request: PlaybackRequest) {
        _current.value = request
    }

    fun update(transform: (PlaybackRequest) -> PlaybackRequest) {
        _current.value = _current.value?.let(transform)
    }

    fun clear() {
        _current.value = null
    }
}
