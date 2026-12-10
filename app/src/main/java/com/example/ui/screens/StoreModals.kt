package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CartItem
import com.example.data.model.LastOrder
import com.example.data.model.OrderLineSnapshot
import com.example.data.model.Product
import com.example.data.model.SaleStatus
import com.example.data.model.StoreConfig
import com.example.ui.components.ProductMediaBox
import com.example.ui.state.CartSummary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTendenciaColors
import com.example.util.buildWhatsAppOrderMessage
import com.example.util.formatCop
import com.example.util.generateOrderCode
import com.example.util.openWhatsAppMessage
import com.example.util.todayIsoDate

@Composable
internal fun MiniProductStrip(
    title: String,
    products: List<Product>,
    onSelect: (Product) -> Unit
) {
    val ext = LocalTendenciaColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = ext.cardBorder)
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(products, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier
                        .width(126.dp)
                        .clickable { onSelect(item) }
                ) {
                    Column {
                        ProductMediaBox(
                            product = item,
                            emojiSize = 28.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp)
                        )
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatCop(item.price),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartBottomSheet(
    summary: CartSummary,
    storeConfig: StoreConfig,
    onDismiss: () -> Unit,
    onIncrement: (Product) -> Unit,
    onDecrement: (String) -> Unit,
    onRemove: (String) -> Unit,
    onApplyCode: (String) -> Unit,
    onClearCode: () -> Unit,
    onProceedCheckout: () -> Unit
) {
    val ext = LocalTendenciaColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var codeInput by remember { mutableStateOf("") }
    var sheetVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        sheetVisible = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        AnimatedVisibility(
            visible = sheetVisible,
            enter = fadeIn(tween(220)) + slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { it / 10 }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Tu pedido", style = MaterialTheme.typography.headlineSmall)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar carrito")
                    }
                }

                if (summary.items.isNotEmpty() && storeConfig.freeShipOver > 0L) {
                    val progressTarget = (summary.subtotal.toFloat() / storeConfig.freeShipOver.toFloat()).coerceIn(0f, 1f)
                    val progress by animateFloatAsState(
                        targetValue = progressTarget,
                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                        label = "free_ship_progress"
                    )
                    val bannerBg by animateColorAsState(
                        targetValue = if (summary.isFreeShipping) ext.successContainer else ext.subtleSurface,
                        animationSpec = tween(220),
                        label = "free_ship_bg"
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bannerBg
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (summary.isFreeShipping) {
                                    "¡Tienes envío gratis desbloqueado! 🎉"
                                } else {
                                    "Te faltan ${formatCop(summary.freeShippingRemaining)} para envío gratis"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (summary.isFreeShipping) ext.success else MaterialTheme.colorScheme.onSurface
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (summary.isFreeShipping) ext.success else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = summary.items.isEmpty(),
                    transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(150))) },
                    label = "cart_empty_transition"
                ) { isEmpty ->
                    if (isEmpty) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text("Tu carrito está vacío", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Explora el catálogo y agrega tus productos en tendencia.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(summary.items, key = { it.product.id }) { item ->
                                    CartLineItemRow(
                                        item = item,
                                        onIncrement = { onIncrement(item.product) },
                                        onDecrement = { onDecrement(item.product.id) },
                                        onRemove = { onRemove(item.product.id) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }

                            HorizontalDivider(color = ext.cardBorder)

                            AnimatedContent(
                                targetState = summary.appliedCode,
                                transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
                                label = "cart_discount_transition"
                            ) { appliedCode ->
                                if (appliedCode == null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = codeInput,
                                            onValueChange = { codeInput = it.uppercase() },
                                            placeholder = { Text("Código (ej. BIENVENIDA10)") },
                                            leadingIcon = {
                                                Icon(Icons.Outlined.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp))
                                            },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("discount_code_input")
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                onApplyCode(codeInput)
                                                codeInput = ""
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.height(54.dp)
                                        ) {
                                            Text("Aplicar")
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = ext.successContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = appliedCode,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ext.success
                                                )
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Quitar cupón",
                                                    tint = ext.success,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clickable { onClearCode() }
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (summary.discountMinUnmet) "Mínimo no alcanzado" else "-${formatCop(summary.discountAmount)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (summary.discountMinUnmet) MaterialTheme.colorScheme.onSurfaceVariant else ext.success,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            SummaryRow("Subtotal", formatCop(summary.subtotal))
                            SummaryRow(
                                label = "Envío",
                                value = when {
                                    summary.isFreeShipping -> "¡Gratis! 🎉"
                                    summary.shippingCost > 0L -> formatCop(summary.shippingCost)
                                    else -> "Por confirmar"
                                },
                                highlight = summary.isFreeShipping
                            )
                            HorizontalDivider(color = ext.cardBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Total", style = MaterialTheme.typography.titleLarge)
                                AnimatedContent(
                                    targetState = summary.total,
                                    transitionSpec = {
                                        (slideInVertically(tween(180)) { -it / 3 } + fadeIn(tween(180)))
                                            .togetherWith(slideOutVertically(tween(140)) { it / 3 } + fadeOut(tween(140)))
                                    },
                                    label = "cart_total_anim"
                                ) { totalVal ->
                                    Text(
                                        text = formatCop(totalVal),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            Button(
                                onClick = onProceedCheckout,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.whatsapp,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("checkout_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Pedir por WhatsApp", style = MaterialTheme.typography.labelLarge)
                            }

                            Text(
                                text = "Te responderemos para confirmar envío y método de pago.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartLineItemRow(
    item: CartItem,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProductMediaBox(
                product = item.product,
                emojiSize = 24.sp,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.product.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatCop(item.product.price)} c/u",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            QuantityStepper(
                quantity = item.quantity,
                onDecrement = onDecrement,
                onIncrement = onIncrement
            )
            IconButton(onClick = onRemove, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Quitar producto",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun QuantityStepper(
    quantity: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val ext = LocalTendenciaColors.current
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            IconButton(onClick = onDecrement, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Remove, contentDescription = "Disminuir cantidad", modifier = Modifier.size(16.dp))
            }
            AnimatedContent(targetState = quantity, label = "qty_anim") { q ->
                Text(
                    text = q.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            IconButton(onClick = onIncrement, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Add, contentDescription = "Aumentar cantidad", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    val ext = LocalTendenciaColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (highlight) ext.success else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutBottomSheet(
    summary: CartSummary,
    storeConfig: StoreConfig,
    lastOrder: LastOrder?,
    onDismiss: () -> Unit,
    onOrderSubmitted: (LastOrder) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalTendenciaColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(lastOrder?.name.orEmpty()) }
    var phone by remember { mutableStateOf(lastOrder?.phone.orEmpty()) }
    var address by remember { mutableStateOf(lastOrder?.address.orEmpty()) }
    var notes by remember { mutableStateOf(lastOrder?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
            Text("Tus datos para el pedido", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMsg = null },
                label = { Text("Nombre completo *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("checkout_name_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; errorMsg = null },
                label = { Text("Teléfono / WhatsApp *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input")
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Dirección de entrega (opcional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notas para el vendedor (color, talla, referencias)") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            HorizontalDivider(color = ext.cardBorder)
            SummaryRow("Subtotal (${summary.totalCount} prod.)", formatCop(summary.subtotal))
            if (summary.discountAmount > 0L) {
                SummaryRow("Descuento", "-${formatCop(summary.discountAmount)}", highlight = true)
            }
            SummaryRow(
                "Envío",
                if (summary.isFreeShipping) "¡Gratis!" else if (summary.shippingCost > 0L) formatCop(summary.shippingCost) else "Por confirmar",
                highlight = summary.isFreeShipping
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total a confirmar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(formatCop(summary.total), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanPhone = phone.trim()
                    if (cleanName.isBlank()) {
                        errorMsg = "Escribe tu nombre para continuar"
                        return@Button
                    }
                    if (cleanPhone.isBlank()) {
                        errorMsg = "Escribe tu teléfono o WhatsApp"
                        return@Button
                    }
                    val code = generateOrderCode()
                    val msg = buildWhatsAppOrderMessage(
                        code = code,
                        customerName = cleanName,
                        customerPhone = cleanPhone,
                        address = address.trim(),
                        notes = notes.trim(),
                        items = summary.items,
                        subtotal = summary.subtotal,
                        discountAmount = summary.discountAmount,
                        discountCode = summary.appliedCode,
                        shipping = summary.shippingCost,
                        total = summary.total
                    )
                    openWhatsAppMessage(context, storeConfig.whatsapp, msg)
                    onOrderSubmitted(
                        LastOrder(
                            code = code,
                            date = todayIsoDate(),
                            total = summary.total,
                            itemCount = summary.totalCount,
                            name = cleanName,
                            phone = cleanPhone,
                            address = address.trim(),
                            notes = notes.trim(),
                            status = SaleStatus.PENDIENTE,
                            subtotal = summary.subtotal,
                            discountAmount = summary.discountAmount,
                            shippingCost = summary.shippingCost,
                            items = summary.items.map { item ->
                                OrderLineSnapshot(
                                    productId = item.product.id,
                                    productName = item.product.name,
                                    quantity = item.quantity,
                                    unitPrice = item.product.price,
                                    emoji = item.product.emoji
                                )
                            }
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.whatsapp,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_whatsapp_order_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Enviar pedido por WhatsApp")
            }
        }
    }
}

@Composable
fun OrderConfirmationDialog(
    order: LastOrder,
    onCopyToast: () -> Unit,
    onTrackOrder: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val ext = LocalTendenciaColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = ext.success,
                modifier = Modifier.size(44.dp)
            )
        },
        title = {
            Text("¡Pedido listo!", textAlign = TextAlign.Center)
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Abrimos WhatsApp con tu pedido (${order.itemCount} prod. · ${formatCop(order.total)}). Solo pulsa Enviar en WhatsApp.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = order.code,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(order.code))
                            onCopyToast()
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar código")
                        }
                    }
                }
                Text(
                    text = "Guarda este código para rastrear tu pedido cuando quieras.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(onClick = onTrackOrder) {
                Text("Ver mis pedidos")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Seguir comprando")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingSheet(
    storeConfig: StoreConfig,
    lastOrder: LastOrder?,
    onCopyToast: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ext = LocalTendenciaColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var codeInput by remember { mutableStateOf(lastOrder?.code.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Rastrear mi pedido", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                text = "Envíanos tu código por WhatsApp y te contamos al instante el estado de tu envío.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (lastOrder != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Tu último pedido",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = lastOrder.code,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(lastOrder.code))
                            onCopyToast()
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar último código")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = codeInput,
                onValueChange = { codeInput = it.uppercase(); errorMsg = null },
                label = { Text("Código de pedido (ej. TS-A7B2C)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("tracking_code_input")
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val clean = codeInput.trim().uppercase()
                    if (clean.isBlank()) {
                        errorMsg = "Escribe tu código de seguimiento"
                        return@Button
                    }
                    openWhatsAppMessage(
                        context = context,
                        phoneDigits = storeConfig.whatsapp,
                        message = "Hola, quiero consultar el estado de mi pedido *$clean*"
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.whatsapp,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("track_whatsapp_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Consultar por WhatsApp")
            }
        }
    }
}
