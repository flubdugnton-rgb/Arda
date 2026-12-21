package app.arda.home.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DockOrderTest {
    private fun apps(vararg pkgs: String) = pkgs.map { TvApp(it, it.substringAfterLast('.')) }

    @Test fun pinsFirstInTheirOrder() {
        val out = DockOrder.arrange(apps("a.x", "b.y", "c.z"), pins = listOf("c.z", "a.x"), seed = emptyList())
        assertEquals(listOf("c.z", "a.x", "b.y"), out.map { it.pkg })
    }

    @Test fun uninstalledPinIsDropped() {
        val out = DockOrder.arrange(apps("a.x"), pins = listOf("gone.app", "a.x"), seed = emptyList())
        assertEquals(listOf("a.x"), out.map { it.pkg })
    }

    @Test fun seedBeforeTheRestWhichIsAlphabetical() {
        val installed = listOf(TvApp("z.one", "zeta"), TvApp("y.two", "Alpha"), TvApp("app.arda.player", "Arda Player"), TvApp("x.three", "beta"))
        val out = DockOrder.arrange(installed, pins = emptyList(), seed = listOf("app.arda.player", "not.installed"))
        assertEquals(listOf("app.arda.player", "y.two", "x.three", "z.one"), out.map { it.pkg })
    }

    @Test fun noDuplicates() {
        val out = DockOrder.arrange(apps("a.x", "b.y"), pins = listOf("a.x", "a.x"), seed = listOf("a.x", "b.y"))
        assertEquals(listOf("a.x", "b.y"), out.map { it.pkg })
    }
}
