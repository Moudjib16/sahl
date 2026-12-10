package io.github.moudjib16.sahl.ui.settings

import org.junit.Assert.assertEquals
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

    @Test
    fun unwrapJoinsHardWrappedLinesAndKeepsHeadingsAndParagraphs() {
        val text = """
            ------------------------------------------------------
            SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007
            ------------------------------------------------------

            PREAMBLE
            The goals of the Open Font License (OFL) are to stimulate
            worldwide development.

              1. Definitions.
        """.trimIndent()
        assertEquals(
            """
            ------------------------------------------------------
            SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007
            ------------------------------------------------------

            PREAMBLE
            The goals of the Open Font License (OFL) are to stimulate worldwide development.

            1. Definitions.
            """.trimIndent(),
            unwrap(text),
        )
    }
}
