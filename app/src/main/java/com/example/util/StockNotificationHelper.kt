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
import com.example.data.model.Product

object StockNotificationHelper {

    const val CHANNEL_ID_LOW_STOCK = "tendencia_low_stock_alerts"
    const val EXTRA_OPEN_ADMIN = "extra_open_admin"
    const val EXTRA_ADMIN_TAB = "extra_admin_tab"
    private const val BATCH_NOTIFICATION_ID = 4201
    private const val NOTIFICATION_TAG = "low_stock"
    private const val TAG = "StockNotificationHelper"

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

    fun ensureLowStockChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID_LOW_STOCK)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID_LOW_STOCK,
                    "Alertas de inventario bajo",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifica al administrador cuando un producto en tendencia tiene pocas unidades o se agota."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun notifyLowStockProducts(
        context: Context,
        newlyAlerted: List<Product>,
        totalLowCount: Int,
        threshold: Long
    ): Boolean {
        if (newlyAlerted.isEmpty()) return false
        if (!hasNotificationPermission(context)) return false

        ensureLowStockChannel(context)
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false

        val openAdminIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_OPEN_ADMIN, true)
            putExtra(EXTRA_ADMIN_TAB, "PRODUCTOS")
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            BATCH_NOTIFICATION_ID,
            openAdminIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (title, shortBody, expandedBody, notifId) = if (newlyAlerted.size == 1) {
            val prod = newlyAlerted.first()
            val qty = prod.stock ?: 0L
            val heading = if (qty <= 0L) {
                "Producto agotado: ${prod.name}"
            } else {
                "Inventario bajo: ${prod.name}"
            }
            val body = if (qty <= 0L) {
                "Sin existencias en tienda (umbral ≤ $threshold). Toca para reponer stock."
            } else {
                "Quedan $qty unidad${if (qty == 1L) "" else "es"} (umbral ≤ $threshold). Toca para reponer."
            }
            val extraLine = if (totalLowCount > 1) {
                "$body\nTotal en alerta: $totalLowCount productos."
            } else {
                body
            }
            Quad(heading, body, extraLine, 5000 + (prod.id.hashCode() and 0x0FFF))
        } else {
            val heading = "${newlyAlerted.size} productos con inventario bajo"
            val summary = newlyAlerted.take(3).joinToString(", ") { "${it.name} (${it.stock ?: 0})" }
            val lines = newlyAlerted.joinToString("\n") { p ->
                val q = p.stock ?: 0L
                val statusText = if (q <= 0L) "Agotado" else "$q u."
                "• ${p.name}: $statusText"
            }
            Quad(
                heading,
                summary,
                "$lines\nUmbral configurado: ≤ $threshold u.",
                BATCH_NOTIFICATION_ID
            )
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_LOW_STOCK)
            .setSmallIcon(R.drawable.ic_stat_inventory_alert)
            .setContentTitle(title)
            .setContentText(shortBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            manager.notify(NOTIFICATION_TAG, notifId, notification)
            true
        } catch (se: SecurityException) {
            Log.w(TAG, "Permiso de notificaciones denegado al emitir alerta", se)
            false
        }
    }

    fun cancelLowStockNotifications(context: Context) {
        try {
            val sysManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val active = sysManager?.activeNotifications.orEmpty()
            val compat = NotificationManagerCompat.from(context)
            var cancelledAny = false
            active.forEach { sbn ->
                if (sbn.tag == NOTIFICATION_TAG) {
                    compat.cancel(NOTIFICATION_TAG, sbn.id)
                    cancelledAny = true
                }
            }
            if (!cancelledAny) {
                compat.cancel(NOTIFICATION_TAG, BATCH_NOTIFICATION_ID)
            }
        } catch (e: Exception) {
            Log.w(TAG, "No se pudieron limpiar las notificaciones", e)
        }
    }

    private data class Quad(
        val title: String,
        val shortBody: String,
        val expandedBody: String,
        val id: Int
    )
}
