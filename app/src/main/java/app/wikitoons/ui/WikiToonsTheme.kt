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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import app.wikitoons.R

private val AppFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_bold, FontWeight.ExtraBold),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF121212),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6E6E6),
    onPrimaryContainer = Color(0xFF121212),
    secondary = Color(0xFF5C5C5C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8E8E8),
    onSecondaryContainer = Color(0xFF191919),
    tertiary = Color(0xFF5C5C5C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8E8E8),
    onTertiaryContainer = Color(0xFF191919),
    background = Color(0xFFF7F7F7),
    onBackground = Color(0xFF141414),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141414),
    surfaceVariant = Color(0xFFECECEC),
    onSurfaceVariant = Color(0xFF626262),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF0F0F0),
    surfaceContainerHigh = Color(0xFFE9E9E9),
    surfaceContainerHighest = Color(0xFFE3E3E3),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE6E6E6),
    outline = Color(0xFFD2D2D2),
    outlineVariant = Color(0xFFE3E3E3),
    error = Color(0xFF1F1F1F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFE4E4E4),
    onErrorContainer = Color(0xFF141414),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF2F2F2),
    onPrimary = Color(0xFF111111),
    primaryContainer = Color(0xFF333333),
    onPrimaryContainer = Color(0xFFF2F2F2),
    secondary = Color(0xFFB8B8B8),
    onSecondary = Color(0xFF181818),
    secondaryContainer = Color(0xFF303030),
    onSecondaryContainer = Color(0xFFECECEC),
    tertiary = Color(0xFFB8B8B8),
    onTertiary = Color(0xFF181818),
    tertiaryContainer = Color(0xFF303030),
    onTertiaryContainer = Color(0xFFECECEC),
    background = Color(0xFF101010),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF191919),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF282828),
    onSurfaceVariant = Color(0xFFAAAAAA),
    surfaceContainerLowest = Color(0xFF141414),
    surfaceContainerLow = Color(0xFF171717),
    surfaceContainer = Color(0xFF202020),
    surfaceContainerHigh = Color(0xFF292929),
    surfaceContainerHighest = Color(0xFF303030),
    surfaceBright = Color(0xFF383838),
    surfaceDim = Color(0xFF101010),
    outline = Color(0xFF3D3D3D),
    outlineVariant = Color(0xFF2C2C2C),
    error = Color(0xFFF0F0F0),
    onError = Color(0xFF111111),
    errorContainer = Color(0xFF333333),
    onErrorContainer = Color(0xFFF2F2F2),
)

private fun appTextStyle(
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fontWeight: FontWeight = FontWeight.Normal,
    letterSpacing: TextUnit = TextUnit.Unspecified,
) = TextStyle(
    fontFamily = AppFontFamily,
    fontWeight = fontWeight,
    fontSize = fontSize,
    lineHeight = lineHeight,
    letterSpacing = letterSpacing,
)

private val AppTypography = Typography(
    displayLarge = appTextStyle(57.sp, 64.sp, FontWeight.Bold, (-0.25).sp),
    displayMedium = appTextStyle(45.sp, 52.sp, FontWeight.Bold),
    displaySmall = appTextStyle(36.sp, 44.sp, FontWeight.Bold),
    headlineLarge = appTextStyle(30.sp, 36.sp, FontWeight.Bold, (-0.4).sp),
    headlineMedium = appTextStyle(28.sp, 34.sp, FontWeight.Bold, (-0.3).sp),
    headlineSmall = appTextStyle(24.sp, 30.sp, FontWeight.Bold, (-0.25).sp),
    titleLarge = appTextStyle(21.sp, 26.sp, FontWeight.SemiBold, (-0.2).sp),
    titleMedium = appTextStyle(16.sp, 21.sp, FontWeight.SemiBold, (-0.1).sp),
    titleSmall = appTextStyle(14.sp, 19.sp, FontWeight.SemiBold),
    bodyLarge = appTextStyle(16.sp, 24.sp),
    bodyMedium = appTextStyle(14.sp, 21.sp),
    bodySmall = appTextStyle(12.sp, 18.sp),
    labelLarge = appTextStyle(14.sp, 20.sp, FontWeight.SemiBold),
    labelMedium = appTextStyle(12.sp, 16.sp, FontWeight.Medium),
    labelSmall = appTextStyle(11.sp, 16.sp, FontWeight.Medium),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(12.dp),
)

internal enum class AppThemeMode { SYSTEM, LIGHT, DARK }

internal val LocalAppDarkTheme = compositionLocalOf { false }

@Composable
internal fun WikiToonsTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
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
    CompositionLocalProvider(LocalAppDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
