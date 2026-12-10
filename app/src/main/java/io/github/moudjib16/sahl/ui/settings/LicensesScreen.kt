package io.github.moudjib16.sahl.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.core.ui.SahlIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class OpenSourceItem(val name: String, val holder: String, val license: String, val file: String)

private const val APACHE = "Apache License 2.0"
private const val APACHE_FILE = "Apache-2.0.txt"
private const val OFL = "SIL Open Font License 1.1"

// Everything in the release runtime classpath; check it again when a dependency is added.
internal val OPEN_SOURCE_ITEMS = listOf(
    OpenSourceItem("Alexandria", "The Alexandria Project Authors", OFL, "Alexandria-OFL.txt"),
    OpenSourceItem("IBM Plex Sans Arabic", "IBM Corp.", OFL, "IBMPlexSansArabic-OFL.txt"),
    OpenSourceItem("Material Symbols", "Google", APACHE, APACHE_FILE),
    OpenSourceItem("AndroidX and Jetpack Compose", "The Android Open Source Project", APACHE, APACHE_FILE),
    OpenSourceItem("Kotlin, kotlinx and Compose Multiplatform", "JetBrains", APACHE, APACHE_FILE),
    OpenSourceItem("Dagger and Hilt", "The Dagger Authors", APACHE, APACHE_FILE),
    OpenSourceItem("Guava", "The Guava Authors", APACHE, APACHE_FILE),
    OpenSourceItem("Okio", "Square, Inc.", APACHE, APACHE_FILE),
    OpenSourceItem("Vico", "Patryk Goworowski and Patrick Michalik", APACHE, APACHE_FILE),
    OpenSourceItem("Reorderable", "Calvin Liang", APACHE, APACHE_FILE),
    OpenSourceItem("javax.inject, Jakarta Inject, JSR 305 and JSpecify", "Their authors", APACHE, APACHE_FILE),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LicensesScreen(onBack: () -> Unit, onOpen: (OpenSourceItem) -> Unit) {
    Scaffold(topBar = { BackTopBar(stringResource(R.string.settings_licenses), onBack) }) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            items(OPEN_SOURCE_ITEMS, key = { it.name }) { item ->
                ListItem(
                    modifier = Modifier
                        .clickable { onOpen(item) }
                        .padding(horizontal = 4.dp),
                    headlineContent = { Text(item.name) },
                    supportingContent = { Text("${item.holder} · ${item.license}") },
                )
            }
        }
    }
}

@Composable
internal fun LicenseTextScreen(title: String, file: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val text by produceState("", file) {
        value = withContext(Dispatchers.IO) { unwrap(context.assets.open("licenses/$file").bufferedReader().use { it.readText() }) }
    }
    Scaffold(topBar = { BackTopBar(title, onBack) }) { padding ->
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        )
    }
}

/**
 * Licence files are hard-wrapped near 80 columns, which a phone wraps a second time. A long line
 * continues into the next one; short lines (headings) and lines without letters (rules) keep their break.
 */
internal fun unwrap(text: String): String {
    val lines = text.trim().lines().map { it.trim() }
    return buildString {
        lines.forEachIndexed { i, line ->
            append(line)
            val next = lines.getOrNull(i + 1) ?: return@forEachIndexed
            val continues = line.length >= WRAPPED_LINE_LENGTH && line.any(Char::isLetter) && next.any(Char::isLetter)
            append(if (continues) ' ' else '\n')
        }
    }
}

private const val WRAPPED_LINE_LENGTH = 45

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackTopBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(SahlIcons.ArrowBack, contentDescription = stringResource(R.string.settings_back))
            }
        },
        title = { Text(title) },
    )
}
