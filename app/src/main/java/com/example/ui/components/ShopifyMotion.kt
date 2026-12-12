package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTendenciaColors
import kotlinx.coroutines.delay

object ShopifyMotion {
    val CrispSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow
    )

    val BouncySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> AnimatedContentTransitionScope<T>.directionalScreenTransition(
        isForward: Boolean
    ): ContentTransform {
        val enterSlide = slideInHorizontally(
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        ) { width -> if (isForward) width / 6 else -width / 6 }
        val exitSlide = slideOutHorizontally(
            animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
        ) { width -> if (isForward) -width / 8 else width / 8 }
        return (enterSlide + fadeIn(tween(240)) + scaleIn(
            initialScale = 0.985f,
            animationSpec = tween(260, easing = FastOutSlowInEasing)
        ))
            .togetherWith(exitSlide + fadeOut(tween(170)))
            .using(SizeTransform(clip = false))
    }
}

@Composable
fun ShopifyStaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    LaunchedEffect(Unit) {
        val delayMs = (index.coerceIn(0, 7) * 32L)
        if (delayMs > 0L) delay(delayMs)
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "stagger_alpha_$index"
    )
    val offsetDp by animateDpAsState(
        targetValue = if (visible) 0.dp else 12.dp,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "stagger_offset_$index"
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = with(density) { offsetDp.toPx() }
        }
    ) {
        content()
    }
}

@Composable
fun ShopifyInteractiveCard(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    defaultBorderColor: Color = LocalTendenciaColors.current.cardBorder,
    highlightBorderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
    defaultElevation: Dp = 1.dp,
    hoverElevation: Dp = 6.dp,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val density = LocalDensity.current

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.985f
            isHovered -> 1.01f
            else -> 1f
        },
        animationSpec = ShopifyMotion.CrispSpring,
        label = "shopify_card_scale"
    )
    val liftDp by animateDpAsState(
        targetValue = if (isHovered && !isPressed) (-2).dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "shopify_card_lift"
    )
    val elevation by animateDpAsState(
        targetValue = when {
            isPressed -> 1.dp
            isHovered -> hoverElevation
            else -> defaultElevation
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "shopify_card_elev"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHovered || isPressed) highlightBorderColor else defaultBorderColor,
        animationSpec = tween(180),
        label = "shopify_card_border"
    )

    val motionModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = with(density) { liftDp.toPx() }
        }
        .let { if (onClick != null) it.pointerHoverIcon(PointerIcon.Hand) else it }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = containerColor,
            border = BorderStroke(if (isHovered || isPressed) 1.4.dp else 1.dp, borderColor),
            shadowElevation = elevation,
            modifier = motionModifier
        ) {
            content()
        }
    } else {
        Surface(
            shape = shape,
            color = containerColor,
            border = BorderStroke(if (isHovered || isPressed) 1.4.dp else 1.dp, borderColor),
            shadowElevation = elevation,
            modifier = motionModifier
        ) {
            content()
        }
    }
}

@Composable
fun AnimatedNumericRollover(
    value: String,
    modifier: Modifier = Modifier,
    content: @Composable (String) -> Unit
) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            (slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(200)))
                .togetherWith(slideOutVertically(tween(140)) { -it / 3 } + fadeOut(tween(140)))
        },
        label = "numeric_rollover",
        modifier = modifier
    ) { target ->
        content(target)
    }
}

@Composable
fun AnimatedLiveDot(
    color: Color,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "live_dot_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_scale"
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
                alpha = pulseAlpha
            }
            .clip(CircleShape)
            .background(color)
    )
}
