package com.novasec.firstfruits.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Frosted glass: a see-through fill that is brighter at the top, a thin rim that catches
 * the light on its upper edge, and an optional colour tint.
 */
fun Modifier.glass(
    shape: Shape = RoundedCornerShape(22.dp),
    tint: Color = Color.Transparent,
    strength: Float = 1f,
): Modifier = this
    .clip(shape)
    .background(tint, shape)
    .background(
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.16f * strength),
                Color.White.copy(alpha = 0.07f * strength),
                Color.White.copy(alpha = 0.04f * strength),
            )
        ),
        shape,
    )
    .border(
        1.dp,
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.42f * strength),
                Color.White.copy(alpha = 0.10f * strength),
                Color.White.copy(alpha = 0.04f * strength),
                Color.White.copy(alpha = 0.18f * strength),
            ),
            start = Offset.Zero,
            end = Offset.Infinite,
        ),
        shape,
    )

/** An icon sitting in a small glass bubble, lit from behind by its own colour. */
@Composable
fun GlassIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = Dawn.Gold,
    size: Dp = 44.dp,
    iconSize: Dp = size * 0.5f,
    glow: Boolean = true,
    contentDescription: String? = null,
) {
    Box(
        modifier
            .size(size)
            .drawBehind {
                if (glow) drawCircle(
                    Brush.radialGradient(
                        listOf(tint.copy(alpha = 0.38f), tint.copy(alpha = 0f)),
                        center = center.copy(y = center.y + this.size.height * 0.12f),
                        radius = this.size.minDimension * 0.62f,
                    )
                )
            }
            .glass(CircleShape, tint = tint.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        // A small shine across the top of the bubble.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = size * 0.07f)
                .size(width = size * 0.42f, height = size * 0.13f)
                .background(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)),
                    RoundedCornerShape(50),
                )
        )
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** A floating glass bar at the bottom of the screen with one bubble per tab. */
@Composable
fun GlassBottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(70.dp)
                .background(Dawn.Night.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                .glass(RoundedCornerShape(28.dp), strength = 1.1f)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { t -> GlassTabItem(t, t == selected) { onSelect(t) } }
        }
    }
}

@Composable
private fun RowScope.GlassTabItem(tab: Tab, selected: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(if (selected) Dawn.Gold else Dawn.Mist, label = "tint")
    val lift by animateFloatAsState(if (selected) 1f else 0f, label = "lift")
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (selected) {
            GlassIcon(tab.icon, tint = tint, size = 36.dp, iconSize = 20.dp, contentDescription = tab.label)
        } else {
            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                Icon(tab.icon, tab.label, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            tab.label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (lift > 0.5f) FontWeight.SemiBold else FontWeight.Normal,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}
