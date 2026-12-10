package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTendenciaColors
import com.example.ui.theme.ThemePreference

/**
 * Compact Shopify Polaris-inspired Light/Dark animated pill toggle for the app bar.
 * Ensures >= 48dp accessible touch target and smooth spring thumb motion.
 */
@Composable
fun ShopifyThemeTogglePill(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    val trackBg by animateColorAsState(
        targetValue = if (isDark) ext.subtleSurface else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(220),
        label = "theme_pill_track"
    )
    val thumbBg by animateColorAsState(
        targetValue = if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surface,
        animationSpec = tween(220),
        label = "theme_pill_thumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (isDark) 26.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "theme_pill_offset"
    )

    val modeLabel = if (isDark) "Modo oscuro activado" else "Modo claro activado"
    val actionDesc = if (isDark) "Cambiar a modo claro" else "Cambiar a modo oscuro"

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(99.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = modeLabel
                contentDescription = actionDesc
            }
            .testTag("theme_toggle_button")
            .padding(horizontal = 4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = trackBg,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier
                .width(58.dp)
                .height(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.LightMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDark) 0.5f else 0.2f),
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(14.dp)
                    )
                    Icon(
                        imageVector = Icons.Filled.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDark) 0.2f else 0.5f),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(14.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = thumbBg,
                    shadowElevation = 2.dp,
                    border = BorderStroke(0.5.dp, ext.cardBorder),
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedContent(
                            targetState = isDark,
                            transitionSpec = {
                                (scaleIn(tween(180)) + fadeIn(tween(180)))
                                    .togetherWith(scaleOut(tween(140)) + fadeOut(tween(140)))
                            },
                            label = "theme_thumb_icon"
                        ) { dark ->
                            Icon(
                                imageVector = if (dark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                contentDescription = null,
                                tint = if (dark) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shopify Polaris-style 3-way segmented selector (Claro / Oscuro / Sistema)
 * for Store Settings & Admin Dashboard appearance control.
 */
@Composable
fun ShopifyThemeSegmentedSelector(
    selected: ThemePreference,
    onSelect: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemePreference.entries.forEach { pref ->
                val isSelected = selected == pref
                val chipBg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                    animationSpec = tween(200),
                    label = "segment_bg_${pref.name}"
                )
                val icon = when (pref) {
                    ThemePreference.LIGHT -> Icons.Filled.LightMode
                    ThemePreference.DARK -> Icons.Filled.DarkMode
                    ThemePreference.SYSTEM -> Icons.Filled.BrightnessAuto
                }

                Surface(
                    onClick = { onSelect(pref) },
                    shape = RoundedCornerShape(10.dp),
                    color = chipBg,
                    shadowElevation = if (isSelected) 2.dp else 0.dp,
                    border = if (isSelected) BorderStroke(1.dp, ext.cardBorder) else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("theme_option_${pref.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = pref.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shopify-style Appearance card for Admin panel & Store Configuration.
 */
@Composable
fun ShopifyAppearanceCard(
    themePreference: ThemePreference,
    isDarkActive: Boolean,
    onSelectTheme: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTendenciaColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Apariencia estilo Shopify",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isDarkActive) "Modo oscuro activo en tienda y admin" else "Modo claro activo en tienda y admin",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (isDarkActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        ext.successContainer
                    }
                ) {
                    Text(
                        text = if (isDarkActive) "Oscuro" else "Claro",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkActive) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            ext.success
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            ShopifyThemeSegmentedSelector(
                selected = themePreference,
                onSelect = onSelectTheme
            )
        }
    }
}
