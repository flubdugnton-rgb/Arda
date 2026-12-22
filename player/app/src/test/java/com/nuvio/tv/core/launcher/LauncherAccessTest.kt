package com.nuvio.tv.core.launcher

import com.nuvio.tv.domain.model.AuthState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherAccessTest {
    private val account = AuthState.FullAccount("u", "e")

    @Test fun aProfileWithAPinIsLocked() {
        val pins = mapOf(2 to true, 3 to false)
        assertTrue(LauncherAccess.isLocked(2, pins, account))
        assertFalse(LauncherAccess.isLocked(3, pins, account))
        assertTrue(LauncherAccess.isLocked(2, pins, AuthState.Loading))
    }

    @Test fun unknownPinStatesCountAsLockedUnlessSignedOut() {
        assertTrue(LauncherAccess.isLocked(2, null, account))
        assertTrue(LauncherAccess.isLocked(2, null, AuthState.Loading))
        assertFalse(LauncherAccess.isLocked(2, null, AuthState.SignedOut))
    }

    private fun app(pkg: String, label: String = pkg) = InstalledApp(pkg, label)

    @Test fun wellKnownAppsComeFirstThenAlphabetical() {
        val apps = listOf(app("z", "Zoo"), app("com.netflix.ninja", "Netflix"), app("a", "abc"), app("com.google.android.youtube.tv", "YouTube"))
        assertEquals(listOf("YouTube", "Netflix", "abc", "Zoo"), InstalledApps.arrange(apps, own = "me").map { it.label })
    }

    @Test fun ardaItselfAndRepeatsAreLeftOut() {
        val apps = listOf(app("me"), app("app.arda.home"), app("app.arda.homebutton"), app("b", "tv"), app("b", "phone"))
        assertEquals(listOf(app("b", "tv")), InstalledApps.arrange(apps, own = "me"))
    }

    @Test fun installsTheHelperWhenMissingOrOlder() {
        assertTrue(HomeButtonHelper.shouldInstall(2, null))
        assertTrue(HomeButtonHelper.shouldInstall(2, 1))
        assertFalse(HomeButtonHelper.shouldInstall(2, 2))
        // No helper inside this build: nothing to install.
        assertFalse(HomeButtonHelper.shouldInstall(0, null))
    }
}
