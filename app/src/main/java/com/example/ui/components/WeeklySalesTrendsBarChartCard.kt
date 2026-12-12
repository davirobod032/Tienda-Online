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
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.PanelCard
import com.example.ui.state.WeeklyPerformancePoint
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTendenciaColors
import com.example.util.formatCop
import kotlin.math.roundToInt

private enum class WeeklyTrendWindow(val weeks: Int, val label: String) {
    WEEKS_4(4, "4S"),
    WEEKS_8(8, "8S"),
    WEEKS_12(12, "12S")
}

@Composable
fun WeeklySalesTrendsBarChartCard(
    weeklyPoints: List<WeeklyPerformancePoint>,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    var window by remember { mutableStateOf(WeeklyTrendWindow.WEEKS_8) }
    var showTrendOverlay by remember { mutableStateOf(true) }

    val visibleWeeks = remember(weeklyPoints, window) {
        weeklyPoints.takeLast(window.weeks)
    }

    val defaultFocusIndex = remember(visibleWeeks) {
        val lastWithSales = visibleWeeks.indexOfLast { it.salesTotal > 0L }
        if (lastWithSales >= 0) lastWithSales else (visibleWeeks.lastIndex).coerceAtLeast(0)
    }
    var selectedIndex by remember(window, visibleWeeks.size) {
        mutableIntStateOf(defaultFocusIndex)
    }
    val safeIndex = selectedIndex.coerceIn(0, (visibleWeeks.size - 1).coerceAtLeast(0))
    val activeWeek = visibleWeeks.getOrNull(safeIndex)
    val previousWeek = if (safeIndex > 0) visibleWeeks.getOrNull(safeIndex - 1) else null

    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(window, visibleWeeks) {
        animateTrigger = false
        animateTrigger = true
    }
    val revealProgress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "weekly_trends_bar_reveal"
    )

    val windowTotalSales = remember(visibleWeeks) { visibleWeeks.sumOf { it.salesTotal } }
    val avgWeeklySales = remember(visibleWeeks, windowTotalSales) {
        if (visibleWeeks.isNotEmpty()) windowTotalSales / visibleWeeks.size else 0L
    }
    val peakWeek = remember(visibleWeeks) { visibleWeeks.maxByOrNull { it.salesTotal } }

    // Compare second half of selected window vs first half for macro Shopify trend pill
    val macroTrendPct = remember(visibleWeeks) {
        if (visibleWeeks.size < 2) {
            null
        } else {
            val mid = visibleWeeks.size / 2
            val firstHalf = visibleWeeks.take(mid).sumOf { it.salesTotal }
            val secondHalf = visibleWeeks.drop(mid).sumOf { it.salesTotal }
            if (firstHalf > 0L) {
                (((secondHalf - firstHalf).toDouble() / firstHalf.toDouble()) * 100.0).roundToInt()
            } else if (secondHalf > 0L) {
                100
            } else {
                0
            }
        }
    }

    val shopifyGreen = ext.success
    val primaryBar = MaterialTheme.colorScheme.primary
    val trendLineColor = MaterialTheme.colorScheme.tertiary
    val gridColor = ext.cardBorder
    val avgLineColor = shopifyGreen.copy(alpha = 0.78f)
    val cursorBg = shopifyGreen.copy(alpha = 0.08f)

    PanelCard(
        title = "Tendencias de ventas semanales",
        modifier = modifier.testTag("weekly_sales_trends_bar_chart_card"),
        trailing = {
            val pct = macroTrendPct
            if (pct != null) {
                val isPositive = pct >= 0
                val pillBg = if (isPositive) ext.successContainer else MaterialTheme.colorScheme.errorContainer
                val pillFg = if (isPositive) ext.success else MaterialTheme.colorScheme.error
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = pillBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isPositive) {
                                Icons.AutoMirrored.Filled.TrendingUp
                            } else {
                                Icons.AutoMirrored.Filled.TrendingDown
                            },
                            contentDescription = null,
                            tint = pillFg,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${if (isPositive) "+" else ""}$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = pillFg
                        )
                    }
                }
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeeklyTrendWindow.entries.forEach { opt ->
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
                            modifier = Modifier.testTag("weekly_trends_window_${opt.name}")
                        )
                    }
                }

                FilterChip(
                    selected = showTrendOverlay,
                    onClick = { showTrendOverlay = !showTrendOverlay },
                    label = {
                        Text(
                            text = "Tendencia",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    shape = RoundedCornerShape(99.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = trendLineColor.copy(alpha = 0.16f),
                        selectedLabelColor = trendLineColor
                    ),
                    modifier = Modifier.testTag("weekly_trends_overlay_chip")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeeklyTrendStatPill(
                    label = "Total (${window.weeks} sem)",
                    value = formatCop(windowTotalSales),
                    accent = shopifyGreen,
                    modifier = Modifier.weight(1f)
                )
                WeeklyTrendStatPill(
                    label = "Prom. semanal",
                    value = formatCop(avgWeeklySales),
                    accent = primaryBar,
                    modifier = Modifier.weight(1f)
                )
                WeeklyTrendStatPill(
                    label = "Pico (${peakWeek?.label ?: "--"})",
                    value = formatCop(peakWeek?.salesTotal ?: 0L),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            if (activeWeek != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = activeWeek,
                        transitionSpec = { fadeIn(tween(120)).togetherWith(fadeOut(tween(90))) },
                        label = "weekly_trend_tooltip"
                    ) { week ->
                        val weekTitle = if (week.label == "Actual") {
                            "Semana actual · ${week.rangeLabel}"
                        } else {
                            "Semana ${week.rangeLabel}"
                        }
                        val avgTicket = if (week.orderCount > 0) week.salesTotal / week.orderCount else 0L
                        val wowDeltaPct = if (previousWeek != null && previousWeek.salesTotal > 0L) {
                            (((week.salesTotal - previousWeek.salesTotal).toDouble() / previousWeek.salesTotal.toDouble()) * 100.0).roundToInt()
                        } else {
                            null
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = weekTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (week.orderCount > 0) {
                                        val ordWord = if (week.orderCount == 1) "pedido" else "pedidos"
                                        "${week.orderCount} $ordWord · Ticket ${formatCop(avgTicket)}"
                                    } else {
                                        "Sin ventas registradas en esta semana"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = formatCop(week.salesTotal),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = if (week.salesTotal > 0L) shopifyGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (wowDeltaPct != null) {
                                    val sign = if (wowDeltaPct >= 0) "+" else ""
                                    Text(
                                        text = "$sign$wowDeltaPct% vs sem. ant.",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (wowDeltaPct >= 0) ext.success else ext.warning
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (visibleWeeks.isEmpty()) {
                Text(
                    text = "Sin datos semanales para mostrar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxVal = remember(visibleWeeks) {
                    (visibleWeeks.maxOfOrNull { it.salesTotal } ?: 0L).coerceAtLeast(1000L)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .width(46.dp)
                            .height(186.dp)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(formatCompactWeeklySales(maxVal), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text(formatCompactWeeklySales((maxVal * 0.66f).toLong()), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text(formatCompactWeeklySales((maxVal * 0.33f).toLong()), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text("$0", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(186.dp)
                                .testTag("weekly_sales_trends_canvas")
                                .pointerInput(visibleWeeks.size) {
                                    detectTapGestures { offset ->
                                        if (visibleWeeks.isNotEmpty()) {
                                            val slotW = size.width / visibleWeeks.size.toFloat()
                                            selectedIndex = (offset.x / slotW).toInt().coerceIn(0, visibleWeeks.lastIndex)
                                        }
                                    }
                                }
                                .pointerInput(visibleWeeks.size) {
                                    detectHorizontalDragGestures { change, _ ->
                                        change.consume()
                                        if (visibleWeeks.isNotEmpty()) {
                                            val slotW = size.width / visibleWeeks.size.toFloat()
                                            selectedIndex = (change.position.x / slotW).toInt().coerceIn(0, visibleWeeks.lastIndex)
                                        }
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val count = visibleWeeks.size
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

                            // Selected week slot cursor
                            drawRoundRect(
                                color = cursorBg,
                                topLeft = Offset(slotW * safeIndex, 0f),
                                size = Size(slotW, h),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )

                            val barWidth = (slotW * when (window) {
                                WeeklyTrendWindow.WEEKS_4 -> 0.48f
                                WeeklyTrendWindow.WEEKS_8 -> 0.56f
                                WeeklyTrendWindow.WEEKS_12 -> 0.62f
                            }).coerceAtLeast(5.dp.toPx())
                            val cornerPx = 6.dp.toPx()

                            val barTopCenters = ArrayList<Offset>(count)

                            visibleWeeks.forEachIndexed { idx, week ->
                                val centerX = slotW * idx + slotW / 2f
                                val leftX = centerX - barWidth / 2f
                                val isSelected = idx == safeIndex
                                val isPeak = peakWeek != null && week.weekKey == peakWeek.weekKey && week.salesTotal > 0L
                                val ratio = (week.salesTotal.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * revealProgress
                                val barH = if (week.salesTotal > 0L) maxOf(ratio * (h - 6.dp.toPx()), 4.dp.toPx()) else 2.dp.toPx()
                                val topY = (h - barH).coerceIn(0f, h)
                                barTopCenters.add(Offset(centerX, topY))

                                if (week.salesTotal > 0L) {
                                    val barTopColor = when {
                                        isSelected -> shopifyGreen
                                        isPeak -> primaryBar
                                        else -> shopifyGreen.copy(alpha = 0.62f)
                                    }
                                    val barBottomColor = when {
                                        isSelected -> shopifyGreen.copy(alpha = 0.72f)
                                        isPeak -> primaryBar.copy(alpha = 0.50f)
                                        else -> shopifyGreen.copy(alpha = 0.30f)
                                    }
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(barTopColor, barBottomColor),
                                            startY = topY,
                                            endY = h
                                        ),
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

                            // Weekly average dashed reference line
                            if (avgWeeklySales > 0L) {
                                val avgRatio = (avgWeeklySales.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                                val avgY = (h - avgRatio * (h - 6.dp.toPx())).coerceIn(3.dp.toPx(), h - 2.dp.toPx())
                                drawLine(
                                    color = avgLineColor,
                                    start = Offset(0f, avgY),
                                    end = Offset(w, avgY),
                                    strokeWidth = 1.5.dp.toPx(),
                                    pathEffect = dash
                                )
                            }

                            // Smooth weekly trend curve overlay
                            if (showTrendOverlay && barTopCenters.size >= 2) {
                                val path = Path().apply {
                                    moveTo(barTopCenters.first().x, barTopCenters.first().y)
                                    for (i in 0 until barTopCenters.lastIndex) {
                                        val p0 = barTopCenters[i]
                                        val p1 = barTopCenters[i + 1]
                                        val ctrlX = (p0.x + p1.x) / 2f
                                        cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = trendLineColor,
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                                barTopCenters.forEachIndexed { idx, pt ->
                                    val isSel = idx == safeIndex
                                    if (isSel) {
                                        drawCircle(
                                            color = trendLineColor.copy(alpha = 0.22f),
                                            radius = 7.dp.toPx(),
                                            center = pt
                                        )
                                    }
                                    drawCircle(
                                        color = trendLineColor,
                                        radius = if (isSel) 4.dp.toPx() else 2.5.dp.toPx(),
                                        center = pt
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val labelStep = if (visibleWeeks.size > 9) 2 else 1
                            visibleWeeks.forEachIndexed { idx, week ->
                                val showLabel = idx == 0 || idx == visibleWeeks.lastIndex || idx % labelStep == 0
                                Text(
                                    text = if (showLabel) week.label else "",
                                    fontSize = 9.sp,
                                    fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Normal,
                                    color = if (idx == safeIndex) shopifyGreen else MaterialTheme.colorScheme.onSurfaceVariant,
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(3.dp)
                                    .background(avgLineColor, RoundedCornerShape(99.dp))
                            )
                            Text(
                                text = "Prom. semanal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (showTrendOverlay) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(12.dp)
                                        .height(3.dp)
                                        .background(trendLineColor, RoundedCornerShape(99.dp))
                                )
                                Text(
                                    text = "Curva de tendencia",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text(
                        text = "${visibleWeeks.sumOf { it.orderCount }} ped.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyTrendStatPill(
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

private fun formatCompactWeeklySales(amount: Long): String {
    return when {
        amount >= 1_000_000L -> {
            val m = amount / 1_000_000.0
            "$${(m * 10).roundToInt() / 10.0}M"
        }
        amount >= 1_000L -> "$${amount / 1_000}k"
        else -> "$$amount"
    }
}
