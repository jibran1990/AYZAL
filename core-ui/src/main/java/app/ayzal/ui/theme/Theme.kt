package app.ayzal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** AYZAL palette — strictly original red/black cinematic identity. */
object AyzalColors {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF141414)
    val Card = Color(0xFF181818)
    val Red = Color(0xFFE50914)
    val RedDark = Color(0xFFB20710)
    val White = Color(0xFFFFFFFF)
    val Muted = Color(0xFFB3B3B3)
    val Dim = Color(0xFF808080)
    val Line = Color(0xFF333333)
    val Scrim = Color(0xCC000000)
    val Success = Color(0xFF46D369)
}

val LocalIsTv = staticCompositionLocalOf { false }

private val AyzalColorScheme = darkColorScheme(
    primary = AyzalColors.Red,
    onPrimary = AyzalColors.White,
    primaryContainer = AyzalColors.RedDark,
    onPrimaryContainer = AyzalColors.White,
    secondary = AyzalColors.Muted,
    onSecondary = AyzalColors.Black,
    background = AyzalColors.Black,
    onBackground = AyzalColors.White,
    surface = AyzalColors.Surface,
    onSurface = AyzalColors.White,
    surfaceVariant = AyzalColors.Card,
    onSurfaceVariant = AyzalColors.Muted,
    outline = AyzalColors.Line,
    error = AyzalColors.Red,
    onError = AyzalColors.White,
)

private val AyzalTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 38.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.3).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)

/** Shared card sizing that adapts between phone and TV. */
object AyzalDimens {
    val railPosterWidthPhone = 128.dp
    val railPosterWidthTv = 176.dp
    val gridPosterMinWidth = 104.dp
}

@Composable
fun AyzalTheme(isTv: Boolean = LocalIsTv.current, content: @Composable () -> Unit) {
    @Suppress("UNUSED_VARIABLE")
    val dark = isSystemInDarkTheme() // AYZAL is always dark; read to follow system recomposition.
    CompositionLocalProvider(LocalIsTv provides isTv) {
        MaterialTheme(
            colorScheme = AyzalColorScheme,
            typography = AyzalTypography,
            content = content,
        )
    }
}
