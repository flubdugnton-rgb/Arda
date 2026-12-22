package com.nuvio.tv.core.intro

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupIntroTest {
    @Test
    fun `plays once for each start of the TV`() {
        assertTrue(StartupIntro.isDue(boot = 7, lastPlayed = StartupIntro.UNKNOWN))
        assertFalse(StartupIntro.isDue(boot = 7, lastPlayed = 7))
        assertTrue(StartupIntro.isDue(boot = 8, lastPlayed = 7))
        // After a factory reset the count starts over.
        assertTrue(StartupIntro.isDue(boot = 1, lastPlayed = 7))
    }

    @Test
    fun `never plays when the TV doesn't count its starts`() {
        assertFalse(StartupIntro.isDue(StartupIntro.UNKNOWN, StartupIntro.UNKNOWN))
        assertFalse(StartupIntro.isDue(StartupIntro.UNKNOWN, 7))
    }
}
