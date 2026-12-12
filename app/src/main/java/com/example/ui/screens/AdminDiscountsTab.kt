package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Discount
import com.example.data.model.DiscountType
import com.example.ui.components.AnimatedNumericRollover
import com.example.ui.components.ShopifyInteractiveCard
import com.example.ui.components.ShopifyStaggeredEntrance
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTendenciaColors
import com.example.util.formatCop
import com.example.util.todayIsoDate
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class CouponFilter(val label: String) {
    ALL("Todos"),
    ACTIVE("Activos"),
    PAUSED("Pausados"),
    UNAVAILABLE("Vencidos / Agotados")
}

private enum class CouponStatusKind(val label: String) {
    ACTIVE("Activo"),
    PAUSED("Pausado"),
    EXPIRED("Expirado"),
    EXHAUSTED("Agotado")
}

private val ISO_DATE_FORMAT_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

private fun resolveStatusKind(discount: Discount, todayIso: String): CouponStatusKind = when {
    !discount.active -> CouponStatusKind.PAUSED
    discount.checkExpired(todayIso) -> CouponStatusKind.EXPIRED
    discount.checkUsageExhausted() -> CouponStatusKind.EXHAUSTED
    else -> CouponStatusKind.ACTIVE
}

private fun isoDatePlusDays(days: Int): String {
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

@Composable
fun AdminDiscountsTab(
    discounts: List<Discount>,
    onAddDiscount: (Discount) -> Unit,
    onUpdateDiscount: (Discount) -> Unit,
    onToggleDiscount: (String, Boolean) -> Unit,
    onDeleteDiscount: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    val clipboard = LocalClipboardManager.current
    val today = remember { todayIsoDate() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(CouponFilter.ALL) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingDiscount by remember { mutableStateOf<Discount?>(null) }
    var deletingDiscount by remember { mutableStateOf<Discount?>(null) }
    var copiedCode by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedCode) {
        if (copiedCode != null) {
            delay(1800L)
            copiedCode = null
        }
    }

    val activeCount = remember(discounts, today) {
        discounts.count { it.checkRedeemable(today) }
    }
    val inactiveCount = remember(discounts, today) {
        discounts.count { !it.checkRedeemable(today) }
    }
    val totalRedemptions = remember(discounts) {
        discounts.sumOf { it.usedCount }
    }

    val filteredDiscounts = remember(discounts, searchQuery, selectedFilter, today) {
        val q = searchQuery.trim().lowercase()
        discounts.filter { disc ->
            val status = resolveStatusKind(disc, today)
            val filterOk = when (selectedFilter) {
                CouponFilter.ALL -> true
                CouponFilter.ACTIVE -> status == CouponStatusKind.ACTIVE
                CouponFilter.PAUSED -> status == CouponStatusKind.PAUSED
                CouponFilter.UNAVAILABLE -> status == CouponStatusKind.EXPIRED || status == CouponStatusKind.EXHAUSTED
            }
            val searchOk = q.isBlank() ||
                disc.code.lowercase().contains(q) ||
                disc.description.lowercase().contains(q)
            filterOk && searchOk
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cupones de descuento",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Configura códigos, vigencia, usos y visibilidad en el carrito",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { showCreateSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("create_discount_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nuevo cupón")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CouponKpiCard(
                    title = "Activos",
                    value = activeCount.toString(),
                    accentColor = ext.success,
                    modifier = Modifier.weight(1f)
                )
                CouponKpiCard(
                    title = "Inactivos",
                    value = inactiveCount.toString(),
                    accentColor = if (inactiveCount > 0) ext.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                CouponKpiCard(
                    title = "Usos totales",
                    value = totalRedemptions.toString(),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar por código o descripción...") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discount_search_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CouponFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) }
                        )
                    }
                }
            }
        }

        if (filteredDiscounts.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalOffer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (discounts.isEmpty()) "Aún no tienes cupones creados" else "Sin cupones para este filtro",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (discounts.isEmpty()) {
                                "Crea tu primer cupón para impulsar tus pedidos por WhatsApp."
                            } else {
                                "Prueba otro filtro o crea un nuevo código promocional."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filteredDiscounts, key = { _, d -> d.id }) { index, disc ->
                ShopifyStaggeredEntrance(
                    index = index,
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(220),
                        placementSpec = spring(
                            dampingRatio = 0.84f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        fadeOutSpec = tween(160)
                    )
                ) {
                    AdminDiscountCard(
                        discount = disc,
                        todayIso = today,
                        isRecentlyCopied = copiedCode == disc.code,
                        onCopyCode = {
                            clipboard.setText(AnnotatedString(disc.code))
                            copiedCode = disc.code
                        },
                        onToggleActive = { onToggleDiscount(disc.id, it) },
                        onEdit = { editingDiscount = disc },
                        onDelete = { deletingDiscount = disc }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCreateSheet) {
        DiscountEditorSheet(
            initialDiscount = null,
            existingCodes = discounts.map { it.code.uppercase() }.toSet(),
            onDismiss = { showCreateSheet = false },
            onSave = { newDiscount ->
                onAddDiscount(newDiscount)
                showCreateSheet = false
            }
        )
    }

    if (editingDiscount != null) {
        val current = editingDiscount!!
        DiscountEditorSheet(
            initialDiscount = current,
            existingCodes = discounts.filter { it.id != current.id }.map { it.code.uppercase() }.toSet(),
            onDismiss = { editingDiscount = null },
            onSave = { updated ->
                onUpdateDiscount(updated)
                editingDiscount = null
            }
        )
    }

    if (deletingDiscount != null) {
        AlertDialog(
            onDismissRequest = { deletingDiscount = null },
            title = { Text("¿Eliminar cupón?") },
            text = {
                Text("Se eliminará el cupón \"${deletingDiscount!!.code}\" de forma permanente.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDiscount(deletingDiscount!!.id)
                        deletingDiscount = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deletingDiscount = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CouponKpiCard(
    title: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    ShopifyInteractiveCard(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        defaultElevation = 1.dp,
        hoverElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedNumericRollover(value = value) { animatedVal ->
                Text(
                    text = animatedVal,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminDiscountCard(
    discount: Discount,
    todayIso: String,
    isRecentlyCopied: Boolean,
    onCopyCode: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    val status = resolveStatusKind(discount, todayIso)
    val (statusBg, statusFg) = when (status) {
        CouponStatusKind.ACTIVE -> ext.successContainer to ext.success
        CouponStatusKind.PAUSED -> ext.subtleSurface to MaterialTheme.colorScheme.onSurfaceVariant
        CouponStatusKind.EXPIRED -> ext.warningContainer to ext.warning
        CouponStatusKind.EXHAUSTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
    }

    val benefitLabel = if (discount.typeEnum == DiscountType.PERCENT) {
        "${discount.value}% OFF"
    } else {
        "${formatCop(discount.value)} OFF"
    }

    ShopifyInteractiveCard(
        onClick = onEdit,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        defaultElevation = 1.dp,
        hoverElevation = 5.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.subtleSurface,
                        border = BorderStroke(1.dp, ext.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = discount.code,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            IconButton(
                                onClick = onCopyCode,
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRecentlyCopied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = "Copiar código ${discount.code}",
                                    tint = if (isRecentlyCopied) ext.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = benefitLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = status,
                    transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(130))) },
                    label = "coupon_status_badge"
                ) { st ->
                    val (bg, fg) = when (st) {
                        CouponStatusKind.ACTIVE -> ext.successContainer to ext.success
                        CouponStatusKind.PAUSED -> ext.subtleSurface to MaterialTheme.colorScheme.onSurfaceVariant
                        CouponStatusKind.EXPIRED -> ext.warningContainer to ext.warning
                        CouponStatusKind.EXHAUSTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = bg
                    ) {
                        Text(
                            text = st.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (discount.description.isNotBlank()) {
                Text(
                    text = discount.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CouponMetaChip(
                    text = if (discount.minAmount > 0L) "Mínimo: ${formatCop(discount.minAmount)}" else "Sin compra mínima"
                )
                CouponMetaChip(
                    text = if (discount.usageLimit != null && discount.usageLimit > 0L) {
                        "Usos: ${discount.usedCount} / ${discount.usageLimit}"
                    } else {
                        "Usos: ${discount.usedCount} (ilimitado)"
                    }
                )
                CouponMetaChip(
                    text = if (!discount.expiresAt.isNullOrBlank()) {
                        "Vence: ${discount.expiresAt}"
                    } else {
                        "Sin vencimiento"
                    }
                )
                CouponMetaChip(
                    text = if (discount.showInCart) "Visible en carrito" else "Solo código manual"
                )
            }

            HorizontalDivider(color = ext.cardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Switch(
                        checked = discount.active,
                        onCheckedChange = onToggleActive,
                        modifier = Modifier.testTag("discount_toggle_${discount.code}")
                    )
                    Text(
                        text = if (discount.active) "Habilitado" else "Pausado",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_discount_${discount.code}")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Editar")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_discount_${discount.code}")
                    ) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Eliminar cupón ${discount.code}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CouponMetaChip(text: String) {
    val ext = LocalTendenciaColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ext.subtleSurface
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscountEditorSheet(
    initialDiscount: Discount?,
    existingCodes: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Discount) -> Unit
) {
    val ext = LocalTendenciaColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialDiscount != null

    var code by remember { mutableStateOf(initialDiscount?.code.orEmpty()) }
    var type by remember { mutableStateOf(initialDiscount?.typeEnum ?: DiscountType.PERCENT) }
    var valueInput by remember { mutableStateOf(initialDiscount?.value?.takeIf { it > 0L }?.toString().orEmpty()) }
    var minAmountInput by remember { mutableStateOf(initialDiscount?.minAmount?.takeIf { it > 0L }?.toString().orEmpty()) }
    var description by remember { mutableStateOf(initialDiscount?.description.orEmpty()) }
    var expiresAtInput by remember { mutableStateOf(initialDiscount?.expiresAt.orEmpty()) }
    var usageLimitInput by remember { mutableStateOf(initialDiscount?.usageLimit?.takeIf { it > 0L }?.toString().orEmpty()) }
    var active by remember { mutableStateOf(initialDiscount?.active ?: true) }
    var showInCart by remember { mutableStateOf(initialDiscount?.showInCart ?: true) }

    val cleanCode = code.trim().uppercase().replace(" ", "").take(30)
    val numericValue = valueInput.toLongOrNull() ?: 0L
    val numericMin = minAmountInput.toLongOrNull() ?: 0L
    val trimmedExpiry = expiresAtInput.trim()
    val numericLimit = usageLimitInput.toLongOrNull()

    val validationError = when {
        cleanCode.length < 2 -> "Ingresa un código de al menos 2 caracteres."
        existingCodes.contains(cleanCode) -> "Ya existe otro cupón con el código $cleanCode."
        numericValue <= 0L -> "Ingresa un valor de descuento mayor a 0."
        type == DiscountType.PERCENT && numericValue > 100L -> "El porcentaje no puede superar 100%."
        trimmedExpiry.isNotBlank() && !ISO_DATE_FORMAT_REGEX.matches(trimmedExpiry) ->
            "Usa formato YYYY-MM-DD para la fecha (ej. 2026-12-31)."
        usageLimitInput.isNotBlank() && (numericLimit == null || numericLimit < 1L) ->
            "El límite de usos debe ser mayor o igual a 1."
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isEditing) "Editar cupón" else "Nuevo cupón de descuento",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            // Live preview badge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.subtleSurface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (cleanCode.isBlank()) "TUCODIGO" else cleanCode,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = description.trim().ifBlank {
                                if (numericMin > 0L) "Válido desde ${formatCop(numericMin)}" else "Aplica en todo el catálogo"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        val previewVal = when {
                            numericValue <= 0L -> if (type == DiscountType.PERCENT) "0% OFF" else "$0 OFF"
                            type == DiscountType.PERCENT -> "${numericValue.coerceAtMost(100L)}% OFF"
                            else -> "${formatCop(numericValue)} OFF"
                        }
                        Text(
                            text = previewVal,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = code,
                onValueChange = { code = it.uppercase().replace(" ", "").take(30) },
                label = { Text("Código promocional *") },
                placeholder = { Text("Ej. VIP20") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discount_code_field")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscountType.entries.forEach { dt ->
                    FilterChip(
                        selected = dt == type,
                        onClick = { type = dt },
                        label = { Text(dt.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = valueInput,
                    onValueChange = { valueInput = it.filter { ch -> ch.isDigit() }.take(9) },
                    label = { Text(if (type == DiscountType.PERCENT) "Porcentaje (1-100) *" else "Descuento ($) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("discount_value_field")
                )
                OutlinedTextField(
                    value = minAmountInput,
                    onValueChange = { minAmountInput = it.filter { ch -> ch.isDigit() }.take(9) },
                    label = { Text("Compra mínima ($)") },
                    placeholder = { Text("0 = sin mínimo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("discount_min_field")
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(140) },
                label = { Text("Descripción para el cliente (opcional)") },
                placeholder = { Text("Ej. Válido en accesorios seleccionados") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discount_description_field")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = expiresAtInput,
                    onValueChange = { expiresAtInput = it.filter { ch -> ch.isDigit() || ch == '-' }.take(10) },
                    label = { Text("Fecha límite (YYYY-MM-DD, opcional)") },
                    placeholder = { Text("Sin vencimiento") },
                    leadingIcon = { Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = expiresAtInput.isBlank(),
                        onClick = { expiresAtInput = "" },
                        label = { Text("Sin vencimiento") }
                    )
                    val plus7 = remember { isoDatePlusDays(7) }
                    val plus30 = remember { isoDatePlusDays(30) }
                    FilterChip(
                        selected = expiresAtInput == plus7,
                        onClick = { expiresAtInput = plus7 },
                        label = { Text("7 días") }
                    )
                    FilterChip(
                        selected = expiresAtInput == plus30,
                        onClick = { expiresAtInput = plus30 },
                        label = { Text("30 días") }
                    )
                }
            }

            OutlinedTextField(
                value = usageLimitInput,
                onValueChange = { usageLimitInput = it.filter { ch -> ch.isDigit() }.take(6) },
                label = { Text("Límite total de usos (opcional)") },
                placeholder = { Text("Ilimitado") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cupón activo", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Permite que los clientes apliquen este código",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                    HorizontalDivider(color = ext.cardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (showInCart) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text("Mostrar en el carrito", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Aparece como chip tocable para aplicar rápido",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(checked = showInCart, onCheckedChange = { showInCart = it })
                    }
                }
            }

            AnimatedVisibility(visible = validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val safeValue = if (type == DiscountType.PERCENT) {
                        numericValue.coerceIn(1L, 100L)
                    } else {
                        numericValue.coerceAtLeast(1L)
                    }
                    val result = (initialDiscount ?: Discount()).copy(
                        code = cleanCode,
                        discountType = type.wireValue,
                        value = safeValue,
                        minAmount = numericMin.coerceAtLeast(0L),
                        active = active,
                        description = description.trim().take(140),
                        expiresAt = trimmedExpiry.takeIf { it.isNotBlank() },
                        usageLimit = numericLimit?.takeIf { it >= 1L },
                        showInCart = showInCart
                    )
                    onSave(result)
                },
                enabled = validationError == null,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_discount_button")
            ) {
                Text(if (isEditing) "Guardar cambios" else "Crear cupón")
            }
        }
    }
}
