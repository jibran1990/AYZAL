package com.ayzal.ui.netflix

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.stroke
import androidx.compose.ui.layout.ContentPadding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * AYZAL Netflix-Level Theme System
 * 
 * Exact Netflix design language with original AYZAL branding.
 * Deep black backgrounds, cinematic red accents, strong white typography.
 */
object AyzalNetflixTheme {

    // ============================================
    // COLOR PALETTE - Netflix-inspired but original AYZAL
    // ============================================

    // Background colors
    val Black = Color(0xFF000000)          // Deep black - main background
    val DarkGray = Color(0xFF141414)       // Secondary background
    val CardDark = Color(0xFF181818)       // Card background
    val CardLighter = Color(0xFF222222)    // Elevated card
    val Divider = Color(0xFF333333)        // Divider lines

    // Accent colors
    val Red = Color(0xFFE50914)            // AYZAL accent red (Netflix-style)
    val RedDark = Color(0xFFB30000)        // Darker red for pressed states
    val RedLight = Color(0xFFFF3B3B)       // Light red for highlights

    // Text colors
    val TextWhite = Color(0xFFFFFFFF)      // Primary text
    val TextGray = Color(0xFFB3B3B3)       // Secondary text
    val TextDarkGray = Color(0xFF808080)   // Muted text
    val TextRed = Color(0xFFE50914)        // Red text for emphasis

    // Overlay colors
    val OverlayDark = Color(0x80000000)    // 50% black overlay
    val OverlayGradientStart = Color(0x00000000) // Transparent
    val OverlayGradientEnd = Color(0xCC000000)   // 80% black

    // Status colors
    val Success = Color(0xFF00C851)        // Green for success
    val Error = Color(0xFFFF3B3B)          // Red for errors
    val Warning = Color(0xFFFFCC00)        // Amber for warnings

    // ============================================
    // TYPOGRAPHY - Clean sans-serif like Netflix
    // ============================================

    val Typography = Typography(
        h1 = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            color = TextWhite,
            letterSpacing = 0.5.sp
        ),
        h2 = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = TextWhite,
            letterSpacing = 0.25.sp
        ),
        h3 = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = TextWhite
        ),
        h4 = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp,
            color = TextWhite
        ),
        body1 = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            color = TextWhite
        ),
        body2 = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            color = TextGray
        ),
        caption = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            color = TextDarkGray
        ),
        button = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = TextWhite,
            letterSpacing = 1.0.sp
        )
    )

    // ============================================
    // SHAPES
    // ============================================

    val ShapeSmall = RoundedCornerShape(4.dp)
    val ShapeMedium = RoundedCornerShape(8.dp)
    val ShapeLarge = RoundedCornerShape(12.dp)
    val ShapeCircle = RoundedCornerShape(50.dp)
    val ShapePill = RoundedCornerShape(20.dp)

    // ============================================
    // SPACING
    // ============================================

    val SpacingXXS = 4.dp
    val SpacingXS = 8.dp
    val SpacingS = 12.dp
    val SpacingM = 16.dp
    val SpacingL = 24.dp
    val SpacingXL = 32.dp
    val SpacingXXL = 48.dp
    val SpacingXXXL = 64.dp

    // ============================================
    // COMPONENT HELPERS
    // ============================================

    @Composable
    fun Surface(
        modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
        color: Color = DarkGray,
        shape: androidx.compose.foundation.shape.Shape = ShapeMedium,
        content: @Composable () -> androidx.compose.ui.unit.Unit
    ) {
        androidx.compose.material3.Surface(
            modifier = modifier,
            color = color,
            shape = shape,
            content = content
        )
    }

    @Composable
    fun Card(
        modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
        color: Color = CardDark,
        shape: androidx.compose.foundation.shape.Shape = ShapeMedium,
        elevation: Dp = 0.dp,
        onClick: (() -> Unit)? = null,
        content: @Composable () -> androidx.compose.ui.unit.Unit
    ) {
        androidx.compose.material3.Card(
            modifier = modifier
                .clickable(onClick = onClick ?: {})
                .combinedClickable(
                    onClick = onClick ?: {},
                    onLongClick = null
                ),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = color
            ),
            shape = shape,
            elevation = if (elevation > 0.dp) 8.dp else 0.dp,
            content = content
        )
    }
}