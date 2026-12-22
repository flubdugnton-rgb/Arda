package com.nuvio.tv.ui.screens.player

/** The tabs under the timeline. */
enum class PlayerTab { INFO, CAST, EPISODES }

/** The round buttons beside the title, left to right. */
internal enum class PlayerRoundButton { SUBTITLES, AUDIO_QUALITY, MORE }

/** The rows of the "More" menu, top to bottom. */
internal enum class PlayerMoreItem { SOURCES, SPEED, ASPECT_RATIO, SWITCH_PLAYER, EXTERNAL_PLAYER, STREAM_INFO, REPORT }

/** What takes focus when the controls come up. */
internal sealed interface PlayerControlsEntry {
    data object Timeline : PlayerControlsEntry
    data object Tabs : PlayerControlsEntry
    data class Button(val button: PlayerRoundButton) : PlayerControlsEntry
}

/** Which controls the player offers, and where the remote goes among them. */
internal object PlayerControlsRules {

    fun tabs(hasCast: Boolean, isSeries: Boolean): List<PlayerTab> = buildList {
        add(PlayerTab.INFO)
        if (hasCast) add(PlayerTab.CAST)
        if (isSeries) add(PlayerTab.EPISODES)
    }

    fun roundButtons(hasSubtitles: Boolean): List<PlayerRoundButton> =
        PlayerRoundButton.entries.filter { it != PlayerRoundButton.SUBTITLES || hasSubtitles }

    fun moreItems(reportsEnabled: Boolean): List<PlayerMoreItem> =
        PlayerMoreItem.entries.filter { it != PlayerMoreItem.REPORT || reportsEnabled }

    /**
     * Where focus goes when the controls appear (again): the open tab first, then [wanted], unless that button isn't
     * offered any more.
     */
    fun entry(
        openTab: PlayerTab?,
        wanted: PlayerControlsEntry,
        buttons: List<PlayerRoundButton>
    ): PlayerControlsEntry = when {
        openTab != null -> PlayerControlsEntry.Tabs
        wanted is PlayerControlsEntry.Button && wanted.button !in buttons -> PlayerControlsEntry.Timeline
        else -> wanted
    }

    /** Milliseconds left, never negative; zero while the length isn't known. */
    fun remainingMs(positionMs: Long, durationMs: Long): Long =
        if (durationMs <= 0L) 0L else (durationMs - positionMs.coerceAtLeast(0L)).coerceAtLeast(0L)

    /** "0:07", "12:05", "1:02:09". */
    fun clock(millis: Long): String {
        val total = millis.coerceAtLeast(0L) / 1_000L
        val hours = total / 3_600L
        val minutes = (total % 3_600L) / 60L
        val seconds = (total % 60L).toString().padStart(2, '0')
        return if (hours > 0L) "$hours:${minutes.toString().padStart(2, '0')}:$seconds" else "$minutes:$seconds"
    }

    /** The time at the timeline's right end: "-30:26", or nothing while the length isn't known. */
    fun remainingLabel(positionMs: Long, durationMs: Long): String =
        if (durationMs <= 0L) "" else "-${clock(remainingMs(positionMs, durationMs))}"
}
