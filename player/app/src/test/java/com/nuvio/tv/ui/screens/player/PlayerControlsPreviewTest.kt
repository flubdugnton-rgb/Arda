@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.nuvio.tv.ui.screens.player

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import com.nuvio.tv.domain.model.MetaCastMember
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.newlook.preview.PreviewArt
import com.nuvio.tv.ui.theme.NuvioTheme
import java.io.File
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode

/** The player's real controls, driven with the remote's keys; each step also leaves a picture in build/player-preview. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@ConscryptMode(ConscryptMode.Mode.OFF)
// SDK 35 runs on the build's Java 17; 36 would need 21.
@Config(sdk = [35], qualifiers = "pt-rBR-w960dp-h540dp-land-xhdpi", application = Application::class)
class PlayerControlsPreviewTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val out = File("build/player-preview").apply { mkdirs() }
    private val events = mutableListOf<PlayerEvent>()
    private var confirms = 0
    private var state by mutableStateOf(PlayerUiState())
    private val timeline = MutableStateFlow(
        PlaybackTimelineState(currentPosition = 1_134_000, duration = 2_960_000, bufferedPosition = 1_500_000)
    )

    @Test
    fun `series - timeline, buttons, tabs and More with the remote`() {
        show(series())
        assertEquals(TIMELINE, focused()); shot("01-controls")

        key(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals("OK on the timeline is pause", 1, confirms)
        key(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertTrue(PlayerEvent.OnPreviewSeekBy(10_000) in events)
        assertTrue(PlayerEvent.OnCommitPreviewSeek in events)

        key(KeyEvent.KEYCODE_DPAD_UP); assertEquals("Legendas", focused()); shot("02-subtitles-button")
        key(KeyEvent.KEYCODE_DPAD_LEFT); assertEquals("Legendas", focused())
        key(KeyEvent.KEYCODE_DPAD_RIGHT); assertEquals("Áudio e qualidade", focused())
        key(KeyEvent.KEYCODE_DPAD_RIGHT); assertEquals("Mais", focused()); shot("03-more-button")
        key(KeyEvent.KEYCODE_DPAD_RIGHT); assertEquals("Mais", focused())
        key(KeyEvent.KEYCODE_DPAD_DOWN); assertEquals(TIMELINE, focused())

        key(KeyEvent.KEYCODE_DPAD_DOWN); assertEquals("Informações", focused()); shot("04-tabs")
        assertEquals(null, state.openPlayerTab)
        key(KeyEvent.KEYCODE_DPAD_DOWN); assertEquals(PlayerTab.INFO, state.openPlayerTab)
        assertEquals("Informações", focused()); shot("05-info")
        key(KeyEvent.KEYCODE_DPAD_DOWN); assertEquals("Ver do início", focused()); shot("06-info-button")
        key(KeyEvent.KEYCODE_DPAD_DOWN); assertEquals("Próximo episódio", focused())
        key(KeyEvent.KEYCODE_DPAD_UP); assertEquals("Ver do início", focused())
        key(KeyEvent.KEYCODE_DPAD_UP); assertEquals("Informações", focused())

        key(KeyEvent.KEYCODE_DPAD_RIGHT); assertEquals(PlayerTab.CAST, state.openPlayerTab)
        key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals("Ator 2", focused()); shot("07-cast")
        key(KeyEvent.KEYCODE_DPAD_UP); assertEquals("Elenco", focused())

        key(KeyEvent.KEYCODE_DPAD_RIGHT); assertEquals(PlayerTab.EPISODES, state.openPlayerTab)
        key(KeyEvent.KEYCODE_DPAD_DOWN); assertEquals("Episódio 3", focused()); shot("08-episodes")
        key(KeyEvent.KEYCODE_DPAD_RIGHT); key(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals("e4", (events.last() as PlayerEvent.OnEpisodeSelectedInTab).video.id)
        key(KeyEvent.KEYCODE_DPAD_UP); assertEquals("Temporada 2", focused()); shot("09-seasons")
        key(KeyEvent.KEYCODE_DPAD_UP); assertEquals("Episódios", focused())
        key(KeyEvent.KEYCODE_DPAD_UP); assertEquals(TIMELINE, focused())
        assertEquals("the panel folds away at the timeline", null, state.openPlayerTab)
    }

    @Test
    fun `focus stays on its button and tab when subtitles and cast arrive late`() {
        val full = series()
        show(full.copy(subtitleTracks = emptyList(), castMembers = emptyList()))
        key(KeyEvent.KEYCODE_DPAD_UP); assertEquals("Áudio e qualidade", focused())
        state = state.copy(subtitleTracks = full.subtitleTracks); settle(300)
        assertEquals("Áudio e qualidade", focused())
        key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertEquals("Episódios", focused())
        state = state.copy(castMembers = full.castMembers); settle(300)
        assertEquals("Episódios", focused())
    }

    @Test
    fun `next episode in Info gives focus back to the timeline`() {
        show(series())
        repeat(4) { key(KeyEvent.KEYCODE_DPAD_DOWN) }
        assertEquals("Próximo episódio", focused())
        key(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue(PlayerEvent.OnPlayNextEpisode in events)
        assertEquals(TIMELINE, focused())
        assertEquals(null, state.openPlayerTab)
    }

    @Test
    fun `Up from the episodes works after moving far along the seasons`() {
        show(series().copy(episodesAvailableSeasons = (1..14).toList(), playerTab = PlayerTab.EPISODES))
        repeat(2) { key(KeyEvent.KEYCODE_DPAD_DOWN) }
        // The timeline had focus first, which closes the tab: open it again from its pill.
        repeat(2) { key(KeyEvent.KEYCODE_DPAD_RIGHT) }
        key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_UP)
        assertEquals("Temporada 2", focused())
        repeat(11) { key(KeyEvent.KEYCODE_DPAD_RIGHT) }
        assertEquals("Temporada 13", focused())
        key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_UP)
        assertEquals("Temporada 13", focused())
    }

    @Test
    fun `film - no episodes, paused and scrubbing`() {
        show(film().copy(isPlaying = false, isBuffering = false))
        shot("10-film-paused")
        key(KeyEvent.KEYCODE_DPAD_UP); assertEquals("without subtitles", "Áudio e qualidade", focused())
        key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_DOWN)
        shot("11-film-info")
        key(KeyEvent.KEYCODE_DPAD_RIGHT); assertEquals("the film's only tab", "Informações", focused())
    }

    @Test
    fun `live - no line, OK still pauses`() {
        timeline.value = PlaybackTimelineState(isLive = true, watchedDurationMs = 754_000)
        show(film().copy(title = "Canal ao vivo", description = null, releaseYear = null, backdrop = null, logo = null))
        assertEquals(TIMELINE, focused()); shot("12-live")
        key(KeyEvent.KEYCODE_DPAD_CENTER); assertEquals(1, confirms)
        key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals("nothing to press in a live channel's info", "Informações", focused())
    }

    @Test
    fun `More menu`() {
        show(series().copy(showMoreDialog = true, playbackIssueReportsEnabled = true))
        assertEquals("Fontes", focused()); shot("13-more")
        key(KeyEvent.KEYCODE_DPAD_DOWN); assertEquals("Velocidade", focused())
        // Something it opened covers it, then closes: back on the same row.
        state = state.copy(showStreamInfoOverlay = true); settle(600)
        state = state.copy(showStreamInfoOverlay = false); settle(600)
        assertEquals("Velocidade", focused())
    }

    // ---- Driving ----

    private fun key(code: Int) {
        rule.onRoot().performKeyInput { pressKey(Key(code)) }
        settle(500)
    }

    /** The focused control's first words; the timeline has none of its own. */
    private fun focused(): String {
        val node = rule.onNode(isFocused()).fetchSemanticsNode()
        val words = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
            node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        return words.firstOrNull { it.length > 1 } ?: TIMELINE
    }

    private fun settle(ms: Long) {
        var left = ms
        while (left > 0) {
            rule.mainClock.advanceTimeBy(50)
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            rule.waitForIdle()
            left -= 50
        }
    }

    private fun shot(name: String) {
        var bitmap: Bitmap? = null
        repeat(2) {
            rule.runOnUiThread {
                val view = rule.activity.window.decorView
                bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
            }
            // Image fades run on real time and only move on when drawn.
            Thread.sleep(300)
            settle(50)
        }
        File(out, "$name.png").outputStream().use { bitmap!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun onEvent(event: PlayerEvent) {
        events += event
        when (event) {
            is PlayerEvent.OnShowPlayerTab -> state = state.copy(playerTab = event.tab)
            PlayerEvent.OnDismissPlayerTab -> state = state.copy(playerTab = null)
            else -> Unit
        }
    }

    private fun show(initial: PlayerUiState) {
        state = initial
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(rule.activity.applicationContext)
                .coroutineContext(Dispatchers.Unconfined)
                .components { add(PreviewArt) }
                .build()
        )
        rule.mainClock.autoAdvance = false
        val focus = PlayerControlsFocus()
        var windowReady by mutableStateOf(false)
        var inputMode: InputModeManager? = null
        rule.setContent {
            inputMode = LocalInputModeManager.current
            NuvioTheme {
                PlayerGlassTheme {
                    Box(Modifier.fillMaxSize().focusable(enabled = !windowReady)) {
                        AsyncImage(art("backdrop", "video", "x"), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        if (windowReady && !state.showMoreDialog) {
                            PlayerControls(
                                uiState = state,
                                timeline = timeline,
                                seekThumbnails = null,
                                focus = focus,
                                skipFocus = null,
                                nextCardFocus = null,
                                qualityLabel = "4K",
                                onEvent = ::onEvent,
                                onTimelineConfirm = { confirms++ },
                                onRoundButton = {},
                                onResetHideTimer = {}
                            )
                            LaunchedEffect(Unit) { focus.timeline.requestFocus() }
                        }
                        if (windowReady) {
                            PlayerMoreMenu(
                                open = state.showMoreDialog,
                                visible = state.showMoreDialog && !state.showStreamInfoOverlay,
                                uiState = state,
                                onItem = {}
                            )
                        }
                    }
                }
            }
        }
        // As on a TV: the window has focus and isn't in touch mode.
        rule.runOnUiThread {
            rule.activity.window.decorView.dispatchWindowFocusChanged(true)
            val content = rule.activity.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
            (content as android.view.ViewGroup).getChildAt(0).requestFocus()
            inputMode!!.requestInputMode(InputMode.Keyboard)
        }
        settle(100)
        windowReady = true
        settle(700)
    }

    // ---- Sample data ----

    private fun film() = PlayerUiState(
        isPlaying = true,
        isBuffering = false,
        showLoadingOverlay = false,
        title = "A Última Fronteira",
        releaseYear = "2024",
        currentStreamName = "Servidor A\n1080p WEB",
        backdrop = art("backdrop", "film", "x"),
        logo = art("logo", "film", "Fronteira"),
        description = "Quando o último farol se apaga, uma tripulação improvável precisa atravessar o mar congelado " +
            "para levar uma mensagem que pode mudar o rumo de tudo o que conhecem, e nem todos querem que ela chegue."
    )

    private fun series() = film().copy(
        contentName = "A Última Fronteira",
        title = "Episódio 3",
        currentSeason = 2,
        currentEpisode = 3,
        currentEpisodeTitle = "A travessia",
        subtitleTracks = listOf(TrackInfo(index = 0, name = "Português", language = "pt", isSelected = true)),
        castMembers = List(9) { MetaCastMember(name = "Ator ${it + 1}", character = "Personagem", photo = art("folder", "a$it", "x")) },
        episodesAvailableSeasons = listOf(1, 2, 3),
        episodesSelectedSeason = 2,
        episodes = List(8) {
            Video(
                id = "e${it + 1}", title = "Episódio ${it + 1}", released = null,
                thumbnail = art("folder", "e$it", "x"), season = 2, episode = it + 1, overview = null
            )
        },
        watchedEpisodeKeys = setOf(2 to 1, 2 to 2),
        nextEpisode = NextEpisodeInfo(
            videoId = "e4", season = 2, episode = 4, title = "Episódio 4", thumbnail = null, overview = null,
            released = null, hasAired = true, unairedMessage = null
        )
    )

    private fun art(kind: String, id: String, title: String) = "https://preview.nuvio/$kind/$id/$title"

    private companion object {
        const val TIMELINE = "(timeline)"
    }
}
