package app.arda.home.data

import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrailerTest {
    private val dune = TitleRef("tt15239678", "movie")
    private val json = """{"meta":{"trailers":[{"source":"U2Qp5pL3ovA"},{"source":"bad id'"},{"source":"_YUzQa_1RCE"}],
        "trailerStreams":[{"ytId":"U2Qp5pL3ovA"},{"ytId":"Way9Dexny3w"},{"ytId":"VFkjBy2b50Q"}]}}"""

    @Test fun titleRefFromExtras() {
        assertEquals(dune, TitleRef.from("tt15239678", "tt15239678", "movie"))
        assertEquals(TitleRef("tt0903747", "series"), TitleRef.from("tt0903747", "tt0903747:1:2", "series"))
        assertEquals(TitleRef("tt0903747", "series"), TitleRef.from("tmdb:1396", "tt0903747:1:2", null))
        assertNull(TitleRef.from("tmdb:1396", null, "series"))
        assertNull(TitleRef.from(null, null, null))
    }

    @Test fun parserReadsItFromTheIntent() {
        val item = WatchNextParser.parse(mapOf("package_name" to "p", "title" to "x",
            "intent_uri" to "intent:#Intent;S.contentId=tt0903747;S.contentType=series;S.videoId=tt0903747%3A1%3A2;end"))
        assertEquals(TitleRef("tt0903747", "series"), item?.titleRef)
    }

    @Test fun parsesValidDistinctIdsAtMostThree() {
        assertEquals(listOf("U2Qp5pL3ovA", "_YUzQa_1RCE", "Way9Dexny3w"), TrailerRepository.parse(json))
        assertEquals(emptyList<String>(), TrailerRepository.parse("""{"meta":{"name":"x"}}"""))
    }

    @Test fun remembersAnswersAndUnknownTitlesButNotFailures() = runBlocking {
        var calls = 0
        val known = TrailerRepository { calls++; json }
        repeat(2) { assertEquals(3, known.find(dune).size) }
        assertEquals(1, calls)

        calls = 0
        val unknown = TrailerRepository { calls++; null }
        repeat(2) { assertEquals(0, unknown.find(dune).size) }
        assertEquals(1, calls)

        calls = 0
        val flaky = TrailerRepository { if (calls++ == 0) throw IOException("offline") else json }
        assertEquals(0, flaky.find(dune).size)
        assertEquals(3, flaky.find(dune).size)
    }
}
