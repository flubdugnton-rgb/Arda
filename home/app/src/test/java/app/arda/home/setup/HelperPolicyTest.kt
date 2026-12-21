package app.arda.home.setup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HelperPolicyTest {
    @Test fun notInstalledInstalls() = assertTrue(HelperPolicy.shouldInstall(bundledVersion = 2, installedVersion = null))
    @Test fun olderInstalledIsReplaced() = assertTrue(HelperPolicy.shouldInstall(bundledVersion = 2, installedVersion = 1))
    @Test fun sameOrNewerIsKept() {
        assertFalse(HelperPolicy.shouldInstall(bundledVersion = 2, installedVersion = 2))
        assertFalse(HelperPolicy.shouldInstall(bundledVersion = 2, installedVersion = 3))
    }
}
