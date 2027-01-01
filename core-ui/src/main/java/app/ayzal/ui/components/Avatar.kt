package app.ayzal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ayzal.ui.theme.AyzalColors

/** Available avatar keys (kept as stable strings so they persist in the database). */
object Avatars {
    val keys = listOf("ayzal", "crimson", "midnight", "ember", "jade", "violet", "gold", "slate")
    val labels = mapOf(
        "ayzal" to "AYZAL mark",
        "crimson" to "Crimson",
        "midnight" to "Midnight",
        "ember" to "Ember",
        "jade" to "Jade",
        "violet" to "Violet",
        "gold" to "Gold",
        "slate" to "Slate",
    )
}

private val avatarPalette = listOf(
    Color(0xFFE50914),
    Color(0xFF1F3A93),
    Color(0xFFB83B1D),
    Color(0xFF1E7A5A),
    Color(0xFF6B2D8B),
    Color(0xFFB58B00),
    Color(0xFF44546A),
    Color(0xFF8B1E3F),
)

fun avatarColor(key: String): Color {
    if (key == "ayzal") return AyzalColors.Red
    val idx = key.hashCode().let { if (it < 0) -it else it } % avatarPalette.size
    return avatarPalette[idx]
}

/** Circular profile avatar rendered from an avatar key and profile name. */
@Composable
fun AvatarBadge(
    name: String,
    avatar: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
    ring: Boolean = false,
) {
    val color = avatarColor(avatar)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.65f))))
            .then(if (ring) Modifier.border(2.dp, AyzalColors.White, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (avatar == "ayzal") {
            AyzalMark(size = size * 0.62f, primary = AyzalColors.White, accent = AyzalColors.White)
        } else {
            Text(
                text = name.trim().take(1).uppercase().ifBlank { "?" },
                color = AyzalColors.White,
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.42f).sp,
            )
        }
    }
}
