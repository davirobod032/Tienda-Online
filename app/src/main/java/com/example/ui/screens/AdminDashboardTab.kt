package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.scale
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.ui.components.AdminReviewsModerationCard
import com.example.ui.components.DailySalesBarChartCard
import com.example.ui.components.PerformanceChartsSection
import com.example.ui.components.ShopifyAppearanceCard
import com.example.ui.components.ShopifyInteractiveCard
import com.example.ui.components.ShopifyStaggeredEntrance
import com.example.ui.components.WeeklySalesTrendsBarChartCard
import com.example.ui.state.AdminDashboardMetrics
import com.example.ui.state.AdminPeriod
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTendenciaColors
import com.example.ui.theme.ThemePreference
import com.example.util.formatCop

@Composable
fun AdminDashboardTab(
    metrics: AdminDashboardMetrics,
    products: List<Product>,
    reviews: List<ProductReview>,
    selectedPeriod: AdminPeriod,
    lowStockThreshold: Long,
    lowStockAlertsEnabled: Boolean,
    hasNotificationPermission: Boolean,
    themePreference: ThemePreference,
    isDarkActive: Boolean,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectPeriod: (AdminPeriod) -> Unit,
    onToggleLowStockAlerts: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onTriggerLowStockCheck: () -> Unit,
    onRestockProduct: (String, Long) -> Unit,
    onDeleteReview: (String) -> Unit,
    onGoToSales: () -> Unit,
    onGoToExpenses: () -> Unit = {},
    onGoToProducts: () -> Unit,
    onGoToDiscounts: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ShopifyStaggeredEntrance(index = 0) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Métricas de ventas",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Resumen financiero, pedidos e inventario en vivo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = ext.successContainer
                            ) {
                                Text(
                                    text = selectedPeriod.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.success,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onGoToSales,
                                shape = RoundedCornerShape(99.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Ventas (${metrics.orderCount})", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onGoToExpenses,
                                shape = RoundedCornerShape(99.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Gastos", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onGoToProducts,
                                shape = RoundedCornerShape(99.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Inventario (${products.size})", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onGoToDiscounts,
                                shape = RoundedCornerShape(99.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Cupones", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        if (metrics.pendingCount > 0) {
            item {
                AlertBannerCard(
                    icon = Icons.Filled.NotificationsActive,
                    title = "${metrics.pendingCount} pedido${if (metrics.pendingCount > 1) "s" else ""} pendiente${if (metrics.pendingCount > 1) "s" else ""}",
                    subtitle = "Revísalos en la pestaña Ventas para actualizar envíos.",
                    actionLabel = "Ver",
                    containerColor = ext.warningContainer,
                    accentColor = ext.warning,
                    onClick = onGoToSales
                )
            }
        }

        item {
            ShopifyStaggeredEntrance(index = 0) {
                RealTimeInventoryAlertPanel(
                    lowStockProducts = metrics.lowStockProducts,
                    lowStockThreshold = lowStockThreshold,
                    alertsEnabled = lowStockAlertsEnabled,
                    hasPermission = hasNotificationPermission,
                    onToggleAlerts = onToggleLowStockAlerts,
                    onRequestPermission = onRequestNotificationPermission,
                    onTriggerCheck = onTriggerLowStockCheck,
                    onRestockProduct = onRestockProduct,
                    onGoToProducts = onGoToProducts
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminPeriod.entries.forEach { period ->
                    val isSelected = period == selectedPeriod
                    val chipScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.04f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "period_chip_scale_${period.name}"
                    )
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPeriod(period) },
                        label = { Text(period.label) },
                        shape = RoundedCornerShape(99.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                            selectedLabelColor = MaterialTheme.colorScheme.background
                        ),
                        modifier = Modifier
                            .scale(chipScale)
                            .testTag("period_chip_${period.name}")
                    )
                }
            }
        }

        item {
            ShopifyStaggeredEntrance(index = 1) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Ingresos · ${selectedPeriod.subtitle}",
                        value = formatCop(metrics.revenue),
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Utilidad neta",
                        value = formatCop(metrics.netProfit),
                        valueColor = if (metrics.netProfit >= 0L) ext.success else MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Costo productos",
                        value = formatCop(metrics.productCost),
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Gastos",
                        value = formatCop(metrics.expensesTotal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Pedidos válidos",
                        value = metrics.orderCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Ticket promedio",
                        value = formatCop(metrics.averageTicket),
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Margen",
                        value = "${metrics.marginPercent}%",
                        valueColor = if (metrics.marginPercent >= 0) ext.success else MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(0.8f)
                    )
                }
            }
            }
        }

        item {
            ShopifyStaggeredEntrance(index = 2) {
                DailySalesBarChartCard(
                    dailyPoints = metrics.dailySalesHistory
                )
            }
        }

        item {
            ShopifyStaggeredEntrance(index = 3) {
                WeeklySalesTrendsBarChartCard(
                    weeklyPoints = metrics.weeklySalesTrends
                )
            }
        }

        item {
            ShopifyStaggeredEntrance(index = 4) {
                PerformanceChartsSection(
                    weeklyPoints = metrics.weeklyChart,
                    dailyPoints = metrics.dailyChart
                )
            }
        }

        item {
            PanelCard(title = "Gastos por categoría") {
                if (metrics.expensesByCategory.isEmpty()) {
                    Text(
                        text = "Aún no hay gastos en este periodo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        metrics.expensesByCategory.forEach { cat ->
                            val animRatio by animateFloatAsState(
                                targetValue = cat.ratio,
                                animationSpec = spring(stiffness = Spring.StiffnessLow),
                                label = "exp_bar_${cat.category}"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cat.category, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        formatCop(cat.total),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { animRatio },
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = ext.subtleSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            PanelCard(title = "Top productos") {
                if (metrics.topProducts.isEmpty()) {
                    Text(
                        text = "Aún no hay ventas en este periodo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        metrics.topProducts.forEachIndexed { idx, prod ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. ${prod.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatCop(prod.revenue),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (idx < metrics.topProducts.lastIndex) {
                                HorizontalDivider(color = ext.cardBorder)
                            }
                        }
                    }
                }
            }
        }

        item {
            PanelCard(title = "Últimas ventas") {
                if (metrics.recentSales.isEmpty()) {
                    Text(
                        text = "Aún no hay ventas registradas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        metrics.recentSales.forEachIndexed { idx, sale ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sale.productName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${sale.date} · ${sale.customer.ifBlank { "Cliente" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatCop(sale.total),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = sale.statusEnum.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (idx < metrics.recentSales.lastIndex) {
                                HorizontalDivider(color = ext.cardBorder)
                            }
                        }
                    }
                }
            }
        }

        item {
            AdminReviewsModerationCard(
                reviews = reviews,
                products = products,
                onDeleteReview = onDeleteReview
            )
        }

        item {
            ShopifyAppearanceCard(
                themePreference = themePreference,
                isDarkActive = isDarkActive,
                onSelectTheme = onSelectTheme
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AlertBannerCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    containerColor: Color,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accentColor)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = accentColor)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onClick) {
                Text(actionLabel, color = accentColor, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    ShopifyInteractiveCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        defaultElevation = 1.dp,
        hoverElevation = 5.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    (slideInVertically(tween(180)) { it / 3 } + fadeIn(tween(180)))
                        .togetherWith(slideOutVertically(tween(130)) { -it / 3 } + fadeOut(tween(130)))
                },
                label = "kpi_value_anim"
            ) { animatedValue ->
                Text(
                    text = animatedValue,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PanelCard(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    ShopifyInteractiveCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(18.dp),
        defaultElevation = 1.dp,
        hoverElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                trailing?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun RealTimeInventoryAlertPanel(
    lowStockProducts: List<com.example.data.model.Product>,
    lowStockThreshold: Long,
    alertsEnabled: Boolean,
    hasPermission: Boolean,
    onToggleAlerts: (Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onTriggerCheck: () -> Unit,
    onRestockProduct: (String, Long) -> Unit,
    onGoToProducts: () -> Unit
) {
    val ext = LocalTendenciaColors.current
    val hasLowStock = lowStockProducts.isNotEmpty()
    val borderColor = if (hasLowStock) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else ext.cardBorder

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("realtime_inventory_alert_panel")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        hasLowStock -> MaterialTheme.colorScheme.errorContainer
                        alertsEnabled && hasPermission -> ext.successContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Icon(
                        imageVector = when {
                            hasLowStock -> Icons.Filled.WarningAmber
                            alertsEnabled -> Icons.Filled.NotificationsActive
                            else -> Icons.Filled.NotificationsOff
                        },
                        contentDescription = null,
                        tint = when {
                            hasLowStock -> MaterialTheme.colorScheme.error
                            alertsEnabled && hasPermission -> ext.success
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (hasLowStock) {
                            "${lowStockProducts.size} producto${if (lowStockProducts.size > 1) "s" else ""} con stock bajo"
                        } else {
                            "Monitoreo de inventario Firebase"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (hasLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Alertas en tiempo real · umbral ≤ $lowStockThreshold u.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = alertsEnabled,
                    onCheckedChange = onToggleAlerts,
                    modifier = Modifier.testTag("low_stock_alerts_switch")
                )
            }

            if (alertsEnabled && !hasPermission) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Permiso de notificaciones requerido",
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.warning,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Actívalo para recibir alertas locales aunque salgas del panel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(
                            onClick = onRequestPermission,
                            modifier = Modifier.testTag("request_notification_permission_button")
                        ) {
                            Text("Permitir", color = ext.warning, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (hasLowStock) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    lowStockProducts.take(4).forEach { prod ->
                        val qty = prod.stock ?: 0L
                        val isOut = qty <= 0L
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(prod.emoji, fontSize = 18.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = prod.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isOut) "Agotado (0 u.)" else "Quedan $qty unidad${if (qty == 1L) "" else "es"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOut) MaterialTheme.colorScheme.error else ext.warning
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onRestockProduct(prod.id, 10L) },
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("quick_restock_${prod.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("10 u.", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    if (lowStockProducts.size > 4) {
                        Text(
                            text = "Y ${lowStockProducts.size - 4} producto(s) más con inventario bajo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTriggerCheck,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("trigger_low_stock_notification_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Notificar ahora", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(
                        onClick = onGoToProducts,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Ver catálogo", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = ext.success,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Todo tu catálogo en tendencia tiene stock saludable.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onGoToProducts) {
                        Text("Catálogo")
                    }
                }
            }
        }
    }
}
