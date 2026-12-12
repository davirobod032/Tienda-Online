package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Product
import com.example.data.model.ProductRatingSummary
import com.example.data.model.StoreConfig
import com.example.ui.components.AnimatedFavoriteButton
import com.example.ui.components.AnimatedNumericRollover
import com.example.ui.components.CompactStarBadge
import com.example.ui.components.ProductMediaBox
import com.example.ui.components.ProductStatusBadge
import com.example.ui.components.ShopifyInteractiveCard
import com.example.ui.components.ShopifyStaggeredEntrance
import com.example.ui.state.ProductSortOrder
import com.example.ui.theme.LocalTendenciaColors
import com.example.util.formatCop
import com.example.util.openExternalUrl
import com.example.util.openWhatsAppMessage
import kotlinx.coroutines.launch
import java.text.Normalizer

@Composable
fun StorefrontScreen(
    storeConfig: StoreConfig,
    products: List<Product>,
    ratingSummaries: Map<String, ProductRatingSummary>,
    categories: List<String>,
    categoryCounts: Map<String, Int>,
    selectedCategory: String,
    searchQuery: String,
    favorites: Set<String>,
    onlyFavorites: Boolean,
    onlyOffers: Boolean,
    sortOrder: ProductSortOrder,
    promoHidden: Boolean,
    onDismissPromo: () -> Unit,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onToggleOnlyFavorites: () -> Unit,
    onToggleOnlyOffers: () -> Unit,
    onSortOrderChange: (ProductSortOrder) -> Unit,
    onClearFilters: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onOpenProductDetail: (Product) -> Unit,
    onOpenTrackOrder: () -> Unit,
    onOpenAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val ext = LocalTendenciaColors.current
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val hasActiveFilter = searchQuery.isNotBlank() ||
        selectedCategory != "Todos" ||
        onlyFavorites ||
        onlyOffers ||
        sortOrder != ProductSortOrder.FEATURED

    val showScrollTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 2 }
    }

    val isCatalogOverview = selectedCategory == "Todos" &&
        searchQuery.isBlank() &&
        !onlyFavorites &&
        !onlyOffers

    LaunchedEffect(selectedCategory) {
        if (gridState.firstVisibleItemIndex > 0) {
            gridState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank() && gridState.firstVisibleItemIndex > 0) {
            gridState.animateScrollToItem(0)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnCount = remember(maxWidth) {
            ((maxWidth + 12.dp) / 176.dp).toInt().coerceAtLeast(2)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = !promoHidden && storeConfig.promo.isNotBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                PromoBanner(
                    text = storeConfig.promo,
                    onDismiss = onDismissPromo
                )
            }

            CatalogSearchBarHeader(
                searchQuery = searchQuery,
                resultCount = products.size,
                onSearchChange = onSearchChange,
                onSearchSubmit = { focusManager.clearFocus() }
            )

            CatalogCategoryTabs(
                categories = categories,
                categoryCounts = categoryCounts,
                selectedCategory = if (onlyFavorites) "" else selectedCategory,
                onSelectCategory = onCategorySelect
            )

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columnCount),
                contentPadding = PaddingValues(bottom = 110.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AnimatedVisibility(
                        visible = isCatalogOverview,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HeroBannerSection(
                                onExploreClick = {
                                    scope.launch { gridState.animateScrollToItem(1) }
                                }
                            )
                            TrustHighlightsStrip(
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (isCatalogOverview) 4.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            val favLabel = if (favorites.isNotEmpty()) {
                                "Favoritos (${favorites.size})"
                            } else {
                                "Favoritos"
                            }
                            val favChipScale by animateFloatAsState(
                                targetValue = if (onlyFavorites) 1.04f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "fav_chip_scale"
                            )
                            FilterChip(
                                selected = onlyFavorites,
                                onClick = onToggleOnlyFavorites,
                                label = { Text(favLabel) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (onlyFavorites) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = RoundedCornerShape(99.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .scale(favChipScale)
                                    .testTag("chip_favorites")
                            )
                        }

                        item {
                            val offerChipScale by animateFloatAsState(
                                targetValue = if (onlyOffers) 1.04f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "offer_chip_scale"
                            )
                            FilterChip(
                                selected = onlyOffers,
                                onClick = onToggleOnlyOffers,
                                label = { Text("Ofertas") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (onlyOffers) Icons.Filled.LocalOffer else Icons.Outlined.LocalOffer,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = RoundedCornerShape(99.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .scale(offerChipScale)
                                    .testTag("chip_offers")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val statusText = when {
                            searchQuery.isNotBlank() ->
                                "${products.size} resultado${if (products.size == 1) "" else "s"} para \"${searchQuery.trim()}\""
                            selectedCategory != "Todos" ->
                                "$selectedCategory · ${products.size} producto${if (products.size == 1) "" else "s"}"
                            else ->
                                "${products.size} producto${if (products.size == 1) "" else "s"} en tendencia"
                        }
                        AnimatedNumericRollover(
                            value = statusText,
                            modifier = Modifier.weight(1f)
                        ) { animatedStatus ->
                            Text(
                                text = animatedStatus,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AnimatedVisibility(visible = hasActiveFilter) {
                                TextButton(
                                    onClick = onClearFilters,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("clear_filters_button")
                                ) {
                                    Text("Limpiar", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Box {
                                Surface(
                                    onClick = { sortMenuExpanded = true },
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                    modifier = Modifier.testTag("sort_selector_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = sortOrder.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowDown,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false }
                                ) {
                                    ProductSortOrder.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = option.label,
                                                    fontWeight = if (option == sortOrder) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            trailingIcon = if (option == sortOrder) {
                                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                            } else null,
                                            onClick = {
                                                onSortOrderChange(option)
                                                sortMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (products.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyCatalogCard(
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        onlyFavorites = onlyFavorites,
                        onlyOffers = onlyOffers,
                        onClearSearch = { onSearchChange("") },
                        onSearchAllCatalog = {
                            onCategorySelect("Todos")
                            if (onlyOffers) onToggleOnlyOffers()
                        },
                        onClearFilters = onClearFilters
                    )
                }
            } else {
                itemsIndexed(
                    items = products,
                    key = { _, p -> p.id }
                ) { index, product ->
                    val col = index % columnCount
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
                        ProductGridCard(
                            product = product,
                            searchQuery = searchQuery,
                            ratingSummary = ratingSummaries[product.id],
                            isFavorite = favorites.contains(product.id),
                            onToggleFavorite = { onToggleFavorite(product.id) },
                            onAddToCart = { onAddToCart(product) },
                            onClick = { onOpenProductDetail(product) },
                            modifier = Modifier.padding(
                                start = if (col == 0) 16.dp else 0.dp,
                                end = if (col == columnCount - 1) 16.dp else 0.dp
                            )
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                StorePoliciesSection(
                    storeConfig = storeConfig,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                StoreFooterSection(
                    storeConfig = storeConfig,
                    onOpenInstagram = { handle ->
                        openExternalUrl(context, "https://instagram.com/${handle.removePrefix("@")}")
                    },
                    onOpenTikTok = { handle ->
                        openExternalUrl(context, "https://tiktok.com/@${handle.removePrefix("@")}")
                    },
                    onOpenTrackOrder = onOpenTrackOrder,
                    onOpenAdmin = onOpenAdmin
                )
            }
        }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = showScrollTop,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                SmallFloatingActionButton(
                    onClick = { scope.launch { gridState.animateScrollToItem(0) } },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = CircleShape
                ) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Subir")
                }
            }

            val fabInteraction = remember { MutableInteractionSource() }
            val fabPressed by fabInteraction.collectIsPressedAsState()
            val fabScale by animateFloatAsState(
                targetValue = if (fabPressed) 0.94f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "whatsapp_fab_scale"
            )
            FloatingActionButton(
                onClick = {
                    openWhatsAppMessage(
                        context = context,
                        phoneDigits = storeConfig.whatsapp,
                        message = "Hola ${storeConfig.name}, quiero consultar sobre sus productos."
                    )
                },
                interactionSource = fabInteraction,
                containerColor = ext.whatsapp,
                contentColor = Color.White,
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier
                    .scale(fabScale)
                    .testTag("whatsapp_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        text = "WhatsApp",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PromoBanner(
    text: String,
    onDismiss: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.onBackground,
        contentColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cerrar anuncio",
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun CatalogSearchBarHeader(
    searchQuery: String,
    resultCount: Int,
    onSearchChange: (String) -> Unit,
    onSearchSubmit: () -> Unit
) {
    val ext = LocalTendenciaColors.current
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    text = "Buscar productos por nombre o descripción…",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Buscar productos",
                    tint = if (isFocused || searchQuery.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            },
            trailingIcon = {
                AnimatedVisibility(
                    visible = searchQuery.isNotBlank(),
                    enter = scaleIn(tween(150)) + fadeIn(tween(150)),
                    exit = scaleOut(tween(120)) + fadeOut(tween(120))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (resultCount > 0) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            }
                        ) {
                            Text(
                                text = resultCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (resultCount > 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Limpiar búsqueda"
                            )
                        }
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = ext.subtleSurface.copy(alpha = 0.72f),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = ext.cardBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .onFocusChanged { isFocused = it.isFocused }
                .testTag("search_input")
        )
    }
}

@Composable
private fun CatalogCategoryTabs(
    categories: List<String>,
    categoryCounts: Map<String, Int>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit
) {
    val ext = LocalTendenciaColors.current
    if (categories.isEmpty()) return
    val activeIdx = categories.indexOf(selectedCategory).coerceAtLeast(0)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ScrollableTabRow(
                selectedTabIndex = activeIdx,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {},
                indicator = { tabPositions ->
                    if (selectedCategory.isNotBlank() && activeIdx in tabPositions.indices) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier
                                .tabIndicatorOffset(tabPositions[activeIdx])
                                .padding(horizontal = 10.dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                            height = 3.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_category_tabs")
            ) {
                categories.forEach { cat ->
                    val isSelected = cat == selectedCategory
                    val count = categoryCounts[cat] ?: 0
                    val icon = remember(cat) { categoryTabIcon(cat) }
                    val tabIconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.14f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "cat_tab_icon_$cat"
                    )

                    Tab(
                        selected = isSelected,
                        onClick = { onSelectCategory(cat) },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("category_tab_$cat"),
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .scale(tabIconScale)
                                )
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (count > 0 || cat == "Todos") {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            ext.subtleSurface
                                        }
                                    ) {
                                        AnimatedNumericRollover(
                                            value = count.toString(),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) { animatedCount ->
                                            Text(
                                                text = animatedCount,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }
            HorizontalDivider(color = ext.cardBorder)
        }
    }
}

private fun categoryTabIcon(category: String): ImageVector =
    when (category.trim().lowercase()) {
        "todos" -> Icons.Filled.Apps
        "electrónica", "electronica", "tecnología", "tecnologia" -> Icons.Filled.Devices
        "moda", "ropa", "accesorios" -> Icons.Filled.Checkroom
        "hogar", "casa", "decoración", "decoracion" -> Icons.Filled.Home
        "joyería", "joyeria" -> Icons.Filled.Diamond
        "relojes" -> Icons.Filled.Watch
        "personalizado" -> Icons.Filled.AutoAwesome
        "auto", "vehículos", "vehiculos" -> Icons.Filled.DirectionsCar
        else -> Icons.Filled.Category
    }

@Composable
private fun HeroBannerSection(
    onExploreClick: () -> Unit
) {
    val ext = LocalTendenciaColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .height(230.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner_1796927232863),
            contentDescription = "Tendencia Shop colección destacada",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ext.heroOverlayStart,
                        0.52f to ext.heroOverlayStart.copy(alpha = 0.58f),
                        1.0f to Color.Transparent
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    text = "NUEVA TEMPORADA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Productos en tendencia,\na un mensaje de distancia",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = "Arma tu pedido y confírmalo por WhatsApp antes de pagar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }

            Button(
                onClick = onExploreClick,
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF191815)
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier.testTag("hero_explore_button")
            ) {
                Text(
                    text = "Ver productos",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TrustHighlightsStrip(modifier: Modifier = Modifier) {
    val ext = LocalTendenciaColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TrustPillCard(
            icon = Icons.AutoMirrored.Filled.Chat,
            title = "Compra por WhatsApp",
            subtitle = "Atención directa",
            borderColor = ext.cardBorder
        )
        TrustPillCard(
            icon = Icons.Filled.Verified,
            title = "Confirmas antes",
            subtitle = "Sin sorpresas",
            borderColor = ext.cardBorder
        )
        TrustPillCard(
            icon = Icons.Filled.SupportAgent,
            title = "Soporte humano",
            subtitle = "Antes y después",
            borderColor = ext.cardBorder
        )
    }
}

@Composable
private fun TrustPillCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    borderColor: Color
) {
    ShopifyInteractiveCard(
        shape = RoundedCornerShape(16.dp),
        defaultBorderColor = borderColor,
        defaultElevation = 1.dp,
        hoverElevation = 5.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ProductGridCard(
    product: Product,
    searchQuery: String,
    ratingSummary: ProductRatingSummary?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    val density = LocalDensity.current
    val cardInteractionSource = remember { MutableInteractionSource() }
    val isHovered by cardInteractionSource.collectIsHoveredAsState()
    val isPressed by cardInteractionSource.collectIsPressedAsState()

    var pressedAdd by remember { mutableStateOf(false) }
    var justAdded by remember { mutableStateOf(false) }

    LaunchedEffect(justAdded) {
        if (justAdded) {
            kotlinx.coroutines.delay(750L)
            justAdded = false
        }
    }

    val addScale by animateFloatAsState(
        targetValue = when {
            pressedAdd -> 0.86f
            justAdded -> 1.08f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        finishedListener = { pressedAdd = false },
        label = "add_btn_scale"
    )
    val cardScale by animateFloatAsState(
        targetValue = when {
            isPressed || pressedAdd -> 0.97f
            isHovered -> 1.02f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "product_card_scale"
    )
    val cardLiftDp by animateDpAsState(
        targetValue = when {
            isPressed -> 1.dp
            isHovered -> (-4).dp
            else -> 0.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "product_card_lift"
    )
    val cardElevation by animateDpAsState(
        targetValue = when {
            isPressed -> 2.dp
            isHovered -> 10.dp
            justAdded -> 6.dp
            else -> 1.5.dp
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "product_card_elevation"
    )
    val mediaZoom by animateFloatAsState(
        targetValue = if (isHovered || isPressed) 1.07f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "product_media_zoom"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            justAdded -> ext.success
            isPressed -> MaterialTheme.colorScheme.primary
            isHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else -> ext.cardBorder
        },
        animationSpec = tween(200),
        label = "product_card_border"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (justAdded || isHovered || isPressed) 1.5.dp else 1.dp,
        animationSpec = tween(180),
        label = "product_card_border_width"
    )

    Card(
        onClick = onClick,
        interactionSource = cardInteractionSource,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
                translationY = with(density) { cardLiftDp.toPx() }
            }
            .pointerHoverIcon(PointerIcon.Hand)
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(borderWidth, borderColor),
        elevation = CardDefaults.cardElevation(
            defaultElevation = cardElevation,
            pressedElevation = 2.dp,
            hoveredElevation = 10.dp
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clipToBounds()
            ) {
                ProductMediaBox(
                    product = product,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = mediaZoom
                            scaleY = mediaZoom
                        }
                )
                ProductStatusBadge(
                    product = product,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
                AnimatedFavoriteButton(
                    isFavorite = isFavorite,
                    onClick = onToggleFavorite,
                    productId = product.id,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = isHovered,
                    enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.9f, animationSpec = tween(160)),
                    exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.92f, animationSpec = tween(120)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Vista rápida",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    CompactStarBadge(summary = ratingSummary)
                }
                val highlightBg = MaterialTheme.colorScheme.primaryContainer
                val highlightFg = MaterialTheme.colorScheme.onPrimaryContainer
                val highlightedName = remember(product.name, searchQuery, highlightBg, highlightFg) {
                    buildHighlightedText(product.name, searchQuery, highlightBg, highlightFg)
                }
                val highlightedDescription = remember(product.description, searchQuery, highlightBg, highlightFg) {
                    buildHighlightedText(product.description, searchQuery, highlightBg, highlightFg)
                }
                Text(
                    text = highlightedName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                Text(
                    text = highlightedDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        if (product.hasDiscount && product.oldPrice != null) {
                            Text(
                                text = formatCop(product.oldPrice),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = formatCop(product.price),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    val btnColor by animateColorAsState(
                        targetValue = when {
                            product.isOutOfStock -> MaterialTheme.colorScheme.surfaceVariant
                            justAdded -> ext.success
                            else -> MaterialTheme.colorScheme.primary
                        },
                        animationSpec = tween(200),
                        label = "add_bg"
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = btnColor,
                        modifier = Modifier
                            .scale(addScale)
                            .testTag("add_cart_btn_${product.id}")
                    ) {
                        IconButton(
                            onClick = {
                                if (!product.isOutOfStock) {
                                    pressedAdd = true
                                    justAdded = true
                                    onAddToCart()
                                }
                            },
                            enabled = !product.isOutOfStock,
                            modifier = Modifier.size(40.dp)
                        ) {
                            AnimatedContent(
                                targetState = justAdded,
                                transitionSpec = {
                                    (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(150)))
                                        .togetherWith(scaleOut(tween(120)) + fadeOut(tween(120)))
                                },
                                label = "add_icon_morph"
                            ) { added ->
                                Icon(
                                    imageVector = if (added) Icons.Filled.Check else Icons.Filled.Add,
                                    contentDescription = when {
                                        product.isOutOfStock -> "Agotado"
                                        added -> "Agregado al carrito"
                                        else -> "Agregar al carrito"
                                    },
                                    tint = if (product.isOutOfStock) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val SEARCH_COMBINING_MARKS_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()

private fun buildHighlightedText(
    text: String,
    query: String,
    highlightBg: Color,
    highlightFg: Color
): AnnotatedString {
    val cleanQuery = Normalizer.normalize(query.trim(), Normalizer.Form.NFD)
        .replace(SEARCH_COMBINING_MARKS_REGEX, "")
        .lowercase()
    val tokens = cleanQuery.split(Regex("\\s+")).filter { it.isNotBlank() }.distinct()
    if (tokens.isEmpty() || text.isEmpty()) return AnnotatedString(text)

    val normBuilder = StringBuilder(text.length)
    val origIndexMap = ArrayList<Int>(text.length)
    for (i in text.indices) {
        val normChar = Normalizer.normalize(text[i].toString(), Normalizer.Form.NFD)
            .replace(SEARCH_COMBINING_MARKS_REGEX, "")
            .lowercase()
        for (c in normChar) {
            normBuilder.append(c)
            origIndexMap.add(i)
        }
    }
    val normText = normBuilder.toString()
    if (normText.isEmpty()) return AnnotatedString(text)

    return buildAnnotatedString {
        append(text)
        tokens.forEach { token ->
            var searchStart = 0
            while (searchStart < normText.length) {
                val foundIdx = normText.indexOf(token, startIndex = searchStart)
                if (foundIdx < 0) break
                val matchEndNorm = foundIdx + token.length - 1
                if (matchEndNorm < origIndexMap.size) {
                    val origStart = origIndexMap[foundIdx]
                    val origEnd = (origIndexMap[matchEndNorm] + 1).coerceAtMost(text.length)
                    if (origStart < origEnd) {
                        addStyle(
                            style = SpanStyle(
                                background = highlightBg,
                                color = highlightFg,
                                fontWeight = FontWeight.Bold
                            ),
                            start = origStart,
                            end = origEnd
                        )
                    }
                }
                searchStart = foundIdx + token.length
            }
        }
    }
}

@Composable
private fun EmptyCatalogCard(
    searchQuery: String,
    selectedCategory: String,
    onlyFavorites: Boolean,
    onlyOffers: Boolean,
    onClearSearch: () -> Unit,
    onSearchAllCatalog: () -> Unit,
    onClearFilters: () -> Unit
) {
    val ext = LocalTendenciaColors.current
    val hasActiveSearch = searchQuery.isNotBlank()
    val hasSecondaryConstraint = selectedCategory != "Todos" || onlyFavorites || onlyOffers

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = when {
                    hasActiveSearch -> Icons.Filled.SearchOff
                    onlyFavorites -> Icons.Outlined.FavoriteBorder
                    onlyOffers -> Icons.Outlined.LocalOffer
                    else -> Icons.Outlined.Inventory2
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = when {
                    hasActiveSearch -> "Sin resultados para \"${searchQuery.trim()}\""
                    onlyFavorites -> "Aún no tienes favoritos"
                    onlyOffers -> "Sin ofertas con estos filtros"
                    else -> "Sin resultados"
                },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = when {
                    hasActiveSearch -> "No encontramos productos cuyo nombre o descripción coincida con tu búsqueda."
                    onlyFavorites -> "Toca el corazón en los productos que te gusten para guardarlos aquí."
                    onlyOffers -> "Prueba quitando filtros o explora todo el catálogo."
                    else -> "Prueba con otra palabra clave o cambia de categoría."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasActiveSearch && hasSecondaryConstraint) {
                    Button(onClick = onSearchAllCatalog) {
                        Text("Buscar en todo")
                    }
                    OutlinedButton(onClick = onClearSearch) {
                        Text("Limpiar búsqueda")
                    }
                } else {
                    OutlinedButton(
                        onClick = if (hasActiveSearch) onClearSearch else onClearFilters
                    ) {
                        Text(if (hasActiveSearch) "Limpiar búsqueda" else "Ver todo el catálogo")
                    }
                }
            }
        }
    }
}

@Composable
private fun StorePoliciesSection(
    storeConfig: StoreConfig,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PolicyCard(
            icon = Icons.Outlined.LocalShipping,
            title = "Envíos",
            body = storeConfig.envios,
            borderColor = ext.cardBorder
        )
        PolicyCard(
            icon = Icons.Filled.CreditCard,
            title = "Pagos",
            body = storeConfig.pagos,
            borderColor = ext.cardBorder
        )
        PolicyCard(
            icon = Icons.Filled.CheckCircle,
            title = "Cambios y soporte",
            body = storeConfig.cambios,
            borderColor = ext.cardBorder
        )
    }
}

@Composable
private fun PolicyCard(
    icon: ImageVector,
    title: String,
    body: String,
    borderColor: Color
) {
    ShopifyInteractiveCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        defaultBorderColor = borderColor,
        defaultElevation = 1.dp,
        hoverElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StoreFooterSection(
    storeConfig: StoreConfig,
    onOpenInstagram: (String) -> Unit,
    onOpenTikTok: (String) -> Unit,
    onOpenTrackOrder: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (storeConfig.instagram.isNotBlank() || storeConfig.tiktok.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (storeConfig.instagram.isNotBlank()) {
                    OutlinedButton(onClick = { onOpenInstagram(storeConfig.instagram) }) {
                        Text("Instagram")
                    }
                }
                if (storeConfig.tiktok.isNotBlank()) {
                    OutlinedButton(onClick = { onOpenTikTok(storeConfig.tiktok) }) {
                        Text("TikTok")
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onOpenTrackOrder) {
                Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Mis pedidos")
            }
            Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onOpenAdmin) {
                Text("Administrar")
            }
        }
        Text(
            text = "© ${storeConfig.name}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
