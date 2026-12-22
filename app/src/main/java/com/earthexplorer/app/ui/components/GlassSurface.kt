package com.earthexplorer.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.earthexplorer.app.ui.theme.GlassBorder
import com.earthexplorer.app.ui.theme.GlassDark
import com.earthexplorer.app.ui.theme.GlassDeep

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    containerColor: Color = GlassDark,
    borderColor: Color = GlassBorder,
    tonalElevation: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        tonalElevation = tonalElevation,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier.background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        containerColor.copy(alpha = (containerColor.alpha + 0.08f).coerceAtMost(0.95f)),
                        GlassDeep.copy(alpha = (containerColor.alpha + 0.04f).coerceAtMost(0.96f))
                    )
                ),
                shape = shape
            ),
            content = content
        )
    }
}
