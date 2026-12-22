package com.earthexplorer.app.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.earthexplorer.app.ui.components.GlassSurface
import com.earthexplorer.app.ui.theme.AuroraTeal
import com.earthexplorer.app.ui.theme.AuroraTealContainer
import com.earthexplorer.app.ui.theme.GlassBorder
import com.earthexplorer.app.ui.theme.GlassDeep
import com.earthexplorer.app.ui.theme.TextSecondary

@Composable
fun EarthBottomBar(
    currentRoute: String,
    solidBacking: Boolean,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (solidBacking) {
                    Modifier.background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.28f to bgColor.copy(alpha = 0.88f),
                            0.60f to bgColor.copy(alpha = 0.98f),
                            1.0f to bgColor
                        )
                    )
                } else {
                    Modifier
                }
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            containerColor = GlassDeep.copy(alpha = 0.94f),
            borderColor = GlassBorder
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Screen.bottomBarItems.forEach { screen ->
                    val selected = currentRoute == screen.route
                    val tint by animateColorAsState(
                        targetValue = if (selected) AuroraTeal else TextSecondary,
                        animationSpec = tween(durationMillis = 180),
                        label = "navTint"
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) AuroraTealContainer else Color.Transparent,
                        animationSpec = tween(durationMillis = 180),
                        label = "navPill"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = AuroraTeal.copy(alpha = 0.25f))
                            ) { onNavigate(screen) }
                            .padding(vertical = 6.dp)
                            .testTag("nav_${screen.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val iconVector = if (selected) screen.selectedIcon else screen.unselectedIcon
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(pillColor)
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (iconVector != null) {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = screen.label,
                                    tint = tint,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Text(
                            text = screen.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
