package app.arda.home.ui.home

import app.arda.home.data.CwItem
import app.arda.home.data.TvApp

sealed interface Focus {
    data class Cw(val index: Int) : Focus
    data class App(val index: Int) : Focus
}

sealed interface HomeEvent {
    data class Loaded(val cw: List<CwItem>, val apps: List<TvApp>, val cwAvailable: Boolean) : HomeEvent
    data class Focused(val focus: Focus) : HomeEvent
    /** The remote's Home button while Arda is already in front. */
    data object HomePressed : HomeEvent
}

data class HomeState(
    val cw: List<CwItem>,
    val apps: List<TvApp>,
    val cwAvailable: Boolean,
    val focused: Focus,
    /** Bumped on Home: the screen scrolls back to the top and refocuses [focused]. */
    val scrollToTop: Int,
) {
    companion object {
        val EMPTY = HomeState(emptyList(), emptyList(), cwAvailable = true, focused = Focus.Cw(0), scrollToTop = 0)
    }
}

/** What the Top Shelf shows: a picture, the title's logo (else [title] in Inter) and, for an app, its package. */
data class Hero(val image: String?, val logo: String?, val title: String, val appPkg: String?)

fun reduce(state: HomeState, event: HomeEvent): HomeState = when (event) {
    is HomeEvent.Loaded -> state.copy(cw = event.cw, apps = event.apps, cwAvailable = event.cwAvailable)
        .let { it.copy(focused = clamp(it, it.focused)) }
    is HomeEvent.Focused -> state.copy(focused = clamp(state, event.focus))
    HomeEvent.HomePressed -> state.copy(focused = clamp(state, Focus.Cw(0)), scrollToTop = state.scrollToTop + 1)
}

fun heroFor(state: HomeState): Hero = when (val f = state.focused) {
    is Focus.Cw -> state.cw.getOrNull(f.index)?.let { Hero(it.backdrop ?: it.poster, it.logo, it.title, null) }
    is Focus.App -> state.apps.getOrNull(f.index)?.let { Hero(null, null, it.label, it.pkg) }
} ?: Hero(null, null, "", null)

/** Keeps focus on something that exists: the same row if it still has items, else the other row. */
private fun clamp(state: HomeState, focus: Focus): Focus = when {
    focus is Focus.Cw && state.cw.isNotEmpty() -> Focus.Cw(focus.index.coerceIn(0, state.cw.lastIndex))
    focus is Focus.App && state.apps.isNotEmpty() -> Focus.App(focus.index.coerceIn(0, state.apps.lastIndex))
    state.cw.isNotEmpty() -> Focus.Cw(0)
    state.apps.isNotEmpty() -> Focus.App(0)
    else -> focus
}
