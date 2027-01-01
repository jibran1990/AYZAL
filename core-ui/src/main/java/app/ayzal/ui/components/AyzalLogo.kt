package app.ayzal.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ayzal.ui.theme.AyzalColors

/**
 * AYZAL's original logo mark: a sharp geometric "A" whose crossbar is a red slash,
 * with a red "Z" notch at the base. 100% vector, drawn with Compose Canvas.
 */
@Composable
fun AyzalMark(modifier: Modifier = Modifier, size: Dp = 40.dp, accent: Color = AyzalColors.Red, primary: Color = AyzalColors.White) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.135f

        // Left leg of the A
        drawLine(
            color = primary,
            start = Offset(w * 0.14f, h * 0.88f),
            end = Offset(w * 0.50f, h * 0.10f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt,
        )
        // Right leg of the A
        drawLine(
            color = primary,
            start = Offset(w * 0.86f, h * 0.88f),
            end = Offset(w * 0.50f, h * 0.10f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt,
        )
        // Red crossbar / slash
        drawLine(
            color = accent,
            start = Offset(w * 0.29f, h * 0.63f),
            end = Offset(w * 0.71f, h * 0.63f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Butt,
        )
        // Red Z notch at the bottom right
        drawLine(
            color = accent,
            start = Offset(w * 0.70f, h * 0.80f),
            end = Offset(w * 0.86f, h * 0.80f),
            strokeWidth = stroke * 0.55f,
            cap = StrokeCap.Butt,
        )
        drawLine(
            color = accent,
            start = Offset(w * 0.86f, h * 0.80f),
            end = Offset(w * 0.70f, h * 0.93f),
            strokeWidth = stroke * 0.55f,
            cap = StrokeCap.Butt,
        )
        // Faint ring for a cinematic badge feel
        drawCircle(
            color = primary.copy(alpha = 0.16f),
            radius = w * 0.47f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = w * 0.02f),
        )
    }
}

/** Logo mark followed by the AYZAL wordmark. */
@Composable
fun AyzalLogo(
    modifier: Modifier = Modifier,
    markSize: Dp = 34.dp,
    fontSize: TextUnit = 22.sp,
    showWordmark: Boolean = true,
    accent: Color = AyzalColors.Red,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AyzalMark(size = markSize, accent = accent, primary = AyzalColors.White)
        if (showWordmark) {
            Column(horizontalAlignment = Alignment.Start) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "AYZAL",
                        color = AyzalColors.White,
                        fontSize = fontSize,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (fontSize.value * 0.22f).sp,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = ".",
                        color = accent,
                        fontSize = fontSize,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        }
    }
}
