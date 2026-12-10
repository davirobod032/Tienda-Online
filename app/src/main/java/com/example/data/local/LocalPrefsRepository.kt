package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LastOrder
import com.example.data.model.OrderLineSnapshot
import com.example.data.model.ProductReview
import com.example.data.model.SaleStatus
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tendencia_shop_prefs")

class LocalPrefsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val PROMO_HIDDEN = booleanPreferencesKey("promo_hidden")
        val CART_JSON = stringPreferencesKey("cart_json")
        val FAVS_JSON = stringPreferencesKey("favs_json")
        val RECENT_JSON = stringPreferencesKey("recent_json")
        val LAST_ORDER_JSON = stringPreferencesKey("last_order_json")
        val ORDERS_HISTORY_JSON = stringPreferencesKey("orders_history_json")
        val LOW_STOCK_ALERTS_ENABLED = booleanPreferencesKey("low_stock_alerts_enabled")
        val GUEST_REVIEWS_JSON = stringPreferencesKey("guest_reviews_json")
        val REVIEWS_SEEDED_UIDS = stringPreferencesKey("reviews_seeded_uids")
    }

    val themePreference: Flow<ThemePreference> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME]
        ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.SYSTEM
    }

    val promoHidden: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.PROMO_HIDDEN] ?: false
    }

    val cart: Flow<Map<String, Int>> = context.dataStore.data.map { prefs ->
        parseCart(prefs[Keys.CART_JSON])
    }

    val favorites: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        parseStringList(prefs[Keys.FAVS_JSON]).toSet()
    }

    val recentlyViewed: Flow<List<String>> = context.dataStore.data.map { prefs ->
        parseStringList(prefs[Keys.RECENT_JSON])
    }

    val lastOrder: Flow<LastOrder?> = context.dataStore.data.map { prefs ->
        parseLastOrder(prefs[Keys.LAST_ORDER_JSON])
    }

    val orderHistory: Flow<List<LastOrder>> = context.dataStore.data.map { prefs ->
        val parsed = parseOrderHistory(prefs[Keys.ORDERS_HISTORY_JSON])
        if (parsed.isNotEmpty()) {
            parsed
        } else {
            listOfNotNull(parseLastOrder(prefs[Keys.LAST_ORDER_JSON]))
        }
    }

    val lowStockAlertsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.LOW_STOCK_ALERTS_ENABLED] ?: true
    }

    val guestReviews: Flow<List<ProductReview>> = context.dataStore.data.map { prefs ->
        parseReviews(prefs[Keys.GUEST_REVIEWS_JSON])
    }

    suspend fun setThemePreference(pref: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME] = pref.name }
    }

    suspend fun hidePromo() {
        context.dataStore.edit { it[Keys.PROMO_HIDDEN] = true }
    }

    suspend fun setLowStockAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOW_STOCK_ALERTS_ENABLED] = enabled }
    }

    suspend fun saveCart(cart: Map<String, Int>) {
        val obj = JSONObject()
        cart.forEach { (k, v) -> if (v > 0) obj.put(k, v) }
        context.dataStore.edit { it[Keys.CART_JSON] = obj.toString() }
    }

    suspend fun toggleFavorite(productId: String) {
        context.dataStore.edit { prefs ->
            val current = parseStringList(prefs[Keys.FAVS_JSON]).toMutableSet()
            if (current.contains(productId)) current.remove(productId) else current.add(productId)
            prefs[Keys.FAVS_JSON] = JSONArray(current.toList()).toString()
        }
    }

    suspend fun pushRecentlyViewed(productId: String) {
        context.dataStore.edit { prefs ->
            val current = parseStringList(prefs[Keys.RECENT_JSON]).filter { it != productId }
            val updated = (listOf(productId) + current).take(6)
            prefs[Keys.RECENT_JSON] = JSONArray(updated).toString()
        }
    }

    suspend fun saveLastOrder(order: LastOrder) {
        val obj = orderToJson(order)
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_ORDER_JSON] = obj.toString()
            val existing = parseOrderHistory(prefs[Keys.ORDERS_HISTORY_JSON]).ifEmpty {
                listOfNotNull(parseLastOrder(prefs[Keys.LAST_ORDER_JSON]))
            }
            val updated = (listOf(order) + existing.filterNot { it.code.equals(order.code, ignoreCase = true) })
                .take(50)
            val arr = JSONArray()
            updated.forEach { arr.put(orderToJson(it)) }
            prefs[Keys.ORDERS_HISTORY_JSON] = arr.toString()
        }
    }

    suspend fun saveGuestReview(review: ProductReview) {
        context.dataStore.edit { prefs ->
            val current = parseReviews(prefs[Keys.GUEST_REVIEWS_JSON])
            val updated = (listOf(review) + current).take(100)
            val arr = JSONArray()
            updated.forEach { r ->
                arr.put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("productId", r.productId)
                        put("authorName", r.authorName)
                        put("rating", r.rating)
                        put("comment", r.comment)
                        put("date", r.date)
                        put("verifiedPurchase", r.verifiedPurchase)
                    }
                )
            }
            prefs[Keys.GUEST_REVIEWS_JSON] = arr.toString()
        }
    }

    suspend fun hasSeededReviewsForUid(uid: String): Boolean {
        val raw = context.dataStore.data.first()[Keys.REVIEWS_SEEDED_UIDS]
        return parseStringList(raw).contains(uid)
    }

    suspend fun markReviewsSeededForUid(uid: String) {
        context.dataStore.edit { prefs ->
            val current = parseStringList(prefs[Keys.REVIEWS_SEEDED_UIDS]).toMutableSet()
            current.add(uid)
            prefs[Keys.REVIEWS_SEEDED_UIDS] = JSONArray(current.toList()).toString()
        }
    }

    private fun parseCart(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    val qty = obj.optInt(key, 0)
                    if (qty > 0) put(key, qty)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun orderToJson(order: LastOrder): JSONObject = JSONObject().apply {
        put("code", order.code)
        put("date", order.date)
        put("total", order.total)
        put("itemCount", order.itemCount)
        put("name", order.name)
        put("phone", order.phone)
        put("address", order.address)
        put("notes", order.notes)
        put("status", order.status.wireValue)
        put("subtotal", order.subtotal)
        put("discountAmount", order.discountAmount)
        put("shippingCost", order.shippingCost)
        val itemsArr = JSONArray()
        order.items.forEach { item ->
            itemsArr.put(
                JSONObject().apply {
                    put("productId", item.productId)
                    put("productName", item.productName)
                    put("quantity", item.quantity)
                    put("unitPrice", item.unitPrice)
                    put("emoji", item.emoji)
                }
            )
        }
        put("items", itemsArr)
    }

    private fun parseLastOrder(raw: String?): LastOrder? {
        if (raw.isNullOrBlank()) return null
        return try {
            parseOrderJson(JSONObject(raw))
        } catch (_: Exception) {
            null
        }
    }

    private fun parseOrderHistory(raw: String?): List<LastOrder> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.optJSONObject(idx) ?: return@List null
                parseOrderJson(obj)
            }.filterNotNull().filter { it.code.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseOrderJson(obj: JSONObject): LastOrder {
        val totalVal = obj.optLong("total")
        val itemsArr = obj.optJSONArray("items")
        val items = if (itemsArr != null) {
            List(itemsArr.length()) { idx ->
                val itemObj = itemsArr.optJSONObject(idx) ?: return@List null
                OrderLineSnapshot(
                    productId = itemObj.optString("productId"),
                    productName = itemObj.optString("productName"),
                    quantity = itemObj.optInt("quantity", 1).coerceAtLeast(1),
                    unitPrice = itemObj.optLong("unitPrice"),
                    emoji = itemObj.optString("emoji").ifBlank { "📦" }
                )
            }.filterNotNull()
        } else {
            emptyList()
        }
        return LastOrder(
            code = obj.optString("code"),
            date = obj.optString("date"),
            total = totalVal,
            itemCount = obj.optInt("itemCount"),
            name = obj.optString("name"),
            phone = obj.optString("phone"),
            address = obj.optString("address"),
            notes = obj.optString("notes"),
            status = SaleStatus.fromWire(obj.optString("status")),
            subtotal = if (obj.has("subtotal")) obj.optLong("subtotal") else totalVal,
            discountAmount = obj.optLong("discountAmount", 0L),
            shippingCost = obj.optLong("shippingCost", 0L),
            items = items
        )
    }

    private fun parseReviews(raw: String?): List<ProductReview> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.optJSONObject(idx) ?: return@List null
                ProductReview(
                    id = obj.optString("id"),
                    productId = obj.optString("productId"),
                    authorName = obj.optString("authorName"),
                    rating = obj.optInt("rating", 5).coerceIn(1, 5),
                    comment = obj.optString("comment"),
                    date = obj.optString("date"),
                    verifiedPurchase = obj.optBoolean("verifiedPurchase", false)
                )
            }.filterNotNull().filter { it.productId.isNotBlank() && it.authorName.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
