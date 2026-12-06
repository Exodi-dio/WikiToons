package app.wikitoons.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import app.wikitoons.R

internal val SaveYellow = Color(0xFFF4C84A)
internal val SaveYellowInk = Color(0xFF1B1607)

internal val BrandFontFamily = FontFamily(
    Font(R.font.baloo_2, FontWeight.Normal),
    Font(R.font.baloo_2, FontWeight.Medium),
    Font(R.font.baloo_2, FontWeight.SemiBold),
    Font(R.font.baloo_2, FontWeight.Bold),
    Font(R.font.baloo_2, FontWeight.ExtraBold),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF151515),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5E5E2),
    onPrimaryContainer = Color(0xFF151515),
    secondary = Color(0xFF5F5F5B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8E8E5),
    onSecondaryContainer = Color(0xFF1B1B1A),
    tertiary = Color(0xFF5F5F5B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8E8E5),
    onTertiaryContainer = Color(0xFF1B1B1A),
    background = Color(0xFFF7F7F5),
    onBackground = Color(0xFF161616),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF161616),
    surfaceVariant = Color(0xFFECECEA),
    onSurfaceVariant = Color(0xFF686864),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAF8),
    surfaceContainer = Color(0xFFF0F0EE),
    surfaceContainerHigh = Color(0xFFEAEAE8),
    surfaceContainerHighest = Color(0xFFE4E4E1),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE5E5E2),
    outline = Color(0xFFD6D6D2),
    outlineVariant = Color(0xFFE7E7E3),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF4F4F0),
    onPrimary = Color(0xFF111111),
    primaryContainer = Color(0xFF343431),
    onPrimaryContainer = Color(0xFFF4F4F0),
    secondary = Color(0xFFB8B8B2),
    onSecondary = Color(0xFF191919),
    secondaryContainer = Color(0xFF30302D),
    onSecondaryContainer = Color(0xFFECECE7),
    tertiary = Color(0xFFB8B8B2),
    onTertiary = Color(0xFF191919),
    tertiaryContainer = Color(0xFF30302D),
    onTertiaryContainer = Color(0xFFECECE7),
    background = Color(0xFF0E0E0E),
    onBackground = Color(0xFFF4F4F0),
    surface = Color(0xFF171717),
    onSurface = Color(0xFFF4F4F0),
    surfaceVariant = Color(0xFF292927),
    onSurfaceVariant = Color(0xFFABABA5),
    surfaceContainerLowest = Color(0xFF101010),
    surfaceContainerLow = Color(0xFF141413),
    surfaceContainer = Color(0xFF1D1D1B),
    surfaceContainerHigh = Color(0xFF262624),
    surfaceContainerHighest = Color(0xFF30302D),
    surfaceBright = Color(0xFF383835),
    surfaceDim = Color(0xFF0E0E0E),
    outline = Color(0xFF3B3B38),
    outlineVariant = Color(0xFF2C2C29),
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 31.sp,
        lineHeight = 35.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 29.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 21.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 19.sp,
    ),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 19.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp,
    ),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
internal fun WikiToonsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            WindowInsetsControllerCompat(activity.window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
