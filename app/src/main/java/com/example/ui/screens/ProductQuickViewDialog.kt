package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Product
import com.example.data.model.ProductRatingSummary
import com.example.data.model.ProductReview
import com.example.ui.components.AnimatedFavoriteButton
import com.example.ui.components.CompactStarBadge
import com.example.ui.components.ProductMediaBox
import com.example.ui.components.ProductReviewsSection
import com.example.ui.components.ProductStatusBadge
import com.example.ui.theme.LocalTendenciaColors
import com.example.util.buildProductShareUrl
import com.example.util.formatCop
import com.example.util.shareProduct
import com.example.util.shareProductToWhatsApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductQuickViewDialog(
    product: Product,
    allProducts: List<Product>,
    recentlyViewedIds: List<String>,
    reviews: List<ProductReview>,
    isFavorite: Boolean,
    defaultAuthorName: String,
    storeName: String = "Tendencia Shop",
    onLinkCopied: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onSubmitReview: (authorName: String, rating: Int, comment: String) -> Boolean,
    onDismiss: () -> Unit,
    onAddToCart: (Product, Int) -> Unit,
    onSelectProduct: (Product) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ext = LocalTendenciaColors.current
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            var dialogEntered by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { dialogEntered = true }
            val dialogScale by animateFloatAsState(
                targetValue = if (dialogEntered) 1f else 0.94f,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "quick_view_enter_scale"
            )
            val dialogAlpha by animateFloatAsState(
                targetValue = if (dialogEntered) 1f else 0f,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "quick_view_enter_alpha"
            )
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                tonalElevation = 6.dp,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .heightIn(max = 780.dp)
                    .graphicsLayer {
                        scaleX = dialogScale
                        scaleY = dialogScale
                        alpha = dialogAlpha
                    }
                    .testTag("product_quick_view_dialog")
            ) {
                AnimatedContent(
                    targetState = product,
                    contentKey = { it.id },
                    transitionSpec = {
                        (fadeIn(tween(200)) + scaleIn(
                            initialScale = 0.97f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )).togetherWith(fadeOut(tween(140)))
                    },
                    label = "quick_view_product_swap"
                ) { activeProduct ->
                    val scrollState = rememberScrollState()
                    var qty by remember(activeProduct.id) { mutableIntStateOf(1) }
                    var justAdded by remember(activeProduct.id) { mutableStateOf(false) }
                    var shareMenuExpanded by remember(activeProduct.id) { mutableStateOf(false) }
                    var linkCopied by remember(activeProduct.id) { mutableStateOf(false) }
                    var reviewsOffsetY by remember(activeProduct.id) { mutableIntStateOf(0) }
                    val shareUrl = remember(activeProduct.id, activeProduct.name, storeName) {
                        buildProductShareUrl(activeProduct, storeName)
                    }
                    val copyShareUrl: () -> Unit = {
                        clipboard.setText(AnnotatedString(shareUrl))
                        onLinkCopied()
                        linkCopied = true
                        scope.launch {
                            delay(1500L)
                            linkCopied = false
                        }
                    }

                    val ratingSummary = remember(reviews) { ProductRatingSummary.fromReviews(reviews) }
                    val related = remember(activeProduct.id, allProducts) {
                        allProducts.filter { it.id != activeProduct.id && it.category == activeProduct.category }.take(5)
                    }
                    val recent = remember(activeProduct.id, recentlyViewedIds, allProducts) {
                        recentlyViewedIds
                            .filter { it != activeProduct.id }
                            .mapNotNull { id -> allProducts.firstOrNull { it.id == id } }
                            .take(5)
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Sticky quick-view modal top bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "Vista rápida",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = activeProduct.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box {
                                    IconButton(
                                        onClick = { shareMenuExpanded = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("quick_view_share_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = "Opciones para compartir producto"
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = shareMenuExpanded,
                                        onDismissRequest = { shareMenuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Compartir por WhatsApp") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                                    contentDescription = null,
                                                    tint = ext.whatsapp
                                                )
                                            },
                                            onClick = {
                                                shareMenuExpanded = false
                                                shareProductToWhatsApp(context, activeProduct, storeName)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Compartir en redes sociales") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Share,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            },
                                            onClick = {
                                                shareMenuExpanded = false
                                                shareProduct(context, activeProduct, storeName)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Copiar enlace del artículo") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                shareMenuExpanded = false
                                                copyShareUrl()
                                            }
                                        )
                                    }
                                }
                                AnimatedFavoriteButton(
                                    isFavorite = isFavorite,
                                    onClick = onToggleFavorite,
                                    productId = activeProduct.id
                                )
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("quick_view_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Cerrar vista rápida"
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = ext.cardBorder)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(scrollState)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ProductQuickGallery(product = activeProduct)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = activeProduct.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .clickable {
                                                scope.launch {
                                                    scrollState.animateScrollTo(reviewsOffsetY)
                                                }
                                            }
                                            .testTag("quick_view_rating_jump")
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                            CompactStarBadge(summary = ratingSummary)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = formatCop(activeProduct.price),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        if (activeProduct.hasDiscount && activeProduct.oldPrice != null) {
                                            Text(
                                                text = formatCop(activeProduct.oldPrice),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    textDecoration = TextDecoration.LineThrough
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (activeProduct.stock != null) {
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = if (activeProduct.isOutOfStock) {
                                                MaterialTheme.colorScheme.errorContainer
                                            } else {
                                                ext.subtleSurface
                                            }
                                        ) {
                                            Text(
                                                text = if (activeProduct.isOutOfStock) {
                                                    "Agotado"
                                                } else {
                                                    "${activeProduct.stock} disponibles"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (activeProduct.isOutOfStock) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = activeProduct.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    QuickSpecChip(
                                        icon = Icons.AutoMirrored.Filled.Chat,
                                        label = "Confirmación WhatsApp"
                                    )
                                    QuickSpecChip(
                                        icon = Icons.Filled.LocalShipping,
                                        label = "Envío nacional"
                                    )
                                    QuickSpecChip(
                                        icon = Icons.Filled.Verified,
                                        label = "Compra protegida"
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                QuantityStepper(
                                    quantity = qty,
                                    onDecrement = { if (qty > 1) qty-- },
                                    onIncrement = {
                                        val max = activeProduct.stock?.toInt() ?: Int.MAX_VALUE
                                        if (qty < max) qty++
                                    }
                                )

                                val detailBtnColor by animateColorAsState(
                                    targetValue = if (justAdded) ext.success else MaterialTheme.colorScheme.primary,
                                    animationSpec = tween(180),
                                    label = "quick_view_add_btn_bg"
                                )
                                Button(
                                    onClick = {
                                        if (!justAdded) {
                                            justAdded = true
                                            onAddToCart(activeProduct, qty)
                                            scope.launch {
                                                delay(280L)
                                                onDismiss()
                                            }
                                        }
                                    },
                                    enabled = !activeProduct.isOutOfStock,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = detailBtnColor,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("detail_add_to_cart_button")
                                ) {
                                    AnimatedContent(
                                        targetState = justAdded,
                                        transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(120))) },
                                        label = "quick_view_add_label"
                                    ) { added ->
                                        if (added) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text("¡Agregado!", style = MaterialTheme.typography.labelLarge)
                                            }
                                        } else {
                                            Text(
                                                text = if (activeProduct.isOutOfStock) {
                                                    "Agotado"
                                                } else {
                                                    "Agregar · ${formatCop(activeProduct.price * qty)}"
                                                },
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, ext.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_view_share_bar")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Compartir enlace del artículo",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        AnimatedContent(
                                            targetState = linkCopied,
                                            transitionSpec = { fadeIn(tween(160)).togetherWith(fadeOut(tween(120))) },
                                            label = "share_link_copied_anim"
                                        ) { copied ->
                                            Text(
                                                text = if (copied) "¡Enlace copiado!" else shareUrl.removePrefix("https://"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (copied) ext.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 180.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { shareProductToWhatsApp(context, activeProduct, storeName) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ext.whatsapp,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("quick_view_share_whatsapp_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                                contentDescription = null,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "WhatsApp",
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { shareProduct(context, activeProduct, storeName) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("quick_view_share_social_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Share,
                                                contentDescription = null,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Redes",
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1
                                            )
                                        }

                                        OutlinedIconButton(
                                            onClick = copyShareUrl,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (linkCopied) ext.success else ext.cardBorder
                                            ),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("quick_view_copy_link_button")
                                        ) {
                                            Icon(
                                                imageVector = if (linkCopied) Icons.Filled.Check else Icons.Filled.Link,
                                                contentDescription = "Copiar enlace del artículo",
                                                tint = if (linkCopied) ext.success else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coordinates ->
                                        reviewsOffsetY = coordinates.positionInParent().y.toInt()
                                    }
                            ) {
                                ProductReviewsSection(
                                    productId = activeProduct.id,
                                    reviews = reviews,
                                    defaultAuthorName = defaultAuthorName,
                                    onSubmitReview = onSubmitReview
                                )
                            }

                            if (related.isNotEmpty()) {
                                MiniProductStrip(
                                    title = "Productos relacionados",
                                    products = related,
                                    onSelect = onSelectProduct
                                )
                            }

                            if (recent.isNotEmpty()) {
                                MiniProductStrip(
                                    title = "Vistos recientemente",
                                    products = recent,
                                    onSelect = onSelectProduct
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductQuickGallery(product: Product) {
    val ext = LocalTendenciaColors.current
    val scope = rememberCoroutineScope()
    val slideLabels = remember { listOf("Vista principal", "Detalle", "Ficha") }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slideLabels.size })
    val hasVisualImage = !product.imageUri.isNullOrBlank() ||
        product.drawableKey in setOf("jewelry", "sunglasses", "watch")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(225.dp)
                .clip(RoundedCornerShape(20.dp))
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> {
                        ProductMediaBox(
                            product = product,
                            emojiSize = 76.sp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    1 -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            ProductMediaBox(
                                product = product,
                                emojiSize = 96.sp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = if (hasVisualImage) 1.45f else 1.15f,
                                        scaleY = if (hasVisualImage) 1.45f else 1.15f
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.42f)
                                            )
                                        )
                                    )
                            )
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ZoomIn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Acabado y textura en detalle",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            ProductMediaBox(
                                product = product,
                                emojiSize = 64.sp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(alpha = 0.35f)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = product.emoji.ifBlank { "📦" },
                                        fontSize = 36.sp
                                    )
                                    Column {
                                        Text(
                                            text = product.category.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = product.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GalleryFeatureLine("Confirmación directa por WhatsApp antes de pagar")
                                    GalleryFeatureLine(
                                        if (product.hasDiscount) {
                                            "Ahorras ${product.discountPercent}% en oferta vigente"
                                        } else {
                                            "Precio justo directo de tendencia: ${formatCop(product.price)}"
                                        }
                                    )
                                    GalleryFeatureLine(
                                        if (product.isOutOfStock) {
                                            "Actualmente sin unidades en inventario"
                                        } else {
                                            "Despacho rápido con código de seguimiento"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ProductStatusBadge(
                product = product,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            )

            Surface(
                shape = RoundedCornerShape(99.dp),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.74f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${slideLabels.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.background,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        // Interactive thumbnail selector + labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slideLabels.forEachIndexed { index, label ->
                val isSelected = pagerState.currentPage == index
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else ext.cardBorder,
                    animationSpec = tween(180),
                    label = "thumb_border_$index"
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.background
                    },
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        }
                        .testTag("quick_view_thumb_$index")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            when (index) {
                                0 -> ProductMediaBox(product = product, emojiSize = 18.sp, modifier = Modifier.fillMaxSize())
                                1 -> ProductMediaBox(
                                    product = product,
                                    emojiSize = 20.sp,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(scaleX = 1.45f, scaleY = 1.45f)
                                )
                                else -> Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = product.emoji.ifBlank { "📦" },
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryFeatureLine(text: String) {
    val ext = LocalTendenciaColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(ext.successContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = ext.success,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun QuickSpecChip(
    icon: ImageVector,
    label: String
) {
    val ext = LocalTendenciaColors.current
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
