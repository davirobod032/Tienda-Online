package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Product
import com.example.data.model.StoreConfig
import com.example.ui.components.ProductMediaBox
import com.example.ui.components.ShopifyAppearanceCard
import com.example.ui.theme.LocalTendenciaColors
import com.example.ui.theme.ThemePreference
import com.example.util.formatCop
import com.example.util.saveResizedProductImage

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
    var showAddSheet by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var deletingProduct by remember { mutableStateOf<Product?>(null) }
    var showStoreConfigSheet by remember { mutableStateOf(false) }

    val filtered = remember(products, search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) products else products.filter {
            it.name.lowercase().contains(q) || it.category.lowercase().contains(q)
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
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Buscar en catálogo (${products.size})…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                PanelCard(title = "Catálogo") {
                    Text(
                        text = "No se encontraron productos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { prod ->
                val isLow = prod.stock != null && prod.stock <= storeConfig.lowStock
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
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
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = prod.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${prod.category} · Stock: ${prod.stock?.toString() ?: "∞"}${if (isLow) " ⚠" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
