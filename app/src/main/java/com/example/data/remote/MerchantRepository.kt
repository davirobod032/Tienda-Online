package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.CartItem
import com.example.data.model.CloudCartItem
import com.example.data.model.DefaultCatalogSeed
import com.example.data.model.Discount
import com.example.data.model.DiscountType
import com.example.data.model.Expense
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.Sale
import com.example.data.model.SaleStatus
import com.example.data.model.StoreConfig
import com.example.util.todayIsoDate
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MerchantRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("El usuario debe iniciar sesión con Google para acceder a Firestore.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private fun publicStoreRoot() = db.collection(PUBLIC_STOREFRONT_COLLECTION).document(PUBLIC_STORE_DOC_ID)

    // =========================================================================
    // Public Cross-Device Storefront Streams (Readable by all devices / guests)
    // =========================================================================

    fun observePublicStoreConfig(): Flow<StoreConfig?> =
        publicStoreRoot()
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    null
                } else {
                    snapshot.toObject(StoreConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(userId = snapshot.getString("ownerId").orEmpty())
                }
            }
            .catch { error ->
                logPublicStreamError(error, OperationType.GET, "$PUBLIC_STOREFRONT_COLLECTION/$PUBLIC_STORE_DOC_ID")
                emit(null)
            }

    fun observePublicProducts(): Flow<List<Product>> =
        publicStoreRoot().collection("products")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                logPublicStreamError(error, OperationType.LIST, "$PUBLIC_STOREFRONT_COLLECTION/$PUBLIC_STORE_DOC_ID/products")
            }

    fun observePublicDiscounts(): Flow<List<Discount>> =
        publicStoreRoot().collection("discounts")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Discount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<Discount> { it.active }
                            .thenByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    )
            }
            .catch { error ->
                logPublicStreamError(error, OperationType.LIST, "$PUBLIC_STOREFRONT_COLLECTION/$PUBLIC_STORE_DOC_ID/discounts")
            }

    fun observePublicReviews(): Flow<List<ProductReview>> =
        publicStoreRoot().collection("reviews")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ProductReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                logPublicStreamError(error, OperationType.LIST, "$PUBLIC_STOREFRONT_COLLECTION/$PUBLIC_STORE_DOC_ID/reviews")
            }

    // =========================================================================
    // Private Merchant / User Workspace Streams
    // =========================================================================

    fun observeStoreConfig(userId: String): Flow<StoreConfig> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión cambió; evitando lectura cruzada." }
        val path = "users/$uid/storeConfig/main"
        emitAll(
            userRoot(uid).collection("storeConfig").document("main")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(StoreConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: DefaultCatalogSeed.defaultStoreConfig.copy(userId = uid)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeProducts(userId: String): Flow<List<Product>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión cambió; evitando lectura cruzada." }
        val path = "users/$uid/products"
        emitAll(
            userRoot(uid).collection("products")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSales(userId: String): Flow<List<Sale>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión cambió; evitando lectura cruzada." }
        val path = "users/$uid/sales"
        emitAll(
            userRoot(uid).collection("sales")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Sale::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.date }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeExpenses(userId: String): Flow<List<Expense>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión cambió; evitando lectura cruzada." }
        val path = "users/$uid/expenses"
        emitAll(
            userRoot(uid).collection("expenses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.date }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeDiscounts(userId: String): Flow<List<Discount>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión cambió; evitando lectura cruzada." }
        val path = "users/$uid/discounts"
        emitAll(
            userRoot(uid).collection("discounts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Discount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Discount> { it.active }
                                .thenByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeReviews(userId: String): Flow<List<ProductReview>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión cambió; evitando lectura cruzada." }
        val path = "users/$uid/reviews"
        emitAll(
            userRoot(uid).collection("reviews")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ProductReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCart(userId: String): Flow<List<CloudCartItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión cambió; evitando lectura cruzada." }
        val path = "users/$uid/cart"
        emitAll(
            userRoot(uid).collection("cart")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudCartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.productId.isNotBlank() && it.quantity > 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureSeeded(userId: String): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId)
        val configRef = userRoot(uid).collection("storeConfig").document("main")
        val configSnap = configRef.get().await()
        if (!configSnap.exists()) {
            val batch = db.batch()
            val cfg = DefaultCatalogSeed.defaultStoreConfig
            batch.set(
                configRef,
                mapOf(
                    "userId" to uid,
                    "name" to cfg.name,
                    "whatsapp" to cfg.whatsapp,
                    "promo" to cfg.promo,
                    "envios" to cfg.envios,
                    "pagos" to cfg.pagos,
                    "cambios" to cfg.cambios,
                    "freeShipOver" to cfg.freeShipOver,
                    "shipFlat" to cfg.shipFlat,
                    "lowStock" to cfg.lowStock,
                    "instagram" to cfg.instagram,
                    "tiktok" to cfg.tiktok,
                    "adminPin" to cfg.adminPin,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val existingProds = userRoot(uid).collection("products").limit(1).get().await()
            if (existingProds.isEmpty) {
                DefaultCatalogSeed.defaultProducts.forEach { prod ->
                    val prodRef = userRoot(uid).collection("products").document(prod.id)
                    batch.set(prodRef, buildProductCreateMap(uid, prod))
                }
            }
            val existingDiscounts = userRoot(uid).collection("discounts").limit(1).get().await()
            if (existingDiscounts.isEmpty) {
                DefaultCatalogSeed.defaultDiscounts.forEach { disc ->
                    val discRef = userRoot(uid).collection("discounts").document(disc.id)
                    batch.set(discRef, buildDiscountCreateMap(uid, disc))
                }
            }
            val existingReviews = userRoot(uid).collection("reviews").limit(1).get().await()
            if (existingReviews.isEmpty) {
                DefaultCatalogSeed.defaultReviews.forEach { rev ->
                    val revRef = userRoot(uid).collection("reviews").document(rev.id)
                    batch.set(revRef, buildReviewCreateMap(uid, rev))
                }
            }
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId")
        Result.failure(e)
    }

    suspend fun ensureReviewsSeeded(userId: String): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId)
        val existingReviews = userRoot(uid).collection("reviews").limit(1).get().await()
        if (existingReviews.isEmpty) {
            val batch = db.batch()
            DefaultCatalogSeed.defaultReviews.forEach { rev ->
                val revRef = userRoot(uid).collection("reviews").document(rev.id)
                batch.set(revRef, buildReviewCreateMap(uid, rev))
            }
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId/reviews")
        Result.failure(e)
    }

    /**
     * Publishes the merchant's store configuration, products, coupons, and reviews
     * to `/storefront/main` so every connected device sees changes in real time.
     *
     * When [overwriteExisting] is false, it initializes `/storefront/main` if absent
     * and backfills any items that exist in `/users/{uid}` but are not yet published.
     */
    suspend fun publishCatalogToPublicStorefront(
        userId: String,
        overwriteExisting: Boolean = false
    ): Result<Int> {
        val path = "$PUBLIC_STOREFRONT_COLLECTION/$PUBLIC_STORE_DOC_ID"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val pubRoot = publicStoreRoot()
            val pubSnap = pubRoot.get().await()
            if (!canWritePublicStorefront(uid, pubSnap)) {
                return Result.success(0)
            }

            val cfgSnap = userRoot(uid).collection("storeConfig").document("main").get().await()
            val cfg = cfgSnap.toObject(StoreConfig::class.java)
                ?: DefaultCatalogSeed.defaultStoreConfig.copy(userId = uid)

            val privateProdsSnap = userRoot(uid).collection("products").get().await()
            val privateDiscountsSnap = userRoot(uid).collection("discounts").get().await()
            val privateReviewsSnap = userRoot(uid).collection("reviews").get().await()

            val existingPubProdIds = if (pubSnap.exists() && !overwriteExisting) {
                pubRoot.collection("products").get().await().documents.map { it.id }.toSet()
            } else {
                emptySet()
            }
            val existingPubDiscIds = if (pubSnap.exists() && !overwriteExisting) {
                pubRoot.collection("discounts").get().await().documents.map { it.id }.toSet()
            } else {
                emptySet()
            }
            val existingPubRevIds = if (pubSnap.exists() && !overwriteExisting) {
                pubRoot.collection("reviews").get().await().documents.map { it.id }.toSet()
            } else {
                emptySet()
            }

            val ops = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

            if (!pubSnap.exists()) {
                ops.add(pubRoot to buildPublicStoreConfigCreateMap(uid, cfg))
            } else if (overwriteExisting) {
                // Upsert via update map on existing root
                pubRoot.update(buildPublicStoreConfigUpdateMap(cfg)).await()
            }

            privateProdsSnap.documents.forEach { doc ->
                val prod = doc.toObject(Product::class.java)?.copy(id = doc.id) ?: return@forEach
                if (overwriteExisting || !existingPubProdIds.contains(doc.id)) {
                    val pubProdRef = pubRoot.collection("products").document(doc.id)
                    ops.add(pubProdRef to buildPublicProductCreateMap(uid, prod))
                }
            }

            privateDiscountsSnap.documents.forEach { doc ->
                val disc = doc.toObject(Discount::class.java)?.copy(id = doc.id) ?: return@forEach
                if (overwriteExisting || !existingPubDiscIds.contains(doc.id)) {
                    val pubDiscRef = pubRoot.collection("discounts").document(doc.id)
                    ops.add(pubDiscRef to buildDiscountCreateMap(uid, disc))
                }
            }

            privateReviewsSnap.documents.forEach { doc ->
                val rev = doc.toObject(ProductReview::class.java)?.copy(id = doc.id) ?: return@forEach
                if (overwriteExisting || !existingPubRevIds.contains(doc.id)) {
                    val pubRevRef = pubRoot.collection("reviews").document(doc.id)
                    ops.add(pubRevRef to buildReviewCreateMap(uid, rev))
                }
            }

            if (ops.isNotEmpty()) {
                ops.chunked(350).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { (ref, map) -> batch.set(ref, map) }
                    batch.commit().await()
                }
            }

            Result.success(ops.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStoreConfig(userId: String, config: StoreConfig): Result<Unit> {
        val path = "users/$userId/storeConfig/main"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = config.name.trim().ifBlank { "Tendencia Shop" }.take(80)
            val cleanWa = config.whatsapp.filter { it.isDigit() }.ifBlank { "573000000000" }.take(25)
            val cleanPin = config.adminPin.trim().take(12).let { if (it.length >= 4) it else "2398" }
            val normalizedCfg = config.copy(
                userId = uid,
                name = cleanName,
                whatsapp = cleanWa,
                promo = config.promo.trim().take(180),
                envios = config.envios.trim().take(300),
                pagos = config.pagos.trim().take(300),
                cambios = config.cambios.trim().take(300),
                freeShipOver = config.freeShipOver.coerceAtLeast(0L),
                shipFlat = config.shipFlat.coerceAtLeast(0L),
                lowStock = config.lowStock.coerceAtLeast(0L),
                instagram = config.instagram.trim().removePrefix("@").take(60),
                tiktok = config.tiktok.trim().removePrefix("@").take(60),
                adminPin = cleanPin
            )
            val ref = userRoot(uid).collection("storeConfig").document("main")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "name" to normalizedCfg.name,
                        "whatsapp" to normalizedCfg.whatsapp,
                        "promo" to normalizedCfg.promo,
                        "envios" to normalizedCfg.envios,
                        "pagos" to normalizedCfg.pagos,
                        "cambios" to normalizedCfg.cambios,
                        "freeShipOver" to normalizedCfg.freeShipOver,
                        "shipFlat" to normalizedCfg.shipFlat,
                        "lowStock" to normalizedCfg.lowStock,
                        "instagram" to normalizedCfg.instagram,
                        "tiktok" to normalizedCfg.tiktok,
                        "adminPin" to normalizedCfg.adminPin,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to normalizedCfg.name,
                        "whatsapp" to normalizedCfg.whatsapp,
                        "promo" to normalizedCfg.promo,
                        "envios" to normalizedCfg.envios,
                        "pagos" to normalizedCfg.pagos,
                        "cambios" to normalizedCfg.cambios,
                        "freeShipOver" to normalizedCfg.freeShipOver,
                        "shipFlat" to normalizedCfg.shipFlat,
                        "lowStock" to normalizedCfg.lowStock,
                        "instagram" to normalizedCfg.instagram,
                        "tiktok" to normalizedCfg.tiktok,
                        "adminPin" to normalizedCfg.adminPin,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            mirrorPublicIfAuthorized(uid) {
                val pubRoot = publicStoreRoot()
                val pubSnap = pubRoot.get().await()
                if (pubSnap.exists()) {
                    pubRoot.update(buildPublicStoreConfigUpdateMap(normalizedCfg)).await()
                } else {
                    pubRoot.set(buildPublicStoreConfigCreateMap(uid, normalizedCfg)).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addProduct(userId: String, product: Product): Result<Unit> {
        var path = "users/$userId/products"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docId = "p_${System.currentTimeMillis()}"
            val ref = userRoot(uid).collection("products").document(docId)
            path = ref.path
            ref.set(buildProductCreateMap(uid, product)).await()

            mirrorPublicIfAuthorized(uid) {
                ensurePublicRootExists(uid)
                publicStoreRoot().collection("products").document(docId)
                    .set(buildPublicProductCreateMap(uid, product))
                    .await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProduct(userId: String, product: Product): Result<Unit> {
        val path = "users/$userId/products/${product.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(product.id.isNotBlank()) { "El ID del producto no puede estar vacío." }
            val ref = userRoot(uid).collection("products").document(product.id)
            val updates = mutableMapOf<String, Any>(
                "name" to product.name.trim().ifBlank { "Producto" }.take(120),
                "category" to product.category.trim().ifBlank { "General" }.take(60),
                "description" to product.description.trim().take(500),
                "price" to product.price.coerceAtLeast(0L),
                "cost" to product.cost.coerceAtLeast(0L),
                "emoji" to product.emoji.trim().ifBlank { "📦" }.take(16),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val img = product.imageUri?.trim()?.take(MAX_IMAGE_URI_LENGTH)
            updates["imageUri"] = if (!img.isNullOrBlank()) img else FieldValue.delete()
            val drw = product.drawableKey?.trim()?.take(60)
            updates["drawableKey"] = if (!drw.isNullOrBlank()) drw else FieldValue.delete()
            updates["stock"] = product.stock?.coerceAtLeast(0L) ?: FieldValue.delete()
            updates["oldPrice"] = product.oldPrice?.takeIf { it > 0L } ?: FieldValue.delete()
            ref.update(updates).await()

            mirrorPublicIfAuthorized(uid) {
                ensurePublicRootExists(uid)
                val pubRef = publicStoreRoot().collection("products").document(product.id)
                val pubSnap = pubRef.get().await()
                if (pubSnap.exists()) {
                    val pubUpdates = updates.toMutableMap().apply { remove("cost") }
                    pubRef.update(pubUpdates).await()
                } else {
                    pubRef.set(buildPublicProductCreateMap(uid, product)).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
        val path = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(productId.isNotBlank())
            userRoot(uid).collection("products").document(productId).delete().await()

            mirrorPublicIfAuthorized(uid) {
                publicStoreRoot().collection("products").document(productId).delete().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun decrementStockBatch(userId: String, items: List<CartItem>): Result<Unit> {
        val tracked = items.filter { it.product.id.isNotBlank() && it.product.stock != null && it.quantity > 0 }
        if (tracked.isEmpty()) return Result.success(Unit)
        val path = "users/$userId/products"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.runTransaction { tx ->
                val refsAndItems = tracked.map { item ->
                    userRoot(uid).collection("products").document(item.product.id) to item
                }
                val snapshots = refsAndItems.map { (ref, _) -> tx.get(ref) }
                refsAndItems.forEachIndexed { idx, (ref, item) ->
                    val snap = snapshots[idx]
                    val currentStock = snap.getLong("stock")
                    if (snap.exists() && currentStock != null) {
                        val nextStock = (currentStock - item.quantity.toLong()).coerceAtLeast(0L)
                        tx.update(
                            ref,
                            mapOf(
                                "stock" to nextStock,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()

            // Also decrement public storefront stock (permitted for any signed-in customer)
            runCatching {
                db.runTransaction { tx ->
                    val pubRefs = tracked.map { item ->
                        publicStoreRoot().collection("products").document(item.product.id) to item
                    }
                    val snaps = pubRefs.map { (ref, _) -> tx.get(ref) }
                    pubRefs.forEachIndexed { idx, (ref, item) ->
                        val snap = snaps[idx]
                        val currentStock = snap.getLong("stock")
                        if (snap.exists() && currentStock != null) {
                            val nextStock = (currentStock - item.quantity.toLong()).coerceAtLeast(0L)
                            tx.update(
                                ref,
                                mapOf(
                                    "stock" to nextStock,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }.await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun restockProduct(userId: String, productId: String, addUnits: Long): Result<Long> {
        val path = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(productId.isNotBlank())
            require(addUnits > 0L)
            val ref = userRoot(uid).collection("products").document(productId)
            val updatedStock = db.runTransaction { tx ->
                val snap = tx.get(ref)
                val current = snap.getLong("stock") ?: 0L
                val next = (current + addUnits).coerceAtLeast(0L)
                tx.update(
                    ref,
                    mapOf(
                        "stock" to next,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                next
            }.await()

            mirrorPublicIfAuthorized(uid) {
                val pubRef = publicStoreRoot().collection("products").document(productId)
                if (pubRef.get().await().exists()) {
                    pubRef.update(
                        mapOf(
                            "stock" to updatedStock,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(updatedStock)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addSale(userId: String, sale: Sale): Result<Unit> {
        var path = "users/$userId/sales"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docId = "s_${System.currentTimeMillis()}"
            val ref = userRoot(uid).collection("sales").document(docId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "date" to sale.date.take(10),
                    "productName" to sale.productName.trim().ifBlank { "Pedido" }.take(140),
                    "qty" to sale.qty.coerceAtLeast(1L),
                    "total" to sale.total.coerceAtLeast(0L),
                    "cost" to sale.cost.coerceAtLeast(0L),
                    "customer" to sale.customer.trim().take(120),
                    "tracking" to sale.tracking.trim().take(40),
                    "status" to SaleStatus.fromWire(sale.status).wireValue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSale(userId: String, sale: Sale): Result<Unit> {
        val path = "users/$userId/sales/${sale.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(sale.id.isNotBlank())
            userRoot(uid).collection("sales").document(sale.id).update(
                mapOf(
                    "productName" to sale.productName.trim().ifBlank { "Pedido" }.take(140),
                    "qty" to sale.qty.coerceAtLeast(1L),
                    "total" to sale.total.coerceAtLeast(0L),
                    "cost" to sale.cost.coerceAtLeast(0L),
                    "customer" to sale.customer.trim().take(120),
                    "tracking" to sale.tracking.trim().take(40),
                    "status" to SaleStatus.fromWire(sale.status).wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSaleStatus(userId: String, saleId: String, status: SaleStatus): Result<Unit> {
        val path = "users/$userId/sales/$saleId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(saleId.isNotBlank())
            userRoot(uid).collection("sales").document(saleId).update(
                mapOf(
                    "status" to status.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSale(userId: String, saleId: String): Result<Unit> {
        val path = "users/$userId/sales/$saleId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(saleId.isNotBlank())
            userRoot(uid).collection("sales").document(saleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addExpense(userId: String, expense: Expense): Result<Unit> {
        var path = "users/$userId/expenses"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docId = "e_${System.currentTimeMillis()}"
            val ref = userRoot(uid).collection("expenses").document(docId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "date" to expense.date.take(10),
                    "concept" to expense.concept.trim().ifBlank { "Gasto" }.take(140),
                    "category" to expense.category.trim().ifBlank { "Otros" }.take(60),
                    "amount" to expense.amount.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(userId: String, expenseId: String): Result<Unit> {
        val path = "users/$userId/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(expenseId.isNotBlank())
            userRoot(uid).collection("expenses").document(expenseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addDiscount(userId: String, discount: Discount): Result<Unit> {
        var path = "users/$userId/discounts"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanCode = normalizeCouponCode(discount.code)
            require(cleanCode.length >= 2) { "El código debe tener al menos 2 caracteres." }
            val existingDocs = userRoot(uid).collection("discounts").get().await()
            val duplicate = existingDocs.documents.any { doc ->
                doc.getString("code")?.trim()?.uppercase() == cleanCode
            }
            require(!duplicate) { "Ya existe un cupón con el código $cleanCode." }
            val docId = "d_${System.currentTimeMillis()}"
            val ref = userRoot(uid).collection("discounts").document(docId)
            path = ref.path
            val createMap = buildDiscountCreateMap(uid, discount.copy(code = cleanCode))
            ref.set(createMap).await()

            mirrorPublicIfAuthorized(uid) {
                ensurePublicRootExists(uid)
                publicStoreRoot().collection("discounts").document(docId).set(createMap).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDiscount(userId: String, discount: Discount): Result<Unit> {
        val path = "users/$userId/discounts/${discount.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(discount.id.isNotBlank()) { "El ID del cupón no puede estar vacío." }
            val cleanCode = normalizeCouponCode(discount.code)
            require(cleanCode.length >= 2) { "El código debe tener al menos 2 caracteres." }
            val existingDocs = userRoot(uid).collection("discounts").get().await()
            val duplicate = existingDocs.documents.any { doc ->
                doc.id != discount.id && doc.getString("code")?.trim()?.uppercase() == cleanCode
            }
            require(!duplicate) { "Ya existe otro cupón con el código $cleanCode." }
            val type = DiscountType.fromWire(discount.discountType)
            val safeValue = when (type) {
                DiscountType.PERCENT -> discount.value.coerceIn(1L, 100L)
                DiscountType.FIXED -> discount.value.coerceAtLeast(1L)
            }
            val cleanExp = sanitizeIsoDateOrNull(discount.expiresAt)
            val cleanLimit = discount.usageLimit?.takeIf { it >= 1L }
            val updates = mutableMapOf<String, Any>(
                "code" to cleanCode,
                "discountType" to type.wireValue,
                "value" to safeValue,
                "minAmount" to discount.minAmount.coerceAtLeast(0L),
                "active" to discount.active,
                "description" to discount.description.trim().take(140),
                "showInCart" to discount.showInCart,
                "usedCount" to discount.usedCount.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updates["expiresAt"] = cleanExp ?: FieldValue.delete()
            updates["usageLimit"] = cleanLimit ?: FieldValue.delete()
            userRoot(uid).collection("discounts").document(discount.id).update(updates).await()

            mirrorPublicIfAuthorized(uid) {
                ensurePublicRootExists(uid)
                val pubRef = publicStoreRoot().collection("discounts").document(discount.id)
                if (pubRef.get().await().exists()) {
                    pubRef.update(updates).await()
                } else {
                    pubRef.set(buildDiscountCreateMap(uid, discount.copy(code = cleanCode))).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDiscount(userId: String, discountId: String, active: Boolean): Result<Unit> {
        val path = "users/$userId/discounts/$discountId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(discountId.isNotBlank())
            userRoot(uid).collection("discounts").document(discountId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            mirrorPublicIfAuthorized(uid) {
                val pubRef = publicStoreRoot().collection("discounts").document(discountId)
                if (pubRef.get().await().exists()) {
                    pubRef.update(
                        mapOf(
                            "active" to active,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementDiscountUsage(userId: String, rawCode: String): Result<Unit> {
        val cleanCode = normalizeCouponCode(rawCode)
        if (cleanCode.isBlank()) return Result.success(Unit)
        var path = "users/$userId/discounts"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = userRoot(uid).collection("discounts")
                .whereEqualTo("code", cleanCode)
                .limit(1)
                .get()
                .await()
            val doc = snap.documents.firstOrNull()
            if (doc != null) {
                path = doc.reference.path
                doc.reference.update(
                    mapOf(
                        "usedCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Also increment public storefront coupon usage (permitted for any signed-in customer)
            runCatching {
                val pubSnap = publicStoreRoot().collection("discounts")
                    .whereEqualTo("code", cleanCode)
                    .limit(1)
                    .get()
                    .await()
                pubSnap.documents.firstOrNull()?.reference?.update(
                    mapOf(
                        "usedCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )?.await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDiscount(userId: String, discountId: String): Result<Unit> {
        val path = "users/$userId/discounts/$discountId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(discountId.isNotBlank())
            userRoot(uid).collection("discounts").document(discountId).delete().await()

            mirrorPublicIfAuthorized(uid) {
                publicStoreRoot().collection("discounts").document(discountId).delete().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addReview(userId: String, review: ProductReview): Result<Unit> {
        var path = "users/$userId/reviews"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanProductId = review.productId.trim().take(128)
            require(cleanProductId.isNotBlank()) { "El producto es obligatorio." }
            val cleanAuthor = review.authorName.trim().take(60)
            require(cleanAuthor.length >= 2) { "Ingresa un nombre de al menos 2 caracteres." }
            val cleanComment = review.comment.trim().take(500)
            require(cleanComment.length >= 4) { "Escribe un comentario de al menos 4 caracteres." }
            val docId = "r_${System.currentTimeMillis()}"
            val createMap = buildReviewCreateMap(
                uid = uid,
                review = review.copy(
                    productId = cleanProductId,
                    authorName = cleanAuthor,
                    comment = cleanComment
                )
            )
            val ref = userRoot(uid).collection("reviews").document(docId)
            path = ref.path
            ref.set(createMap).await()

            // Public storefront allows any signed-in customer to create a review with their own uid
            runCatching {
                publicStoreRoot().collection("reviews").document(docId).set(createMap).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReview(userId: String, reviewId: String): Result<Unit> {
        val path = "users/$userId/reviews/$reviewId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(reviewId.isNotBlank())
            val privateRef = userRoot(uid).collection("reviews").document(reviewId)
            if (privateRef.get().await().exists()) {
                privateRef.delete().await()
            }
            mirrorPublicIfAuthorized(uid) {
                val pubRef = publicStoreRoot().collection("reviews").document(reviewId)
                if (pubRef.get().await().exists()) {
                    pubRef.delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setCartItemQuantity(userId: String, productId: String, quantity: Int): Result<Unit> {
        val cleanId = productId.trim().take(128)
        if (quantity <= 0) return removeCartItem(userId, cleanId)
        val path = "users/$userId/cart/$cleanId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(cleanId.matches(VALID_ID_REGEX)) { "ID de producto inválido para carrito." }
            val safeQty = quantity.toLong().coerceIn(1L, 999L)
            val ref = userRoot(uid).collection("cart").document(cleanId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (snap.exists()) {
                    tx.update(
                        ref,
                        mapOf(
                            "quantity" to safeQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "productId" to cleanId,
                            "quantity" to safeQty,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeCartItem(userId: String, productId: String): Result<Unit> {
        val cleanId = productId.trim().take(128)
        val path = "users/$userId/cart/$cleanId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(cleanId.matches(VALID_ID_REGEX)) { "ID de producto inválido para quitar del carrito." }
            userRoot(uid).collection("cart").document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCart(userId: String): Result<Unit> {
        val path = "users/$userId/cart"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docs = userRoot(uid).collection("cart").get().await()
            if (!docs.isEmpty) {
                val batch = db.batch()
                docs.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun mergeGuestCartToCloud(userId: String, guestCart: Map<String, Int>): Result<Unit> {
        val validEntries = guestCart.entries
            .map { it.key.trim().take(128) to it.value }
            .filter { (id, qty) -> id.matches(VALID_ID_REGEX) && qty > 0 }
        if (validEntries.isEmpty()) return Result.success(Unit)
        val path = "users/$userId/cart"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.runTransaction { tx ->
                val refs = validEntries.map { (id, qty) ->
                    userRoot(uid).collection("cart").document(id) to Pair(id, qty)
                }
                val snaps = refs.map { (ref, _) -> tx.get(ref) }
                refs.forEachIndexed { idx, (ref, pair) ->
                    val (productId, localQty) = pair
                    val snap = snaps[idx]
                    val existingQty = snap.getLong("quantity") ?: 0L
                    val mergedQty = maxOf(existingQty, localQty.toLong()).coerceIn(1L, 999L)
                    if (snap.exists()) {
                        if (mergedQty != existingQty) {
                            tx.update(
                                ref,
                                mapOf(
                                    "quantity" to mergedQty,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    } else {
                        tx.set(
                            ref,
                            mapOf(
                                "userId" to uid,
                                "productId" to productId,
                                "quantity" to mergedQty,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    private fun canWritePublicStorefront(uid: String, pubSnap: DocumentSnapshot): Boolean {
        if (isBootstrappedAdmin()) return true
        return !pubSnap.exists() || pubSnap.getString("ownerId") == uid
    }

    private suspend fun ensurePublicRootExists(uid: String) {
        val pubRoot = publicStoreRoot()
        val pubSnap = pubRoot.get().await()
        if (!pubSnap.exists()) {
            val cfg = userRoot(uid).collection("storeConfig").document("main").get().await()
                .toObject(StoreConfig::class.java)
                ?: DefaultCatalogSeed.defaultStoreConfig.copy(userId = uid)
            pubRoot.set(buildPublicStoreConfigCreateMap(uid, cfg)).await()
        }
    }

    private suspend fun mirrorPublicIfAuthorized(uid: String, block: suspend () -> Unit) {
        try {
            val pubSnap = publicStoreRoot().get().await()
            if (canWritePublicStorefront(uid, pubSnap)) {
                block()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$PUBLIC_STOREFRONT_COLLECTION/$PUBLIC_STORE_DOC_ID")
        }
    }

    private fun buildPublicStoreConfigCreateMap(uid: String, config: StoreConfig): Map<String, Any> {
        val cleanName = config.name.trim().ifBlank { "Tendencia Shop" }.take(80)
        val cleanWa = config.whatsapp.filter { it.isDigit() }.ifBlank { "573000000000" }.take(25)
        return mapOf(
            "ownerId" to uid,
            "name" to cleanName,
            "whatsapp" to cleanWa,
            "promo" to config.promo.trim().take(180),
            "envios" to config.envios.trim().take(300),
            "pagos" to config.pagos.trim().take(300),
            "cambios" to config.cambios.trim().take(300),
            "freeShipOver" to config.freeShipOver.coerceAtLeast(0L),
            "shipFlat" to config.shipFlat.coerceAtLeast(0L),
            "lowStock" to config.lowStock.coerceAtLeast(0L),
            "instagram" to config.instagram.trim().removePrefix("@").take(60),
            "tiktok" to config.tiktok.trim().removePrefix("@").take(60),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun buildPublicStoreConfigUpdateMap(config: StoreConfig): Map<String, Any> {
        val cleanName = config.name.trim().ifBlank { "Tendencia Shop" }.take(80)
        val cleanWa = config.whatsapp.filter { it.isDigit() }.ifBlank { "573000000000" }.take(25)
        return mapOf(
            "name" to cleanName,
            "whatsapp" to cleanWa,
            "promo" to config.promo.trim().take(180),
            "envios" to config.envios.trim().take(300),
            "pagos" to config.pagos.trim().take(300),
            "cambios" to config.cambios.trim().take(300),
            "freeShipOver" to config.freeShipOver.coerceAtLeast(0L),
            "shipFlat" to config.shipFlat.coerceAtLeast(0L),
            "lowStock" to config.lowStock.coerceAtLeast(0L),
            "instagram" to config.instagram.trim().removePrefix("@").take(60),
            "tiktok" to config.tiktok.trim().removePrefix("@").take(60),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun buildReviewCreateMap(uid: String, review: ProductReview): Map<String, Any> {
        val cleanDate = review.date.trim().take(10).let { if (it.length == 10) it else todayIsoDate() }
        return mapOf(
            "userId" to uid,
            "productId" to review.productId.trim().take(128),
            "authorName" to review.authorName.trim().ifBlank { "Cliente" }.take(60),
            "rating" to review.rating.coerceIn(1, 5),
            "comment" to review.comment.trim().take(500),
            "date" to cleanDate,
            "verifiedPurchase" to review.verifiedPurchase,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun buildDiscountCreateMap(uid: String, discount: Discount): Map<String, Any> {
        val type = DiscountType.fromWire(discount.discountType)
        val safeValue = when (type) {
            DiscountType.PERCENT -> discount.value.coerceIn(1L, 100L)
            DiscountType.FIXED -> discount.value.coerceAtLeast(1L)
        }
        return mapOf(
            "userId" to uid,
            "code" to normalizeCouponCode(discount.code),
            "discountType" to type.wireValue,
            "value" to safeValue,
            "minAmount" to discount.minAmount.coerceAtLeast(0L),
            "active" to discount.active,
            "description" to discount.description.trim().take(140),
            "expiresAt" to sanitizeIsoDateOrNull(discount.expiresAt),
            "usageLimit" to discount.usageLimit?.takeIf { it >= 1L },
            "usedCount" to discount.usedCount.coerceAtLeast(0L),
            "showInCart" to discount.showInCart,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    private fun normalizeCouponCode(raw: String): String =
        raw.trim().uppercase().replace(" ", "").take(30)

    private fun sanitizeIsoDateOrNull(raw: String?): String? {
        val trimmed = raw?.trim()?.take(10) ?: return null
        return if (ISO_DATE_REGEX.matches(trimmed)) trimmed else null
    }

    private fun buildProductCreateMap(uid: String, product: Product): Map<String, Any> {
        return mapOf(
            "userId" to uid,
            "name" to product.name.trim().ifBlank { "Producto" }.take(120),
            "category" to product.category.trim().ifBlank { "General" }.take(60),
            "description" to product.description.trim().take(500),
            "price" to product.price.coerceAtLeast(0L),
            "cost" to product.cost.coerceAtLeast(0L),
            "emoji" to product.emoji.trim().ifBlank { "📦" }.take(16),
            "imageUri" to product.imageUri?.trim()?.takeIf { it.isNotBlank() }?.take(MAX_IMAGE_URI_LENGTH),
            "drawableKey" to product.drawableKey?.trim()?.takeIf { it.isNotBlank() }?.take(60),
            "stock" to product.stock?.coerceAtLeast(0L),
            "oldPrice" to product.oldPrice?.takeIf { it > 0L },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    private fun buildPublicProductCreateMap(uid: String, product: Product): Map<String, Any> {
        return mapOf(
            "userId" to uid,
            "name" to product.name.trim().ifBlank { "Producto" }.take(120),
            "category" to product.category.trim().ifBlank { "General" }.take(60),
            "description" to product.description.trim().take(500),
            "price" to product.price.coerceAtLeast(0L),
            "emoji" to product.emoji.trim().ifBlank { "📦" }.take(16),
            "imageUri" to product.imageUri?.trim()?.takeIf { it.isNotBlank() }?.take(MAX_IMAGE_URI_LENGTH),
            "drawableKey" to product.drawableKey?.trim()?.takeIf { it.isNotBlank() }?.take(60),
            "stock" to product.stock?.coerceAtLeast(0L),
            "oldPrice" to product.oldPrice?.takeIf { it > 0L },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    private fun logPublicStreamError(
        error: Throwable,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    private companion object {
        const val ADMIN_EMAIL = "tkplayers151@gmail.com"
        const val PUBLIC_STOREFRONT_COLLECTION = "storefront"
        const val PUBLIC_STORE_DOC_ID = "main"
        const val MAX_IMAGE_URI_LENGTH = 250_000
        val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
        val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    }
}
