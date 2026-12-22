package com.nuvio.tv.ui.newlook.home

import com.nuvio.tv.core.launcher.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Test

class AppsRowTest {
    private val apps = appsRow(listOf(InstalledApp("yt", "YouTube")), "Apps", "Setup")
    private fun row(key: String, kind: RowKind = RowKind.POSTER, collection: Boolean = false, smart: Boolean = false) =
        NewLookRow(key, key, kind, emptyList(), collection = collection, smart = if (smart) SmartRowInfo(key, key, false) else null)
    private val cw = row("cw", RowKind.WIDE)
    private fun List<NewLookRow>.order() = asHomeScreen(apps).map { if (it === apps) "APPS" else it.key }

    @Test fun continueWatchingThenCollectionsThenAppsThenTheRest() {
        val rows = listOf(
            row("trending", RowKind.HIGHLIGHT), cw, row("s", RowKind.COLLECTION, true), row("movies"),
            row("h", RowKind.HIGHLIGHT, smart = true), row("t", RowKind.HIGHLIGHT, true), row("shows")
        )
        assertEquals(listOf("cw", "s", "t", "APPS", "trending", "movies", "h", "shows"), rows.order())
    }

    @Test fun missingGroupsAreSkipped() {
        assertEquals(listOf("cw", "APPS", "m"), listOf(cw, row("m")).order())
        assertEquals(listOf("APPS"), emptyList<NewLookRow>().order())
        assertEquals(listOf("cw", "m"), listOf(cw, row("m")).asHomeScreen(null).map { it.key })
    }

    @Test fun setupIsTheLastTile() {
        assertEquals(listOf("YouTube", "Setup"), apps.items.map { it.title })
    }
}
