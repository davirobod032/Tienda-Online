package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalPrefsRepository
import com.example.data.model.CartItem
import com.example.data.model.DefaultCatalogSeed
import com.example.data.model.Discount
import com.example.data.model.DiscountType
import com.example.data.model.LastOrder
import com.example.data.model.OrderLineSnapshot
import com.example.data.model.Product
import com.example.data.model.ProductRatingSummary
import com.example.data.model.ProductReview
import com.example.data.model.Sale
import com.example.data.model.StoreConfig
import com.example.ui.theme.ThemePreference
import com.example.util.formatCop
import com.example.util.todayIsoDate
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Normalizer

enum class ProductSortOrder(val label: String) {
    FEATURED("Destacados"),
    TOP_RATED("Mejor valorados"),
    PRICE_ASC("Menor precio"),
    PRICE_DESC("Mayor precio"),
    DISCOUNT("Mayor descuento")
}

private val COMBINING_MARKS_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()

private fun normalizeSearchText(input: String): String =
    Normalizer.normalize(input, Normalizer.Form.NFD)
        .replace(COMBINING_MARKS_REGEX, "")
        .lowercase()

data class CartSummary(
    val items: List<CartItem> = emptyList(),
    val totalCount: Int = 0,
    val subtotal: Long = 0L,
    val costTotal: Long = 0L,
    val discountAmount: Long = 0L,
    val appliedCode: String? = null,
    val discountMinUnmet: Boolean = false,
    val shippingCost: Long = 0L,
    val isFreeShipping: Boolean = false,
    val freeShippingRemaining: Long = 0L,
    val total: Long = 0L
)

class StoreViewModel(
    private val prefs: LocalPrefsRepository
) : ViewModel() {

    private val _storeConfig = MutableStateFlow(DefaultCatalogSeed.defaultStoreConfig)
    val storeConfig: StateFlow<StoreConfig> = _storeConfig.asStateFlow()

    private val _products = MutableStateFlow(DefaultCatalogSeed.defaultProducts)
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _discounts = MutableStateFlow(DefaultCatalogSeed.defaultDiscounts)
    val discounts: StateFlow<List<Discount>> = _discounts.asStateFlow()

    private val _cloudReviews = MutableStateFlow<List<ProductReview>?>(null)
    private val _liveSales = MutableStateFlow<List<Sale>?>(null)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Todos")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _onlyFavorites = MutableStateFlow(false)
    val onlyFavorites: StateFlow<Boolean> = _onlyFavorites.asStateFlow()

    private val _onlyOffers = MutableStateFlow(false)
    val onlyOffers: StateFlow<Boolean> = _onlyOffers.asStateFlow()

    private val _sortOrder = MutableStateFlow(ProductSortOrder.FEATURED)
    val sortOrder: StateFlow<ProductSortOrder> = _sortOrder.asStateFlow()

    private val _appliedCode = MutableStateFlow<String?>(null)
    val appliedCode: StateFlow<String?> = _appliedCode.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    val themePreference: StateFlow<ThemePreference> = prefs.themePreference
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemePreference.SYSTEM)

    val promoHidden: StateFlow<Boolean> = prefs.promoHidden
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val lowStockAlertsEnabled: StateFlow<Boolean> = prefs.lowStockAlertsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val cartMap: StateFlow<Map<String, Int>> = prefs.cart
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val favorites: StateFlow<Set<String>> = prefs.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val recentlyViewedIds: StateFlow<List<String>> = prefs.recentlyViewed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val lastOrder: StateFlow<LastOrder?> = prefs.lastOrder
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val orderHistory: StateFlow<List<LastOrder>> = combine(
        prefs.orderHistory,
        _liveSales
    ) { localOrders, liveSales ->
        if (liveSales.isNullOrEmpty()) {
            localOrders
        } else {
            localOrders.map { order ->
                val matched = liveSales.firstOrNull {
                    it.tracking.isNotBlank() && it.tracking.equals(order.code, ignoreCase = true)
                }
                if (matched != null) {
                    order.copy(
                        status = matched.statusEnum,
                        isLiveSynced = true
                    )
                } else {
                    order
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val remoteTrackedOrders: StateFlow<List<LastOrder>> = combine(
        orderHistory,
        _liveSales
    ) { localOrders, liveSales ->
        if (liveSales.isNullOrEmpty()) {
            emptyList()
        } else {
            val localCodes = localOrders.map { it.code.uppercase() }.toSet()
            liveSales
                .filter { it.tracking.isNotBlank() && !localCodes.contains(it.tracking.trim().uppercase()) }
                .map { sale ->
                    val safeQty = sale.qty.toInt().coerceAtLeast(1)
                    LastOrder(
                        code = sale.tracking.trim().uppercase(),
                        date = sale.date,
                        total = sale.total,
                        itemCount = safeQty,
                        name = sale.customer.ifBlank { "Cliente" },
                        phone = "",
                        address = "",
                        notes = "",
                        status = sale.statusEnum,
                        subtotal = sale.total,
                        items = listOf(
                            OrderLineSnapshot(
                                productName = sale.productName,
                                quantity = safeQty,
                                unitPrice = sale.total / safeQty
                            )
                        ),
                        isLiveSynced = true
                    )
                }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val categories: StateFlow<List<String>> = _products
        .combine(_selectedCategory) { list, _ ->
            listOf("Todos") + list.map { it.category.trim() }.filter { it.isNotBlank() }.distinct()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), listOf("Todos"))

    val categoryCounts: StateFlow<Map<String, Int>> = combine(_products, _searchQuery) { list, q ->
        val tokens = normalizeSearchText(q).split(Regex("\\s+")).filter { it.isNotBlank() }
        val matchingSearch = if (tokens.isEmpty()) {
            list
        } else {
            list.filter { p -> matchesSearchTokens(p, tokens) }
        }
        buildMap {
            put("Todos", matchingSearch.size)
            matchingSearch.groupBy { it.category.trim() }.forEach { (cat, items) ->
                if (cat.isNotBlank()) put(cat, items.size)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val reviews: StateFlow<List<ProductReview>> = combine(
        _cloudReviews,
        prefs.guestReviews
    ) { cloud, guest ->
        cloud ?: (guest + DefaultCatalogSeed.defaultReviews)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultCatalogSeed.defaultReviews)

    val ratingSummaries: StateFlow<Map<String, ProductRatingSummary>> = reviews
        .combine(_products) { revList, _ ->
            revList
                .groupBy { it.productId }
                .mapValues { (_, list) -> ProductRatingSummary.fromReviews(list) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val filteredProducts: StateFlow<List<Product>> = combine(
        _products,
        _selectedCategory,
        _searchQuery,
        favorites,
        combine(_onlyFavorites, _onlyOffers, _sortOrder, ratingSummaries) { favOnly, offerOnly, sort, ratings ->
            FilterAndSortOptions(favOnly, offerOnly, sort, ratings)
        }
    ) { list, cat, q, favSet, filterOpts ->
        val (favOnly, offerOnly, sort, ratings) = filterOpts
        val tokens = normalizeSearchText(q).split(Regex("\\s+")).filter { it.isNotBlank() }
        val effectiveCat = if (cat == "Todos" || list.any { it.category == cat }) cat else "Todos"
        val matched = list.filter { p ->
            val catOk = effectiveCat == "Todos" || p.category == effectiveCat
            val searchOk = tokens.isEmpty() || matchesSearchTokens(p, tokens)
            val favOk = !favOnly || favSet.contains(p.id)
            val offerOk = !offerOnly || p.hasDiscount
            catOk && searchOk && favOk && offerOk
        }
        when (sort) {
            ProductSortOrder.FEATURED -> matched
            ProductSortOrder.TOP_RATED -> matched.sortedWith(
                compareByDescending<Product> { ratings[it.id]?.averageRating ?: 0f }
                    .thenByDescending { ratings[it.id]?.reviewCount ?: 0 }
            )
            ProductSortOrder.PRICE_ASC -> matched.sortedBy { it.price }
            ProductSortOrder.PRICE_DESC -> matched.sortedByDescending { it.price }
            ProductSortOrder.DISCOUNT -> matched.sortedWith(
                compareByDescending<Product> { it.hasDiscount }.thenByDescending { it.discountPercent }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultCatalogSeed.defaultProducts)

    val favoriteProducts: StateFlow<List<Product>> = combine(_products, favorites) { list, favs ->
        list.filter { favs.contains(it.id) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private fun matchesSearchTokens(product: Product, tokens: List<String>): Boolean {
        val haystack = normalizeSearchText("${product.name} ${product.description} ${product.category}")
        return tokens.all { token -> haystack.contains(token) }
    }

    val cartSummary: StateFlow<CartSummary> = combine(
        _products,
        cartMap,
        _discounts,
        _appliedCode,
        _storeConfig
    ) { list, map, discountsList, code, config ->
        val items = list.mapNotNull { prod ->
            val qty = map[prod.id] ?: 0
            if (qty > 0) CartItem(prod, qty) else null
        }
        val subtotal = items.sumOf { it.lineSubtotal }
        val costTotal = items.sumOf { it.lineCost }
        val totalCount = items.sumOf { it.quantity }

        val activeDiscount = code?.let { c ->
            discountsList.firstOrNull { it.code.equals(c, ignoreCase = true) && it.active }
        }
        var discountAmount = 0L
        var minUnmet = false
        if (activeDiscount != null && subtotal > 0L) {
            if (subtotal >= activeDiscount.minAmount) {
                discountAmount = when (activeDiscount.typeEnum) {
                    DiscountType.PERCENT -> ((subtotal * activeDiscount.value) / 100.0).toLong()
                    DiscountType.FIXED -> minOf(activeDiscount.value, subtotal)
                }
            } else {
                minUnmet = true
            }
        }

        val freeThreshold = config.freeShipOver
        val isFreeShipping = subtotal > 0L && freeThreshold > 0L && subtotal >= freeThreshold
        val shipping = when {
            subtotal == 0L -> 0L
            isFreeShipping -> 0L
            else -> config.shipFlat
        }
        val remainingForFree = if (freeThreshold > 0L && subtotal < freeThreshold) {
            freeThreshold - subtotal
        } else 0L

        CartSummary(
            items = items,
            totalCount = totalCount,
            subtotal = subtotal,
            costTotal = costTotal,
            discountAmount = discountAmount,
            appliedCode = activeDiscount?.code,
            discountMinUnmet = minUnmet,
            shippingCost = shipping,
            isFreeShipping = isFreeShipping,
            freeShippingRemaining = remainingForFree,
            total = (subtotal - discountAmount + shipping).coerceAtLeast(0L)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CartSummary())

    fun syncLiveMerchantData(
        config: StoreConfig?,
        products: List<Product>?,
        discounts: List<Discount>?,
        reviews: List<ProductReview>? = null,
        sales: List<Sale>? = null
    ) {
        if (config != null) _storeConfig.value = config
        if (products != null) _products.value = products
        if (discounts != null) _discounts.value = discounts
        if (reviews != null) _cloudReviews.value = reviews
        if (sales != null) _liveSales.value = sales
    }

    fun resetToDefaultSeed() {
        _storeConfig.value = DefaultCatalogSeed.defaultStoreConfig
        _products.value = DefaultCatalogSeed.defaultProducts
        _discounts.value = DefaultCatalogSeed.defaultDiscounts
        _cloudReviews.value = null
        _liveSales.value = null
    }

    fun onSearchChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelect(category: String) {
        _onlyFavorites.value = false
        _selectedCategory.value = category
    }

    fun toggleOnlyFavorites() {
        _onlyFavorites.value = !_onlyFavorites.value
    }

    fun toggleOnlyOffers() {
        _onlyOffers.value = !_onlyOffers.value
    }

    fun onSortOrderChange(order: ProductSortOrder) {
        _sortOrder.value = order
    }

    fun clearCatalogFilters() {
        _searchQuery.value = ""
        _selectedCategory.value = "Todos"
        _onlyFavorites.value = false
        _onlyOffers.value = false
        _sortOrder.value = ProductSortOrder.FEATURED
    }

    fun cycleTheme(currentIsDark: Boolean) {
        viewModelScope.launch {
            val next = when (themePreference.value) {
                ThemePreference.SYSTEM -> if (currentIsDark) ThemePreference.LIGHT else ThemePreference.DARK
                ThemePreference.LIGHT -> ThemePreference.DARK
                ThemePreference.DARK -> ThemePreference.LIGHT
            }
            prefs.setThemePreference(next)
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { prefs.setThemePreference(pref) }
    }

    fun dismissPromo() {
        viewModelScope.launch { prefs.hidePromo() }
    }

    fun setLowStockAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setLowStockAlertsEnabled(enabled) }
    }

    fun toggleFavorite(productId: String) {
        viewModelScope.launch {
            val wasFav = favorites.value.contains(productId)
            prefs.toggleFavorite(productId)
            _messages.tryEmit(if (wasFav) "Quitado de favoritos" else "Guardado en favoritos ♥")
        }
    }

    fun markViewed(productId: String) {
        viewModelScope.launch { prefs.pushRecentlyViewed(productId) }
    }

    fun addToCart(product: Product, quantity: Int = 1) {
        val currentMap = cartMap.value.toMutableMap()
        val currentQty = currentMap[product.id] ?: 0
        val maxStock = product.stock ?: Long.MAX_VALUE
        if (currentQty + quantity > maxStock) {
            _messages.tryEmit("Solo hay $maxStock unidades disponibles")
            return
        }
        currentMap[product.id] = currentQty + quantity
        viewModelScope.launch {
            prefs.saveCart(currentMap)
            _messages.tryEmit("Agregado al carrito ✓")
        }
    }

    fun decrementCartItem(productId: String) {
        val currentMap = cartMap.value.toMutableMap()
        val next = (currentMap[productId] ?: 0) - 1
        if (next <= 0) currentMap.remove(productId) else currentMap[productId] = next
        viewModelScope.launch { prefs.saveCart(currentMap) }
    }

    fun removeCartItem(productId: String) {
        val currentMap = cartMap.value.toMutableMap()
        currentMap.remove(productId)
        viewModelScope.launch { prefs.saveCart(currentMap) }
    }

    fun applyDiscountCode(rawCode: String) {
        val normalized = rawCode.trim().uppercase()
        if (normalized.isBlank()) {
            _messages.tryEmit("Ingresa un código de descuento")
            return
        }
        val match = _discounts.value.firstOrNull {
            it.code.equals(normalized, ignoreCase = true) && it.active
        }
        if (match == null) {
            _messages.tryEmit("Código inválido o inactivo")
            return
        }
        val sub = cartSummary.value.subtotal
        if (sub < match.minAmount) {
            _messages.tryEmit("Compra mínima de ${formatCop(match.minAmount)} para este cupón")
            return
        }
        _appliedCode.value = match.code
        _messages.tryEmit("Cupón ${match.code} aplicado ✓")
    }

    fun clearDiscountCode() {
        _appliedCode.value = null
    }

    fun completeOrder(order: LastOrder) {
        viewModelScope.launch {
            prefs.saveLastOrder(order)
            prefs.saveCart(emptyMap())
            _appliedCode.value = null
        }
    }

    fun reorderFromOrder(order: LastOrder): Boolean {
        if (order.items.isEmpty()) {
            _messages.tryEmit("Este pedido no tiene detalle de productos para repetir")
            return false
        }
        val catalog = _products.value
        val currentMap = cartMap.value.toMutableMap()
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
                currentMap[product.id] = existing + addQty
                addedUnits += addQty
            }
        }
        if (addedUnits <= 0) {
            _messages.tryEmit("Los productos de ${order.code} están agotados o ya no están en catálogo")
            return false
        }
        viewModelScope.launch {
            prefs.saveCart(currentMap)
            _messages.tryEmit("Agregamos $addedUnits prod. de ${order.code} al carrito ✓")
        }
        return true
    }

    fun submitReview(
        productId: String,
        authorName: String,
        rating: Int,
        comment: String,
        verifiedPurchase: Boolean,
        onCloudPersist: ((ProductReview) -> Unit)? = null
    ): Boolean {
        val cleanAuthor = authorName.trim()
        val cleanComment = comment.trim()
        if (cleanAuthor.length < 2) {
            _messages.tryEmit("Ingresa tu nombre (mínimo 2 caracteres)")
            return false
        }
        if (cleanComment.length < 4) {
            _messages.tryEmit("Escribe un comentario de al menos 4 caracteres")
            return false
        }
        val review = ProductReview(
            id = "r_${System.currentTimeMillis()}",
            productId = productId,
            authorName = cleanAuthor.take(60),
            rating = rating.coerceIn(1, 5),
            comment = cleanComment.take(500),
            date = todayIsoDate(),
            verifiedPurchase = verifiedPurchase
        )
        if (onCloudPersist != null) {
            onCloudPersist(review)
        } else {
            viewModelScope.launch {
                prefs.saveGuestReview(review)
                _messages.tryEmit("¡Reseña publicada! ★")
            }
        }
        return true
    }

    private data class FilterAndSortOptions(
        val onlyFavorites: Boolean,
        val onlyOffers: Boolean,
        val sortOrder: ProductSortOrder,
        val ratingSummaries: Map<String, ProductRatingSummary>
    )
}
