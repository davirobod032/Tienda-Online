package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.LastOrder
import com.example.data.model.OrderStatusAlert
import com.example.data.model.SaleStatus

object OrderNotificationHelper {

    const val CHANNEL_ID_ORDER_STATUS = "tendencia_order_status_alerts"
    const val EXTRA_OPEN_ORDERS = "extra_open_orders"
    const val EXTRA_ORDER_CODE = "extra_order_code"
    private const val NOTIFICATION_TAG = "order_status"
    private const val TEST_NOTIFICATION_ID = 6999
    private const val TAG = "OrderNotificationHelper"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureOrderStatusChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID_ORDER_STATUS)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID_ORDER_STATUS,
                    "Estado de pedidos WhatsApp",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifica en tiempo real cuando tu pedido por WhatsApp cambia a enviado, entregado o cancelado."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun notifyOrderStatusChange(
        context: Context,
        alert: OrderStatusAlert,
        storeName: String
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureOrderStatusChannel(context)
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false

        val openOrdersIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_OPEN_ORDERS, true)
            putExtra(EXTRA_ORDER_CODE, alert.orderCode)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val notifId = 6000 + (alert.orderCode.uppercase().hashCode() and 0x03FF)
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openOrdersIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (title, shortBody, expandedBody) = buildNotificationCopy(alert, storeName)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_ORDER_STATUS)
            .setSmallIcon(R.drawable.ic_stat_order_status)
            .setContentTitle(title)
            .setContentText(shortBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            manager.notify(NOTIFICATION_TAG, notifId, notification)
            true
        } catch (se: SecurityException) {
            Log.w(TAG, "Permiso de notificaciones denegado al emitir alerta de pedido", se)
            false
        }
    }

    fun notifyTestOrderAlert(
        context: Context,
        latestOrder: LastOrder?,
        storeName: String
    ): Boolean {
        val sampleOrder = latestOrder
        val previewAlert = OrderStatusAlert(
            id = "preview_${System.currentTimeMillis()}",
            orderCode = sampleOrder?.code ?: "TS-DEMO1",
            customerName = sampleOrder?.name?.ifBlank { "Cliente" } ?: "Cliente",
            itemSummary = sampleOrder?.items?.firstOrNull()?.productName ?: "Tu pedido de prueba",
            total = sampleOrder?.total ?: 0L,
            previousStatus = SaleStatus.PENDIENTE.wireValue,
            newStatus = SaleStatus.ENVIADO.wireValue,
            date = todayIsoDate(),
            timestampMillis = System.currentTimeMillis(),
            read = false
        )
        if (!hasNotificationPermission(context)) return false
        ensureOrderStatusChannel(context)
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false

        val openOrdersIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_OPEN_ORDERS, true)
            if (sampleOrder != null) {
                putExtra(EXTRA_ORDER_CODE, sampleOrder.code)
            }
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            TEST_NOTIFICATION_ID,
            openOrdersIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (sampleOrder != null) {
            "Vista previa · Pedido ${sampleOrder.code}"
        } else {
            "Alertas activas en $storeName"
        }
        val shortBody = "Así te avisaremos cuando un pedido cambie a Enviado o Entregado."
        val expandedBody = buildString {
            append(shortBody)
            if (sampleOrder != null) {
                append("\nPedido: ${sampleOrder.code} · Estado actual: ${sampleOrder.status.label}")
                if (sampleOrder.total > 0L) {
                    append(" · ${formatCop(sampleOrder.total)}")
                }
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_ORDER_STATUS)
            .setSmallIcon(R.drawable.ic_stat_order_status)
            .setContentTitle(title)
            .setContentText(shortBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            manager.notify(NOTIFICATION_TAG, TEST_NOTIFICATION_ID, notification)
            true
        } catch (se: SecurityException) {
            Log.w(TAG, "Permiso de notificaciones denegado al emitir alerta de prueba", se)
            false
        }
    }

    private fun buildNotificationCopy(
        alert: OrderStatusAlert,
        storeName: String
    ): Triple<String, String, String> {
        val status = alert.newStatusEnum
        val prev = alert.previousStatusEnum
        val safeStore = storeName.ifBlank { "Tendencia Shop" }
        val itemPart = alert.itemSummary.ifBlank { "tu compra" }
        val totalPart = if (alert.total > 0L) " · ${formatCop(alert.total)}" else ""

        return when (status) {
            SaleStatus.PENDIENTE -> Triple(
                "🕒 Pedido ${alert.orderCode} pendiente",
                "Tu pedido en $safeStore está en revisión.",
                "Pedido ${alert.orderCode} ($itemPart$totalPart) está pendiente de confirmación por WhatsApp."
            )
            SaleStatus.ENVIADO -> Triple(
                "🚚 ¡Tu pedido ${alert.orderCode} fue enviado!",
                "$itemPart ya va en camino.",
                "Tu pedido ${alert.orderCode} en $safeStore cambió de ${prev.label} a Enviado. Producto: $itemPart$totalPart. Toca para ver el seguimiento."
            )
            SaleStatus.ENTREGADO -> Triple(
                "✅ ¡Pedido ${alert.orderCode} entregado!",
                "Gracias por tu compra en $safeStore.",
                "Tu pedido ${alert.orderCode} ($itemPart$totalPart) fue marcado como Entregado. Toca para revisar el historial o volver a pedir."
            )
            SaleStatus.CANCELADO -> Triple(
                "⚠️ Pedido ${alert.orderCode} cancelado",
                "Toca para ver detalles o escribir por WhatsApp.",
                "Tu pedido ${alert.orderCode} ($itemPart$totalPart) cambió a Cancelado. Puedes consultarnos por WhatsApp desde Mis pedidos."
            )
        }
    }
}
