package app.arda.home.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WatchNextParserTest {
    private val ardaIntent = "intent:#Intent;action=android.intent.action.VIEW;component=app.arda.player/com.nuvio.tv.MainActivity;" +
        "S.contentId=tt1160419;S.backdrop=https%3A%2F%2Fimg%2Fb.jpg;S.logo=https%3A%2F%2Fimg%2Fl.png;S.name=Dune;end"

    private fun row(vararg pairs: Pair<String, String?>) = mapOf(*pairs)

    @Test fun ardaPlayerRowTakesBackdropLogoAndNameFromIntent() {
        val it = WatchNextParser.parse(row(
            "package_name" to "app.arda.player", "title" to "Dune: Part One", "intent_uri" to ardaIntent,
            "poster_art_uri" to "https://img/p.jpg", "last_engagement_time_utc_millis" to "100",
        ))!!
        assertEquals("https://img/b.jpg", it.backdrop)
        assertEquals("https://img/l.png", it.logo)
        assertEquals("Dune", it.title)
        assertEquals("https://img/p.jpg", it.poster)
        assertEquals(100L, it.engagedAt)
    }

    @Test fun rowWithoutExtrasFallsBackToColumns() {
        val it = WatchNextParser.parse(row(
            "package_name" to "com.google.android.youtube.tv", "title" to "Video", "poster_art_uri" to "https://img/p.jpg",
        ))!!
        assertNull(it.logo)
        assertNull(it.backdrop)
        assertEquals("https://img/p.jpg", it.poster)
        assertEquals("Video", it.title)
    }

    @Test fun progressFromPositionAndDuration() {
        val base = arrayOf("package_name" to "app.arda.player", "title" to "X")
        assertEquals(0.5f, WatchNextParser.parse(row(*base, "last_playback_position_millis" to "600000", "duration_millis" to "1200000"))!!.progress)
        assertNull(WatchNextParser.parse(row(*base, "last_playback_position_millis" to "600000", "duration_millis" to "0"))!!.progress)
    }

    @Test fun episodeSubtitle() {
        val it = WatchNextParser.parse(row(
            "package_name" to "app.arda.player", "title" to "Severance", "season_display_number" to "2",
            "episode_display_number" to "3", "episode_title" to "Who Is Alive?",
        ))!!
        assertEquals("T2:E3 · Who Is Alive?", it.subtitle)
    }

    @Test fun rowWithNoTitleIsSkipped() {
        assertNull(WatchNextParser.parse(row("package_name" to "app.arda.player", "title" to " ")))
        assertNull(WatchNextParser.parse(row("title" to "No package")))
    }

    @Test fun orderPutsPreferredAppsFirstThenNewest() {
        fun item(pkg: String, t: Long) = CwItem(pkg, "$pkg@$t", null, null, null, null, null, t, null)
        val ordered = WatchNextParser.order(
            listOf(item("com.google.android.youtube.tv", 900), item("app.arda.player", 100), item("app.arda.player", 300), item("com.nuvio.tv", 500)),
            NuvioApps.PREFERRED,
        )
        assertEquals(
            listOf("app.arda.player@300", "app.arda.player@100", "com.nuvio.tv@500", "com.google.android.youtube.tv@900"),
            ordered.map { it.title },
        )
    }
}
