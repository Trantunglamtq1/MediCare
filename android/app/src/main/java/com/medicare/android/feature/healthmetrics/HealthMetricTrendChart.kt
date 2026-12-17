package com.medicare.android.feature.healthmetrics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medicare.android.core.designsystem.MedicareColors
import com.medicare.android.core.ui.MedicareCard
import com.medicare.android.core.ui.MedicareFormatters
import java.util.Locale

data class ChartPoint(
    val measuredAt: Long,
    val primary: Double,
    val secondary: Double?,
)

data class ChartSeries(
    val type: MetricType,
    val points: List<ChartPoint>,
    val minValue: Double,
    val maxValue: Double,
) {
    val latest: ChartPoint? get() = points.lastOrNull()
}

object HealthMetricChartBuilder {
    fun build(rows: List<HealthMetricItem>, type: MetricType, maxPoints: Int = 12): ChartSeries {
        val points = rows
            .filter { it.type == type }
            .sortedBy { it.measuredAt }
            .mapNotNull { row ->
                val p = row.primary.replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
                val s = if (type == MetricType.BLOOD_PRESSURE) row.secondary?.replace(',', '.')?.toDoubleOrNull() else null
                ChartPoint(measuredAt = row.measuredAt, primary = p, secondary = s)
            }
            .takeLast(maxPoints)

        if (points.isEmpty()) {
            return ChartSeries(type = type, points = emptyList(), minValue = 0.0, maxValue = 0.0)
        }
        val allValues = points.flatMap { pt -> listOfNotNull(pt.primary, pt.secondary) }
        val rawMin = allValues.min()
        val rawMax = allValues.max()
        val padding = if (rawMax == rawMin) (rawMax * 0.1).coerceAtLeast(1.0) else (rawMax - rawMin) * 0.15
        return ChartSeries(
            type = type,
            points = points,
            minValue = (rawMin - padding).coerceAtLeast(0.0),
            maxValue = rawMax + padding,
        )
    }
}

@Composable
fun HealthMetricTrendChartCard(
    rows: List<HealthMetricItem>,
    type: MetricType,
    modifier: Modifier = Modifier,
) {
    val series = remember(rows, type) { HealthMetricChartBuilder.build(rows, type) }
    val primaryColor = MedicareColors.Primary
    val secondaryColor = MedicareColors.Warn
    val gridColor = MedicareColors.Line

    MedicareCard(modifier = modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("BIỂU ĐỒ XU HƯỚNG", style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted, fontWeight = FontWeight.SemiBold)
                Text("${type.label} theo thời gian", style = MaterialTheme.typography.titleMedium, color = MedicareColors.DeepInk, fontWeight = FontWeight.Bold)
            }
            series.latest?.let { last ->
                val formatted = if (last.secondary != null) {
                    "${formatCompact(last.primary)}/${formatCompact(last.secondary)}"
                } else {
                    formatCompact(last.primary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatted, style = MaterialTheme.typography.titleLarge, color = MedicareColors.PrimaryDark, fontWeight = FontWeight.Bold)
                    Text(type.unit, style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                }
            }
        }

        if (series.points.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Chưa có dữ liệu ${type.label.lowercase()} để vẽ biểu đồ xu hướng.",
                style = MaterialTheme.typography.bodySmall,
                color = MedicareColors.Muted,
            )
            return@MedicareCard
        }

        if (type == MetricType.BLOOD_PRESSURE) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(primaryColor, "Tâm thu")
                LegendDot(secondaryColor, "Tâm trương")
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.height(140.dp).width(42.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatCompact(series.maxValue), style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                Text(formatCompact((series.maxValue + series.minValue) / 2.0), style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
                Text(formatCompact(series.minValue), style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(140.dp),
            ) {
                val range = (series.maxValue - series.minValue).coerceAtLeast(0.01)
                val padX = 12f
                val padY = 12f
                val plotW = (size.width - padX * 2).coerceAtLeast(1f)
                val plotH = (size.height - padY * 2).coerceAtLeast(1f)

                // Horizontal grid lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = padY + plotH * frac
                    drawLine(gridColor, Offset(padX, y), Offset(size.width - padX, y), strokeWidth = 1.5f)
                }

                fun xFor(index: Int): Float =
                    if (series.points.size == 1) padX + plotW / 2f
                    else padX + (index.toFloat() / (series.points.size - 1).toFloat()) * plotW

                fun yFor(value: Double): Float {
                    val norm = ((value - series.minValue) / range).toFloat().coerceIn(0f, 1f)
                    return padY + plotH * (1f - norm)
                }

                val primaryOffsets = series.points.mapIndexed { idx, pt -> Offset(xFor(idx), yFor(pt.primary)) }
                if (primaryOffsets.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(primaryOffsets.first().x, primaryOffsets.first().y)
                        primaryOffsets.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(primaryOffsets.last().x, padY + plotH)
                        lineTo(primaryOffsets.first().x, padY + plotH)
                        close()
                    }
                    drawPath(fillPath, color = primaryColor.copy(alpha = 0.12f))
                    drawPath(
                        linePath,
                        color = primaryColor,
                        style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
                primaryOffsets.forEach { offset ->
                    drawCircle(Color.White, radius = 8f, center = offset)
                    drawCircle(primaryColor, radius = 5.5f, center = offset)
                }

                if (type == MetricType.BLOOD_PRESSURE) {
                    val secOffsets = series.points.mapIndexedNotNull { idx, pt ->
                        pt.secondary?.let { Offset(xFor(idx), yFor(it)) }
                    }
                    if (secOffsets.size >= 2) {
                        val secPath = Path().apply {
                            moveTo(secOffsets.first().x, secOffsets.first().y)
                            secOffsets.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            secPath,
                            color = secondaryColor,
                            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                    secOffsets.forEach { offset ->
                        drawCircle(Color.White, radius = 7.5f, center = offset)
                        drawCircle(secondaryColor, radius = 5f, center = offset)
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                MedicareFormatters.formatDate(series.points.first().measuredAt),
                style = MaterialTheme.typography.labelSmall,
                color = MedicareColors.Muted,
            )
            Text(
                "${series.points.size} lần đo gần nhất",
                style = MaterialTheme.typography.labelSmall,
                color = MedicareColors.Muted,
            )
            Text(
                MedicareFormatters.formatDate(series.points.last().measuredAt),
                style = MaterialTheme.typography.labelSmall,
                color = MedicareColors.Muted,
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MedicareColors.Muted)
    }
}

private fun formatCompact(value: Double): String =
    if (value % 1.0 == 0.0) String.format(Locale.US, "%.0f", value)
    else String.format(Locale.US, "%.1f", value)
