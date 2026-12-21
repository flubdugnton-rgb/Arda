package app.arda.home.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import app.arda.home.R
import app.arda.home.data.Profile
import app.arda.home.ui.components.FocusCard
import app.arda.home.ui.components.GlassSurface
import app.arda.home.ui.theme.ArdaColors
import app.arda.home.ui.theme.ArdaShapes
import app.arda.home.ui.theme.ArdaType
import app.arda.home.ui.theme.FocusKind
import coil3.compose.AsyncImage
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(vm: HomeViewModel, onOpenSetup: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val hero = heroFor(state)
    val firstCw = remember { FocusRequester() }
    val firstApp = remember { FocusRequester() }
    val density = LocalDensity.current
    val tilePx = with(density) { 240.dp.roundToPx() to 144.dp.roundToPx() }
    val heroPx = with(density) { 640.dp.roundToPx() to 360.dp.roundToPx() }
    val tileBanner: suspend (String) -> ImageBitmap? = { pkg -> BannerCache.get(vm.apps, pkg, tilePx.first, tilePx.second) }
    val heroBanner: suspend (String) -> ImageBitmap? = { pkg -> BannerCache.get(vm.apps, pkg, heroPx.first, heroPx.second, fill = true) }
    val cwList = rememberLazyListState()
    val dockList = rememberLazyListState()

    // First load, Home, and the focused card's row going away: scroll both rows back to their start, wait for the first
    // card to be laid out, focus it. A row that changes while focus is somewhere else must not take it.
    var hasFocus by remember { mutableStateOf(false) }
    var rowsFocused by remember { mutableStateOf(false) }
    var placedFor by remember { mutableIntStateOf(-1) }
    LaunchedEffect(state.scrollToTop, hasFocus, state.cw.isEmpty(), state.apps.isEmpty(), state.cwAvailable) {
        if (hasFocus && placedFor == state.scrollToTop) return@LaunchedEffect
        runCatching { cwList.scrollToItem(0) }
        runCatching { dockList.scrollToItem(0) }
        val target = if (state.cw.isNotEmpty() || !state.cwAvailable) firstCw else firstApp
        repeat(10) {
            withFrameNanos { }
            runCatching { target.requestFocus() }
            // Seen in the rows themselves: a request for a card that isn't laid out yet can fail silently.
            if (rowsFocused) {
                placedFor = state.scrollToTop
                return@LaunchedEffect
            }
        }
    }

    // The first screen of the TV has nothing behind it.
    BackHandler { }
    var showProfiles by remember { mutableStateOf(false) }
    LaunchedEffect(state.scrollToTop) { showProfiles = false }

    Box(Modifier.fillMaxSize().onFocusChanged { hasFocus = it.hasFocus }) {
        TopShelf(hero, heroBanner, vm::trailersOf)
        TopBar(profiles, { showProfiles = true }, onOpenSetup, Modifier.align(Alignment.TopEnd))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(bottom = 40.dp).onFocusChanged { rowsFocused = it.hasFocus }) {
            HeroText(hero, state)
            Gap(28)
            when {
                state.cw.isNotEmpty() -> CwRow(state.cw, cwList, firstCw, { vm.onEvent(HomeEvent.Focused(Focus.Cw(it))) }, vm::open)
                !state.cwAvailable -> CwSetupCard(firstCw, {}, onOpenSetup)
            }
            Gap(36)
            AppsDock(state.apps, dockList, tileBanner, firstApp, { vm.onEvent(HomeEvent.Focused(Focus.App(it))) }) { vm.apps.launch(it.pkg) }
        }
    }
    if (showProfiles && profiles.isNotEmpty()) {
        ProfilePanel(
            profiles = profiles,
            onPick = { showProfiles = false; vm.switchProfile(it) },
            onManage = { showProfiles = false; vm.manageProfiles() },
            onDismiss = { showProfiles = false },
        )
    }
}

/** The title's official logo (else its name in Inter Bold), with the episode line and progress under it. */
@Composable
private fun HeroText(hero: Hero, state: HomeState) {
    val item = (state.focused as? Focus.Cw)?.let { state.cw.getOrNull(it.index) }
    Column(Modifier.padding(start = 80.dp).widthIn(max = 900.dp)) {
        if (hero.logo != null) {
            AsyncImage(hero.logo, hero.title, Modifier.widthIn(max = 640.dp).heightIn(max = 200.dp), contentScale = ContentScale.Fit,
                alignment = Alignment.BottomStart)
        } else if (hero.title.isNotEmpty()) {
            Text(hero.title, style = ArdaType.HeroTitle, color = ArdaColors.Primary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        item?.subtitle?.let { Gap(10); Text(it, style = ArdaType.HeroMeta, color = ArdaColors.Secondary) }
    }
}

@Composable
private fun TopBar(profiles: List<Profile>, onOpenProfiles: () -> Unit, onOpenSetup: () -> Unit, modifier: Modifier = Modifier) {
    val time by produceState(now()) { while (true) { value = now(); delay(15_000) } }
    Row(modifier.padding(top = 36.dp, end = 56.dp), horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(time, style = ArdaType.Clock, color = ArdaColors.Primary)
        (profiles.firstOrNull { it.active } ?: profiles.firstOrNull())?.let { current ->
            val switchLabel = stringResource(R.string.profile_switch, current.name)
            FocusCard(kind = FocusKind.TILE, onClick = onOpenProfiles, shape = ArdaShapes.Pill,
                modifier = Modifier.size(64.dp).semantics { contentDescription = switchLabel }) {
                Avatar(current, Modifier.fillMaxSize())
            }
        }
        val label = stringResource(R.string.settings)
        FocusCard(kind = FocusKind.TILE, onClick = onOpenSetup, shape = ArdaShapes.Pill, modifier = Modifier.size(64.dp).semantics { contentDescription = label }) { focused ->
            GlassSurface(Modifier.fillMaxSize(), ArdaShapes.Pill) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("⚙", style = ArdaType.RowTitle, color = if (focused) ArdaColors.Primary else ArdaColors.Secondary)
                }
            }
        }
    }
}

private val CLOCK = DateTimeFormatter.ofPattern("HH:mm")
private fun now(): String = LocalTime.now().format(CLOCK)
