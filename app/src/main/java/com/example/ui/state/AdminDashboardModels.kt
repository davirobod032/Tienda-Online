package com.example.ui.state

import com.example.data.model.Product
import com.example.data.model.Sale

enum class AdminPeriod(val label: String, val subtitle: String) {
    HOY("Hoy", "hoy"),
    SEMANA("7 días", "últimos 7 días"),
    MES("Mes", "este mes"),
    TODO("Todo", "todo el tiempo")
}

data class DailyChartPoint(
    val isoDate: String,
    val label: String,
    val fullLabel: String = label,
    val total: Long,
    val expensesTotal: Long = 0L,
    val orderCount: Int = 0,
    val unitsSold: Int = 0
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
    val dailySalesHistory: List<DailyChartPoint> = emptyList(),
    val weeklyChart: List<WeeklyPerformancePoint> = emptyList(),
    val weeklySalesTrends: List<WeeklyPerformancePoint> = emptyList(),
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

data class CommerceRealtimeState(
    val productsCount: Int = 0,
    val cartUnitsCount: Int = 0,
    val salesCount: Int = 0,
    val expensesCount: Int = 0,
    val isSyncing: Boolean = true,
    val errorMessage: String? = null
)
