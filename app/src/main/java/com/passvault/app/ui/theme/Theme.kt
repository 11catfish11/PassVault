package com.passvault.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.passvault.app.data.ThemeMode

/** Jade on ink: a vault read in a dark room, with a real light scheme for daylight. */
private val DarkScheme = darkColorScheme(
    primary = Color(0xFF6FE3B0),
    onPrimary = Color(0xFF04231A),
    primaryContainer = Color(0xFF12402F),
    onPrimaryContainer = Color(0xFFB9F5DB),
    secondary = Color(0xFFA9C6B6),
    onSecondary = Color(0xFF0D211A),
    secondaryContainer = Color(0xFF1B2F27),
    onSecondaryContainer = Color(0xFFCDE9DA),
    tertiary = Color(0xFF9CC6E8),
    onTertiary = Color(0xFF042131),
    background = Color(0xFF070E0C),
    onBackground = Color(0xFFE7EFEA),
    surface = Color(0xFF070E0C),
    onSurface = Color(0xFFE7EFEA),
    surfaceVariant = Color(0xFF1B2724),
    onSurfaceVariant = Color(0xFF9AADA5),
    surfaceContainerLowest = Color(0xFF050A09),
    surfaceContainerLow = Color(0xFF0B1412),
    surfaceContainer = Color(0xFF101A17),
    surfaceContainerHigh = Color(0xFF16211D),
    surfaceContainerHighest = Color(0xFF1C2824),
    outline = Color(0xFF33443F),
    outlineVariant = Color(0xFF22302C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0E7A54),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC7F2DE),
    onPrimaryContainer = Color(0xFF052018),
    secondary = Color(0xFF3C6350),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC8E8D3),
    onSecondaryContainer = Color(0xFF082014),
    tertiary = Color(0xFF2D5D82),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F7F4),
    onBackground = Color(0xFF0F1A15),
    surface = Color(0xFFF4F7F4),
    onSurface = Color(0xFF0F1A15),
    surfaceVariant = Color(0xFFDDE6E0),
    onSurfaceVariant = Color(0xFF4C5C55),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEBF0EC),
    surfaceContainerHigh = Color(0xFFE3EAE5),
    surfaceContainerHighest = Color(0xFFDCE4DE),
    outline = Color(0xFF7C8C85),
    outlineVariant = Color(0xFFC3D0C9),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

/** Strength between good and weak, and the "auto-filed" note that is not a warning. */
val Amber = Color(0xFFE9B44C)

private val VaultTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    ),
)

private val VaultShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PassVaultTheme(
    mode: ThemeMode = ThemeMode.System,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = VaultTypography,
        shapes = VaultShapes,
        content = content,
    )
}
