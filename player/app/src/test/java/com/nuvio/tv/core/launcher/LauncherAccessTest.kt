package com.nuvio.tv.core.launcher

import com.nuvio.tv.core.launcher.LauncherAccess.SwitchDecision
import com.nuvio.tv.domain.model.AuthState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherAccessTest {
    private val account = AuthState.FullAccount("u", "e")

    private fun decide(id: Int?, pins: Map<Int, Boolean>?, auth: AuthState = account) =
        LauncherAccess.decideSwitch(id, active = 1, profiles = listOf(1, 2, 3), pins = pins, auth = auth)

    @Test fun onlyArdaHomeMayCall() {
        assertTrue(LauncherAccess.mayCall("app.arda.home"))
        assertFalse(LauncherAccess.mayCall("app.arda.home.evil"))
        assertFalse(LauncherAccess.mayCall(null))
    }

    @Test fun switchesOnlyToAnUnlockedProfile() {
        val pins = mapOf(2 to true, 3 to false)
        assertEquals(SwitchDecision.PIN_REQUIRED, decide(2, pins))
        assertEquals(SwitchDecision.SWITCH, decide(3, pins))
        assertEquals(SwitchDecision.ALREADY_ACTIVE, decide(1, pins))
        assertEquals(SwitchDecision.NOT_FOUND, decide(9, pins))
        assertEquals(SwitchDecision.NOT_FOUND, decide(null, pins))
    }

    @Test fun unknownPinStatesCountAsLockedUnlessSignedOut() {
        assertEquals(SwitchDecision.PIN_REQUIRED, decide(2, pins = null))
        assertEquals(SwitchDecision.PIN_REQUIRED, decide(2, pins = null, auth = AuthState.Loading))
        assertEquals(SwitchDecision.SWITCH, decide(2, pins = null, auth = AuthState.SignedOut))
    }

    @Test fun sharesOnlyPicturesFromTheWeb() {
        assertEquals("https://x/a.png", LauncherAccess.shareableAvatar(" https://x/a.png"))
        assertNull(LauncherAccess.shareableAvatar("file:/data/data/app.arda.player/a.png"))
        assertNull(LauncherAccess.shareableAvatar(null))
    }
}
