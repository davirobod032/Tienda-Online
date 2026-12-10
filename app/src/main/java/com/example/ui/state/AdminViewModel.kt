package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalPrefsRepository
import com.example.data.model.CartItem
import com.example.data.model.Discount
import com.example.data.model.Expense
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class AdminPeriod(val label: String, val subtitle: String) {
    HOY("Hoy", "hoy"),
    SEMANA("7 días", "últimos 7 días"),
    MES("Mes", "este mes"),
    TODO("Todo", "todo el tiempo")
}

data class DailyChartPoint(
    val isoDate: String,
    val label: String,
    val total: Long,
    val expensesTotal: Long = 0L
) {
    val net: Long get() = total - expensesTotal
}

data class WeeklyPerformancePoint(
    val weekKey: String,
    val label: String,
    val rangeLabel: String,
    val salesTotal: Long,
    val expensesTotal: Long,
    val productCostTotal: Long,
    val orderCount: Int
) {
    val netProfit: Long get() = salesTotal - productCostTotal - expensesTotal
    val operatingBalance: Long get() = salesTotal - expensesTotal
}

data class CategoryExpenseSummary(
    val category: String,
    val total: Long,
    val ratio: Float
)

data class TopProductSummary(
    val name: String,
    val revenue: Long
)

data class AdminDashboardMetrics(
    val revenue: Long = 0L,
    val productCost: Long = 0L,
    val expensesTotal: Long = 0L,
    val netProfit: Long = 0L,
    val orderCount: Int = 0,
    val pendingCount: Int = 0,
    val averageTicket: Long = 0L,
    val marginPercent: Int = 0,
    val lowStockProducts: List<Product> = emptyList(),
    val dailyChart: List<DailyChartPoint> = emptyList(),
    val weeklyChart: List<WeeklyPerformancePoint> = emptyList(),
    val expensesByCategory: List<CategoryExpenseSummary> = emptyList(),
    val topProducts: List<TopProductSummary> = emptyList(),
    val recentSales: List<Sale> = emptyList()
)

data class LowStockAlertEvent(
    val newlyLowProducts: List<Product>,
    val allLowProducts: List<Product>,
    val threshold: Long,
    val isInitialSync: Boolean
)

class AdminViewModel(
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
            repository.observeReviews(currentUserId)
                .map<List<ProductReview>, UiState<List<ProductReview>>> { UiState.Success(it) }
                .catch { emit(unwrapFirestoreError(it, "No se pudieron cargar las reseñas")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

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

        val chartPoints = buildLast14DaysChart(saleList, expList)
        val weeklyChartPoints = buildLast8WeeksChart(saleList, expList)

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
            weeklyChart = weeklyChartPoints,
            expensesByCategory = expByCat,
            topProducts = topProducts,
            recentSales = recent
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AdminDashboardMetrics())

    init {
        ensureInitialSeed()
        observeRealTimeLowStockAlerts()
    }

    private fun ensureInitialSeed() {
        viewModelScope.launch {
            repository.ensureSeeded(currentUserId)
                .onSuccess {
                    if (prefs?.hasSeededReviewsForUid(currentUserId) != true) {
                        repository.ensureReviewsSeeded(currentUserId)
                            .onSuccess { prefs?.markReviewsSeededForUid(currentUserId) }
                    }
                }
                .onFailure { _messages.tryEmit("Error sincronizando datos iniciales: ${it.localizedMessage}") }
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
        ensureInitialSeed()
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
                .onSuccess { _messages.tryEmit("Producto eliminado") }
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
        costTotal: Long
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
                .onSuccess { _messages.tryEmit("Código creado ✓") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al crear código") }
        }
    }

    fun toggleDiscount(discountId: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleDiscount(currentUserId, discountId, active)
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al actualizar código") }
        }
    }

    fun deleteDiscount(discountId: String) {
        viewModelScope.launch {
            repository.deleteDiscount(currentUserId, discountId)
                .onSuccess { _messages.tryEmit("Código eliminado") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Error al eliminar código") }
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

    private fun buildLast14DaysChart(
        allSales: List<Sale>,
        allExpenses: List<Expense>
    ): List<DailyChartPoint> {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("d/M", Locale.US)
        val salesByDate = allSales
            .filter { it.statusEnum != SaleStatus.CANCELADO }
            .groupBy { it.date }
            .mapValues { (_, list) -> list.sumOf { it.total } }
        val expensesByDate = allExpenses
            .groupBy { it.date }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        return (13 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val iso = isoFmt.format(cal.time)
            DailyChartPoint(
                isoDate = iso,
                label = labelFmt.format(cal.time),
                total = salesByDate[iso] ?: 0L,
                expensesTotal = expensesByDate[iso] ?: 0L
            )
        }
    }

    private fun buildLast8WeeksChart(
        allSales: List<Sale>,
        allExpenses: List<Expense>
    ): List<WeeklyPerformancePoint> {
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

        return (7 downTo 0).map { weeksAgo ->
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
        const val TAG = "AdminViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
