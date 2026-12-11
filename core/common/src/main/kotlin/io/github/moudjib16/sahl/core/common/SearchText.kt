package io.github.moudjib16.sahl.core.common

/** Escapes SQLite LIKE wildcards so characters such as `%` and `_` match literally with `ESCAPE '\'`. */
fun escapeLikeQuery(query: String): String = buildString(query.length) {
    for (ch in query.trim()) {
        if (ch == '\\' || ch == '%' || ch == '_') append('\\')
        append(ch)
    }
}

/**
 * Returns the line of [text] that matches [query], or the first non-blank line when [query]
 * matched elsewhere (such as a title). Long matching lines are shifted so the match stays visible.
 */
fun matchingSnippet(text: String?, query: String): String? {
    if (text.isNullOrBlank()) return null
    val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    if (lines.isEmpty()) return null
    val trimmedQuery = query.trim()
    val matchLine = if (trimmedQuery.isEmpty()) {
        lines.first()
    } else {
        lines.firstOrNull { it.contains(trimmedQuery, ignoreCase = true) } ?: lines.first()
    }
    if (trimmedQuery.isEmpty() || matchLine.length <= SNIPPET_HEAD_LIMIT) return matchLine
    val matchIndex = matchLine.indexOf(trimmedQuery, ignoreCase = true)
    if (matchIndex <= SNIPPET_SHIFT_THRESHOLD) return matchLine
    val start = (matchIndex - SNIPPET_CONTEXT_BEFORE).coerceAtLeast(0)
    return if (start == 0) matchLine else "…${matchLine.substring(start)}"
}

private const val SNIPPET_HEAD_LIMIT = 90
private const val SNIPPET_SHIFT_THRESHOLD = 50
private const val SNIPPET_CONTEXT_BEFORE = 24
