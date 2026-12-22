package com.nuvio.tv.ui.screens.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerControlsRulesTest {

    @Test
    fun `a film without cast only has Info, a series gets Episodes last`() {
        assertEquals(listOf(PlayerTab.INFO), PlayerControlsRules.tabs(hasCast = false, isSeries = false))
        assertEquals(
            listOf(PlayerTab.INFO, PlayerTab.CAST, PlayerTab.EPISODES),
            PlayerControlsRules.tabs(hasCast = true, isSeries = true)
        )
    }

    @Test
    fun `subtitles button only when there are subtitles, report row only when reports are on`() {
        assertEquals(
            listOf(PlayerRoundButton.AUDIO_QUALITY, PlayerRoundButton.MORE),
            PlayerControlsRules.roundButtons(hasSubtitles = false)
        )
        assertEquals(PlayerRoundButton.SUBTITLES, PlayerControlsRules.roundButtons(hasSubtitles = true).first())
        assertEquals(false, PlayerMoreItem.REPORT in PlayerControlsRules.moreItems(reportsEnabled = false))
        assertEquals(PlayerMoreItem.entries.toList(), PlayerControlsRules.moreItems(reportsEnabled = true))
    }

    @Test
    fun `focus returns to the open tab, then to the button that opened a menu, else the timeline`() {
        val buttons = PlayerControlsRules.roundButtons(hasSubtitles = false)
        val more = PlayerControlsEntry.Button(PlayerRoundButton.MORE)
        assertEquals(PlayerControlsEntry.Tabs, PlayerControlsRules.entry(PlayerTab.CAST, more, buttons))
        assertEquals(more, PlayerControlsRules.entry(null, more, buttons))
        assertEquals(
            PlayerControlsEntry.Timeline,
            PlayerControlsRules.entry(null, PlayerControlsEntry.Button(PlayerRoundButton.SUBTITLES), buttons)
        )
        assertEquals(PlayerControlsEntry.Tabs, PlayerControlsRules.entry(null, PlayerControlsEntry.Tabs, buttons))
    }

    @Test
    fun `times read as on the Apple TV`() {
        assertEquals("0:00", PlayerControlsRules.clock(-5))
        assertEquals("12:05", PlayerControlsRules.clock(725_900))
        assertEquals("1:02:09", PlayerControlsRules.clock(3_729_000))
        assertEquals("-30:26", PlayerControlsRules.remainingLabel(positionMs = 60_000, durationMs = 1_886_000))
        assertEquals("-0:00", PlayerControlsRules.remainingLabel(positionMs = 9_000, durationMs = 8_000))
        assertEquals("", PlayerControlsRules.remainingLabel(positionMs = 9_000, durationMs = 0))
    }
}
