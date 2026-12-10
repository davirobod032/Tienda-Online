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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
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
import com.example.ui.state.DailyChartPoint
import com.example.ui.state.WeeklyPerformancePoint
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTendenciaColors
import com.example.util.formatCop
import kotlin.math.roundToInt

private enum class ChartGranularity(val label: String) {
    WEEKLY("Semanal"),
    DAILY("14 días")
}

private enum class ChartVisualMode {
    BARS,
    AREA_LINE
}

private data class ChartBucket(
    val shortLabel: String,
    val detailLabel: String,
    val sales: Long,
    val expenses: Long,
    val orders: Int?
) {
    val balance: Long get() = sales - expenses
}

@Composable
fun PerformanceChartsSection(
    weeklyPoints: List<WeeklyPerformancePoint>,
    dailyPoints: List<DailyChartPoint>,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    var granularity by remember { mutableStateOf(ChartGranularity.WEEKLY) }
    var visualMode by remember { mutableStateOf(ChartVisualMode.BARS) }
    var showSales by remember { mutableStateOf(true) }
    var showExpenses by remember { mutableStateOf(true) }

    val buckets = remember(granularity, weeklyPoints, dailyPoints) {
        when (granularity) {
            ChartGranularity.WEEKLY -> weeklyPoints.map {
                ChartBucket(
                    shortLabel = it.label,
                    detailLabel = "Semana ${it.rangeLabel}",
                    sales = it.salesTotal,
                    expenses = it.expensesTotal,
                    orders = it.orderCount
                )
            }
            ChartGranularity.DAILY -> dailyPoints.map {
                ChartBucket(
                    shortLabel = it.label,
                    detailLabel = "Día ${it.label}",
                    sales = it.total,
                    expensesTotalOrZero(it.expensesTotal),
                    orders = null
                )
            }
        }
    }

    var selectedIndex by remember(granularity, buckets.size) {
        mutableIntStateOf((buckets.size - 1).coerceAtLeast(0))
    }
    val safeIndex = selectedIndex.coerceIn(0, (buckets.size - 1).coerceAtLeast(0))
    val activeBucket = buckets.getOrNull(safeIndex)

    var animateTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(granularity, visualMode, buckets) {
        animateTrigger = false
        animateTrigger = true
    }
    val revealProgress by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "chart_reveal"
    )

    val salesColor = MaterialTheme.colorScheme.primary
    val expensesColor = ext.warning
    val gridColor = ext.cardBorder
    val cursorColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)

    PanelCard(
        title = "Rendimiento ventas vs gastos",
        modifier = modifier,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { visualMode = ChartVisualMode.BARS },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("chart_mode_bars")
                ) {
                    Icon(
                        imageVector = Icons.Filled.BarChart,
                        contentDescription = "Gráfico de barras",
                        tint = if (visualMode == ChartVisualMode.BARS) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(
                    onClick = { visualMode = ChartVisualMode.AREA_LINE },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("chart_mode_line")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ShowChart,
                        contentDescription = "Gráfico de líneas",
                        tint = if (visualMode == ChartVisualMode.AREA_LINE) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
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
                    ChartGranularity.entries.forEach { option ->
                        FilterChip(
                            selected = granularity == option,
                            onClick = { granularity = option },
                            label = { Text(option.label, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(99.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                                selectedLabelColor = MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier.testTag("chart_granularity_${option.name}")
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeriesLegendPill(
                        label = "Ventas",
                        color = salesColor,
                        active = showSales,
                        onClick = {
                            if (showSales && !showExpenses) return@SeriesLegendPill
                            showSales = !showSales
                        }
                    )
                    SeriesLegendPill(
                        label = "Gastos",
                        color = expensesColor,
                        active = showExpenses,
                        onClick = {
                            if (showExpenses && !showSales) return@SeriesLegendPill
                            showExpenses = !showExpenses
                        }
                    )
                }
            }

            if (activeBucket != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = activeBucket,
                        transitionSpec = { fadeIn(tween(130)).togetherWith(fadeOut(tween(90))) },
                        label = "chart_tooltip_anim"
                    ) { bucket ->
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bucket.detailLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (bucket.orders != null) {
                                    Text(
                                        text = "${bucket.orders} pedido${if (bucket.orders == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TooltipMetric(
                                    label = "Ventas",
                                    amount = formatCop(bucket.sales),
                                    color = salesColor
                                )
                                TooltipMetric(
                                    label = "Gastos",
                                    amount = formatCop(bucket.expenses),
                                    color = expensesColor
                                )
                                TooltipMetric(
                                    label = "Balance",
                                    amount = formatCop(bucket.balance),
                                    color = if (bucket.balance >= 0L) ext.success else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            if (buckets.isEmpty()) {
                Text(
                    text = "Sin datos suficientes para graficar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxVal = remember(buckets, showSales, showExpenses) {
                    buckets.maxOf { b ->
                        maxOf(
                            if (showSales) b.sales else 0L,
                            if (showExpenses) b.expenses else 0L
                        )
                    }.coerceAtLeast(1000L)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .width(46.dp)
                            .height(176.dp)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(formatCompactCop(maxVal), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text(formatCompactCop((maxVal * 0.66f).toLong()), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text(formatCompactCop((maxVal * 0.33f).toLong()), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text("$0", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(176.dp)
                                .pointerInput(buckets.size) {
                                    detectTapGestures { offset ->
                                        if (buckets.isNotEmpty()) {
                                            val slotW = size.width / buckets.size.toFloat()
                                            val idx = (offset.x / slotW).toInt().coerceIn(0, buckets.lastIndex)
                                            selectedIndex = idx
                                        }
                                    }
                                }
                                .pointerInput(buckets.size) {
                                    detectHorizontalDragGestures { change, _ ->
                                        change.consume()
                                        if (buckets.isNotEmpty()) {
                                            val slotW = size.width / buckets.size.toFloat()
                                            val idx = (change.position.x / slotW).toInt().coerceIn(0, buckets.lastIndex)
                                            selectedIndex = idx
                                        }
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val count = buckets.size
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
                            val activeCenterX = slotW * safeIndex + slotW / 2f

                            drawLine(
                                color = cursorColor,
                                start = Offset(activeCenterX, 0f),
                                end = Offset(activeCenterX, h),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = dash
                            )

                            if (visualMode == ChartVisualMode.BARS) {
                                buckets.forEachIndexed { idx, bucket ->
                                    val centerX = slotW * idx + slotW / 2f
                                    val barGroupW = slotW * 0.64f
                                    val seriesCount = (if (showSales) 1 else 0) + (if (showExpenses) 1 else 0)
                                    val singleBarW = if (seriesCount == 2) (barGroupW - 3.dp.toPx()) / 2f else barGroupW * 0.72f
                                    val isSelected = idx == safeIndex
                                    val alphaBoost = if (isSelected) 1f else 0.72f

                                    var cursorX = centerX - (if (seriesCount == 2) barGroupW / 2f else singleBarW / 2f)

                                    if (showSales) {
                                        val ratio = (bucket.sales.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * revealProgress
                                        val barH = maxOf(ratio * h, if (bucket.sales > 0L) 3.dp.toPx() else 0f)
                                        if (barH > 0f) {
                                            drawRoundRect(
                                                color = salesColor.copy(alpha = alphaBoost),
                                                topLeft = Offset(cursorX, h - barH),
                                                size = Size(singleBarW, barH),
                                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                            )
                                        }
                                        cursorX += singleBarW + 3.dp.toPx()
                                    }

                                    if (showExpenses) {
                                        val ratio = (bucket.expenses.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * revealProgress
                                        val barH = maxOf(ratio * h, if (bucket.expenses > 0L) 3.dp.toPx() else 0f)
                                        if (barH > 0f) {
                                            drawRoundRect(
                                                color = expensesColor.copy(alpha = alphaBoost),
                                                topLeft = Offset(cursorX, h - barH),
                                                size = Size(singleBarW, barH),
                                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            } else {
                                if (showExpenses) {
                                    drawSmoothAreaSeries(
                                        values = buckets.map { it.expenses },
                                        maxVal = maxVal,
                                        revealProgress = revealProgress,
                                        slotW = slotW,
                                        height = h,
                                        lineColor = expensesColor,
                                        selectedIndex = safeIndex
                                    )
                                }
                                if (showSales) {
                                    drawSmoothAreaSeries(
                                        values = buckets.map { it.sales },
                                        maxVal = maxVal,
                                        revealProgress = revealProgress,
                                        slotW = slotW,
                                        height = h,
                                        lineColor = salesColor,
                                        selectedIndex = safeIndex
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val showEvery = if (buckets.size > 10) 2 else 1
                            buckets.forEachIndexed { idx, bucket ->
                                val showLabel = idx % showEvery == 0 || idx == buckets.lastIndex
                                Text(
                                    text = if (showLabel) bucket.shortLabel else "",
                                    fontSize = 9.sp,
                                    fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Normal,
                                    color = if (idx == safeIndex) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Toca o desliza sobre el gráfico para inspeccionar cada periodo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun expensesTotalOrZero(value: Long): Long = value.coerceAtLeast(0L)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSmoothAreaSeries(
    values: List<Long>,
    maxVal: Long,
    revealProgress: Float,
    slotW: Float,
    height: Float,
    lineColor: Color,
    selectedIndex: Int
) {
    if (values.isEmpty()) return
    val points = values.mapIndexed { idx, v ->
        val x = slotW * idx + slotW / 2f
        val ratio = (v.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * revealProgress
        val y = (height - ratio * (height - 8.dp.toPx())).coerceIn(4.dp.toPx(), height)
        Offset(x, y)
    }

    val linePath = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 0 until points.lastIndex) {
            val p0 = points[i]
            val p1 = points[i + 1]
            val ctrlX = (p0.x + p1.x) / 2f
            cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
        }
    }

    val fillPath = Path().apply {
        addPath(linePath)
        lineTo(points.last().x, height)
        lineTo(points.first().x, height)
        close()
    }

    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
            startY = 0f,
            endY = height
        )
    )

    drawPath(
        path = linePath,
        color = lineColor,
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    points.forEachIndexed { idx, pt ->
        val radius = if (idx == selectedIndex) 5.dp.toPx() else 2.5.dp.toPx()
        if (idx == selectedIndex) {
            drawCircle(color = lineColor.copy(alpha = 0.22f), radius = 9.dp.toPx(), center = pt)
        }
        drawCircle(color = lineColor, radius = radius, center = pt)
    }
}

@Composable
private fun SeriesLegendPill(
    label: String,
    color: Color,
    active: Boolean,
    onClick: () -> Unit
) {
    val ext = LocalTendenciaColors.current
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = if (active) color.copy(alpha = 0.14f) else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, if (active) color.copy(alpha = 0.45f) else ext.cardBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (active) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TooltipMetric(
    label: String,
    amount: String,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = amount,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatCompactCop(amount: Long): String {
    return when {
        amount >= 1_000_000L -> {
            val m = amount / 1_000_000.0
            "$${(m * 10).roundToInt() / 10.0}M"
        }
        amount >= 1_000L -> "$${amount / 1_000}k"
        else -> "$$amount"
    }
}
