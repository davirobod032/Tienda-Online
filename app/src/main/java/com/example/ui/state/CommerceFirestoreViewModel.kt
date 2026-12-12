package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalPrefsRepository
import com.example.data.model.CartItem
import com.example.data.model.CloudCartItem
import com.example.data.model.Discount
import com.example.data.model.Expense
import com.example.data.model.LastOrder
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.Sale
import com.example.data.model.SaleStatus
import com.example.data.model.StoreConfig
import com.example.data.remote.MerchantRepository
import com.example.util.todayIsoDate
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CommerceFirestoreViewModel(
    private val repository: MerchantRepository,
    private val currentUserId: String,
    private val prefs: LocalPrefsRepository? = null
) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(AdminPeriod.TODO)
    val selectedPeriod: StateFlow<AdminPeriod> = _selectedPeriod.asStateFlow()

    private val _isPinUnlocked = MutableStateFlow(false)
    val isPinUnlocked: StateFlow<Boolean> = _isPinUnlocked.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val _lowStockAlerts = MutableSharedFlow<LowStockAlertEvent>(extraBufferCapacity = 8)
    val lowStockAlerts = _lowStockAlerts.asSharedFlow()

    private val syncTrigger = MutableStateFlow(0)

    private val lastNotifiedStocks = mutableMapOf<String, Long>()
    private var hasInitializedStockMonitor = false

    @OptIn(ExperimentalCoroutinesApi::class)
    val storeConfig: StateFlow<UiState<StoreConfig>> = syncTrigger
        .flatMapLatest {
            repository.observeStoreConfig(currentUserId)
                .map<StoreConfig, UiState<StoreConfig>> { UiState.Success(it) }
                .catch { emit(unwrapFirestoreError(it, "No se pudo cargar la configuración")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<UiState<List<Product>>> = syncTrigger
        .flatMapLatest {
            repository.observeProducts(currentUserId)
                .map<List<Product>, UiState<List<Product>>> { UiState.Success(it) }
                .catch { emit(unwrapFirestoreError(it, "No se pudo cargar el catálogo")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val cart: StateFlow<UiState<List<CloudCartItem>>> = syncTrigger
        .flatMapLatest {
            repository.observeCart(currentUserId)
                .map<List<CloudCartItem>, UiState<List<CloudCartItem>>> { UiState.Success(it) }
                .catch { emit(unwrapFirestoreError(it, "No se pudo sincronizar el carrito")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val cartMap: StateFlow<Map<String, Int>> = cart
        .map { state ->
            (state as? UiState.Success)?.data
                ?.associate { it.productId to it.quantity.toInt().coerceIn(1, 999) }
                ?: emptyMap()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    @OptIn(ExperimentalCoroutinesApi::class)
    val sales: StateFlow<UiState<List<Sale>>> = syncTrigger
        .flatMapLatest {
            repository.observeSales(currentUserId)
                .map<List<Sale>, UiState<List<Sale>>> { UiState.Success(it) }
                .catch { emit(unwrapFirestoreError(it, "No se pudieron cargar las ventas")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val expenses: StateFlow<UiState<List<Expense>>> = syncTrigger
        .flatMapLatest {
            repository.observeExpenses(currentUserId)
                .map<List<Expense>, UiState<List<Expense>>> { UiState.Success(it) }
                .catch { emit(unwrapFirestoreError(it, "No se pudieron cargar los gastos")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val discounts: StateFlow<UiState<List<Discount>>> = syncTrigger
        .flatMapLatest {
            repository.observeDiscounts(currentUserId)
                .map<List<Discount>, UiState<List<Discount>>> { UiState.Success(it) }
                .catch { emit(unwrapFirestoreError(it, "No se pudieron cargar los cupones")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val reviews: StateFlow<UiState<List<ProductReview>>> = syncTrigger
        .flatMapLatest {
            combine(
                repository.observeReviews(currentUserId),
                repository.observePublicReviews()
            ) { privateList, publicList ->
                (publicList + privateList)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
                .map<List<ProductReview>, UiState<List<ProductReview>>> { UiState.Success(it) }
                .catch { emit(unwrapFirestoreError(it, "No se pudieron cargar las reseñas")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val realtimeState: StateFlow<CommerceRealtimeState> = combine(
        products,
        cart,
        sales,
        expenses
    ) { prodState, cartState, saleState, expState ->
        val prodList = (prodState as? UiState.Success)?.data.orEmpty()
        val cartList = (cartState as? UiState.Success)?.data.orEmpty()
        val saleList = (saleState as? UiState.Success)?.data.orEmpty()
        val expList = (expState as? UiState.Success)?.data.orEmpty()

        val firstErr = listOf(prodState, cartState, saleState, expState)
            .filterIsInstance<UiState.Error>()
            .firstOrNull()
        val loading = listOf(prodState, cartState, saleState, expState)
            .any { it is UiState.Loading }

        CommerceRealtimeState(
            productsCount = prodList.size,
            cartUnitsCount = cartList.sumOf { it.quantity.toInt().coerceAtLeast(0) },
            salesCount = saleList.size,
            expensesCount = expList.size,
            isSyncing = loading,
            errorMessage = firstErr?.message
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CommerceRealtimeState())

    val dashboardMetrics: StateFlow<AdminDashboardMetrics> = combine(
        storeConfig,
        products,
        sales,
        expenses,
        _selectedPeriod
    ) { cfgState, prodState, saleState, expState, period ->
        val cfg = (cfgState as? UiState.Success)?.data ?: StoreConfig()
        val prodList = (prodState as? UiState.Success)?.data.orEmpty()
        val saleList = (saleState as? UiState.Success)?.data.orEmpty()
        val expList = (expState as? UiState.Success)?.data.orEmpty()

        val validSales = saleList.filter {
            it.statusEnum != SaleStatus.CANCELADO && isInPeriod(it.date, period)
        }
        val periodExpenses = expList.filter { isInPeriod(it.date, period) }

        val revenue = validSales.sumOf { it.total }
        val productCost = validSales.sumOf { it.cost }
        val expTotal = periodExpenses.sumOf { it.amount }
        val netProfit = revenue - productCost - expTotal
        val pendingCount = saleList.count {
            it.statusEnum == SaleStatus.PENDIENTE && isInPeriod(it.date, period)
        }
        val avgTicket = if (validSales.isNotEmpty()) revenue / validSales.size else 0L
        val marginPct = if (revenue > 0L) ((netProfit.toDouble() / revenue.toDouble()) * 100.0).toInt() else 0

        val lowStock = prodList.filter { it.stock != null && it.stock <= cfg.lowStock }

        val dailyHistory30 = buildDailyHistoryChart(saleList, expList, days = 30)
        val chartPoints = dailyHistory30.takeLast(14)
        val weeklyTrends12 = buildLastWeeksChart(saleList, expList, weeks = 12)
        val weeklyChartPoints = weeklyTrends12.takeLast(8)

        val expByCatMap = periodExpenses.groupBy { it.category }.mapValues { (_, list) ->
            list.sumOf { it.amount }
        }
        val maxCat = (expByCatMap.values.maxOrNull() ?: 1L).coerceAtLeast(1L)
        val expByCat = expByCatMap.entries
            .sortedByDescending { it.value }
            .map { CategoryExpenseSummary(it.key, it.value, (it.value.toFloat() / maxCat.toFloat()).coerceIn(0f, 1f)) }

        val topProducts = validSales
            .groupBy { it.productName }
            .map { (name, items) -> TopProductSummary(name, items.sumOf { it.total }) }
            .sortedByDescending { it.revenue }
            .take(5)

        val recent = saleList
            .filter { isInPeriod(it.date, period) }
            .sortedByDescending { it.date }
            .take(5)

        AdminDashboardMetrics(
            revenue = revenue,
            productCost = productCost,
            expensesTotal = expTotal,
            netProfit = netProfit,
            orderCount = validSales.size,
            pendingCount = pendingCount,
            averageTicket = avgTicket,
            marginPercent = marginPct,
            lowStockProducts = lowStock,
            dailyChart = chartPoints,
            dailySalesHistory = dailyHistory30,
            weeklyChart = weeklyChartPoints,
            weeklySalesTrends = weeklyTrends12,
            expensesByCategory = expByCat,
            topProducts = topProducts,
            recentSales = recent
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AdminDashboardMetrics())

    init {
        ensureInitialSeedAndCartMerge()
        observeRealTimeLowStockAlerts()
    }

    private fun ensureInitialSeedAndCartMerge() {
        viewModelScope.launch {
            repository.ensureSeeded(currentUserId)
                .onSuccess {
                    if (prefs?.hasSeededReviewsForUid(currentUserId) != true) {
                        repository.ensureReviewsSeeded(currentUserId)
                            .onSuccess { prefs?.markReviewsSeededForUid(currentUserId) }
                    }
                    repository.publishCatalogToPublicStorefront(currentUserId, overwriteExisting = false)
                }
                .onFailure { _messages.tryEmit("Error sincronizando datos iniciales: ${it.localizedMessage}") }

            if (prefs != null) {
                val guestCart = prefs.cart.first()
                if (guestCart.isNotEmpty()) {
                    repository.mergeGuestCartToCloud(currentUserId, guestCart)
                        .onSuccess { prefs.saveCart(emptyMap()) }
                }
            }
        }
    }

    private fun observeRealTimeLowStockAlerts() {
        viewModelScope.launch {
            combine(storeConfig, products) { cfgState, prodState ->
                val cfg = (cfgState as? UiState.Success)?.data
                val prods = (prodState as? UiState.Success)?.data
                if (cfg != null && prods != null) cfg to prods else null
            }
                .distinctUntilChanged()
                .collect { pair ->
                    val (cfg, prods) = pair ?: return@collect
                    val lowNow = prods
                        .filter { it.stock != null && it.stock <= cfg.lowStock }
                        .sortedBy { it.stock ?: Long.MAX_VALUE }

                    val triggered = lowNow.filter { p ->
                        val qty = p.stock ?: 0L
                        lastNotifiedStocks[p.id] != qty
                    }
                    val hadLowBefore = lastNotifiedStocks.isNotEmpty()
                    lastNotifiedStocks.clear()
                    lowNow.forEach { p ->
                        lastNotifiedStocks[p.id] = p.stock ?: 0L
                    }

                    val initial = !hasInitializedStockMonitor
                    hasInitializedStockMonitor = true

                    if (triggered.isNotEmpty() || (!initial && hadLowBefore && lowNow.isEmpty())) {
                        _lowStockAlerts.tryEmit(
                            LowStockAlertEvent(
                                newlyLowProducts = triggered,
                                allLowProducts = lowNow,
                                threshold = cfg.lowStock,
                                isInitialSync = initial
                            )
                        )
                    }
                }
        }
    }

    fun retryInitialSync() {
        syncTrigger.value += 1
        ensureInitialSeedAndCartMerge()
    }

    fun publishCatalogToAllDevices() {
        viewModelScope.launch {
            repository.publishCatalogToPublicStorefront(currentUserId, overwriteExisting = true)
                .onSuccess { count ->
                    val suffix = if (count > 0) " ($count elementos)" else ""
                    _messages.tryEmit("Tienda sincronizada en todos los dispositivos$suffix ✓")
                }
                .onFailure {
                    _messages.tryEmit("Solo el administrador principal puede publicar en la tienda global")
                }
        }
    }

    fun selectPeriod(period: AdminPeriod) {
        _selectedPeriod.value = period
    }

    fun verifyPin(inputPin: String): Boolean {
        val expected = (storeConfig.value as? UiState.Success)?.data?.adminPin ?: "2398"
        val valid = inputPin.trim() == expected
        if (valid) _isPinUnlocked.value = true
        return valid
    }

    fun lockPin() {
        _isPinUnlocked.value = false
    }

    fun addToCart(product: Product, quantity: Int = 1) {
        if (product.id.isBlank() || quantity <= 0) return
        val currentQty = cartMap.value[product.id] ?: 0
        val maxStock = product.stock ?: Long.MAX_VALUE
        if (currentQty + quantity > maxStock) {
            _messages.tryEmit("Solo hay $maxStock unidades disponibles")
            return
        }
        val targetQty = (currentQty + quantity).coerceIn(1, 999)
        viewModelScope.launch {
            repository.setCartItemQuantity(currentUserId, product.id, targetQty)
                .onSuccess { _messages.tryEmit("Agregado al carrito ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al actualizar carrito") }
        }
    }

    fun decrementCartItem(productId: String) {
        val currentQty = cartMap.value[productId] ?: 0
        val nextQty = currentQty - 1
        viewModelScope.launch {
            if (nextQty <= 0) {
                repository.removeCartItem(currentUserId, productId)
            } else {
                repository.setCartItemQuantity(currentUserId, productId, nextQty)
            }.onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al actualizar carrito") }
        }
    }

    fun removeCartItem(productId: String) {
        viewModelScope.launch {
            repository.removeCartItem(currentUserId, productId)
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al quitar del carrito") }
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            repository.clearCart(currentUserId)
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al vaciar carrito") }
        }
    }

    fun reorderFromOrder(order: LastOrder): Boolean {
        if (order.items.isEmpty()) {
            _messages.tryEmit("Este pedido no tiene detalle de productos para repetir")
            return false
        }
        val catalog = (products.value as? UiState.Success)?.data ?: return false
        val currentMap = cartMap.value.toMutableMap()
        val updates = mutableMapOf<String, Int>()
        var addedUnits = 0
        order.items.forEach { snapshot ->
            val product = catalog.firstOrNull {
                (snapshot.productId.isNotBlank() && it.id == snapshot.productId) ||
                    it.name.equals(snapshot.productName, ignoreCase = true)
            } ?: return@forEach
            if (product.isOutOfStock) return@forEach
            val existing = currentMap[product.id] ?: 0
            val maxStock = product.stock?.toInt() ?: Int.MAX_VALUE
            val room = (maxStock - existing).coerceAtLeast(0)
            val addQty = minOf(snapshot.quantity, room)
            if (addQty > 0) {
                val next = (existing + addQty).coerceIn(1, 999)
                currentMap[product.id] = next
                updates[product.id] = next
                addedUnits += addQty
            }
        }
        if (addedUnits <= 0 || updates.isEmpty()) {
            _messages.tryEmit("Los productos de ${order.code} están agotados o ya no están en catálogo")
            return false
        }
        viewModelScope.launch {
            updates.forEach { (productId, targetQty) ->
                repository.setCartItemQuantity(currentUserId, productId, targetQty)
            }
            _messages.tryEmit("Agregamos $addedUnits prod. de ${order.code} al carrito ✓")
        }
        return true
    }

    fun saveStoreConfig(config: StoreConfig) {
        viewModelScope.launch {
            repository.saveStoreConfig(currentUserId, config)
                .onSuccess { _messages.tryEmit("Datos de la tienda guardados ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al guardar tienda") }
        }
    }

    fun addProduct(product: Product) {
        viewModelScope.launch {
            repository.addProduct(currentUserId, product)
                .onSuccess { _messages.tryEmit("Producto agregado ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al agregar producto") }
        }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            repository.updateProduct(currentUserId, product)
                .onSuccess { _messages.tryEmit("Producto actualizado ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al actualizar producto") }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(currentUserId, productId)
                .onSuccess {
                    repository.removeCartItem(currentUserId, productId)
                    _messages.tryEmit("Producto eliminado")
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al eliminar producto") }
        }
    }

    fun restockProduct(productId: String, addUnits: Long = 10L) {
        viewModelScope.launch {
            repository.restockProduct(currentUserId, productId, addUnits)
                .onSuccess { newStock -> _messages.tryEmit("Inventario repuesto: ahora $newStock u. ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al reponer stock") }
        }
    }

    fun triggerLowStockNotificationCheck() {
        val cfg = (storeConfig.value as? UiState.Success)?.data ?: StoreConfig()
        val lowNow = dashboardMetrics.value.lowStockProducts
        if (lowNow.isEmpty()) {
            _messages.tryEmit("Todo el inventario está por encima de ${cfg.lowStock} u. ✓")
            return
        }
        _lowStockAlerts.tryEmit(
            LowStockAlertEvent(
                newlyLowProducts = lowNow,
                allLowProducts = lowNow,
                threshold = cfg.lowStock,
                isInitialSync = false
            )
        )
    }

    fun addSale(sale: Sale) {
        viewModelScope.launch {
            repository.addSale(currentUserId, sale)
                .onSuccess { _messages.tryEmit("Venta registrada ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al registrar venta") }
        }
    }

    fun logWhatsAppOrder(
        trackingCode: String,
        customerName: String,
        items: List<CartItem>,
        total: Long,
        costTotal: Long,
        appliedCode: String? = null
    ) {
        if (items.isEmpty()) return
        val summaryName = if (items.size == 1) {
            items.first().product.name
        } else {
            "${items.first().product.name} +${items.size - 1}"
        }
        val totalQty = items.sumOf { it.quantity }.toLong().coerceAtLeast(1L)
        viewModelScope.launch {
            repository.addSale(
                currentUserId,
                Sale(
                    date = todayIsoDate(),
                    productName = summaryName,
                    qty = totalQty,
                    total = total,
                    cost = costTotal,
                    customer = customerName,
                    tracking = trackingCode,
                    status = SaleStatus.PENDIENTE.wireValue
                )
            )
            repository.decrementStockBatch(currentUserId, items)
            if (!appliedCode.isNullOrBlank()) {
                repository.incrementDiscountUsage(currentUserId, appliedCode)
            }
            repository.clearCart(currentUserId)
        }
    }

    fun updateSale(sale: Sale) {
        viewModelScope.launch {
            repository.updateSale(currentUserId, sale)
                .onSuccess { _messages.tryEmit("Venta actualizada ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al actualizar venta") }
        }
    }

    fun updateSaleStatus(saleId: String, status: SaleStatus) {
        viewModelScope.launch {
            repository.updateSaleStatus(currentUserId, saleId, status)
                .onSuccess { _messages.tryEmit("Estado actualizado a ${status.label} ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al cambiar estado") }
        }
    }

    fun deleteSale(saleId: String) {
        viewModelScope.launch {
            repository.deleteSale(currentUserId, saleId)
                .onSuccess { _messages.tryEmit("Venta eliminada") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al eliminar venta") }
        }
    }

    fun addExpense(expense: Expense) {
        viewModelScope.launch {
            repository.addExpense(currentUserId, expense)
                .onSuccess { _messages.tryEmit("Gasto registrado ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al registrar gasto") }
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(currentUserId, expenseId)
                .onSuccess { _messages.tryEmit("Gasto eliminado") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al eliminar gasto") }
        }
    }

    fun addDiscount(discount: Discount) {
        viewModelScope.launch {
            repository.addDiscount(currentUserId, discount)
                .onSuccess { _messages.tryEmit("Cupón ${discount.code.trim().uppercase()} creado ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al crear cupón") }
        }
    }

    fun updateDiscount(discount: Discount) {
        viewModelScope.launch {
            repository.updateDiscount(currentUserId, discount)
                .onSuccess { _messages.tryEmit("Cupón ${discount.code.trim().uppercase()} actualizado ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al actualizar cupón") }
        }
    }

    fun toggleDiscount(discountId: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleDiscount(currentUserId, discountId, active)
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al actualizar cupón") }
        }
    }

    fun deleteDiscount(discountId: String) {
        viewModelScope.launch {
            repository.deleteDiscount(currentUserId, discountId)
                .onSuccess { _messages.tryEmit("Cupón eliminado") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al eliminar cupón") }
        }
    }

    fun addReview(review: ProductReview) {
        viewModelScope.launch {
            repository.addReview(currentUserId, review)
                .onSuccess { _messages.tryEmit("¡Reseña publicada! ★") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al guardar reseña") }
        }
    }

    fun deleteReview(reviewId: String) {
        viewModelScope.launch {
            repository.deleteReview(currentUserId, reviewId)
                .onSuccess { _messages.tryEmit("Reseña eliminada") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al eliminar reseña") }
        }
    }

    private fun unwrapFirestoreError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error", root)
        return UiState.Error(root.localizedMessage ?: fallback)
    }

    private fun isInPeriod(isoDate: String, period: AdminPeriod): Boolean {
        if (period == AdminPeriod.TODO || isoDate.length != 10) return true
        val today = todayIsoDate()
        return when (period) {
            AdminPeriod.HOY -> isoDate == today
            AdminPeriod.SEMANA -> {
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }
                val startIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                isoDate >= startIso
            }
            AdminPeriod.MES -> isoDate.take(7) == today.take(7)
            AdminPeriod.TODO -> true
        }
    }

    private fun buildDailyHistoryChart(
        allSales: List<Sale>,
        allExpenses: List<Expense>,
        days: Int = 30
    ): List<DailyChartPoint> {
        val safeDays = days.coerceAtLeast(1)
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("d/M", Locale.US)
        val fullFmt = SimpleDateFormat("EEE d MMM", Locale.forLanguageTag("es-CO"))
        val salesByDate = allSales
            .filter { it.statusEnum != SaleStatus.CANCELADO }
            .groupBy { it.date }
        val expensesByDate = allExpenses
            .groupBy { it.date }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        return (safeDays - 1 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val iso = isoFmt.format(cal.time)
            val daySales = salesByDate[iso].orEmpty()
            val formattedFull = fullFmt.format(cal.time)
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.forLanguageTag("es-CO")) else it.toString() }
            DailyChartPoint(
                isoDate = iso,
                label = labelFmt.format(cal.time),
                fullLabel = if (daysAgo == 0) "Hoy · $formattedFull" else formattedFull,
                total = daySales.sumOf { it.total },
                expensesTotal = expensesByDate[iso] ?: 0L,
                orderCount = daySales.size,
                unitsSold = daySales.sumOf { it.qty.toInt().coerceAtLeast(0) }
            )
        }
    }

    private fun buildLastWeeksChart(
        allSales: List<Sale>,
        allExpenses: List<Expense>,
        weeks: Int = 8
    ): List<WeeklyPerformancePoint> {
        val safeWeeks = weeks.coerceAtLeast(1)
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val shortFmt = SimpleDateFormat("d/M", Locale.US)
        val validSales = allSales.filter { it.statusEnum != SaleStatus.CANCELADO && it.date.length == 10 }
        val validExpenses = allExpenses.filter { it.date.length == 10 }

        val currentMonday = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val dow = get(Calendar.DAY_OF_WEEK)
            val offsetFromMonday = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
            add(Calendar.DAY_OF_YEAR, offsetFromMonday)
        }

        return (safeWeeks - 1 downTo 0).map { weeksAgo ->
            val startCal = (currentMonday.clone() as Calendar).apply {
                add(Calendar.WEEK_OF_YEAR, -weeksAgo)
            }
            val endCal = (startCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 6)
            }
            val startIso = isoFmt.format(startCal.time)
            val endIso = isoFmt.format(endCal.time)

            val weekSales = validSales.filter { it.date in startIso..endIso }
            val weekExpenses = validExpenses.filter { it.date in startIso..endIso }

            WeeklyPerformancePoint(
                weekKey = startIso,
                label = if (weeksAgo == 0) "Actual" else shortFmt.format(startCal.time),
                rangeLabel = "${shortFmt.format(startCal.time)} – ${shortFmt.format(endCal.time)}",
                salesTotal = weekSales.sumOf { it.total },
                expensesTotal = weekExpenses.sumOf { it.amount },
                productCostTotal = weekSales.sumOf { it.cost },
                orderCount = weekSales.size
            )
        }
    }

    private companion object {
        const val TAG = "CommerceFirestoreVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
