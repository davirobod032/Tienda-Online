package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Product
import com.example.data.model.StoreConfig
import com.example.ui.components.AnimatedNumericRollover
import com.example.ui.components.ProductMediaBox
import com.example.ui.components.ShopifyAppearanceCard
import com.example.ui.components.ShopifyInteractiveCard
import com.example.ui.components.ShopifyStaggeredEntrance
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTendenciaColors
import com.example.ui.theme.ThemePreference
import com.example.util.formatCop
import com.example.util.saveResizedProductImage

private enum class InventoryFilter(val label: String) {
    ALL("Todos"),
    LOW("Stock bajo"),
    OUT("Agotados"),
    HEALTHY("Saludable")
}

@Composable
fun AdminProductsTab(
    products: List<Product>,
    storeConfig: StoreConfig,
    themePreference: ThemePreference,
    isDarkActive: Boolean,
    onSelectTheme: (ThemePreference) -> Unit,
    onAddProduct: (Product) -> Unit,
    onUpdateProduct: (Product) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveStoreConfig: (StoreConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(InventoryFilter.ALL) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var deletingProduct by remember { mutableStateOf<Product?>(null) }
    var showStoreConfigSheet by remember { mutableStateOf(false) }

    val totalUnits = remember(products) { products.sumOf { (it.stock ?: 0L).coerceAtLeast(0L) } }
    val lowStockCount = remember(products, storeConfig.lowStock) {
        products.count { it.stock != null && it.stock in 1L..storeConfig.lowStock }
    }
    val outOfStockCount = remember(products) {
        products.count { it.stock != null && it.stock <= 0L }
    }
    val inventoryRetailValue = remember(products) {
        products.sumOf { (it.stock ?: 0L).coerceAtLeast(0L) * it.price }
    }

    val filtered = remember(products, search, selectedFilter, storeConfig.lowStock) {
        val q = search.trim().lowercase()
        products.filter { prod ->
            val matchesQuery = q.isBlank() ||
                prod.name.lowercase().contains(q) ||
                prod.category.lowercase().contains(q)
            val stockQty = prod.stock
            val matchesFilter = when (selectedFilter) {
                InventoryFilter.ALL -> true
                InventoryFilter.LOW -> stockQty != null && stockQty <= storeConfig.lowStock
                InventoryFilter.OUT -> stockQty != null && stockQty <= 0L
                InventoryFilter.HEALTHY -> stockQty == null || stockQty > storeConfig.lowStock
            }
            matchesQuery && matchesFilter
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Inventario y catálogo",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Control de existencias, valorización y ajustes rápidos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InventoryKpiCard(
                    title = "SKUs",
                    value = products.size.toString(),
                    subtitle = if (outOfStockCount > 0) "$outOfStockCount agot." else "Activos",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(0.85f)
                )
                InventoryKpiCard(
                    title = "Unidades",
                    value = totalUnits.toString(),
                    subtitle = "$lowStockCount bajo stock",
                    accentColor = if (lowStockCount + outOfStockCount > 0) ext.warning else ext.success,
                    modifier = Modifier.weight(0.95f)
                )
                InventoryKpiCard(
                    title = "Valor stock",
                    value = formatCop(inventoryRetailValue),
                    subtitle = "Precio venta",
                    accentColor = ext.success,
                    modifier = Modifier.weight(1.25f)
                )
            }
        }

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
                        .testTag("admin_add_product_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nuevo producto")
                }
                OutlinedButton(
                    onClick = { showStoreConfigSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_store_settings_button")
                ) {
                    Icon(Icons.Filled.Store, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tienda")
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Buscar en inventario (${products.size})…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InventoryFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            InventoryFilter.ALL -> products.size
                            InventoryFilter.LOW -> products.count { it.stock != null && it.stock <= storeConfig.lowStock }
                            InventoryFilter.OUT -> outOfStockCount
                            InventoryFilter.HEALTHY -> products.count { it.stock == null || it.stock > storeConfig.lowStock }
                        }
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text("${filter.label} ($count)") },
                            shape = RoundedCornerShape(99.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                                selectedLabelColor = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                PanelCard(title = "Inventario") {
                    Text(
                        text = "No se encontraron productos para este filtro.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, p -> p.id }) { index, prod ->
                val stockQty = prod.stock
                val isOut = stockQty != null && stockQty <= 0L
                val isLow = stockQty != null && stockQty in 1L..storeConfig.lowStock
                val (stockBg, stockFg, stockText) = when {
                    isOut -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error, "Agotado (0)")
                    isLow -> Triple(ext.warningContainer, ext.warning, "Bajo ($stockQty u.)")
                    stockQty == null -> Triple(ext.subtleSurface, MaterialTheme.colorScheme.onSurfaceVariant, "Ilimitado ∞")
                    else -> Triple(ext.successContainer, ext.success, "Stock: $stockQty u.")
                }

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
                    ShopifyInteractiveCard(
                        onClick = { editingProduct = prod },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ProductMediaBox(
                                    product = prod,
                                    emojiSize = 26.sp,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = prod.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = prod.category,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = stockBg
                                        ) {
                                            Text(
                                                text = stockText,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = stockFg,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = formatCop(prod.price),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Margen +${formatCop(prod.unitMargin)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.success
                                        )
                                    }
                                }
                                IconButton(onClick = { editingProduct = prod }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Editar producto")
                                }
                                IconButton(onClick = { deletingProduct = prod }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Eliminar producto",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            if (stockQty != null) {
                                HorizontalDivider(color = ext.cardBorder)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Ajuste rápido de stock",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val next = (stockQty - 1L).coerceAtLeast(0L)
                                                onUpdateProduct(prod.copy(stock = next))
                                            },
                                            enabled = stockQty > 0L,
                                            shape = RoundedCornerShape(99.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("-1", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onUpdateProduct(prod.copy(stock = stockQty + 1L))
                                            },
                                            shape = RoundedCornerShape(99.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("+1", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onUpdateProduct(prod.copy(stock = stockQty + 5L))
                                            },
                                            shape = RoundedCornerShape(99.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("+5", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ext.success)
                                        }
                                    }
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
        ProductEditorSheet(
            initial = null,
            onDismiss = { showAddSheet = false },
            onSave = {
                onAddProduct(it)
                showAddSheet = false
            }
        )
    }

    if (editingProduct != null) {
        ProductEditorSheet(
            initial = editingProduct,
            onDismiss = { editingProduct = null },
            onSave = {
                onUpdateProduct(it)
                editingProduct = null
            }
        )
    }

    if (deletingProduct != null) {
        AlertDialog(
            onDismissRequest = { deletingProduct = null },
            title = { Text("¿Eliminar producto?") },
            text = { Text("Se eliminará \"${deletingProduct!!.name}\" del catálogo.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(deletingProduct!!.id)
                        deletingProduct = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProduct = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showStoreConfigSheet) {
        StoreConfigSheet(
            initial = storeConfig,
            themePreference = themePreference,
            isDarkActive = isDarkActive,
            onSelectTheme = onSelectTheme,
            onDismiss = { showStoreConfigSheet = false },
            onSave = {
                onSaveStoreConfig(it)
                showStoreConfigSheet = false
            }
        )
    }
}

@Composable
private fun InventoryKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    ShopifyInteractiveCard(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        defaultElevation = 1.dp,
        hoverElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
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
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
    initial: Product?,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "General") }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var price by remember { mutableStateOf(initial?.price?.toString().orEmpty()) }
    var cost by remember { mutableStateOf(initial?.cost?.toString().orEmpty()) }
    var stock by remember { mutableStateOf(initial?.stock?.toString().orEmpty()) }
    var oldPrice by remember { mutableStateOf(initial?.oldPrice?.toString().orEmpty()) }
    var emoji by remember { mutableStateOf(initial?.emoji ?: "📦") }
    var imageUri by remember { mutableStateOf(initial?.imageUri) }
    var error by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = saveResizedProductImage(context, uri)
            if (saved != null) imageUri = saved
        }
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (initial == null) "Agregar producto" else "Editar producto",
                style = MaterialTheme.typography.headlineSmall
            )

            val previewProduct = remember(imageUri, emoji, name) {
                Product(
                    id = initial?.id ?: "preview",
                    name = name.ifBlank { "Vista previa" },
                    emoji = emoji.ifBlank { "📦" },
                    imageUri = imageUri
                )
            }
            AnimatedVisibility(
                visible = !imageUri.isNullOrBlank(),
                enter = expandVertically() + fadeIn(tween(200)),
                exit = shrinkVertically() + fadeOut(tween(150))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProductMediaBox(
                        product = previewProduct,
                        emojiSize = 36.sp,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (imageUri?.startsWith("data:") == true) {
                                "Foto optimizada lista para todos los dispositivos"
                            } else {
                                "Imagen enlazada lista para sincronizar"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = LocalTendenciaColors.current.success,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = { imageUri = null },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Quitar foto", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (imageUri.isNullOrBlank()) "Subir foto desde galería" else "Foto cargada ✓ (toca para cambiar)")
            }

            val isDataImage = imageUri?.startsWith("data:", ignoreCase = true) == true
            OutlinedTextField(
                value = if (isDataImage) "" else imageUri.orEmpty(),
                onValueChange = { url ->
                    val cleaned = url.trim()
                    imageUri = cleaned.takeIf { it.isNotBlank() }
                },
                label = { Text("O pega URL de imagen (https://...)") },
                placeholder = {
                    Text(if (isDataImage) "Foto subida desde galería adjunta" else "https://ejemplo.com/foto.jpg")
                },
                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                label = { Text("Nombre del producto *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Categoría") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it },
                    label = { Text("Emoji") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.width(96.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { c -> c.isDigit() } },
                    label = { Text("Precio venta") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it.filter { c -> c.isDigit() } },
                    label = { Text("Costo prov.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = stock,
                    onValueChange = { stock = it.filter { c -> c.isDigit() } },
                    label = { Text("Stock (vacío = ∞)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = oldPrice,
                    onValueChange = { oldPrice = it.filter { c -> c.isDigit() } },
                    label = { Text("Precio anterior") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isBlank()) {
                        error = "Escribe un nombre para el producto"
                        return@Button
                    }
                    val result = (initial ?: Product()).copy(
                        name = cleanName,
                        category = category.trim().ifBlank { "General" },
                        description = description.trim(),
                        price = price.toLongOrNull() ?: 0L,
                        cost = cost.toLongOrNull() ?: 0L,
                        stock = stock.toLongOrNull(),
                        oldPrice = oldPrice.toLongOrNull(),
                        emoji = emoji.trim().ifBlank { "📦" },
                        imageUri = imageUri
                    )
                    onSave(result)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (initial == null) "Agregar producto" else "Guardar cambios")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoreConfigSheet(
    initial: StoreConfig,
    themePreference: ThemePreference,
    isDarkActive: Boolean,
    onSelectTheme: (ThemePreference) -> Unit,
    onDismiss: () -> Unit,
    onSave: (StoreConfig) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initial.name) }
    var whatsapp by remember { mutableStateOf(initial.whatsapp) }
    var promo by remember { mutableStateOf(initial.promo) }
    var envios by remember { mutableStateOf(initial.envios) }
    var pagos by remember { mutableStateOf(initial.pagos) }
    var cambios by remember { mutableStateOf(initial.cambios) }
    var freeShip by remember { mutableStateOf(initial.freeShipOver.toString()) }
    var shipFlat by remember { mutableStateOf(initial.shipFlat.toString()) }
    var lowStock by remember { mutableStateOf(initial.lowStock.toString()) }
    var instagram by remember { mutableStateOf(initial.instagram) }
    var tiktok by remember { mutableStateOf(initial.tiktok) }
    var adminPin by remember { mutableStateOf(initial.adminPin) }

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
            Text("Configuración de tienda", style = MaterialTheme.typography.headlineSmall)

            ShopifyAppearanceCard(
                themePreference = themePreference,
                isDarkActive = isDarkActive,
                onSelectTheme = onSelectTheme
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre de la tienda") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = whatsapp,
                onValueChange = { whatsapp = it.filter { c -> c.isDigit() } },
                label = { Text("WhatsApp (con código de país)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = promo,
                onValueChange = { promo = it },
                label = { Text("Mensaje superior (banner)") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = freeShip,
                    onValueChange = { freeShip = it.filter { c -> c.isDigit() } },
                    label = { Text("Envío gratis desde") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = shipFlat,
                    onValueChange = { shipFlat = it.filter { c -> c.isDigit() } },
                    label = { Text("Tarifa fija envío") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = lowStock,
                    onValueChange = { lowStock = it.filter { c -> c.isDigit() } },
                    label = { Text("Alerta stock bajo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = adminPin,
                    onValueChange = { adminPin = it.filter { c -> c.isDigit() }.take(8) },
                    label = { Text("PIN Admin (min 4)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = instagram,
                    onValueChange = { instagram = it },
                    label = { Text("Instagram") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tiktok,
                    onValueChange = { tiktok = it },
                    label = { Text("TikTok") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = envios,
                onValueChange = { envios = it },
                label = { Text("Política de envíos") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pagos,
                onValueChange = { pagos = it },
                label = { Text("Política de pagos") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = cambios,
                onValueChange = { cambios = it },
                label = { Text("Cambios y soporte") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name,
                            whatsapp = whatsapp,
                            promo = promo,
                            envios = envios,
                            pagos = pagos,
                            cambios = cambios,
                            freeShipOver = freeShip.toLongOrNull() ?: 0L,
                            shipFlat = shipFlat.toLongOrNull() ?: 0L,
                            lowStock = lowStock.toLongOrNull() ?: 5L,
                            instagram = instagram,
                            tiktok = tiktok,
                            adminPin = if (adminPin.length >= 4) adminPin else initial.adminPin
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Guardar datos de tienda")
            }
        }
    }
}
