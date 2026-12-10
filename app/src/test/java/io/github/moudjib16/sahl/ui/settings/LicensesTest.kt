package io.github.moudjib16.sahl.ui.settings

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LicensesTest {
    @Test
    fun everyEntryPointsAtABundledLicenseText() {
        OPEN_SOURCE_ITEMS.forEach { item ->
            assertTrue(item.file, File("src/main/assets/licenses/${item.file}").isFile)
        }
    }
}
