package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LastOrder
import com.example.data.model.OrderStatusAlert
import com.example.data.model.SaleStatus
import com.example.data.model.StoreConfig
import com.example.ui.components.AnimatedLiveDot
import com.example.ui.components.AnimatedNumericRollover
import com.example.ui.components.ShopifyStaggeredEntrance
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTendenciaColors
import com.example.util.formatCop
import com.example.util.openWhatsAppMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CustomerOrdersScreen(
    storeConfig: StoreConfig,
    orders: List<LastOrder>,
    remoteTrackedOrders: List<LastOrder>,
    orderAlertsEnabled: Boolean = true,
    hasNotificationPermission: Boolean = true,
    orderStatusAlerts: List<OrderStatusAlert> = emptyList(),
    highlightedCode: String? = null,
    onConsumeHighlight: () -> Unit = {},
    onToggleOrderAlerts: (Boolean) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onTestOrderAlert: () -> Unit = {},
    onMarkAlertRead: (String) -> Unit = {},
    onMarkAllAlertsRead: () -> Unit = {},
    onClearAlerts: () -> Unit = {},
    onCopyToast: () -> Unit,
    onReorder: (LastOrder) -> Unit,
    onExploreCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ext = LocalTendenciaColors.current

    var searchQuery by rememberSaveable { mutableStateOf(highlightedCode.orEmpty()) }
    var selectedStatusFilter by rememberSaveable { mutableStateOf<SaleStatus?>(null) }

    LaunchedEffect(highlightedCode) {
        if (!highlightedCode.isNullOrBlank()) {
            searchQuery = highlightedCode
            onMarkAlertRead(highlightedCode)
            onConsumeHighlight()
        }
    }

    val activeCount = remember(orders) {
        orders.count { it.status == SaleStatus.PENDIENTE || it.status == SaleStatus.ENVIADO }
    }
    val deliveredCount = remember(orders) {
        orders.count { it.status == SaleStatus.ENTREGADO }
    }

    val normalizedQuery = remember(searchQuery) { searchQuery.trim().uppercase() }
    val remoteMatch = remember(normalizedQuery, remoteTrackedOrders) {
        if (normalizedQuery.length >= 3) {
            remoteTrackedOrders.firstOrNull {
                it.code.equals(normalizedQuery, ignoreCase = true) ||
                    it.code.uppercase().contains(normalizedQuery)
            }
        } else {
            null
        }
    }

    val filteredOrders = remember(orders, searchQuery, selectedStatusFilter) {
        val q = searchQuery.trim().lowercase()
        orders.filter { order ->
            val statusOk = selectedStatusFilter == null || order.status == selectedStatusFilter
            val searchOk = q.isBlank() ||
                order.code.lowercase().contains(q) ||
                order.name.lowercase().contains(q) ||
                order.items.any { it.productName.lowercase().contains(q) }
            statusOk && searchOk
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentMaxWidth = 760.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = contentMaxWidth)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OrdersHeroHeader(
                    totalOrders = orders.size,
                    activeOrders = activeCount,
                    deliveredOrders = deliveredCount
                )
            }

            item {
                OrderAlertsSettingsCard(
                    alertsEnabled = orderAlertsEnabled,
                    hasPermission = hasNotificationPermission,
                    onToggleAlerts = onToggleOrderAlerts,
                    onRequestPermission = onRequestNotificationPermission,
                    onTestAlert = onTestOrderAlert
                )
            }

            if (orderStatusAlerts.isNotEmpty()) {
                item {
                    OrderStatusAlertsFeedCard(
                        alerts = orderStatusAlerts,
                        onSelectAlert = { alert ->
                            searchQuery = alert.orderCode
                            selectedStatusFilter = null
                            onMarkAlertRead(alert.orderCode)
                        },
                        onMarkAllRead = onMarkAllAlertsRead,
                        onClearAll = onClearAlerts
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Consultar estado por código",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Ej: TS-A7B2C o nombre del producto") },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Limpiar búsqueda")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("order_lookup_input")
                        )

                        AnimatedVisibility(
                            visible = normalizedQuery.length >= 3,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (filteredOrders.isNotEmpty() || remoteMatch != null) {
                                        "Mostrando coincidencias para \"$normalizedQuery\""
                                    } else {
                                        "¿No aparece aquí? Consúltalo directo por WhatsApp"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        openWhatsAppMessage(
                                            context = context,
                                            phoneDigits = storeConfig.whatsapp,
                                            message = "Hola ${storeConfig.name}, quiero consultar el estado de mi pedido *$normalizedQuery*"
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ext.whatsapp,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("order_lookup_whatsapp_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Consultar", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            if (remoteMatch != null) {
                item(key = "remote_match_${remoteMatch.code}") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "PEDIDO ENCONTRADO EN TIENDA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        OrderHistoryCard(
                            order = remoteMatch,
                            storeConfig = storeConfig,
                            initiallyExpanded = true,
                            onCopyToast = onCopyToast,
                            onReorder = onReorder,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }

            if (orders.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedStatusFilter == null,
                            onClick = { selectedStatusFilter = null },
                            label = { Text("Todos (${orders.size})") },
                            shape = RoundedCornerShape(99.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                                selectedLabelColor = MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier.testTag("orders_filter_all")
                        )
                        SaleStatus.entries.forEach { status ->
                            val count = orders.count { it.status == status }
                            if (count > 0) {
                                FilterChip(
                                    selected = selectedStatusFilter == status,
                                    onClick = {
                                        selectedStatusFilter = if (selectedStatusFilter == status) null else status
                                    },
                                    label = { Text("${status.label} ($count)") },
                                    shape = RoundedCornerShape(99.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("orders_filter_${status.wireValue}")
                                )
                            }
                        }
                    }
                }
            }

            if (orders.isEmpty() && remoteMatch == null) {
                item {
                    EmptyOrdersStateCard(onExploreCatalog = onExploreCatalog)
                }
            } else if (filteredOrders.isEmpty() && remoteMatch == null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No hay pedidos que coincidan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Prueba limpiando el filtro o consultando el código directamente por WhatsApp.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedStatusFilter = null
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Ver todo el historial")
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredOrders,
                    key = { _, order -> order.code }
                ) { index, order ->
                    val shouldExpand = filteredOrders.firstOrNull()?.code == order.code ||
                        normalizedQuery == order.code.uppercase()
                    ShopifyStaggeredEntrance(
                        index = index,
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = spring(
                                dampingRatio = 0.84f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            fadeOutSpec = tween(160)
                        )
                    ) {
                        OrderHistoryCard(
                            order = order,
                            storeConfig = storeConfig,
                            initiallyExpanded = shouldExpand,
                            onCopyToast = onCopyToast,
                            onReorder = onReorder
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun OrdersHeroHeader(
    totalOrders: Int,
    activeOrders: Int,
    deliveredOrders: Int
) {
    val ext = LocalTendenciaColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mis pedidos por WhatsApp",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Sigue el avance de tus envíos y revisa tus compras anteriores.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OrderStatPill(
                    label = "Total",
                    value = totalOrders.toString(),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                OrderStatPill(
                    label = "En curso",
                    value = activeOrders.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                OrderStatPill(
                    label = "Entregados",
                    value = deliveredOrders.toString(),
                    accent = ext.success,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OrderStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AnimatedNumericRollover(value = value) { animatedVal ->
                Text(
                    text = animatedVal,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun OrderHistoryCard(
    order: LastOrder,
    storeConfig: StoreConfig,
    initiallyExpanded: Boolean,
    onCopyToast: () -> Unit,
    onReorder: (LastOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ext = LocalTendenciaColors.current
    var expanded by remember(order.code) { mutableStateOf(initiallyExpanded) }

    val (statusColor, statusBg, statusIcon) = when (order.status) {
        SaleStatus.PENDIENTE -> Triple(ext.warning, ext.warningContainer, Icons.Filled.Schedule)
        SaleStatus.ENVIADO -> Triple(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Icons.Filled.LocalShipping)
        SaleStatus.ENTREGADO -> Triple(ext.success, ext.successContainer, Icons.Filled.CheckCircle)
        SaleStatus.CANCELADO -> Triple(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer, Icons.Filled.Cancel)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("order_card_${order.code}")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, ext.cardBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                        ) {
                            Text(
                                text = order.code,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(order.code))
                                    onCopyToast()
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("order_copy_${order.code}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copiar código ${order.code}",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (order.isLiveSynced) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = ext.successContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                AnimatedLiveDot(
                                    color = ext.success,
                                    size = 7.dp
                                )
                                Text(
                                    text = "En vivo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.success,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = statusBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = order.status.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            OrderProgressStepper(status = order.status)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${order.date} · ${order.itemCount} prod. · ${order.name.ifBlank { "Cliente" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (order.address.isNotBlank()) {
                        Text(
                            text = "Entrega: ${order.address}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatCop(order.total),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Ocultar detalle" else "Ver detalle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = ext.cardBorder)
                    if (order.items.isNotEmpty()) {
                        order.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.emoji} ${item.quantity}x ${item.productName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatCop(item.lineTotal),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (order.discountAmount > 0L || order.shippingCost > 0L) {
                        HorizontalDivider(color = ext.cardBorder)
                        if (order.discountAmount > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Descuento aplicado",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.success
                                )
                                Text(
                                    "-${formatCop(order.discountAmount)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.success,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (order.shippingCost > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Envío",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    formatCop(order.shippingCost),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (order.notes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Notas: ${order.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        openWhatsAppMessage(
                            context = context,
                            phoneDigits = storeConfig.whatsapp,
                            message = "Hola ${storeConfig.name}, quiero consultar el estado de mi pedido *${order.code}*"
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("order_whatsapp_${order.code}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = ext.whatsapp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Consultar", maxLines = 1)
                }

                if (order.items.any { it.productId.isNotBlank() }) {
                    Button(
                        onClick = { onReorder(order) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("order_reorder_${order.code}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Volver a pedir", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderProgressStepper(status: SaleStatus) {
    val ext = LocalTendenciaColors.current
    if (status == SaleStatus.CANCELADO) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Cancel,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Este pedido fue cancelado. Escríbenos por WhatsApp si necesitas ayuda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        return
    }

    val currentStep = when (status) {
        SaleStatus.PENDIENTE -> 0
        SaleStatus.ENVIADO -> 1
        SaleStatus.ENTREGADO -> 2
        SaleStatus.CANCELADO -> 0
    }
    val progressRatio by animateFloatAsState(
        targetValue = when (currentStep) {
            0 -> 0.15f
            1 -> 0.55f
            else -> 1f
        },
        animationSpec = tween(320),
        label = "order_step_progress"
    )
    val activeColor = if (status == SaleStatus.ENTREGADO) ext.success else MaterialTheme.colorScheme.primary

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(ext.subtleSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressRatio)
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(activeColor)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StepIndicatorLabel(
                title = "Pendiente",
                icon = Icons.Filled.Schedule,
                reached = currentStep >= 0,
                activeColor = activeColor
            )
            StepIndicatorLabel(
                title = "Enviado",
                icon = Icons.Filled.LocalShipping,
                reached = currentStep >= 1,
                activeColor = activeColor
            )
            StepIndicatorLabel(
                title = "Entregado",
                icon = Icons.Filled.Check,
                reached = currentStep >= 2,
                activeColor = ext.success
            )
        }
    }
}

@Composable
private fun StepIndicatorLabel(
    title: String,
    icon: ImageVector,
    reached: Boolean,
    activeColor: Color
) {
    val tint by animateColorAsState(
        targetValue = if (reached) activeColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "step_label_$title"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = if (reached) 0.16f else 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(11.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun EmptyOrdersStateCard(onExploreCatalog: () -> Unit) {
    val ext = LocalTendenciaColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.ShoppingBag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = "Aún no tienes pedidos realizados",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Cada pedido que confirmes por WhatsApp quedará guardado aquí con su código de seguimiento, productos y estado actualizado.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onExploreCatalog,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("orders_explore_catalog_button")
            ) {
                Text("Explorar catálogo")
            }
        }
    }
}

@Composable
private fun OrderAlertsSettingsCard(
    alertsEnabled: Boolean,
    hasPermission: Boolean,
    onToggleAlerts: (Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onTestAlert: () -> Unit
) {
    val ext = LocalTendenciaColors.current
    val isActive = alertsEnabled && hasPermission
    val iconBg = when {
        !hasPermission && alertsEnabled -> ext.warningContainer
        isActive -> ext.successContainer
        else -> ext.subtleSurface
    }
    val iconTint = when {
        !hasPermission && alertsEnabled -> ext.warning
        isActive -> ext.success
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("orders_alerts_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = iconBg,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isActive) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Alertas de cambio de estado",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            !alertsEnabled -> "Notificaciones locales pausadas para tus pedidos."
                            !hasPermission -> "Activa el permiso para recibir aviso cuando tu pedido cambie a Enviado o Entregado."
                            else -> "Te avisamos al instante cuando tu pedido pase a Enviado, Entregado o Cancelado."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = alertsEnabled,
                    onCheckedChange = onToggleAlerts,
                    modifier = Modifier.testTag("orders_alerts_switch")
                )
            }

            if (alertsEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!hasPermission) {
                        Button(
                            onClick = onRequestPermission,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("orders_request_notif_permission_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Permitir notificaciones")
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = ext.successContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = ext.success,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Alertas locales activas",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.success,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onTestAlert,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("orders_test_alert_button")
                        ) {
                            Text("Probar alerta")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderStatusAlertsFeedCard(
    alerts: List<OrderStatusAlert>,
    onSelectAlert: (OrderStatusAlert) -> Unit,
    onMarkAllRead: () -> Unit,
    onClearAll: () -> Unit
) {
    val ext = LocalTendenciaColors.current
    val unreadCount = remember(alerts) { alerts.count { !it.read } }
    val timeFormatter = remember { SimpleDateFormat("HH:mm · d MMM", Locale.forLanguageTag("es-CO")) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (unreadCount > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else ext.cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("orders_alerts_feed_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Avisos recientes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (unreadCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "$unreadCount nueva${if (unreadCount > 1) "s" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (unreadCount > 0) {
                        TextButton(onClick = onMarkAllRead) {
                            Text("Marcar leídas")
                        }
                    }
                    TextButton(onClick = onClearAll) {
                        Text("Limpiar")
                    }
                }
            }

            alerts.take(5).forEach { alert ->
                val (accent, container, icon) = when (alert.newStatusEnum) {
                    SaleStatus.PENDIENTE -> Triple(ext.warning, ext.warningContainer, Icons.Filled.Schedule)
                    SaleStatus.ENVIADO -> Triple(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Icons.Filled.LocalShipping)
                    SaleStatus.ENTREGADO -> Triple(ext.success, ext.successContainer, Icons.Filled.CheckCircle)
                    SaleStatus.CANCELADO -> Triple(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer, Icons.Filled.Cancel)
                }
                val formattedTime = remember(alert.timestampMillis) {
                    if (alert.timestampMillis > 0L) timeFormatter.format(Date(alert.timestampMillis)) else alert.date
                }

                Surface(
                    onClick = { onSelectAlert(alert) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (!alert.read) container.copy(alpha = 0.55f) else MaterialTheme.colorScheme.background,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (!alert.read) accent.copy(alpha = 0.4f) else ext.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_alert_item_${alert.orderCode}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = container,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = alert.orderCode,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "${alert.previousStatusEnum.label} → ${alert.newStatusEnum.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (alert.itemSummary.isNotBlank()) {
                                Text(
                                    text = alert.itemSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (formattedTime.isNotBlank()) {
                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!alert.read) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                        }
                    }
                }
            }
        }
    }
}
