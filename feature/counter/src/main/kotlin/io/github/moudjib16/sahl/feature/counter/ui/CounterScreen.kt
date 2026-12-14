package io.github.moudjib16.sahl.feature.counter.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.ConfirmDialog
import io.github.moudjib16.sahl.core.ui.SahlHaptics
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlMotion
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.StarDial
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.core.ui.confirm
import io.github.moudjib16.sahl.core.ui.rememberReducedMotion
import io.github.moudjib16.sahl.core.ui.rememberSahlHaptics
import io.github.moudjib16.sahl.core.ui.segmentTick
import io.github.moudjib16.sahl.feature.counter.R
import io.github.moudjib16.sahl.feature.counter.data.Counter
import java.text.NumberFormat
import java.time.Instant

@Composable
internal fun CounterScreen(onBack: () -> Unit, viewModel: CounterViewModel = hiltViewModel()) {
    val counter by viewModel.counter.collectAsStateWithLifecycle()
    val haptics = rememberSahlHaptics()

    LaunchedEffect(viewModel) {
        viewModel.targetReached.collect { haptics.confirm() }
    }

    CounterContent(
        counter = counter,
        onBack = onBack,
        onIncrement = {
            haptics.segmentTick()
            viewModel.increment()
        },
        onDecrement = {
            haptics.segmentTick()
            viewModel.decrement()
        },
        onReset = viewModel::reset,
        onUpdate = viewModel::update,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CounterContent(
    counter: Counter?,
    onBack: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onReset: () -> Unit,
    onUpdate: (Counter) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var resetting by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.ArrowBack, contentDescription = stringResource(R.string.counter_back))
                    }
                },
                title = { Text(counter?.name.orEmpty()) },
                actions = {
                    if (counter != null) ScreenMenu(onEdit = { editing = true }, onReset = { resetting = true })
                },
            )
        },
    ) { padding ->
        if (counter == null) return@Scaffold
        val color = Color(counter.color)
        val format = rememberCountFormat()
        val target = counter.target
        val addLabel = stringResource(R.string.counter_add_step, counter.step)
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // The whole area is the button, so counting works without looking at the screen.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(color.copy(alpha = 0.06f))
                    .clickable(onClickLabel = addLabel, role = Role.Button, onClick = onIncrement),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    StarDial(
                        progress = target?.let { (counter.count.toFloat() / it).coerceAtMost(1f) },
                        reached = target != null && counter.count >= target,
                        color = color,
                        modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(0.8f),
                    ) {
                        // The star's inner octagon is about 55% of its width; the count stays inside it.
                        Column(Modifier.fillMaxWidth(0.55f), horizontalAlignment = Alignment.CenterHorizontally) {
                            CountText(counter.count, format)
                            if (target != null) {
                                Text(
                                    text = stringResource(R.string.counter_of_target, format.format(target)),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.counter_tap_hint, counter.step),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            FilledTonalIconButton(onClick = onDecrement, modifier = Modifier.size(64.dp)) {
                Icon(SahlIcons.Remove, contentDescription = stringResource(R.string.counter_subtract_step, counter.step))
            }
        }

        if (editing) {
            CounterDialog(
                initial = counter,
                onDismiss = { editing = false },
                onSave = { name, newColor, step, newTarget ->
                    onUpdate(counter.copy(name = name, color = newColor, step = step, target = newTarget))
                    editing = false
                },
            )
        }
        if (resetting) {
            ConfirmDialog(
                title = stringResource(R.string.counter_reset_title, counter.name),
                text = stringResource(R.string.counter_reset_message),
                confirmLabel = stringResource(R.string.counter_reset),
                onConfirm = { onReset(); resetting = false },
                onDismiss = { resetting = false },
            )
        }
    }
}

/** The count rolls up as it grows and down as it shrinks, so each tap shows which way it went. */
@Composable
private fun CountText(count: Long, format: NumberFormat, modifier: Modifier = Modifier) {
    val reducedMotion = rememberReducedMotion()
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            val direction = if (targetState > initialState) 1 else -1
            (slideInVertically(SahlMotion.short<androidx.compose.ui.unit.IntOffset>(reducedMotion)) { it / 2 * direction } + fadeIn(SahlMotion.short<Float>(reducedMotion)))
                .togetherWith(slideOutVertically(SahlMotion.short<androidx.compose.ui.unit.IntOffset>(reducedMotion)) { -it / 2 * direction } + fadeOut(SahlMotion.short<Float>(reducedMotion)))
                .using(SizeTransform(clip = false))
        },
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        label = "count",
    ) { shown ->
        BasicText(
            text = format.format(shown),
            style = MaterialTheme.typography.displayLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 96.sp),
        )
    }
}

@Composable
private fun ScreenMenu(onEdit: () -> Unit, onReset: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(SahlIcons.MoreVert, contentDescription = stringResource(R.string.counter_more))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.counter_edit)) },
                leadingIcon = { Icon(SahlIcons.Edit, contentDescription = null) },
                onClick = { onEdit(); expanded = false },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.counter_reset)) },
                onClick = { onReset(); expanded = false },
            )
        }
    }
}

@Preview
@Composable
private fun CounterContentPreview() {
    SahlTheme {
        CounterContent(
            counter = Counter(id = 1, name = "Dhikr", count = 21, target = 33, color = SwatchColors[0], position = 0, updatedAt = Instant.EPOCH),
            onBack = {},
            onIncrement = {},
            onDecrement = {},
            onReset = {},
            onUpdate = {},
        )
    }
}
