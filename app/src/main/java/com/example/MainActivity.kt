package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import com.example.ui.components.ShopifyMotion.directionalScreenTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.LocalPrefsRepository
import com.example.data.model.LastOrder
import com.example.data.model.Product
import com.example.data.model.SaleStatus
import com.example.data.remote.MerchantRepository
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.authStateFlow
import com.example.data.remote.signOut
import com.example.ui.components.ShopifyThemeTogglePill
import com.example.ui.screens.AdminGoogleAuthGateScreen
import com.example.ui.screens.AdminPinLockScreen
import com.example.ui.screens.AdminShellScreen
import com.example.ui.screens.CartBottomSheet
import com.example.ui.screens.CheckoutBottomSheet
import com.example.ui.screens.CustomerOrdersScreen
import com.example.ui.screens.OrderConfirmationDialog
import com.example.ui.screens.ProductQuickViewDialog
import com.example.ui.screens.StorefrontScreen
import com.example.ui.state.CommerceFirestoreViewModel
import com.example.ui.state.StoreViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.LocalTendenciaColors
import com.example.ui.theme.TendenciaShopTheme
import com.example.ui.theme.ThemePreference
import com.example.util.OrderNotificationHelper
import com.example.util.StockNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class AppDestination {
    STORE,
    ORDERS,
    ADMIN
}

class MainActivity : ComponentActivity() {
    private var openAdminFromNotification by mutableStateOf(false)
    private var openOrdersFromNotification by mutableStateOf(false)
    private var openOrderCodeFromNotification by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        StockNotificationHelper.ensureLowStockChannel(applicationContext)
        OrderNotificationHelper.ensureOrderStatusChannel(applicationContext)
        consumeNotificationIntent(intent)

        if (FirebaseApp.getApps(applicationContext).isEmpty()) {
            FirebaseApp.initializeApp(applicationContext)
        }
        val firestoreDatabaseId = getString(R.string.firestore_database_id)
        val firestoreDb = FirebaseFirestore.getInstance(firestoreDatabaseId)
        val firebaseAuth = Firebase.auth

        val prefsRepository = LocalPrefsRepository(applicationContext)
        val merchantRepository = MerchantRepository(firestoreDb, firebaseAuth)

        setContent {
            val storeViewModel: StoreViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { StoreViewModel(prefsRepository) }
                }
            )
            val themePref by storeViewModel.themePreference.collectAsStateWithLifecycle()

            TendenciaShopTheme(themePreference = themePref) {
                TendenciaShopApp(
                    storeViewModel = storeViewModel,
                    merchantRepository = merchantRepository,
                    auth = firebaseAuth,
                    prefsRepository = prefsRepository,
                    themePref = themePref,
                    openAdminTrigger = openAdminFromNotification,
                    onConsumeOpenAdminTrigger = { openAdminFromNotification = false },
                    openOrdersTrigger = openOrdersFromNotification,
                    openOrderCodeTrigger = openOrderCodeFromNotification,
                    onConsumeOpenOrdersTrigger = {
                        openOrdersFromNotification = false
                        openOrderCodeFromNotification = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNotificationIntent(intent)
    }

    private fun consumeNotificationIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(StockNotificationHelper.EXTRA_OPEN_ADMIN, false)) {
            openAdminFromNotification = true
        }
        if (intent.getBooleanExtra(OrderNotificationHelper.EXTRA_OPEN_ORDERS, false)) {
            openOrdersFromNotification = true
            openOrderCodeFromNotification = intent.getStringExtra(OrderNotificationHelper.EXTRA_ORDER_CODE)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TendenciaShopApp(
    storeViewModel: StoreViewModel,
    merchantRepository: MerchantRepository,
    auth: FirebaseAuth,
    prefsRepository: LocalPrefsRepository,
    themePref: ThemePreference,
    openAdminTrigger: Boolean,
    onConsumeOpenAdminTrigger: () -> Unit,
    openOrdersTrigger: Boolean,
    openOrderCodeTrigger: String?,
    onConsumeOpenOrdersTrigger: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val currentUser by remember(auth) { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val publicConfigState by remember(merchantRepository) { merchantRepository.observePublicStoreConfig() }
        .collectAsStateWithLifecycle(initialValue = null)
    val publicProductsState by remember(merchantRepository) { merchantRepository.observePublicProducts() }
        .collectAsStateWithLifecycle(initialValue = null)
    val publicDiscountsState by remember(merchantRepository) { merchantRepository.observePublicDiscounts() }
        .collectAsStateWithLifecycle(initialValue = null)
    val publicReviewsState by remember(merchantRepository) { merchantRepository.observePublicReviews() }
        .collectAsStateWithLifecycle(initialValue = null)

    LaunchedEffect(publicConfigState, publicProductsState, publicDiscountsState, publicReviewsState) {
        if (publicConfigState != null) {
            storeViewModel.syncLiveMerchantData(
                config = publicConfigState,
                products = publicProductsState,
                discounts = publicDiscountsState,
                reviews = publicReviewsState
            )
        }
    }

    LaunchedEffect(auth) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(storeViewModel) {
        storeViewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val storeConfig by storeViewModel.storeConfig.collectAsStateWithLifecycle()
    val products by storeViewModel.filteredProducts.collectAsStateWithLifecycle()
    val allProducts by storeViewModel.products.collectAsStateWithLifecycle()
    val allReviews by storeViewModel.reviews.collectAsStateWithLifecycle()
    val ratingSummaries by storeViewModel.ratingSummaries.collectAsStateWithLifecycle()
    val categories by storeViewModel.categories.collectAsStateWithLifecycle()
    val categoryCounts by storeViewModel.categoryCounts.collectAsStateWithLifecycle()
    val selectedCategory by storeViewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by storeViewModel.searchQuery.collectAsStateWithLifecycle()
    val favorites by storeViewModel.favorites.collectAsStateWithLifecycle()
    val onlyFavorites by storeViewModel.onlyFavorites.collectAsStateWithLifecycle()
    val onlyOffers by storeViewModel.onlyOffers.collectAsStateWithLifecycle()
    val sortOrder by storeViewModel.sortOrder.collectAsStateWithLifecycle()
    val recentlyViewedIds by storeViewModel.recentlyViewedIds.collectAsStateWithLifecycle()
    val promoHidden by storeViewModel.promoHidden.collectAsStateWithLifecycle()
    val lowStockAlertsEnabled by storeViewModel.lowStockAlertsEnabled.collectAsStateWithLifecycle()
    val orderAlertsEnabled by storeViewModel.orderAlertsEnabled.collectAsStateWithLifecycle()
    val orderStatusAlerts by storeViewModel.orderStatusAlerts.collectAsStateWithLifecycle()
    val unreadOrderAlertsCount by storeViewModel.unreadOrderAlertsCount.collectAsStateWithLifecycle()
    val cartSummary by storeViewModel.cartSummary.collectAsStateWithLifecycle()
    val availableCartCoupons by storeViewModel.availableCartCoupons.collectAsStateWithLifecycle()
    val couponFeedback by storeViewModel.couponFeedback.collectAsStateWithLifecycle()
    val lastOrder by storeViewModel.lastOrder.collectAsStateWithLifecycle()
    val orderHistory by storeViewModel.orderHistory.collectAsStateWithLifecycle()
    val remoteTrackedOrders by storeViewModel.remoteTrackedOrders.collectAsStateWithLifecycle()

    var hasNotificationPermission by remember {
        mutableStateOf(StockNotificationHelper.hasNotificationPermission(context))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = StockNotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || StockNotificationHelper.hasNotificationPermission(context)
        if (granted) {
            StockNotificationHelper.ensureLowStockChannel(context)
            OrderNotificationHelper.ensureOrderStatusChannel(context)
            scope.launch {
                snackbarHostState.showSnackbar("Notificaciones activadas ✓")
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Permiso denegado. Puedes activarlo en Ajustes.")
            }
        }
    }
    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var activeDestination by rememberSaveable { mutableStateOf(AppDestination.STORE) }
    val liveLowStockCount = remember(allProducts, storeConfig, currentUser) {
        if (currentUser == null) 0 else allProducts.count { it.stock != null && it.stock <= storeConfig.lowStock }
    }
    val activeOrdersCount = remember(orderHistory) {
        orderHistory.count { it.status == SaleStatus.PENDIENTE || it.status == SaleStatus.ENVIADO }
    }
    val ordersBadgeCount = remember(unreadOrderAlertsCount, activeOrdersCount) {
        if (unreadOrderAlertsCount > 0) unreadOrderAlertsCount else activeOrdersCount
    }

    var selectedProductForDetail by remember { mutableStateOf<Product?>(null) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var highlightedOrderCode by remember { mutableStateOf<String?>(null) }
    var confirmedOrder by remember { mutableStateOf<LastOrder?>(null) }

    LaunchedEffect(openAdminTrigger) {
        if (openAdminTrigger) {
            activeDestination = AppDestination.ADMIN
            onConsumeOpenAdminTrigger()
        }
    }
    LaunchedEffect(openOrdersTrigger, openOrderCodeTrigger) {
        if (openOrdersTrigger) {
            showCartSheet = false
            showCheckoutSheet = false
            selectedProductForDetail = null
            confirmedOrder = null
            if (!openOrderCodeTrigger.isNullOrBlank()) {
                highlightedOrderCode = openOrderCodeTrigger
                storeViewModel.markOrderAlertRead(openOrderCodeTrigger)
            }
            activeDestination = AppDestination.ORDERS
            onConsumeOpenOrdersTrigger()
        }
    }

    val latestOrderAlertsEnabled by rememberUpdatedState(orderAlertsEnabled)
    val latestHasOrderNotifPermission by rememberUpdatedState(hasNotificationPermission)
    val latestStoreName by rememberUpdatedState(storeConfig.name)
    LaunchedEffect(storeViewModel) {
        storeViewModel.orderStatusNotifications.collect { alert ->
            if (!latestOrderAlertsEnabled) return@collect
            if (latestHasOrderNotifPermission) {
                OrderNotificationHelper.notifyOrderStatusChange(
                    context = context,
                    alert = alert,
                    storeName = latestStoreName
                )
            }
            val prefix = when (alert.newStatusEnum) {
                SaleStatus.PENDIENTE -> "🕒"
                SaleStatus.ENVIADO -> "🚚"
                SaleStatus.ENTREGADO -> "✅"
                SaleStatus.CANCELADO -> "⚠️"
            }
            val result = snackbarHostState.showSnackbar(
                message = "$prefix Pedido ${alert.orderCode}: ${alert.newStatusEnum.label}",
                actionLabel = "Ver",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                showCartSheet = false
                showCheckoutSheet = false
                selectedProductForDetail = null
                confirmedOrder = null
                highlightedOrderCode = alert.orderCode
                storeViewModel.markOrderAlertRead(alert.orderCode)
                activeDestination = AppDestination.ORDERS
            }
        }
    }
    var pendingWhatsAppOrderLogger by remember {
        mutableStateOf<((String, String, List<com.example.data.model.CartItem>, Long, Long, String?) -> Unit)?>(null)
    }
    var pendingCloudReviewSaver by remember {
        mutableStateOf<((com.example.data.model.ProductReview) -> Unit)?>(null)
    }
    var pendingCloudAddToCart by remember {
        mutableStateOf<((Product, Int) -> Unit)?>(null)
    }
    var pendingCloudDecrementCart by remember {
        mutableStateOf<((String) -> Unit)?>(null)
    }
    var pendingCloudRemoveCart by remember {
        mutableStateOf<((String) -> Unit)?>(null)
    }

    if (activeDestination != AppDestination.STORE) {
        BackHandler {
            activeDestination = AppDestination.STORE
        }
    }

    val systemDark = isSystemInDarkTheme()
    val isDarkActive = when (themePref) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val ext = LocalTendenciaColors.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clickable { activeDestination = AppDestination.STORE }
                            .testTag("brand_logo_button")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_tendencia_mark),
                            contentDescription = "Tendencia Shop logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        val nameParts = storeConfig.name.trim().split(" ")
                        val firstPart = nameParts.firstOrNull().orEmpty().ifBlank { "Tendencia" }
                        val restPart = if (nameParts.size > 1) " " + nameParts.drop(1).joinToString(" ") else " Shop"
                        Text(
                            text = buildAnnotatedString {
                                append(firstPart)
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                    append(restPart)
                                }
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                },
                actions = {
                    ShopifyThemeTogglePill(
                        isDark = isDarkActive,
                        onToggle = { storeViewModel.cycleTheme(isDarkActive) }
                    )

                    var prevCartCount by remember { mutableIntStateOf(cartSummary.totalCount) }
                    var cartBounce by remember { mutableStateOf(false) }
                    LaunchedEffect(cartSummary.totalCount) {
                        if (cartSummary.totalCount > prevCartCount) {
                            cartBounce = true
                            kotlinx.coroutines.delay(220L)
                            cartBounce = false
                        }
                        prevCartCount = cartSummary.totalCount
                    }
                    val pillScale by animateFloatAsState(
                        targetValue = if (cartBounce) 1.14f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "cart_pill_scale"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (cartSummary.totalCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                        animationSpec = tween(220),
                        label = "cart_pill_bg"
                    )
                    val pillFg = if (cartSummary.totalCount > 0) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.background
                    }

                    Surface(
                        onClick = { showCartSheet = true },
                        shape = RoundedCornerShape(99.dp),
                        color = pillBg,
                        contentColor = pillFg,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .scale(pillScale)
                            .testTag("header_cart_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = "Abrir carrito",
                                modifier = Modifier.size(18.dp)
                            )
                            AnimatedContent(
                                targetState = cartSummary.totalCount,
                                transitionSpec = {
                                    (slideInVertically(tween(180)) { -it / 2 } + fadeIn(tween(180)))
                                        .togetherWith(slideOutVertically(tween(140)) { it / 2 } + fadeOut(tween(140)))
                                },
                                label = "cart_count_anim"
                            ) { count ->
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            BoxWithConstraints {
                if (maxWidth < 720.dp) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        val storeNavScale by animateFloatAsState(
                            targetValue = if (activeDestination == AppDestination.STORE) 1.15f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "nav_store_scale"
                        )
                        val cartNavScale by animateFloatAsState(
                            targetValue = if (showCartSheet) 1.15f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "nav_cart_scale"
                        )
                        val ordersNavScale by animateFloatAsState(
                            targetValue = if (activeDestination == AppDestination.ORDERS) 1.15f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "nav_orders_scale"
                        )
                        val adminNavScale by animateFloatAsState(
                            targetValue = if (activeDestination == AppDestination.ADMIN) 1.15f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "nav_admin_scale"
                        )
                        NavigationBarItem(
                            selected = activeDestination == AppDestination.STORE,
                            onClick = { activeDestination = AppDestination.STORE },
                            icon = {
                                Icon(
                                    imageVector = if (activeDestination == AppDestination.STORE) Icons.Filled.Storefront else Icons.Outlined.Storefront,
                                    contentDescription = null,
                                    modifier = Modifier.scale(storeNavScale)
                                )
                            },
                            label = { Text("Tienda") },
                            modifier = Modifier.testTag("nav_store")
                        )
                        NavigationBarItem(
                            selected = showCartSheet,
                            onClick = { showCartSheet = true },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (cartSummary.totalCount > 0) {
                                            Badge { Text(cartSummary.totalCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (showCartSheet) Icons.Filled.ShoppingBag else Icons.Outlined.ShoppingBag,
                                        contentDescription = null,
                                        modifier = Modifier.scale(cartNavScale)
                                    )
                                }
                            },
                            label = { Text("Carrito") },
                            modifier = Modifier.testTag("nav_cart")
                        )
                        NavigationBarItem(
                            selected = activeDestination == AppDestination.ORDERS,
                            onClick = { activeDestination = AppDestination.ORDERS },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (ordersBadgeCount > 0) {
                                            Badge { Text(ordersBadgeCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (activeDestination == AppDestination.ORDERS) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        modifier = Modifier.scale(ordersNavScale)
                                    )
                                }
                            },
                            label = { Text("Pedidos") },
                            modifier = Modifier.testTag("nav_orders")
                        )
                        NavigationBarItem(
                            selected = activeDestination == AppDestination.ADMIN,
                            onClick = { activeDestination = AppDestination.ADMIN },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (liveLowStockCount > 0) {
                                            Badge { Text(liveLowStockCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (activeDestination == AppDestination.ADMIN) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings,
                                        contentDescription = null,
                                        modifier = Modifier.scale(adminNavScale)
                                    )
                                }
                            },
                            label = { Text("Admin") },
                            modifier = Modifier.testTag("nav_admin")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val useRail = maxWidth >= 720.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.weight(0.1f))
                        NavigationRailItem(
                            selected = activeDestination == AppDestination.STORE,
                            onClick = { activeDestination = AppDestination.STORE },
                            icon = {
                                Icon(
                                    imageVector = if (activeDestination == AppDestination.STORE) Icons.Filled.Storefront else Icons.Outlined.Storefront,
                                    contentDescription = "Tienda"
                                )
                            },
                            label = { Text("Tienda") },
                            modifier = Modifier.testTag("rail_store")
                        )
                        NavigationRailItem(
                            selected = showCartSheet,
                            onClick = { showCartSheet = true },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (cartSummary.totalCount > 0) {
                                            Badge { Text(cartSummary.totalCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Outlined.ShoppingBag, contentDescription = "Carrito")
                                }
                            },
                            label = { Text("Carrito") },
                            modifier = Modifier.testTag("rail_cart")
                        )
                        NavigationRailItem(
                            selected = activeDestination == AppDestination.ORDERS,
                            onClick = { activeDestination = AppDestination.ORDERS },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (ordersBadgeCount > 0) {
                                            Badge { Text(ordersBadgeCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (activeDestination == AppDestination.ORDERS) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong,
                                        contentDescription = "Pedidos"
                                    )
                                }
                            },
                            label = { Text("Pedidos") },
                            modifier = Modifier.testTag("rail_orders")
                        )
                        NavigationRailItem(
                            selected = activeDestination == AppDestination.ADMIN,
                            onClick = { activeDestination = AppDestination.ADMIN },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (liveLowStockCount > 0) {
                                            Badge { Text(liveLowStockCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (activeDestination == AppDestination.ADMIN) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings,
                                        contentDescription = "Admin"
                                    )
                                }
                            },
                            label = { Text("Admin") },
                            modifier = Modifier.testTag("rail_admin")
                        )
                        Spacer(Modifier.weight(1f))
                    }
                    HorizontalDivider(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp),
                        color = ext.cardBorder
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val uid = currentUser?.uid
                    if (uid != null) {
                        key(uid) {
                            val commerceViewModel: CommerceFirestoreViewModel = viewModel(
                                key = uid,
                                factory = viewModelFactory {
                                    initializer { CommerceFirestoreViewModel(merchantRepository, uid, prefsRepository) }
                                }
                            )

                            val adminConfigState by commerceViewModel.storeConfig.collectAsStateWithLifecycle()
                            val adminProductsState by commerceViewModel.products.collectAsStateWithLifecycle()
                            val adminCartState by commerceViewModel.cart.collectAsStateWithLifecycle()
                            val adminSalesState by commerceViewModel.sales.collectAsStateWithLifecycle()
                            val adminExpensesState by commerceViewModel.expenses.collectAsStateWithLifecycle()
                            val adminDiscountsState by commerceViewModel.discounts.collectAsStateWithLifecycle()
                            val adminReviewsState by commerceViewModel.reviews.collectAsStateWithLifecycle()
                            val realtimeState by commerceViewModel.realtimeState.collectAsStateWithLifecycle()
                            val metrics by commerceViewModel.dashboardMetrics.collectAsStateWithLifecycle()
                            val selectedPeriod by commerceViewModel.selectedPeriod.collectAsStateWithLifecycle()
                            val isPinUnlocked by commerceViewModel.isPinUnlocked.collectAsStateWithLifecycle()

                            val latestAlertsEnabled by rememberUpdatedState(lowStockAlertsEnabled)
                            val latestHasPermission by rememberUpdatedState(hasNotificationPermission)

                            LaunchedEffect(commerceViewModel) {
                                pendingWhatsAppOrderLogger = { code, name, items, total, cost, appliedCode ->
                                    commerceViewModel.logWhatsAppOrder(code, name, items, total, cost, appliedCode)
                                }
                                pendingCloudReviewSaver = { review ->
                                    commerceViewModel.addReview(review)
                                }
                                pendingCloudAddToCart = { product, qty ->
                                    commerceViewModel.addToCart(product, qty)
                                }
                                pendingCloudDecrementCart = { productId ->
                                    commerceViewModel.decrementCartItem(productId)
                                }
                                pendingCloudRemoveCart = { productId ->
                                    commerceViewModel.removeCartItem(productId)
                                }
                                commerceViewModel.messages.collect { msg ->
                                    snackbarHostState.showSnackbar(msg)
                                }
                            }

                            LaunchedEffect(commerceViewModel) {
                                commerceViewModel.lowStockAlerts.collect { event ->
                                    if (event.allLowProducts.isEmpty()) {
                                        StockNotificationHelper.cancelLowStockNotifications(context)
                                    } else if (latestAlertsEnabled && event.newlyLowProducts.isNotEmpty()) {
                                        if (latestHasPermission) {
                                            StockNotificationHelper.notifyLowStockProducts(
                                                context = context,
                                                newlyAlerted = event.newlyLowProducts,
                                                totalLowCount = event.allLowProducts.size,
                                                threshold = event.threshold
                                            )
                                        }
                                        if (!event.isInitialSync) {
                                            val names = event.newlyLowProducts.take(2).joinToString(", ") {
                                                "${it.name} (${it.stock ?: 0} u.)"
                                            }
                                            snackbarHostState.showSnackbar("⚠️ Stock bajo: $names")
                                        }
                                    }
                                }
                            }

                            LaunchedEffect(
                                publicConfigState,
                                adminConfigState,
                                adminProductsState,
                                adminDiscountsState,
                                adminReviewsState,
                                adminSalesState,
                                adminCartState
                            ) {
                                val usePublicCatalog = publicConfigState != null
                                val cfg = if (usePublicCatalog) null else (adminConfigState as? UiState.Success)?.data
                                val prods = if (usePublicCatalog) null else (adminProductsState as? UiState.Success)?.data
                                val discs = if (usePublicCatalog) null else (adminDiscountsState as? UiState.Success)?.data
                                val revs = if (usePublicCatalog) null else (adminReviewsState as? UiState.Success)?.data
                                val salesList = (adminSalesState as? UiState.Success)?.data
                                val liveCartMap = (adminCartState as? UiState.Success)?.data
                                    ?.associate { it.productId to it.quantity.toInt().coerceIn(1, 999) }
                                storeViewModel.syncLiveMerchantData(
                                    config = cfg,
                                    products = prods,
                                    discounts = discs,
                                    reviews = revs,
                                    sales = salesList,
                                    cloudCart = liveCartMap
                                )
                            }

                            AnimatedContent(
                                targetState = activeDestination,
                                transitionSpec = {
                                    directionalScreenTransition(isForward = targetState.ordinal >= initialState.ordinal)
                                },
                                label = "main_destination_anim"
                            ) { dest ->
                                when (dest) {
                                    AppDestination.STORE -> {
                                        StorefrontScreen(
                                            storeConfig = storeConfig,
                                            products = products,
                                            ratingSummaries = ratingSummaries,
                                            categories = categories,
                                            categoryCounts = categoryCounts,
                                            selectedCategory = selectedCategory,
                                            searchQuery = searchQuery,
                                            favorites = favorites,
                                            onlyFavorites = onlyFavorites,
                                            onlyOffers = onlyOffers,
                                            sortOrder = sortOrder,
                                            promoHidden = promoHidden,
                                            onDismissPromo = storeViewModel::dismissPromo,
                                            onSearchChange = storeViewModel::onSearchChange,
                                            onCategorySelect = storeViewModel::onCategorySelect,
                                            onToggleOnlyFavorites = storeViewModel::toggleOnlyFavorites,
                                            onToggleOnlyOffers = storeViewModel::toggleOnlyOffers,
                                            onSortOrderChange = storeViewModel::onSortOrderChange,
                                            onClearFilters = storeViewModel::clearCatalogFilters,
                                            onToggleFavorite = storeViewModel::toggleFavorite,
                                            onAddToCart = { commerceViewModel.addToCart(it, 1) },
                                            onOpenProductDetail = { prod ->
                                                storeViewModel.markViewed(prod.id)
                                                selectedProductForDetail = prod
                                            },
                                            onOpenTrackOrder = { activeDestination = AppDestination.ORDERS },
                                            onOpenAdmin = { activeDestination = AppDestination.ADMIN }
                                        )
                                    }

                                    AppDestination.ORDERS -> {
                                        CustomerOrdersScreen(
                                            storeConfig = storeConfig,
                                            orders = orderHistory,
                                            remoteTrackedOrders = remoteTrackedOrders,
                                            orderAlertsEnabled = orderAlertsEnabled,
                                            hasNotificationPermission = hasNotificationPermission,
                                            orderStatusAlerts = orderStatusAlerts,
                                            highlightedCode = highlightedOrderCode,
                                            onConsumeHighlight = { highlightedOrderCode = null },
                                            onToggleOrderAlerts = { enabled ->
                                                storeViewModel.setOrderAlertsEnabled(enabled)
                                                if (enabled && !hasNotificationPermission) {
                                                    requestNotificationPermission()
                                                }
                                            },
                                            onRequestNotificationPermission = requestNotificationPermission,
                                            onTestOrderAlert = {
                                                if (!hasNotificationPermission) {
                                                    requestNotificationPermission()
                                                } else {
                                                    val sent = OrderNotificationHelper.notifyTestOrderAlert(
                                                        context = context,
                                                        latestOrder = orderHistory.firstOrNull(),
                                                        storeName = storeConfig.name
                                                    )
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            if (sent) "Alerta de prueba enviada ✓" else "Activa las notificaciones del sistema en Ajustes"
                                                        )
                                                    }
                                                }
                                            },
                                            onMarkAlertRead = storeViewModel::markOrderAlertRead,
                                            onMarkAllAlertsRead = storeViewModel::markAllOrderAlertsRead,
                                            onClearAlerts = storeViewModel::clearOrderStatusAlerts,
                                            onCopyToast = {
                                                scope.launch { snackbarHostState.showSnackbar("Código copiado ✓") }
                                            },
                                            onReorder = { order ->
                                                if (commerceViewModel.reorderFromOrder(order)) {
                                                    showCartSheet = true
                                                }
                                            },
                                            onExploreCatalog = { activeDestination = AppDestination.STORE }
                                        )
                                    }

                                    AppDestination.ADMIN -> {
                                        if (!isPinUnlocked) {
                                            val cfgPinLength = ((adminConfigState as? UiState.Success)?.data?.adminPin?.length ?: 4)
                                                .coerceIn(4, 12)
                                            AdminPinLockScreen(
                                                userEmail = currentUser?.email,
                                                expectedPinLength = cfgPinLength,
                                                onVerifyPin = commerceViewModel::verifyPin,
                                                onSignOutClick = {
                                                    pendingWhatsAppOrderLogger = null
                                                    pendingCloudReviewSaver = null
                                                    pendingCloudAddToCart = null
                                                    pendingCloudDecrementCart = null
                                                    pendingCloudRemoveCart = null
                                                    signOut(
                                                        credentialManager = credentialManager,
                                                        scope = scope,
                                                        onSignOutComplete = {
                                                            if (publicConfigState != null) {
                                                                storeViewModel.clearUserSessionState()
                                                            } else {
                                                                storeViewModel.resetToDefaultSeed()
                                                            }
                                                            activeDestination = AppDestination.STORE
                                                        }
                                                    )
                                                },
                                                onBackToStore = { activeDestination = AppDestination.STORE }
                                            )
                                        } else {
                                            AdminShellScreen(
                                                storeConfigState = adminConfigState,
                                                productsState = adminProductsState,
                                                salesState = adminSalesState,
                                                expensesState = adminExpensesState,
                                                discountsState = adminDiscountsState,
                                                reviewsState = adminReviewsState,
                                                realtimeState = realtimeState,
                                                metrics = metrics,
                                                selectedPeriod = selectedPeriod,
                                                themePreference = themePref,
                                                isDarkActive = isDarkActive,
                                                lowStockAlertsEnabled = lowStockAlertsEnabled,
                                                hasNotificationPermission = hasNotificationPermission,
                                                onSelectTheme = storeViewModel::setThemePreference,
                                                onSelectPeriod = commerceViewModel::selectPeriod,
                                                onToggleLowStockAlerts = { enabled ->
                                                    storeViewModel.setLowStockAlertsEnabled(enabled)
                                                    if (enabled && !hasNotificationPermission) {
                                                        requestNotificationPermission()
                                                    }
                                                },
                                                onRequestNotificationPermission = requestNotificationPermission,
                                                onTriggerLowStockCheck = {
                                                    if (!hasNotificationPermission) {
                                                        requestNotificationPermission()
                                                    } else {
                                                        commerceViewModel.triggerLowStockNotificationCheck()
                                                    }
                                                },
                                                onRestockProduct = commerceViewModel::restockProduct,
                                                onDeleteReview = commerceViewModel::deleteReview,
                                                onSaveStoreConfig = commerceViewModel::saveStoreConfig,
                                                onAddProduct = commerceViewModel::addProduct,
                                                onUpdateProduct = commerceViewModel::updateProduct,
                                                onDeleteProduct = commerceViewModel::deleteProduct,
                                                onAddSale = commerceViewModel::addSale,
                                                onUpdateSale = commerceViewModel::updateSale,
                                                onUpdateSaleStatus = commerceViewModel::updateSaleStatus,
                                                onDeleteSale = commerceViewModel::deleteSale,
                                                onAddExpense = commerceViewModel::addExpense,
                                                onDeleteExpense = commerceViewModel::deleteExpense,
                                                onAddDiscount = commerceViewModel::addDiscount,
                                                onUpdateDiscount = commerceViewModel::updateDiscount,
                                                onToggleDiscount = commerceViewModel::toggleDiscount,
                                                onDeleteDiscount = commerceViewModel::deleteDiscount,
                                                onPublishCatalog = commerceViewModel::publishCatalogToAllDevices,
                                                onRetrySync = commerceViewModel::retryInitialSync,
                                                onLockPin = commerceViewModel::lockPin,
                                                onSignOut = {
                                                    pendingWhatsAppOrderLogger = null
                                                    pendingCloudReviewSaver = null
                                                    pendingCloudAddToCart = null
                                                    pendingCloudDecrementCart = null
                                                    pendingCloudRemoveCart = null
                                                    signOut(
                                                        credentialManager = credentialManager,
                                                        scope = scope,
                                                        onSignOutComplete = {
                                                            if (publicConfigState != null) {
                                                                storeViewModel.clearUserSessionState()
                                                            } else {
                                                                storeViewModel.resetToDefaultSeed()
                                                            }
                                                            activeDestination = AppDestination.STORE
                                                        }
                                                    )
                                                },
                                                onBackToStore = { activeDestination = AppDestination.STORE }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LaunchedEffect(Unit) {
                            pendingWhatsAppOrderLogger = null
                            pendingCloudReviewSaver = null
                            pendingCloudAddToCart = null
                            pendingCloudDecrementCart = null
                            pendingCloudRemoveCart = null
                        }
                        AnimatedContent(
                            targetState = activeDestination,
                            transitionSpec = {
                                directionalScreenTransition(isForward = targetState.ordinal >= initialState.ordinal)
                            },
                            label = "guest_destination_anim"
                        ) { dest ->
                            when (dest) {
                                AppDestination.STORE -> {
                                    StorefrontScreen(
                                        storeConfig = storeConfig,
                                        products = products,
                                        ratingSummaries = ratingSummaries,
                                        categories = categories,
                                        categoryCounts = categoryCounts,
                                        selectedCategory = selectedCategory,
                                        searchQuery = searchQuery,
                                        favorites = favorites,
                                        onlyFavorites = onlyFavorites,
                                        onlyOffers = onlyOffers,
                                        sortOrder = sortOrder,
                                        promoHidden = promoHidden,
                                        onDismissPromo = storeViewModel::dismissPromo,
                                        onSearchChange = storeViewModel::onSearchChange,
                                        onCategorySelect = storeViewModel::onCategorySelect,
                                        onToggleOnlyFavorites = storeViewModel::toggleOnlyFavorites,
                                        onToggleOnlyOffers = storeViewModel::toggleOnlyOffers,
                                        onSortOrderChange = storeViewModel::onSortOrderChange,
                                        onClearFilters = storeViewModel::clearCatalogFilters,
                                        onToggleFavorite = storeViewModel::toggleFavorite,
                                        onAddToCart = { storeViewModel.addToCart(it, 1) },
                                        onOpenProductDetail = { prod ->
                                            storeViewModel.markViewed(prod.id)
                                            selectedProductForDetail = prod
                                        },
                                        onOpenTrackOrder = { activeDestination = AppDestination.ORDERS },
                                        onOpenAdmin = { activeDestination = AppDestination.ADMIN }
                                    )
                                }

                                AppDestination.ORDERS -> {
                                    CustomerOrdersScreen(
                                        storeConfig = storeConfig,
                                        orders = orderHistory,
                                        remoteTrackedOrders = remoteTrackedOrders,
                                        orderAlertsEnabled = orderAlertsEnabled,
                                        hasNotificationPermission = hasNotificationPermission,
                                        orderStatusAlerts = orderStatusAlerts,
                                        highlightedCode = highlightedOrderCode,
                                        onConsumeHighlight = { highlightedOrderCode = null },
                                        onToggleOrderAlerts = { enabled ->
                                            storeViewModel.setOrderAlertsEnabled(enabled)
                                            if (enabled && !hasNotificationPermission) {
                                                requestNotificationPermission()
                                            }
                                        },
                                        onRequestNotificationPermission = requestNotificationPermission,
                                        onTestOrderAlert = {
                                            if (!hasNotificationPermission) {
                                                requestNotificationPermission()
                                            } else {
                                                val sent = OrderNotificationHelper.notifyTestOrderAlert(
                                                    context = context,
                                                    latestOrder = orderHistory.firstOrNull(),
                                                    storeName = storeConfig.name
                                                )
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        if (sent) "Alerta de prueba enviada ✓" else "Activa las notificaciones del sistema en Ajustes"
                                                    )
                                                }
                                            }
                                        },
                                        onMarkAlertRead = storeViewModel::markOrderAlertRead,
                                        onMarkAllAlertsRead = storeViewModel::markAllOrderAlertsRead,
                                        onClearAlerts = storeViewModel::clearOrderStatusAlerts,
                                        onCopyToast = {
                                            scope.launch { snackbarHostState.showSnackbar("Código copiado ✓") }
                                        },
                                        onReorder = { order ->
                                            if (storeViewModel.reorderFromOrder(order)) {
                                                showCartSheet = true
                                            }
                                        },
                                        onExploreCatalog = { activeDestination = AppDestination.STORE }
                                    )
                                }

                                AppDestination.ADMIN -> {
                                    AdminGoogleAuthGateScreen(
                                        onAuthSuccess = { },
                                        onBackToStore = { activeDestination = AppDestination.STORE }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedProductForDetail?.let { detailProd ->
        val productReviews = remember(allReviews, detailProd.id) {
            allReviews.filter { it.productId == detailProd.id }
        }
        ProductQuickViewDialog(
            product = detailProd,
            allProducts = allProducts,
            recentlyViewedIds = recentlyViewedIds,
            reviews = productReviews,
            isFavorite = favorites.contains(detailProd.id),
            defaultAuthorName = lastOrder?.name.orEmpty(),
            storeName = storeConfig.name,
            onLinkCopied = {
                scope.launch { snackbarHostState.showSnackbar("Enlace del producto copiado ✓") }
            },
            onToggleFavorite = { storeViewModel.toggleFavorite(detailProd.id) },
            onSubmitReview = { author, rating, comment ->
                storeViewModel.submitReview(
                    productId = detailProd.id,
                    authorName = author,
                    rating = rating,
                    comment = comment,
                    verifiedPurchase = lastOrder != null,
                    onCloudPersist = pendingCloudReviewSaver
                )
            },
            onDismiss = { selectedProductForDetail = null },
            onAddToCart = { prod, qty ->
                (pendingCloudAddToCart ?: storeViewModel::addToCart)(prod, qty)
            },
            onSelectProduct = { nextProd ->
                storeViewModel.markViewed(nextProd.id)
                selectedProductForDetail = nextProd
            }
        )
    }

    if (showCartSheet) {
        CartBottomSheet(
            summary = cartSummary,
            storeConfig = storeConfig,
            availableCoupons = availableCartCoupons,
            couponFeedback = couponFeedback,
            onDismissCouponFeedback = storeViewModel::clearCouponFeedback,
            isCloudSynced = currentUser != null,
            onDismiss = {
                storeViewModel.clearCouponFeedback()
                showCartSheet = false
            },
            onIncrement = { prod ->
                (pendingCloudAddToCart ?: storeViewModel::addToCart)(prod, 1)
            },
            onDecrement = { prodId ->
                (pendingCloudDecrementCart ?: storeViewModel::decrementCartItem)(prodId)
            },
            onRemove = { prodId ->
                (pendingCloudRemoveCart ?: storeViewModel::removeCartItem)(prodId)
            },
            onApplyCode = storeViewModel::applyDiscountCode,
            onClearCode = storeViewModel::clearDiscountCode,
            onProceedCheckout = {
                showCartSheet = false
                showCheckoutSheet = true
            }
        )
    }

    if (showCheckoutSheet) {
        CheckoutBottomSheet(
            summary = cartSummary,
            storeConfig = storeConfig,
            lastOrder = lastOrder,
            onDismiss = { showCheckoutSheet = false },
            onOrderSubmitted = { order ->
                pendingWhatsAppOrderLogger?.invoke(
                    order.code,
                    order.name,
                    cartSummary.items,
                    order.total,
                    cartSummary.costTotal,
                    cartSummary.appliedCode
                )
                storeViewModel.completeOrder(order)
                showCheckoutSheet = false
                confirmedOrder = order
            }
        )
    }

    confirmedOrder?.let { order ->
        OrderConfirmationDialog(
            order = order,
            showNotificationOptIn = orderAlertsEnabled && !hasNotificationPermission,
            onEnableOrderNotifications = requestNotificationPermission,
            onCopyToast = {
                scope.launch { snackbarHostState.showSnackbar("Código copiado ✓") }
            },
            onTrackOrder = {
                highlightedOrderCode = order.code
                confirmedOrder = null
                activeDestination = AppDestination.ORDERS
            },
            onDismiss = { confirmedOrder = null }
        )
    }
}
