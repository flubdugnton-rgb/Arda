package com.nuvio.tv.ui.newlook.home

import com.nuvio.tv.R
import com.nuvio.tv.ui.util.catalogNameRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatalogNameTest {
    @Test
    fun `common catalog names are translated whatever their case`() {
        assertEquals(R.string.browse_sort_popular, catalogNameRes("Popular"))
        assertEquals(R.string.catalog_top_rated, catalogNameRes(" TOP RATED "))
        assertEquals(R.string.browse_mode_shows, catalogNameRes("Series"))
    }

    @Test
    fun `any other name stays as it is`() {
        listOf("", "Popular na Netflix", "New York", "Filmes da família").forEach { assertNull(it, catalogNameRes(it)) }
    }
}
