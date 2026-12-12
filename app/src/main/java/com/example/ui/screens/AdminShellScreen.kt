package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.scale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import com.example.ui.components.AnimatedLiveDot
import com.example.ui.components.ShopifyMotion.directionalScreenTransition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Discount
import com.example.data.model.Expense
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.Sale
import com.example.data.model.SaleStatus
import com.example.data.model.StoreConfig
import com.example.ui.state.AdminDashboardMetrics
import com.example.ui.state.AdminPeriod
import com.example.ui.state.CommerceRealtimeState
import com.example.ui.state.UiState
import com.example.ui.theme.LocalTendenciaColors
import com.example.ui.theme.ThemePreference

enum class AdminSection(val label: String, val shortSubtitle: String, val icon: ImageVector) {
    RESUMEN("Métricas", "Ventas y rendimiento", Icons.Filled.Analytics),
    VENTAS("Ventas", "Pedidos y estados", Icons.AutoMirrored.Filled.ReceiptLong),
    GASTOS("Gastos", "Costos y egresos", Icons.Filled.Payments),
    PRODUCTOS("Inventario", "Stock y catálogo", Icons.Filled.Inventory2),
    DESCUENTOS("Cupones", "Códigos promo", Icons.Filled.LocalOffer)
}

@Composable
fun AdminShellScreen(
    storeConfigState: UiState<StoreConfig>,
    productsState: UiState<List<Product>>,
    salesState: UiState<List<Sale>>,
    expensesState: UiState<List<Expense>>,
    discountsState: UiState<List<Discount>>,
    reviewsState: UiState<List<ProductReview>>,
    realtimeState: CommerceRealtimeState = CommerceRealtimeState(),
    metrics: AdminDashboardMetrics,
    selectedPeriod: AdminPeriod,
    themePreference: ThemePreference,
    isDarkActive: Boolean,
    lowStockAlertsEnabled: Boolean,
    hasNotificationPermission: Boolean,
    initialSection: AdminSection = AdminSection.RESUMEN,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectPeriod: (AdminPeriod) -> Unit,
    onToggleLowStockAlerts: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onTriggerLowStockCheck: () -> Unit,
    onRestockProduct: (String, Long) -> Unit,
    onDeleteReview: (String) -> Unit,
    onSaveStoreConfig: (StoreConfig) -> Unit,
    onAddProduct: (Product) -> Unit,
    onUpdateProduct: (Product) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onAddSale: (Sale) -> Unit,
    onUpdateSale: (Sale) -> Unit,
    onUpdateSaleStatus: (String, SaleStatus) -> Unit,
    onDeleteSale: (String) -> Unit,
    onAddExpense: (Expense) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onAddDiscount: (Discount) -> Unit,
    onUpdateDiscount: (Discount) -> Unit,
    onToggleDiscount: (String, Boolean) -> Unit,
    onDeleteDiscount: (String) -> Unit,
    onPublishCatalog: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    onLockPin: () -> Unit,
    onSignOut: () -> Unit,
    onBackToStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableStateOf(initialSection) }
    val ext = LocalTendenciaColors.current

    val cfg = (storeConfigState as? UiState.Success)?.data ?: StoreConfig()
    val prods = (productsState as? UiState.Success)?.data.orEmpty()
    val salesList = (salesState as? UiState.Success)?.data.orEmpty()
    val expList = (expensesState as? UiState.Success)?.data.orEmpty()
    val discList = (discountsState as? UiState.Success)?.data.orEmpty()
    val reviewsList = (reviewsState as? UiState.Success)?.data.orEmpty()

    val firstError = listOf(storeConfigState, productsState, salesState, expensesState, discountsState, reviewsState)
        .filterIsInstance<UiState.Error>()
        .firstOrNull()
    val isSyncingAny = listOf(productsState, salesState, expensesState).any { it is UiState.Loading }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            color = ext.successContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Storefront,
                                    contentDescription = null,
                                    tint = ext.success,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Shopify Admin · ${cfg.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            val syncKey = when {
                                firstError != null -> 0
                                isSyncingAny -> 1
                                else -> 2
                            }
                            AnimatedContent(
                                targetState = syncKey,
                                transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
                                label = "admin_sync_status"
                            ) { stateKey ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    when (stateKey) {
                                        0 -> {
                                            Icon(
                                                imageVector = Icons.Filled.CloudOff,
                                                contentDescription = "Error de conexión Firestore",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Error de sincronización",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                        1 -> {
                                            Icon(
                                                imageVector = Icons.Filled.CloudSync,
                                                contentDescription = "Sincronizando Firestore",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Sincronizando con todos los dispositivos…",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        else -> {
                                            AnimatedLiveDot(
                                                color = ext.success,
                                                size = 8.dp
                                            )
                                            Text(
                                                text = "En vivo · ${prods.size} SKUs · ${salesList.size} pedidos · ${discList.count { it.active }} cupones",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPublishCatalog,
                            modifier = Modifier.testTag("admin_publish_all_devices_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudUpload,
                                contentDescription = "Sincronizar catálogo en todos los dispositivos",
                                tint = ext.success
                            )
                        }
                        TextButton(onClick = onBackToStore) {
                            Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tienda")
                        }
                        IconButton(onClick = onLockPin) {
                            Icon(Icons.Filled.Lock, contentDescription = "Bloquear PIN")
                        }
                        IconButton(onClick = onSignOut) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
                        }
                    }
                }

                ScrollableTabRow(
                    selectedTabIndex = activeTab.ordinal,
                    edgePadding = 12.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = ext.success
                ) {
                    AdminSection.entries.forEach { section ->
                        val isSelected = activeTab == section
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.16f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "admin_tab_icon_scale_${section.name}"
                        )
                        val badgeCount = when (section) {
                            AdminSection.PRODUCTOS -> metrics.lowStockProducts.size
                            AdminSection.VENTAS -> metrics.pendingCount
                            else -> 0
                        }
                        Tab(
                            selected = isSelected,
                            onClick = { activeTab = section },
                            selectedContentColor = ext.success,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            text = {
                                Text(
                                    text = section.label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            icon = {
                                if (badgeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = if (section == AdminSection.PRODUCTOS) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    ext.warning
                                                }
                                            ) {
                                                AnimatedContent(
                                                    targetState = badgeCount,
                                                    transitionSpec = {
                                                        (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(150)))
                                                            .togetherWith(scaleOut(tween(110)) + fadeOut(tween(110)))
                                                    },
                                                    label = "admin_tab_badge_${section.name}"
                                                ) { count ->
                                                    Text(count.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            section.icon,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .scale(iconScale)
                                        )
                                    }
                                } else {
                                    Icon(
                                        section.icon,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .scale(iconScale)
                                    )
                                }
                            },
                            modifier = Modifier.testTag("admin_tab_${section.name}")
                        )
                    }
                }
            }
        }

        if (firstError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .padding(16.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = firstError.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onRetrySync,
                        modifier = Modifier.testTag("retry_firestore_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Reintentar")
                    }
                }
            }
        }

        val isLoading = productsState is UiState.Loading && salesState is UiState.Loading
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    directionalScreenTransition(isForward = targetState.ordinal >= initialState.ordinal)
                },
                label = "admin_tab_transition",
                modifier = Modifier.weight(1f)
            ) { tab ->
                when (tab) {
                    AdminSection.RESUMEN -> AdminDashboardTab(
                        metrics = metrics,
                        products = prods,
                        reviews = reviewsList,
                        selectedPeriod = selectedPeriod,
                        lowStockThreshold = cfg.lowStock,
                        lowStockAlertsEnabled = lowStockAlertsEnabled,
                        hasNotificationPermission = hasNotificationPermission,
                        themePreference = themePreference,
                        isDarkActive = isDarkActive,
                        onSelectTheme = onSelectTheme,
                        onSelectPeriod = onSelectPeriod,
                        onToggleLowStockAlerts = onToggleLowStockAlerts,
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        onTriggerLowStockCheck = onTriggerLowStockCheck,
                        onRestockProduct = onRestockProduct,
                        onDeleteReview = onDeleteReview,
                        onGoToSales = { activeTab = AdminSection.VENTAS },
                        onGoToExpenses = { activeTab = AdminSection.GASTOS },
                        onGoToProducts = { activeTab = AdminSection.PRODUCTOS },
                        onGoToDiscounts = { activeTab = AdminSection.DESCUENTOS }
                    )
                    AdminSection.PRODUCTOS -> AdminProductsTab(
                        products = prods,
                        storeConfig = cfg,
                        themePreference = themePreference,
                        isDarkActive = isDarkActive,
                        onSelectTheme = onSelectTheme,
                        onAddProduct = onAddProduct,
                        onUpdateProduct = onUpdateProduct,
                        onDeleteProduct = onDeleteProduct,
                        onSaveStoreConfig = onSaveStoreConfig
                    )
                    AdminSection.VENTAS -> AdminSalesTab(
                        products = prods,
                        sales = salesList,
                        onAddSale = onAddSale,
                        onUpdateSale = onUpdateSale,
                        onUpdateStatus = onUpdateSaleStatus,
                        onDeleteSale = onDeleteSale
                    )
                    AdminSection.GASTOS -> AdminExpensesTab(
                        expenses = expList,
                        onAddExpense = onAddExpense,
                        onDeleteExpense = onDeleteExpense
                    )
                    AdminSection.DESCUENTOS -> AdminDiscountsTab(
                        discounts = discList,
                        onAddDiscount = onAddDiscount,
                        onUpdateDiscount = onUpdateDiscount,
                        onToggleDiscount = onToggleDiscount,
                        onDeleteDiscount = onDeleteDiscount
                    )
                }
            }
        }
    }
}
