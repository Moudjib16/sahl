package io.github.moudjib16.sahl.release

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewTest {
    @Test
    fun freshInstallShowsNothing() {
        assertFalse(shouldShowWhatsNew(lastOpened = null, current = 3, freshInstall = true))
    }

    @Test
    fun updateFromAVersionThatStoredNothingShowsTheNotes() {
        assertTrue(shouldShowWhatsNew(lastOpened = null, current = 3, freshInstall = false))
    }

    @Test
    fun showsOnlyOncePerVersion() {
        assertTrue(shouldShowWhatsNew(lastOpened = 3, current = 4, freshInstall = false))
        assertFalse(shouldShowWhatsNew(lastOpened = 4, current = 4, freshInstall = false))
    }

    @Test
    fun welcomeShowsOnlyOnFreshInstallFirstLaunch() {
        assertTrue(shouldShowWelcome(lastOpened = null, freshInstall = true))
        assertFalse(shouldShowWelcome(lastOpened = null, freshInstall = false))
        assertFalse(shouldShowWelcome(lastOpened = 4, freshInstall = true))
        assertFalse(shouldShowWelcome(lastOpened = 4, freshInstall = false))
    }
}
