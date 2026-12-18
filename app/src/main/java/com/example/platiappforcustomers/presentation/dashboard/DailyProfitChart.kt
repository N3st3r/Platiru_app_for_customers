package com.example.platiappforcustomers.presentation.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.platiappforcustomers.data.local.SaleTransactionEntites
import com.example.platiappforcustomers.domain.model.PeriodFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs


private data class DailyProfitPoint(
    val date: LocalDate,
    val profitRub: Double
)


@Composable
fun DailyProfitChartCard(
    transactions: List<SaleTransactionEntites>,
    period: PeriodFilter,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 140.dp
) {
    val nskZone = remember { ZoneId.of("Asia/Novosibirsk") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd.MM") }

    val points = remember(transactions, period) {
        buildDailyPoints(transactions, period, nskZone)
    }

    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }

    val positiveColor = MaterialTheme.colorScheme.primary
    val negativeColor = MaterialTheme.colorScheme.error
    val neutralColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    val selectedHighlight = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)

    val maxProfit = points.maxOfOrNull { it.profitRub } ?: 0.0
    val minProfit = points.minOfOrNull { it.profitRub } ?: 0.0

    val hasNonZero = points.any { abs(it.profitRub) > 0.001 }

    val selectedPoint = selectedIndex?.let { points.getOrNull(it) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Динамика чистой прибыли",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (selectedPoint != null) {
                            "Нажмите на другой день для сравнения"
                        } else {
                            "За период: ${period.label} (нажмите на столбец)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (selectedPoint != null) {
                    val isNegative = selectedPoint.profitRub < 0
                    val sign = if (selectedPoint.profitRub > 0) "+" else ""
                    Surface(
                        shape = RoundedCornerShape(50), color = if (isNegative) {
                            negativeColor.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = "${selectedPoint.date.format(dateFormatter)}: $sign ${
                                String.format(
                                    Locale.US, "%.2f", selectedPoint.profitRub
                                )
                            } ₽",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isNegative) {
                                negativeColor
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (hasNonZero) {
                    Text(
                        text = "Пик: ${String.format(Locale.US, "%.2f", maxProfit)} ₽",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = positiveColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(chartHeight))

            if (!hasNonZero) {
                Text(
                    text = "Нет данных о прибыли за выбранный период",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.isNotEmpty() && size.width > 0) {
                                    val step = size.width.toFloat() / points.size
                                    val idx =
                                        (offset.x / step).toInt().coerceIn(0, points.lastIndex)
                                    selectedIndex = if (selectedIndex == idx) null else idx
                                }
                            }
                        }
                ) {
                    val topBound = maxOf(maxProfit, 0.0)
                    val bottomBound = minOf(minProfit, 0.0)
                    val totalRange = (topBound - bottomBound).coerceAtLeast(0.01)

                    val topPad = 8.dp.toPx()
                    val bottomPad = 8.dp.toPx()
                    val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    val zeroY = topPad + ((topBound / totalRange) * usableHeight).toFloat()

                    drawLine(
                        color = gridColor,
                        start = Offset(0f, zeroY),
                        end = Offset(size.width, zeroY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )

                    val slotWidth = size.width / points.size
                    val maxBarWidth = 24.dp.toPx()
                    val barWidth = (slotWidth * 0.65f).coerceIn(2.dp.toPx(), maxBarWidth)
                    val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                    points.forEachIndexed { index, point ->
                        val centerX = slotWidth * index + slotWidth / 2f
                        val leftX = centerX - barWidth / 2f
                        val isSelected = selectedIndex == index

                        if (abs(point.profitRub) < 0.001) {
                            val dotHeight = 2.dp.toPx()
                            drawRoundRect(
                                color = if (isSelected) selectedHighlight else neutralColor,
                                topLeft = Offset(leftX, zeroY - dotHeight / 2f),
                                size = Size(barWidth, dotHeight),
                                cornerRadius = cornerRadius
                            )
                        } else {
                            val barHeight =
                                ((abs(point.profitRub) / totalRange) * usableHeight).toFloat()
                                    .coerceAtLeast(4.dp.toPx())

                            val isPositive = point.profitRub > 0
                            val topY = if (isPositive) zeroY - barHeight else zeroY
                            val barColor = when {
                                isSelected -> selectedHighlight
                                isPositive -> positiveColor
                                else -> negativeColor
                            }

                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(leftX, topY),
                                size = Size(barWidth, barHeight),
                                cornerRadius = cornerRadius
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = points.first().date.format(dateFormatter),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (points.size > 2) {
                        Text(
                            text = points[points.size / 2].date.format(dateFormatter),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (points.size > 1) {
                        Text(
                            text = points.last().date.format(dateFormatter),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                }
            }
        }
    }
}


private fun buildDailyPoints(
    transactions: List<SaleTransactionEntites>,
    period: PeriodFilter,
    zoneId: ZoneId
): List<DailyProfitPoint> {
    val today = LocalDate.now(zoneId)
    val daysCount = period.days.toInt().coerceIn(1, 90)
    val startDate = today.minusDays((daysCount - 1).toLong())

    val profitByDate = mutableMapOf<LocalDate, Double>()
    for (tx in transactions) {
        if (tx.isRefunded) continue
        val date = Instant.ofEpochMilli(tx.saleTimestamp).atZone(zoneId).toLocalDate()
        val profit = tx.creditedAmountRub - tx.costPriceSnapshotRub
        profitByDate[date] = (profitByDate[date] ?: 0.0) + profit
    }

    return (0 until daysCount).map { offset ->
        val date = startDate.plusDays(offset.toLong())
        DailyProfitPoint(date = date, profitRub = profitByDate[date] ?: 0.0)
    }

}

