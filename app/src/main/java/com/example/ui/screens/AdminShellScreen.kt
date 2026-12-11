package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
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

enum class AdminSection(val label: String, val icon: ImageVector) {
    RESUMEN("Resumen", Icons.Filled.Analytics),
    PRODUCTOS("Productos", Icons.Filled.Inventory2),
    VENTAS("Ventas", Icons.AutoMirrored.Filled.ReceiptLong),
    GASTOS("Gastos", Icons.Filled.Payments),
    DESCUENTOS("Cupones", Icons.Filled.LocalOffer)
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
    onRetrySync: () -> Unit = {},
    onLockPin: () -> Unit,
    onSignOut: () -> Unit,
    onBackToStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableStateOf(initialSection) }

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
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Admin · ${cfg.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when {
                                firstError != null -> {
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
                                isSyncingAny -> {
                                    Icon(
                                        imageVector = Icons.Filled.CloudSync,
                                        contentDescription = "Sincronizando Firestore",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Sincronizando productos, carrito, ventas y gastos…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDone,
                                        contentDescription = "Firestore conectado",
                                        tint = LocalTendenciaColors.current.success,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Firestore en vivo · ${prods.size} prod · ${realtimeState.cartUnitsCount} carrito · ${salesList.size} ventas · ${expList.size} gastos",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    AdminSection.entries.forEach { section ->
                        val isSelected = activeTab == section
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.14f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "admin_tab_icon_scale_${section.name}"
                        )
                        Tab(
                            selected = isSelected,
                            onClick = { activeTab = section },
                            text = {
                                Text(
                                    text = section.label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            icon = {
                                val badgeCount = if (section == AdminSection.PRODUCTOS) metrics.lowStockProducts.size else 0
                                if (badgeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge { Text(badgeCount.toString()) }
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
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enterSlide = slideInHorizontally(
                        animationSpec = tween(240)
                    ) { fullWidth -> if (forward) fullWidth / 5 else -fullWidth / 5 }
                    val exitSlide = slideOutHorizontally(
                        animationSpec = tween(200)
                    ) { fullWidth -> if (forward) -fullWidth / 6 else fullWidth / 6 }
                    (enterSlide + fadeIn(tween(220)))
                        .togetherWith(exitSlide + fadeOut(tween(180)))
                        .using(SizeTransform(clip = false))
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
                        onGoToProducts = { activeTab = AdminSection.PRODUCTOS }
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
