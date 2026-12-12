package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Product

private fun decodeDataUriBitmap(uri: String): ImageBitmap? {
    return try {
        val commaIndex = uri.indexOf(',')
        if (commaIndex <= 0) return null
        val payload = uri.substring(commaIndex + 1)
        val decodedBytes = Base64.decode(payload, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

@Composable
fun ProductMediaBox(
    product: Product,
    modifier: Modifier = Modifier,
    emojiSize: TextUnit = 48.sp
) {
    val drawableRes = when (product.drawableKey) {
        "jewelry" -> R.drawable.img_prod_jewelry
        "sunglasses" -> R.drawable.img_prod_sunglasses
        "watch" -> R.drawable.img_prod_watch
        else -> null
    }
    val rawUri = product.imageUri?.trim().orEmpty()
    val dataBitmap = remember(rawUri) {
        if (rawUri.startsWith("data:image", ignoreCase = true)) {
            decodeDataUriBitmap(rawUri)
        } else {
            null
        }
    }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                )
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        val renderKey = when {
            dataBitmap != null -> "b64:${rawUri.hashCode()}"
            rawUri.isNotBlank() && !rawUri.startsWith("data:image", ignoreCase = true) -> "uri:$rawUri"
            drawableRes != null -> "res:$drawableRes"
            else -> "emoji:${product.emoji}"
        }
        Crossfade(
            targetState = renderKey,
            animationSpec = tween(220),
            label = "product_media_crossfade"
        ) { stateKey ->
            when {
                stateKey.startsWith("b64:") && dataBitmap != null -> {
                    Image(
                        bitmap = dataBitmap,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                stateKey.startsWith("uri:") -> {
                    AsyncImage(
                        model = rawUri,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                stateKey.startsWith("res:") && drawableRes != null -> {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = product.emoji.ifBlank { "📦" },
                            fontSize = emojiSize
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProductStatusBadge(
    product: Product,
    modifier: Modifier = Modifier
) {
    when {
        product.isOutOfStock -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(99.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Text(
                    text = "Sin stock",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
        product.hasDiscount -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(99.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    text = "-${product.discountPercent}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun AnimatedFavoriteButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    productId: String,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isFavorite) 1.15f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fav_scale"
    )
    val tint by animateColorAsState(
        targetValue = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "fav_tint"
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(36.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 3.dp
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .testTag("favorite_button_$productId")
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isFavorite) "Quitar de favoritos" else "Agregar a favoritos",
                tint = tint,
                modifier = Modifier
                    .size(18.dp)
                    .scale(scale)
            )
        }
    }
}
