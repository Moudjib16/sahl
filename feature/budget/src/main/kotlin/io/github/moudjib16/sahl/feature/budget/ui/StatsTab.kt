package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.CartesianMeasuringContext
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.Axis
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.LineComponent
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.compose.pie.PieChart
import com.patrykandpatrick.vico.compose.pie.PieChartHost
import com.patrykandpatrick.vico.compose.pie.PieSize
import com.patrykandpatrick.vico.compose.pie.data.PieChartModel
import com.patrykandpatrick.vico.compose.pie.rememberPieChart
import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.MoneyText
import io.github.moudjib16.sahl.feature.budget.R
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Currency

@Composable
internal fun StatsTab(state: StatsUiState, contentPadding: PaddingValues) {
    if (state.isLoading) return
    if (state.isEmpty) {
        EmptyState(
            title = stringResource(R.string.budget_empty_stats_title),
            message = stringResource(R.string.budget_empty_stats_message),
            modifier = Modifier.padding(contentPadding),
        )
        return
    }
    // Without a theme, Vico picks axis colors from the system dark mode, not the app's own theme setting.
    ProvideVicoTheme(rememberM3VicoTheme(textColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = contentPadding.calculateTopPadding() + 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            item { Section(stringResource(R.string.budget_stats_by_category)) { Spending(state) } }
            item { Section(stringResource(R.string.budget_stats_income_expenses)) { MonthsChart(state) } }
            if (state.balances.isNotEmpty()) {
                item { Section(stringResource(R.string.budget_stats_balance)) { BalanceChart(state) } }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

// Charts draw in whole currency units; amounts stay in minor units everywhere else.
private fun Long.toMajor(currencyCode: String): Double =
    BigDecimal.valueOf(this, Currency.getInstance(currencyCode).defaultFractionDigits).toDouble()

private val WholeAmountAxis = object : CartesianValueFormatter {
    override fun format(context: CartesianMeasuringContext, value: Double, verticalAxisPosition: Axis.Position.Vertical?): CharSequence =
        NumberFormat.getIntegerInstance().format(value)
}

@Composable
private fun Spending(state: StatsUiState) {
    if (state.spending.isEmpty()) {
        Text(
            text = stringResource(R.string.budget_stats_no_spending),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val total = state.spentMinor
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        val chart = rememberPieChart(
            sliceProvider = PieChart.SliceProvider.series(state.spending.map { PieChart.Slice(Fill(Color(it.category.color))) }),
            outerSize = PieSize.Outer.Fill,
            innerSize = PieSize.Inner.fixed(76.dp),
        )
        val model = remember(state.spending) { PieChartModel.build(*state.spending.map { it.amountMinor }.toTypedArray()) }
        // The legend beside the donut carries the same figures as text, so the drawing itself stays silent.
        PieChartHost(chart, model, Modifier.size(140.dp).clearAndSetSemantics {})
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.spending.forEach { (category, amount) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(10.dp).background(Color(category.color), CutCornerShape(50)))
                    Text(category.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(
                        // Rounded to the nearest whole percent, in integer math.
                        text = stringResource(R.string.budget_percent, (amount * 100 + total / 2) / total),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row {
                Text(stringResource(R.string.budget_spent), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                MoneyText(total, state.currencyCode, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private val MonthLabel = DateTimeFormatter.ofPattern("LLL")

@Composable
private fun MonthsChart(state: StatsUiState) {
    val income = MaterialTheme.colorScheme.primary
    val expense = MaterialTheme.colorScheme.tertiary
    val labels = state.months.map { it.month.format(MonthLabel.localized()) }
    val chart = rememberCartesianChart(
        rememberColumnCartesianLayer(
            columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                LineComponent(fill = Fill(income), thickness = 10.dp),
                LineComponent(fill = Fill(expense), thickness = 10.dp),
            ),
        ),
        startAxis = VerticalAxis.rememberStart(valueFormatter = WholeAmountAxis),
        bottomAxis = HorizontalAxis.rememberBottom(
            valueFormatter = object : CartesianValueFormatter {
                override fun format(context: CartesianMeasuringContext, value: Double, verticalAxisPosition: Axis.Position.Vertical?) =
                    labels.getOrElse(value.toInt()) { "" }
            },
        ),
    )
    val model = remember(state.months) {
        CartesianChartModel(
            ColumnCartesianLayerModel.build {
                series(state.months.map { it.incomeMinor.toMajor(state.currencyCode) })
                series(state.months.map { it.expenseMinor.toMajor(state.currencyCode) })
            },
        )
    }
    val resources = LocalResources.current
    val description = state.months.joinToString("; ") {
        resources.getString(
            R.string.budget_stats_month_description,
            it.month.format(MonthLabel.localized()),
            MoneyFormatter.format(it.incomeMinor, state.currencyCode),
            MoneyFormatter.format(it.expenseMinor, state.currencyCode),
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CartesianChartHost(
            chart = chart,
            model = model,
            modifier = Modifier.fillMaxWidth().height(200.dp).clearAndSetSemantics { contentDescription = description },
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendKey(income, stringResource(R.string.budget_income))
            LegendKey(expense, stringResource(R.string.budget_spent))
        }
    }
}

@Composable
private fun LegendKey(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).background(color, CutCornerShape(50)))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val DayLabel = DateTimeFormatter.ofPattern("d MMM")

@Composable
private fun BalanceChart(state: StatsUiState) {
    val color = MaterialTheme.colorScheme.primary
    val chart = rememberCartesianChart(
        rememberLineCartesianLayer(
            lineProvider = LineCartesianLayer.LineProvider.series(
                LineCartesianLayer.rememberLine(fill = LineCartesianLayer.LineFill.single(Fill(color))),
            ),
        ),
        startAxis = VerticalAxis.rememberStart(valueFormatter = WholeAmountAxis),
    )
    val model = remember(state.balances) {
        CartesianChartModel(LineCartesianLayerModel.build { series(state.balances.map { it.balanceMinor.toMajor(state.currencyCode) }) })
    }
    val first = state.balances.first()
    val last = state.balances.last()
    val description = stringResource(
        R.string.budget_stats_balance_description,
        MoneyFormatter.format(first.balanceMinor, state.currencyCode),
        first.date.format(DayLabel.localized()),
        MoneyFormatter.format(last.balanceMinor, state.currencyCode),
        last.date.format(DayLabel.localized()),
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Fit all days across the viewport so the latest balance is never scrolled past the end label.
        CartesianChartHost(
            chart = chart,
            model = model,
            modifier = Modifier.fillMaxWidth().height(180.dp).clearAndSetSemantics { contentDescription = description },
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
        )
        // Day labels under 31 points would collide, so only the ends are named.
        Row(Modifier.fillMaxWidth()) {
            Text(first.date.format(DayLabel.localized()), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text(last.date.format(DayLabel.localized()), style = MaterialTheme.typography.bodySmall)
        }
    }
}
