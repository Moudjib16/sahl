package io.github.moudjib16.sahl.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextTest {
    @Test
    fun escapeLikeQueryEscapesWildcardsAndTrims() {
        assertEquals("50\\% off\\_now\\\\", escapeLikeQuery("  50% off_now\\ "))
    }

    @Test
    fun matchingSnippetPrefersTheLineContainingTheQuery() {
        val text = "First line\nBuy 2 kg of apples\nThird line"
        assertEquals("Buy 2 kg of apples", matchingSnippet(text, "apples"))
        assertEquals("First line", matchingSnippet(text, "missing"))
        assertNull(matchingSnippet("   \n ", "apples"))
    }

    @Test
    fun matchingSnippetShiftsLongLinesToKeepLateMatchesVisible() {
        val longLine = "a".repeat(80) + " target word at the end"
        val snippet = matchingSnippet(longLine, "target")!!
        assertTrue(snippet.startsWith("…"))
        assertTrue(snippet.contains("target"))
    }
}
