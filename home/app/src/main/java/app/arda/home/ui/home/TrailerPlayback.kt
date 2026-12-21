package app.arda.home.ui.home

enum class TrailerSignal { PLAYING, FAILED, ENDED }

/**
 * Which of a title's trailers is loaded, and whether its picture may be shown yet. Once [done], [current] is still the
 * trailer that ended, so it can fade out before it is removed.
 */
data class TrailerPlayback(
    val ids: List<String> = emptyList(),
    val index: Int = 0,
    val visible: Boolean = false,
    val done: Boolean = false,
) {
    val current: String? get() = ids.getOrNull(index)

    /** A signal from the player of [id]. One from a player that was already replaced is ignored. */
    fun on(id: String, signal: TrailerSignal): TrailerPlayback = when {
        id != current || done -> this
        signal == TrailerSignal.PLAYING -> copy(visible = true)
        // It can't be played (embedding forbidden, removed, no network): try the next one.
        signal == TrailerSignal.FAILED -> copy(index = index + 1, visible = false)
        // Played once: back to the still picture.
        else -> copy(visible = false, done = true)
    }
}
