package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.PanelCard
import com.example.ui.state.DailyChartPoint
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTendenciaColors
import com.example.util.formatCop
import kotlin.math.roundToInt

private enum class DailySalesWindow(val days: Int, val label: String) {
    DAYS_7(7, "7D"),
    DAYS_14(14, "14D"),
    DAYS_30(30, "30D")
}

@Composable
fun DailySalesBarChartCard(
    dailyPoints: List<DailyChartPoint>,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    var window by remember { mutableStateOf(DailySalesWindow.DAYS_14) }

    val visiblePoints = remember(dailyPoints, window) {
        dailyPoints.takeLast(window.days)
    }

    val defaultFocusIndex = remember(visiblePoints) {
        val lastWithSales = visiblePoints.indexOfLast { it.total > 0L }
        if (lastWithSales >= 0) lastWithSales else (visiblePoints.lastIndex).coerceAtLeast(0)
    }
    var selectedIndex by remember(window, visiblePoints.size) {
        mutableIntStateOf(defaultFocusIndex)
    }
    val safeIndex = selectedIndex.coerceIn(0, (visiblePoints.size - 1).coerceAtLeast(0))
    val activePoint = visiblePoints.getOrNull(safeIndex)

    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(window, visiblePoints) {
        animateTrigger = false
        animateTrigger = true
    }
    val revealProgress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "daily_sales_bar_reveal"
    )

    val periodTotal = remember(visiblePoints) { visiblePoints.sumOf { it.total } }
    val avgPerDay = remember(visiblePoints, periodTotal) {
        if (visiblePoints.isNotEmpty()) periodTotal / visiblePoints.size else 0L
    }
    val peakDay = remember(visiblePoints) { visiblePoints.maxByOrNull { it.total } }
    val totalOrders = remember(visiblePoints) { visiblePoints.sumOf { it.orderCount } }

    val barColor = MaterialTheme.colorScheme.primary
    val barHighlightTop = barColor
    val barHighlightBottom = barColor.copy(alpha = 0.72f)
    val gridColor = ext.cardBorder
    val avgLineColor = ext.success.copy(alpha = 0.75f)
    val cursorBg = barColor.copy(alpha = 0.08f)

    PanelCard(
        title = "Historial de ventas por día",
        modifier = modifier.testTag("daily_sales_bar_chart_card"),
        trailing = {
            Icon(
                imageVector = Icons.Filled.BarChart,
                contentDescription = null,
                tint = barColor,
                modifier = Modifier.size(20.dp)
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Últimos ${window.days} días",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DailySalesWindow.entries.forEach { opt ->
                        FilterChip(
                            selected = window == opt,
                            onClick = { window = opt },
                            label = {
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            shape = RoundedCornerShape(99.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                                selectedLabelColor = MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier.testTag("daily_sales_window_${opt.name}")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DailyChartStatPill(
                    label = "Total (${window.days}d)",
                    value = formatCop(periodTotal),
                    accent = barColor,
                    modifier = Modifier.weight(1f)
                )
                DailyChartStatPill(
                    label = "Prom. diario",
                    value = formatCop(avgPerDay),
                    accent = ext.success,
                    modifier = Modifier.weight(1f)
                )
                DailyChartStatPill(
                    label = "Mejor (${peakDay?.label ?: "--"})",
                    value = formatCop(peakDay?.total ?: 0L),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            if (activePoint != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = activePoint,
                        transitionSpec = { fadeIn(tween(120)).togetherWith(fadeOut(tween(90))) },
                        label = "daily_sales_tooltip"
                    ) { point ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = point.fullLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                val ordersText = if (point.orderCount == 1) "1 pedido" else "${point.orderCount} pedidos"
                                val unitsText = "${point.unitsSold} u."
                                Text(
                                    text = if (point.orderCount > 0) "$ordersText · $unitsText" else "Sin ventas registradas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = formatCop(point.total),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = if (point.total > 0L) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (avgPerDay > 0L && point.total > 0L) {
                                    val deltaPct = (((point.total - avgPerDay).toDouble() / avgPerDay.toDouble()) * 100.0).roundToInt()
                                    val deltaSign = if (deltaPct >= 0) "+" else ""
                                    Text(
                                        text = "$deltaSign$deltaPct% vs prom.",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (deltaPct >= 0) ext.success else ext.warning
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (visiblePoints.isEmpty()) {
                Text(
                    text = "Sin historial diario para mostrar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxVal = remember(visiblePoints) {
                    (visiblePoints.maxOfOrNull { it.total } ?: 0L).coerceAtLeast(1000L)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .width(46.dp)
                            .height(184.dp)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(formatCompactSales(maxVal), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text(formatCompactSales((maxVal * 0.66f).toLong()), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text(formatCompactSales((maxVal * 0.33f).toLong()), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text("$0", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(184.dp)
                                .testTag("daily_sales_bar_canvas")
                                .pointerInput(visiblePoints.size) {
                                    detectTapGestures { offset ->
                                        if (visiblePoints.isNotEmpty()) {
                                            val slotW = size.width / visiblePoints.size.toFloat()
                                            selectedIndex = (offset.x / slotW).toInt().coerceIn(0, visiblePoints.lastIndex)
                                        }
                                    }
                                }
                                .pointerInput(visiblePoints.size) {
                                    detectHorizontalDragGestures { change, _ ->
                                        change.consume()
                                        if (visiblePoints.isNotEmpty()) {
                                            val slotW = size.width / visiblePoints.size.toFloat()
                                            selectedIndex = (change.position.x / slotW).toInt().coerceIn(0, visiblePoints.lastIndex)
                                        }
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val count = visiblePoints.size
                            if (count == 0) return@Canvas

                            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            val gridSteps = 3
                            for (i in 0..gridSteps) {
                                val y = h * (i.toFloat() / gridSteps.toFloat())
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = if (i == gridSteps) null else dash
                                )
                            }

                            val slotW = w / count.toFloat()

                            // Active slot column highlight (Recharts Tooltip cursor fill)
                            drawRoundRect(
                                color = cursorBg,
                                topLeft = Offset(slotW * safeIndex, 0f),
                                size = Size(slotW, h),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )

                            // Bars
                            val barWidth = (slotW * when (window) {
                                DailySalesWindow.DAYS_7 -> 0.56f
                                DailySalesWindow.DAYS_14 -> 0.62f
                                DailySalesWindow.DAYS_30 -> 0.68f
                            }).coerceAtLeast(3.dp.toPx())
                            val cornerPx = if (window == DailySalesWindow.DAYS_30) 3.dp.toPx() else 6.dp.toPx()

                            visiblePoints.forEachIndexed { idx, pt ->
                                val centerX = slotW * idx + slotW / 2f
                                val leftX = centerX - barWidth / 2f
                                val isSelected = idx == safeIndex
                                val ratio = (pt.total.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * revealProgress
                                val barH = if (pt.total > 0L) maxOf(ratio * h, 4.dp.toPx()) else 2.dp.toPx()

                                if (pt.total > 0L) {
                                    val topY = (h - barH).coerceIn(0f, h)
                                    val barBrush = Brush.verticalGradient(
                                        colors = if (isSelected) {
                                            listOf(barHighlightTop, barHighlightBottom)
                                        } else {
                                            listOf(barColor.copy(alpha = 0.58f), barColor.copy(alpha = 0.36f))
                                        },
                                        startY = topY,
                                        endY = h
                                    )
                                    drawRoundRect(
                                        brush = barBrush,
                                        topLeft = Offset(leftX, topY),
                                        size = Size(barWidth, h - topY),
                                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                                    )
                                } else {
                                    drawRoundRect(
                                        color = gridColor.copy(alpha = if (isSelected) 0.9f else 0.45f),
                                        topLeft = Offset(leftX, h - barH),
                                        size = Size(barWidth, barH),
                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                    )
                                }
                            }

                            // Average daily sales dashed reference line
                            if (avgPerDay > 0L) {
                                val avgRatio = (avgPerDay.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                                val avgY = (h - avgRatio * h).coerceIn(2.dp.toPx(), h - 2.dp.toPx())
                                drawLine(
                                    color = avgLineColor,
                                    start = Offset(0f, avgY),
                                    end = Offset(w, avgY),
                                    strokeWidth = 1.5.dp.toPx(),
                                    pathEffect = dash
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val labelStep = when (window) {
                                DailySalesWindow.DAYS_7 -> 1
                                DailySalesWindow.DAYS_14 -> 2
                                DailySalesWindow.DAYS_30 -> 5
                            }
                            visiblePoints.forEachIndexed { idx, pt ->
                                val showLabel = idx == 0 || idx == visiblePoints.lastIndex || idx % labelStep == 0
                                Text(
                                    text = if (showLabel) pt.label else "",
                                    fontSize = 9.sp,
                                    fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Normal,
                                    color = if (idx == safeIndex) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(3.dp)
                                .background(avgLineColor, RoundedCornerShape(99.dp))
                        )
                        Text(
                            text = "Línea punteada: promedio diario",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "$totalOrders pedido${if (totalOrders == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyChartStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ext.subtleSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatCompactSales(amount: Long): String {
    return when {
        amount >= 1_000_000L -> {
            val m = amount / 1_000_000.0
            "$${(m * 10).roundToInt() / 10.0}M"
        }
        amount >= 1_000L -> "$${amount / 1_000}k"
        else -> "$$amount"
    }
}
