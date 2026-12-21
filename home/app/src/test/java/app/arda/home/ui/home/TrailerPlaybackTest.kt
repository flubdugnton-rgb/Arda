package app.arda.home.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrailerPlaybackTest {
    private val two = TrailerPlayback(listOf("a", "b"))

    @Test fun hiddenUntilPlaying() {
        assertFalse(two.visible)
        assertTrue(two.on("a", TrailerSignal.PLAYING).visible)
    }

    @Test fun failureTriesTheNextThenGivesUp() {
        val second = two.on("a", TrailerSignal.FAILED)
        assertEquals("b", second.current)
        assertNull(second.on("b", TrailerSignal.FAILED).current)
    }

    @Test fun endedGoesBackToThePictureWithoutPlayingTheNext() {
        val done = two.on("a", TrailerSignal.PLAYING).on("a", TrailerSignal.ENDED)
        assertTrue(done.done)
        assertFalse(done.visible)
        assertEquals("fades out the one that ended", "a", done.current)
        assertEquals(done, done.on("a", TrailerSignal.PLAYING))
        assertEquals(done, done.on("a", TrailerSignal.FAILED))
    }

    @Test fun ignoresAPlayerThatWasReplaced() {
        val second = two.on("a", TrailerSignal.FAILED)
        assertEquals(second, second.on("a", TrailerSignal.PLAYING))
    }
}
