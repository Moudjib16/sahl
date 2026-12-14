package io.github.moudjib16.sahl.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlMotion
import io.github.moudjib16.sahl.core.ui.eightPointStarPath
import io.github.moudjib16.sahl.core.ui.rememberReducedMotion
import kotlinx.coroutines.launch

private data class WelcomePage(
    val icon: ImageVector,
    val titleRes: Int,
    val bodyRes: Int,
    val accent: @Composable () -> Color,
    val container: @Composable () -> Color,
)

private val WELCOME_PAGES = listOf(
    WelcomePage(
        icon = SahlIcons.Star,
        titleRes = R.string.welcome_card_1_title,
        bodyRes = R.string.welcome_card_1_body,
        accent = { MaterialTheme.colorScheme.primary },
        container = { MaterialTheme.colorScheme.primaryContainer },
    ),
    WelcomePage(
        icon = SahlIcons.Home,
        titleRes = R.string.welcome_card_2_title,
        bodyRes = R.string.welcome_card_2_body,
        accent = { MaterialTheme.colorScheme.tertiary },
        container = { MaterialTheme.colorScheme.tertiaryContainer },
    ),
    WelcomePage(
        icon = SahlIcons.Search,
        titleRes = R.string.welcome_card_3_title,
        bodyRes = R.string.welcome_card_3_body,
        accent = { MaterialTheme.colorScheme.secondary },
        container = { MaterialTheme.colorScheme.secondaryContainer },
    ),
)

@Composable
internal fun WelcomeDialog(onDismiss: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { WELCOME_PAGES.size })
    val scope = rememberCoroutineScope()
    val reduced = rememberReducedMotion()
    val isLastPage = pagerState.currentPage == WELCOME_PAGES.lastIndex

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) {
                        Icon(
                            imageVector = SahlIcons.Close,
                            contentDescription = stringResource(R.string.welcome_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth(),
                ) { pageIndex ->
                    WelcomeCardPage(WELCOME_PAGES[pageIndex])
                }

                Spacer(Modifier.height(16.dp))

                val pageIndicatorDescription = stringResource(
                    R.string.welcome_page_indicator,
                    pagerState.currentPage + 1,
                    WELCOME_PAGES.size,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription = pageIndicatorDescription
                    },
                ) {
                    repeat(WELCOME_PAGES.size) { index ->
                        val selected = index == pagerState.currentPage
                        val width by animateDpAsState(
                            targetValue = if (selected) 20.dp else 8.dp,
                            animationSpec = SahlMotion.short<Dp>(reduced),
                            label = "welcome_dot_width",
                        )
                        val color by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            animationSpec = SahlMotion.short<Color>(reduced),
                            label = "welcome_dot_color",
                        )
                        Surface(
                            color = color,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape),
                        ) {}
                    }
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isLastPage) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.welcome_skip))
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    Button(
                        onClick = {
                            if (isLastPage) {
                                onDismiss()
                            } else {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                    ) {
                        Text(
                            stringResource(
                                if (isLastPage) R.string.welcome_done else R.string.welcome_next,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeCardPage(page: WelcomePage) {
    val accent = page.accent()
    val container = page.container()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(96.dp),
        ) {
            Canvas(modifier = Modifier.size(96.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val star = eightPointStarPath(center, size.minDimension * 0.46f)
                drawPath(star, color = container)
                drawPath(star, color = accent.copy(alpha = 0.45f), style = Stroke(width = 2.dp.toPx()))
            }
            Icon(
                imageVector = page.icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(32.dp),
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = stringResource(page.titleRes),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(page.bodyRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
