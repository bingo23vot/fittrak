package com.healthcon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Rounded card filled with a brush gradient. Use for hero/stat surfaces where we want vibrant
 * colour rather than the default tonal surface.
 */
@Composable
fun GradientCard(
    brush: Brush,
    modifier: Modifier = Modifier,
    corner: Dp = 24.dp,
    contentColor: Color = Color.White,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(corner),
        color = Color.Transparent,
        contentColor = contentColor,
        shadowElevation = 4.dp,
        tonalElevation = 0.dp,
    ) {
        Box(modifier = Modifier.clip(RoundedCornerShape(corner)).background(brush)) {
            content()
        }
    }
}

/**
 * Standard rounded "soft" card used for non-hero content. Wraps Material3 Surface with our
 * brand corner radius and a subtle elevation.
 */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(corner),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        tonalElevation = 1.dp,
    ) { content() }
}
