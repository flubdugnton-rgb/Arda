package app.arda.home.data

import app.arda.home.ui.theme.designDensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileTest {
    private val row = mapOf("_id" to "2", "name" to " Ana ", "color" to "#1E88E5", "avatar_uri" to "https://x/a.png",
        "is_active" to "1", "has_pin" to "0")

    @Test fun parsesARow() {
        assertEquals(Profile("p", 2, "Ana", "#1E88E5", "https://x/a.png", active = true, hasPin = false), Profile.parse("p", row))
        assertTrue(Profile.parse("p", row + ("has_pin" to "1"))!!.hasPin)
    }

    @Test fun toleratesMissingAndBadValues() {
        assertNull(Profile.parse("p", mapOf("name" to "x")))
        val p = Profile.parse("p", mapOf("_id" to "1", "color" to "blue", "avatar_uri" to "file:/x"))!!
        assertNull(p.color)
        assertNull(p.avatar)
        assertFalse(p.active)
        assertEquals("?", p.initial)
        assertEquals("É", p.copy(name = "érica").initial)
    }

    @Test fun switchAnswers() {
        assertEquals(SwitchResult.OK, SwitchResult.from("ok"))
        assertEquals(SwitchResult.PIN_REQUIRED, SwitchResult.from("pin_required"))
        assertEquals(SwitchResult.FAILED, SwitchResult.from("not_found"))
        assertEquals(SwitchResult.FAILED, SwitchResult.from(null))
    }

    @Test fun sizesFillTheScreenAt1080pAnd4k() {
        assertEquals(1f, designDensity(1920))
        assertEquals(2f, designDensity(3840))
        assertEquals(0.6666667f, designDensity(1280))
    }
}
