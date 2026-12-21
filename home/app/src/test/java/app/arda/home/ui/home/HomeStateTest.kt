package app.arda.home.ui.home

import app.arda.home.data.CwItem
import app.arda.home.data.TvApp
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeStateTest {
    private fun cw(n: Int) = (0 until n).map { CwItem("app.arda.player", "T$it", null, "https://b/$it", "https://p/$it", if (it == 0) "https://l/0" else null, null, 0L, null) }
    private fun apps(n: Int) = (0 until n).map { TvApp("p$it", "App $it") }

    @Test fun homePressedGoesToFirstCwItemAndScrollsUp() {
        val s = reduce(HomeState.EMPTY, HomeEvent.Loaded(cw(3), apps(2), cwAvailable = true))
            .let { reduce(it, HomeEvent.Focused(Focus.App(1))) }
        val after = reduce(s, HomeEvent.HomePressed)
        assertEquals(Focus.Cw(0), after.focused)
        assertEquals(s.scrollToTop + 1, after.scrollToTop)
    }

    @Test fun homePressedWithoutCwGoesToFirstApp() {
        val s = reduce(HomeState.EMPTY, HomeEvent.Loaded(emptyList(), apps(2), cwAvailable = false))
        assertEquals(Focus.App(0), reduce(s, HomeEvent.HomePressed).focused)
    }

    @Test fun reloadWithFewerItemsClampsFocus() {
        val s = reduce(HomeState.EMPTY, HomeEvent.Loaded(cw(5), apps(2), cwAvailable = true))
            .let { reduce(it, HomeEvent.Focused(Focus.Cw(4))) }
        assertEquals(Focus.Cw(1), reduce(s, HomeEvent.Loaded(cw(2), apps(2), cwAvailable = true)).focused)
        assertEquals(Focus.App(0), reduce(s, HomeEvent.Loaded(emptyList(), apps(2), cwAvailable = true)).focused)
    }

    @Test fun heroUsesBackdropAndLogoThenFallsBack() {
        val s = reduce(HomeState.EMPTY, HomeEvent.Loaded(cw(2), apps(1), cwAvailable = true))
        assertEquals(Hero("https://b/0", "https://l/0", "T0", null), heroFor(s))
        val second = reduce(s, HomeEvent.Focused(Focus.Cw(1)))
        assertEquals(Hero("https://b/1", null, "T1", null), heroFor(second))
        val noBackdrop = reduce(HomeState.EMPTY, HomeEvent.Loaded(listOf(cw(1)[0].copy(backdrop = null)), apps(1), true))
        assertEquals("https://p/0", heroFor(noBackdrop).image)
    }

    @Test fun heroForAppShowsItsLabel() {
        val s = reduce(HomeState.EMPTY, HomeEvent.Loaded(emptyList(), apps(1), cwAvailable = true))
        assertEquals(Hero(null, null, "App 0", "p0"), heroFor(s))
    }

    @Test fun emptyHomeHasEmptyHero() = assertEquals(Hero(null, null, "", null), heroFor(HomeState.EMPTY))

    @Test fun reloadFollowsTheFocusedItemWhenItMoves() {
        val s = reduce(HomeState.EMPTY, HomeEvent.Loaded(cw(4), apps(3), cwAvailable = true))
            .let { reduce(it, HomeEvent.Focused(Focus.Cw(3))) }
        val reordered = listOf(cw(4)[3].copy(engagedAt = 9)) + cw(4).take(3)
        val after = reduce(s, HomeEvent.Loaded(reordered, apps(3), cwAvailable = true))
        assertEquals(Focus.Cw(0), after.focused)
        assertEquals("T3", heroFor(after).title)
    }

    @Test fun uninstallBeforeFocusedAppKeepsTheSameApp() {
        val s = reduce(HomeState.EMPTY, HomeEvent.Loaded(emptyList(), apps(3), cwAvailable = true))
            .let { reduce(it, HomeEvent.Focused(Focus.App(2))) }
        val after = reduce(s, HomeEvent.Loaded(emptyList(), apps(3).drop(1), cwAvailable = true))
        assertEquals(Focus.App(1), after.focused)
        assertEquals("p2", heroFor(after).appPkg)
    }
}
