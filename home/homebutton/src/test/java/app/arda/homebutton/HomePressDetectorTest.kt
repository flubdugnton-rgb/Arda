package app.arda.homebutton

import org.junit.Assert.assertEquals
import org.junit.Test

class HomePressDetectorTest {
    @Test fun firstPressOpensHome() =
        assertEquals(HomePressDetector.Action.OPEN_HOME, HomePressDetector().onHomeUp(1000, 1100))

    @Test fun secondPressWithin450msOpensRecents() {
        val d = HomePressDetector(); d.onHomeUp(1000, 1100)
        assertEquals(HomePressDetector.Action.OPEN_RECENTS, d.onHomeUp(1549, 1600))
    }

    @Test fun secondPressAt450msOrLaterOpensHome() {
        val d = HomePressDetector(); d.onHomeUp(1000, 1100)
        assertEquals(HomePressDetector.Action.OPEN_HOME, d.onHomeUp(1550, 1650))
    }

    @Test fun thirdPressAfterDoubleStartsOver() {
        val d = HomePressDetector(); d.onHomeUp(1000, 1100); d.onHomeUp(1200, 1300)
        assertEquals(HomePressDetector.Action.OPEN_HOME, d.onHomeUp(1400, 1500))
    }
}
