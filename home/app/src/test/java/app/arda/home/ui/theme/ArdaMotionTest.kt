package app.arda.home.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ArdaMotionTest {
    @Test fun tileGrowsTo108() = assertEquals(1.08f, ArdaMotion.focusScale(FocusKind.TILE, focused = true))
    @Test fun cardGrowsTo110() = assertEquals(1.10f, ArdaMotion.focusScale(FocusKind.CARD, focused = true))
    @Test fun unfocusedIsActualSize() {
        assertEquals(1f, ArdaMotion.focusScale(FocusKind.TILE, focused = false))
        assertEquals(1f, ArdaMotion.focusScale(FocusKind.CARD, focused = false))
    }
    @Test fun heroCrossfadeIs600ms() = assertEquals(600, ArdaMotion.HERO_CROSSFADE_MS)
}
