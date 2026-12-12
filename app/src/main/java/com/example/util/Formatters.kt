package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.model.CartItem
import com.example.data.model.Expense
import com.example.data.model.Product
import com.example.data.model.Sale
import java.io.File
import java.io.FileOutputStream
import java.text.Normalizer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private val copFormat: NumberFormat by lazy {
    NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO")).apply {
        maximumFractionDigits = 0
    }
}

fun formatCop(amount: Long): String = "$${copFormat.format(amount)}"

fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun generateOrderCode(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val suffix = (1..5).map { chars.random() }.joinToString("")
    return "TS-$suffix"
}

fun openWhatsAppMessage(context: Context, phoneDigits: String, message: String) {
    val cleanPhone = phoneDigits.filter { it.isDigit() }
    val uri = Uri.parse("https://wa.me/$cleanPhone?text=${Uri.encode(message)}")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        // Handled gracefully when no WhatsApp/browser app is available on device
    }
}

fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        // Handled gracefully when no browser app is available
    }
}

fun buildProductShareUrl(
    product: Product,
    storeName: String = "Tendencia Shop"
): String {
    val storeSlug = Normalizer.normalize(storeName.ifBlank { "tendencia-shop" }, Normalizer.Form.NFD)
        .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        .lowercase()
        .replace("[^a-z0-9]+".toRegex(), "")
        .ifBlank { "tendenciashop" }
    val productSlug = Normalizer.normalize(product.name.ifBlank { "producto" }, Normalizer.Form.NFD)
        .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        .lowercase()
        .replace("[^a-z0-9]+".toRegex(), "-")
        .trim('-')
        .take(40)
        .ifBlank { "articulo" }
    val cleanId = product.id.trim().ifBlank { "item" }
    return "https://$storeSlug.shop/p/$cleanId-$productSlug"
}

private fun buildProductShareText(
    product: Product,
    storeName: String
): String {
    val safeStore = storeName.ifBlank { "Tendencia Shop" }
    val link = buildProductShareUrl(product, safeStore)
    return buildString {
        appendLine("Mira este artículo en $safeStore:")
        append("*${product.name}* — ${formatCop(product.price)}")
        if (product.hasDiscount && product.oldPrice != null) {
            append(" (Antes ${formatCop(product.oldPrice)}, -${product.discountPercent}%)")
        }
        if (product.description.isNotBlank()) {
            appendLine()
            append(product.description.trim())
        }
        appendLine()
        append("Ver producto: $link")
    }
}

fun shareProduct(
    context: Context,
    product: Product,
    storeName: String = "Tendencia Shop"
) {
    val text = buildProductShareText(product, storeName)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${product.name} · ${storeName.ifBlank { "Tendencia Shop" }}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Compartir enlace del producto"))
    } catch (_: android.content.ActivityNotFoundException) {
        // Handled gracefully when no share target app is available
    }
}

fun shareProductToWhatsApp(
    context: Context,
    product: Product,
    storeName: String = "Tendencia Shop"
) {
    val text = buildProductShareText(product, storeName)
    val uri = Uri.parse("https://wa.me/?text=${Uri.encode(text)}")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        shareProduct(context, product, storeName)
    }
}

fun buildWhatsAppOrderMessage(
    code: String,
    customerName: String,
    customerPhone: String,
    address: String,
    notes: String,
    items: List<CartItem>,
    subtotal: Long,
    discountAmount: Long,
    discountCode: String?,
    shipping: Long,
    total: Long
): String = buildString {
    appendLine("*Nuevo pedido — $code*")
    appendLine()
    appendLine("*Cliente:* $customerName")
    appendLine("*Tel:* $customerPhone")
    if (address.isNotBlank()) appendLine("*Dirección:* $address")
    if (notes.isNotBlank()) appendLine("*Notas:* $notes")
    appendLine()
    appendLine("*Productos:*")
    items.forEach { item ->
        appendLine("• ${item.quantity} x ${item.product.name} — ${formatCop(item.lineSubtotal)}")
    }
    appendLine()
    appendLine("Subtotal: ${formatCop(subtotal)}")
    if (discountAmount > 0L) {
        val codeSuffix = if (!discountCode.isNullOrBlank()) " ($discountCode)" else ""
        appendLine("Descuento$codeSuffix: -${formatCop(discountAmount)}")
    }
    appendLine("Envío: ${if (shipping > 0L) formatCop(shipping) else "Gratis / Por confirmar"}")
    appendLine("*Total: ${formatCop(total)}*")
    appendLine()
    append("Código de seguimiento: *$code*")
}

fun shareSalesCsv(context: Context, sales: List<Sale>) {
    val rows = buildString {
        appendLine("Fecha,Codigo,Producto,Cantidad,Cliente,Total,Costo,Utilidad,Estado")
        sales.forEach { s ->
            appendLine(
                listOf(
                    s.date,
                    s.tracking,
                    s.productName,
                    s.qty.toString(),
                    s.customer,
                    s.total.toString(),
                    s.cost.toString(),
                    s.profit.toString(),
                    s.status
                ).joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" }
            )
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, "ventas_tendencia_shop.csv")
        putExtra(Intent.EXTRA_TEXT, rows)
    }
    context.startActivity(Intent.createChooser(intent, "Exportar ventas CSV"))
}

fun shareExpensesCsv(context: Context, expenses: List<Expense>) {
    val rows = buildString {
        appendLine("Fecha,Concepto,Categoria,Monto")
        expenses.forEach { e ->
            appendLine(
                listOf(
                    e.date,
                    e.concept,
                    e.category,
                    e.amount.toString()
                ).joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" }
            )
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, "gastos_tendencia_shop.csv")
        putExtra(Intent.EXTRA_TEXT, rows)
    }
    context.startActivity(Intent.createChooser(intent, "Exportar gastos CSV"))
}

fun saveResizedProductImage(context: Context, sourceUri: Uri): String? {
    return try {
        val input = context.contentResolver.openInputStream(sourceUri) ?: return null
        val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
        val maxSide = max(original.width, original.height).coerceAtLeast(1)
        val scale = min(1f, 480f / maxSide.toFloat())
        val targetW = (original.width * scale).toInt().coerceAtLeast(1)
        val targetH = (original.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(original, targetW, targetH, true)
        } else {
            original
        }
        val baos = java.io.ByteArrayOutputStream()
        var quality = 78
        var bytes: ByteArray
        do {
            baos.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            bytes = baos.toByteArray()
            quality -= 12
        } while (bytes.size > 110_000 && quality >= 30)

        if (scaled !== original) scaled.recycle()
        original.recycle()

        val encoded = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        "data:image/jpeg;base64,$encoded"
    } catch (_: Exception) {
        null
    }
}
