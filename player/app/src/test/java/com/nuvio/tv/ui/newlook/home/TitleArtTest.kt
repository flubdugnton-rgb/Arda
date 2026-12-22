package com.nuvio.tv.ui.newlook.home

import com.nuvio.tv.core.home.NewLookDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TitleArtTest {
    @Test
    fun `official art comes from the imdb id, also inside an episode's id`() {
        assertEquals("https://images.metahub.space/logo/medium/tt0241527/img", TitleArt.logo("tt0241527"))
        assertEquals("https://images.metahub.space/background/medium/tt0944947/img", TitleArt.backdrop("tt0944947:1:2"))
    }

    @Test
    fun `other ids have no official art`() {
        listOf(null, "", "tmdb:671", "kitsu:tt12", "tt").forEach {
            assertNull(TitleArt.logo(it))
            assertNull(TitleArt.backdrop(it))
        }
    }

    @Test
    fun `texts in the person's language come first, and the catalog's fill the gaps`() {
        val ours = NewLookDetails(overview = "Um bruxo", localized = true)
        assertEquals("Um bruxo", ours.pick("A wizard", ours.overview))
        assertEquals("A wizard", ours.pick("A wizard", null))
        val english = NewLookDetails(overview = "Other", localized = false)
        assertEquals("A wizard", english.pick("A wizard", english.overview))
        assertEquals("Other", english.pick(null, english.overview))
    }
}
