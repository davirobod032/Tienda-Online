package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SaleStatus(val wireValue: String, val label: String) {
    PENDIENTE("pendiente", "Pendiente"),
    ENVIADO("enviado", "Enviado"),
    ENTREGADO("entregado", "Entregado"),
    CANCELADO("cancelado", "Cancelado");

    companion object {
        fun fromWire(raw: String?): SaleStatus =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: PENDIENTE
    }
}

enum class DiscountType(val wireValue: String, val label: String) {
    PERCENT("percent", "Porcentaje (%)"),
    FIXED("fixed", "Monto fijo ($)");

    companion object {
        fun fromWire(raw: String?): DiscountType =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: PERCENT
    }
}

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    @DocumentId val id: String = "main",
    val userId: String = "",
    val name: String = "Tendencia Shop",
    val whatsapp: String = "573000000000",
    val promo: String = "Pide por WhatsApp y confirma tu pedido antes de pagar",
    val envios: String = "Te confirmamos por WhatsApp el costo y el tiempo de entrega de tu pedido antes de que pagues.",
    val pagos: String = "Acordamos contigo el medio de pago por el chat. No pagas hasta confirmar tu pedido.",
    val cambios: String = "Si tu producto llega con algún problema, escríbenos por WhatsApp y lo revisamos contigo.",
    val freeShipOver: Long = 80000L,
    val shipFlat: Long = 6000L,
    val lowStock: Long = 5L,
    val instagram: String = "",
    val tiktok: String = "",
    val adminPin: String = "2398",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "General",
    val description: String = "",
    val price: Long = 0L,
    val cost: Long = 0L,
    val emoji: String = "📦",
    val imageUri: String? = null,
    val drawableKey: String? = null,
    val stock: Long? = null,
    val oldPrice: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isOutOfStock: Boolean get() = stock != null && stock <= 0L
    val hasDiscount: Boolean get() = oldPrice != null && oldPrice > price
    val discountPercent: Int
        get() = if (hasDiscount && oldPrice != null && oldPrice > 0L) {
            (((oldPrice - price).toDouble() / oldPrice.toDouble()) * 100.0).toInt().coerceIn(1, 99)
        } else 0
    val unitMargin: Long get() = price - cost
}

@Keep
@IgnoreExtraProperties
data class Sale(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val productName: String = "",
    val qty: Long = 1L,
    val total: Long = 0L,
    val cost: Long = 0L,
    val customer: String = "",
    val tracking: String = "",
    val status: String = SaleStatus.PENDIENTE.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: SaleStatus get() = SaleStatus.fromWire(status)
    val profit: Long get() = total - cost
}

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val concept: String = "",
    val category: String = "Publicidad",
    val amount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Discount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val discountType: String = DiscountType.PERCENT.wireValue,
    val value: Long = 0L,
    val minAmount: Long = 0L,
    val active: Boolean = true,
    val description: String = "",
    val expiresAt: String? = null,
    val usageLimit: Long? = null,
    val usedCount: Long = 0L,
    val showInCart: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: DiscountType get() = DiscountType.fromWire(discountType)

    fun checkExpired(todayIso: String): Boolean {
        val exp = expiresAt?.trim()?.take(10) ?: return false
        return exp.length == 10 && exp < todayIso
    }

    fun checkUsageExhausted(): Boolean =
        usageLimit != null && usageLimit > 0L && usedCount >= usageLimit

    fun checkRedeemable(todayIso: String): Boolean =
        active && !checkExpired(todayIso) && !checkUsageExhausted()

    fun remainingUses(): Long? =
        usageLimit?.takeIf { it > 0L }?.let { (it - usedCount).coerceAtLeast(0L) }
}

@Keep
@IgnoreExtraProperties
data class ProductReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val authorName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val date: String = "",
    val verifiedPurchase: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ProductRatingSummary(
    val averageRating: Float = 0f,
    val reviewCount: Int = 0,
    val distribution: Map<Int, Int> = emptyMap()
) {
    companion object {
        fun fromReviews(reviews: List<ProductReview>): ProductRatingSummary {
            if (reviews.isEmpty()) return ProductRatingSummary()
            val avg = reviews.map { it.rating.coerceIn(1, 5) }.average().toFloat()
            val dist = (1..5).associateWith { stars ->
                reviews.count { it.rating.coerceIn(1, 5) == stars }
            }
            return ProductRatingSummary(
                averageRating = avg,
                reviewCount = reviews.size,
                distribution = dist
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CloudCartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CartItem(
    val product: Product,
    val quantity: Int
) {
    val lineSubtotal: Long get() = product.price * quantity
    val lineCost: Long get() = product.cost * quantity
}

data class OrderLineSnapshot(
    val productId: String = "",
    val productName: String = "",
    val quantity: Int = 1,
    val unitPrice: Long = 0L,
    val emoji: String = "📦"
) {
    val lineTotal: Long get() = unitPrice * quantity
}

data class LastOrder(
    val code: String,
    val date: String,
    val total: Long,
    val itemCount: Int,
    val name: String,
    val phone: String,
    val address: String,
    val notes: String,
    val status: SaleStatus = SaleStatus.PENDIENTE,
    val subtotal: Long = total,
    val discountAmount: Long = 0L,
    val shippingCost: Long = 0L,
    val items: List<OrderLineSnapshot> = emptyList(),
    val isLiveSynced: Boolean = false
)

data class OrderStatusAlert(
    val id: String,
    val orderCode: String,
    val customerName: String = "",
    val itemSummary: String = "",
    val total: Long = 0L,
    val previousStatus: String = SaleStatus.PENDIENTE.wireValue,
    val newStatus: String = SaleStatus.ENVIADO.wireValue,
    val date: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val read: Boolean = false
) {
    val previousStatusEnum: SaleStatus get() = SaleStatus.fromWire(previousStatus)
    val newStatusEnum: SaleStatus get() = SaleStatus.fromWire(newStatus)
}

object DefaultCatalogSeed {
    val defaultStoreConfig = StoreConfig()

    val defaultProducts = listOf(
        Product(
            id = "p1",
            name = "Anillos de promesa para parejas",
            category = "Joyería",
            description = "Set de 2 anillos a juego en acabado metálico, ideal para regalo especial.",
            price = 35000L,
            cost = 14000L,
            emoji = "💍",
            drawableKey = "jewelry",
            stock = 20L
        ),
        Product(
            id = "p2",
            name = "Dije locket con foto personalizada",
            category = "Personalizado",
            description = "Collar en forma de sobre secreto que guarda una foto en su interior.",
            price = 42000L,
            cost = 17000L,
            emoji = "💌",
            drawableKey = "jewelry",
            stock = 15L
        ),
        Product(
            id = "p3",
            name = "Gafas de sol marco grueso",
            category = "Moda",
            description = "Estilo oversized de alta tendencia con filtro de protección UV400.",
            price = 38000L,
            cost = 15000L,
            emoji = "🕶️",
            drawableKey = "sunglasses",
            stock = 30L
        ),
        Product(
            id = "p4",
            name = "Reloj esqueleto para hombre",
            category = "Relojes",
            description = "Esfera transparente con mecanismo mecánico a la vista y correa premium.",
            price = 89000L,
            cost = 38000L,
            emoji = "⌚",
            drawableKey = "watch",
            stock = 8L
        ),
        Product(
            id = "p5",
            name = "Gafas sin marco con degradé",
            category = "Moda",
            description = "Lentes ultraligeros con degradé cálido y detalles dorados.",
            price = 36000L,
            cost = 14000L,
            emoji = "😎",
            drawableKey = "sunglasses",
            oldPrice = 45000L,
            stock = 25L
        ),
        Product(
            id = "p6",
            name = "Protector térmico de parabrisas",
            category = "Auto",
            description = "Cubierta plegable reflectiva para proteger el tablero y vidrio del vehículo.",
            price = 45000L,
            cost = 18000L,
            emoji = "🚗",
            stock = 12L
        ),
        Product(
            id = "p7",
            name = "Audífonos inalámbricos Pro ANC",
            category = "Electrónica",
            description = "Cancelación activa de ruido, estuche de carga rápida y 30 horas de batería.",
            price = 98000L,
            cost = 42000L,
            emoji = "🎧",
            oldPrice = 125000L,
            stock = 14L
        ),
        Product(
            id = "p8",
            name = "Lámpara lunar LED 3D táctil",
            category = "Hogar",
            description = "Luz ambiental recargable con base de madera y 16 tonos regulables.",
            price = 54000L,
            cost = 21000L,
            emoji = "🌙",
            stock = 18L
        )
    )

    val defaultDiscounts = listOf(
        Discount(
            id = "d1",
            code = "BIENVENIDA10",
            discountType = DiscountType.PERCENT.wireValue,
            value = 10L,
            minAmount = 0L,
            active = true,
            description = "10% de descuento en tu primera compra",
            showInCart = true
        ),
        Discount(
            id = "d2",
            code = "AHORRA15K",
            discountType = DiscountType.FIXED.wireValue,
            value = 15000L,
            minAmount = 80000L,
            active = true,
            description = "Ahorra $15.000 en pedidos desde $80.000",
            showInCart = true
        )
    )

    val defaultReviews = listOf(
        ProductReview(
            id = "r1",
            productId = "p1",
            authorName = "Valentina R.",
            rating = 5,
            comment = "El acabado metálico se ve súper elegante y el ajuste es cómodo para uso diario.",
            date = "2026-12-08",
            verifiedPurchase = true
        ),
        ProductReview(
            id = "r2",
            productId = "p1",
            authorName = "Mateo G.",
            rating = 5,
            comment = "Perfectos para regalo de aniversario, llegaron bien empacados por contraentrega.",
            date = "2026-12-05",
            verifiedPurchase = true
        ),
        ProductReview(
            id = "r3",
            productId = "p2",
            authorName = "Camila S.",
            rating = 5,
            comment = "Guardé nuestra foto favorita adentro y el detalle del sobre encanta.",
            date = "2026-12-07",
            verifiedPurchase = true
        ),
        ProductReview(
            id = "r4",
            productId = "p3",
            authorName = "Sofía M.",
            rating = 4,
            comment = "Súper livianas y bloquean muy bien el sol. El marco grueso queda increíble.",
            date = "2026-12-06",
            verifiedPurchase = true
        ),
        ProductReview(
            id = "r5",
            productId = "p4",
            authorName = "Andrés L.",
            rating = 5,
            comment = "El mecanismo a la vista llama muchísimo la atención, se siente muy sólido.",
            date = "2026-12-09",
            verifiedPurchase = true
        ),
        ProductReview(
            id = "r6",
            productId = "p4",
            authorName = "Julián P.",
            rating = 4,
            comment = "Excelente relación calidad-precio y la correa es muy cómoda.",
            date = "2026-12-04",
            verifiedPurchase = false
        ),
        ProductReview(
            id = "r7",
            productId = "p5",
            authorName = "Laura V.",
            rating = 5,
            comment = "El degradé cálido y los detalles dorados combinan con todo.",
            date = "2026-12-07",
            verifiedPurchase = true
        ),
        ProductReview(
            id = "r8",
            productId = "p6",
            authorName = "Carlos H.",
            rating = 5,
            comment = "Se pliega en segundos y mantiene fresco el tablero bajo el sol.",
            date = "2026-12-03",
            verifiedPurchase = true
        ),
        ProductReview(
            id = "r9",
            productId = "p7",
            authorName = "Daniela T.",
            rating = 5,
            comment = "El sonido tiene excelentes bajos y la batería dura toda la semana.",
            date = "2026-12-09",
            verifiedPurchase = true
        ),
        ProductReview(
            id = "r10",
            productId = "p8",
            authorName = "Paula C.",
            rating = 5,
            comment = "Ilumina hermoso el dormitorio y el control táctil responde al instante.",
            date = "2026-12-08",
            verifiedPurchase = true
        )
    )
}
