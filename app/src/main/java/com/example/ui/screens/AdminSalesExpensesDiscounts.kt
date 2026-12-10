package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Discount
import com.example.data.model.DiscountType
import com.example.data.model.Expense
import com.example.data.model.Product
import com.example.data.model.Sale
import com.example.data.model.SaleStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTendenciaColors
import com.example.util.formatCop
import com.example.util.shareExpensesCsv
import com.example.util.shareSalesCsv
import com.example.util.todayIsoDate

@Composable
fun AdminSalesTab(
    products: List<Product>,
    sales: List<Sale>,
    onAddSale: (Sale) -> Unit,
    onUpdateSale: (Sale) -> Unit,
    onUpdateStatus: (String, SaleStatus) -> Unit,
    onDeleteSale: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ext = LocalTendenciaColors.current
    var showAddSheet by remember { mutableStateOf(false) }
    var editingSale by remember { mutableStateOf<Sale?>(null) }
    var deletingSale by remember { mutableStateOf<Sale?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showAddSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_add_sale_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Registrar venta")
                }
                OutlinedButton(
                    onClick = { shareSalesCsv(context, sales) },
                    enabled = sales.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CSV")
                }
            }
        }

        if (sales.isEmpty()) {
            item {
                PanelCard(title = "Historial de ventas") {
                    Text(
                        text = "Aún no hay ventas registradas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(sales, key = { it.id }) { sale ->
                var statusMenuOpen by remember { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${sale.qty}x ${sale.productName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${sale.date} · ${sale.customer.ifBlank { "Sin nombre" }}${if (sale.tracking.isNotBlank()) " · ${sale.tracking}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatCop(sale.total),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Utilidad ${formatCop(sale.profit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sale.profit >= 0L) ext.success else MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                OutlinedButton(
                                    onClick = { statusMenuOpen = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(99.dp)
                                ) {
                                    Text(sale.statusEnum.label, style = MaterialTheme.typography.labelMedium)
                                }
                                DropdownMenu(
                                    expanded = statusMenuOpen,
                                    onDismissRequest = { statusMenuOpen = false }
                                ) {
                                    SaleStatus.entries.forEach { st ->
                                        DropdownMenuItem(
                                            text = { Text(st.label) },
                                            onClick = {
                                                statusMenuOpen = false
                                                onUpdateStatus(sale.id, st)
                                            }
                                        )
                                    }
                                }
                            }

                            Row {
                                IconButton(onClick = { editingSale = sale }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Editar venta")
                                }
                                IconButton(onClick = { deletingSale = sale }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Eliminar venta",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddSheet) {
        SaleEditorSheet(
            products = products,
            initial = null,
            onDismiss = { showAddSheet = false },
            onSave = {
                onAddSale(it)
                showAddSheet = false
            }
        )
    }

    if (editingSale != null) {
        SaleEditorSheet(
            products = products,
            initial = editingSale,
            onDismiss = { editingSale = null },
            onSave = {
                onUpdateSale(it)
                editingSale = null
            }
        )
    }

    if (deletingSale != null) {
        AlertDialog(
            onDismissRequest = { deletingSale = null },
            title = { Text("¿Eliminar venta?") },
            text = { Text("Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSale(deletingSale!!.id)
                        deletingSale = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSale = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaleEditorSheet(
    products: List<Product>,
    initial: Sale?,
    onDismiss: () -> Unit,
    onSave: (Sale) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val firstProd = products.firstOrNull()
    var productName by remember { mutableStateOf(initial?.productName ?: firstProd?.name.orEmpty()) }
    var qty by remember { mutableStateOf((initial?.qty ?: 1L).toString()) }
    var total by remember { mutableStateOf((initial?.total ?: firstProd?.price ?: 0L).toString()) }
    var cost by remember { mutableStateOf((initial?.cost ?: firstProd?.cost ?: 0L).toString()) }
    var customer by remember { mutableStateOf(initial?.customer.orEmpty()) }
    var tracking by remember { mutableStateOf(initial?.tracking.orEmpty()) }
    var status by remember { mutableStateOf(initial?.statusEnum ?: SaleStatus.PENDIENTE) }
    var prodMenuOpen by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (initial == null) "Registrar venta" else "Editar venta",
                style = MaterialTheme.typography.headlineSmall
            )

            if (initial == null && products.isNotEmpty()) {
                Box {
                    OutlinedButton(
                        onClick = { prodMenuOpen = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Elegir producto: ${productName.ifBlank { "Seleccionar" }}")
                    }
                    DropdownMenu(expanded = prodMenuOpen, onDismissRequest = { prodMenuOpen = false }) {
                        products.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.name} (${formatCop(p.price)})") },
                                onClick = {
                                    prodMenuOpen = false
                                    productName = p.name
                                    val q = qty.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                                    total = (p.price * q).toString()
                                    cost = (p.cost * q).toString()
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = productName,
                onValueChange = { productName = it },
                label = { Text("Producto") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = it.filter { c -> c.isDigit() } },
                    label = { Text("Cantidad") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = total,
                    onValueChange = { total = it.filter { c -> c.isDigit() } },
                    label = { Text("Total venta") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1.1f)
                )
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it.filter { c -> c.isDigit() } },
                    label = { Text("Costo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customer,
                    onValueChange = { customer = it },
                    label = { Text("Cliente") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tracking,
                    onValueChange = { tracking = it.uppercase() },
                    label = { Text("Código pedido") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SaleStatus.entries.forEach { st ->
                    FilterChip(
                        selected = st == status,
                        onClick = { status = st },
                        label = { Text(st.label) }
                    )
                }
            }

            Button(
                onClick = {
                    onSave(
                        (initial ?: Sale(date = todayIsoDate())).copy(
                            productName = productName.ifBlank { "Pedido" },
                            qty = (qty.toLongOrNull() ?: 1L).coerceAtLeast(1L),
                            total = total.toLongOrNull() ?: 0L,
                            cost = cost.toLongOrNull() ?: 0L,
                            customer = customer,
                            tracking = tracking,
                            status = status.wireValue
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (initial == null) "Registrar venta" else "Guardar cambios")
            }
        }
    }
}

@Composable
fun AdminExpensesTab(
    expenses: List<Expense>,
    onAddExpense: (Expense) -> Unit,
    onDeleteExpense: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ext = LocalTendenciaColors.current
    val categories = listOf("Publicidad", "Envíos", "Herramientas", "Devoluciones", "Otros")

    var concept by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.first()) }
    var amount by remember { mutableStateOf("") }
    var deletingExpense by remember { mutableStateOf<Expense?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PanelCard(title = "Registrar gasto") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = concept,
                        onValueChange = { concept = it },
                        label = { Text("Concepto (ej. Pauta Meta Ads)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { c -> c.isDigit() } },
                        label = { Text("Monto") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = cat == category,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val clean = concept.trim()
                            val amt = amount.toLongOrNull() ?: 0L
                            if (clean.isNotBlank() && amt > 0L) {
                                onAddExpense(
                                    Expense(
                                        date = todayIsoDate(),
                                        concept = clean,
                                        category = category,
                                        amount = amt
                                    )
                                )
                                concept = ""
                                amount = ""
                            }
                        },
                        enabled = concept.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Registrar gasto")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Historial (${expenses.size})", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = { shareExpensesCsv(context, expenses) },
                    enabled = expenses.isNotEmpty()
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CSV")
                }
            }
        }

        if (expenses.isEmpty()) {
            item {
                PanelCard(title = "Sin registros") {
                    Text(
                        "Aún no hay gastos registrados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(expenses, key = { it.id }) { exp ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.concept, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${exp.date} · ${exp.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = formatCop(exp.amount),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { deletingExpense = exp }) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "Eliminar gasto",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (deletingExpense != null) {
        AlertDialog(
            onDismissRequest = { deletingExpense = null },
            title = { Text("¿Eliminar gasto?") },
            text = { Text("Se eliminará \"${deletingExpense!!.concept}\".") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExpense(deletingExpense!!.id)
                        deletingExpense = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deletingExpense = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
fun AdminDiscountsTab(
    discounts: List<Discount>,
    onAddDiscount: (Discount) -> Unit,
    onToggleDiscount: (String, Boolean) -> Unit,
    onDeleteDiscount: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    var code by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(DiscountType.PERCENT) }
    var value by remember { mutableStateOf("") }
    var minAmount by remember { mutableStateOf("0") }
    var deletingDiscount by remember { mutableStateOf<Discount?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PanelCard(title = "Crear código promocional") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase() },
                        label = { Text("Código (ej. BIENVENIDA10)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { value = it.filter { c -> c.isDigit() } },
                            label = { Text(if (type == DiscountType.PERCENT) "Porcentaje (%)" else "Descuento ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minAmount,
                            onValueChange = { minAmount = it.filter { c -> c.isDigit() } },
                            label = { Text("Mínimo compra") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val cleanCode = code.trim().uppercase()
                            val v = value.toLongOrNull() ?: 0L
                            if (cleanCode.length >= 2 && v > 0L) {
                                onAddDiscount(
                                    Discount(
                                        code = cleanCode,
                                        discountType = type.wireValue,
                                        value = v,
                                        minAmount = minAmount.toLongOrNull() ?: 0L,
                                        active = true
                                    )
                                )
                                code = ""
                                value = ""
                                minAmount = "0"
                            }
                        },
                        enabled = code.trim().length >= 2 && (value.toLongOrNull() ?: 0L) > 0L,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Crear código")
                    }
                }
            }
        }

        item {
            Text("Códigos (${discounts.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(discounts, key = { it.id }) { disc ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = disc.code,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        )
                        val valLabel = if (disc.typeEnum == DiscountType.PERCENT) {
                            "${disc.value}% OFF"
                        } else {
                            "${formatCop(disc.value)} OFF"
                        }
                        Text(
                            text = "$valLabel · Mín: ${formatCop(disc.minAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = disc.active,
                        onCheckedChange = { onToggleDiscount(disc.id, it) }
                    )
                    IconButton(onClick = { deletingDiscount = disc }) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Eliminar código",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (deletingDiscount != null) {
        AlertDialog(
            onDismissRequest = { deletingDiscount = null },
            title = { Text("¿Eliminar código?") },
            text = { Text("Se eliminará el cupón \"${deletingDiscount!!.code}\".") },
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
