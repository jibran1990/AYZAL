package app.ayzal.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.ayzal.ui.theme.AyzalColors
import app.ayzal.ui.theme.LocalIsTv

/**
 * Clickable + D-pad focusable container with a TV-style focus lift and white focus ring.
 * On phones the lift is subtler and the ring only appears when a keyboard/D-pad is used.
 */
@Composable
fun FocusableScale(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    enabled: Boolean = true,
    focusScale: Float? = null,
    onClickLabel: String? = null,
    content: @Composable BoxScope.(focused: Boolean) -> Unit,
) {
    val isTv = LocalIsTv.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val targetScale = when {
        !enabled -> 1f
        focused -> focusScale ?: if (isTv) 1.08f else 1.03f
        pressed -> 0.97f
        else -> 1f
    }
    val scale by animateFloatAsState(targetScale, spring(dampingRatio = 0.72f, stiffness = 600f), label = "ayzalFocusScale")
    val ring by animateColorAsState(
        if (focused && enabled) AyzalColors.White else Color.Transparent,
        label = "ayzalFocusRing",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(if (focused && enabled) AyzalColors.Card else Color.Transparent, shape)
            .border(2.dp, ring, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClickLabel = onClickLabel,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        content(focused)
    }
}
