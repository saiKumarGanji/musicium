package com.musicium.ui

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

// Musicium identity: warm paper + deep vinyl green (light) and deep forest
// (dark). Flat tonal surfaces only — no gradients. System fonts by design:
// the app is fully offline, so nothing is downloaded.
private val LightScheme = lightColorScheme(
    primary = Color(0xFF2E6B4F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDE9D8),
    onPrimaryContainer = Color(0xFF0B2E1F),
    inversePrimary = Color(0xFF9BD2B4),
    secondary = Color(0xFF8A6A3B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF3E2C2),
    onSecondaryContainer = Color(0xFF2A1D05),
    tertiary = Color(0xFF3E6B7A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCDE8F0),
    onTertiaryContainer = Color(0xFF0B2027),
    background = Color(0xFFFAF7F0),
    onBackground = Color(0xFF1C1B17),
    surface = Color(0xFFFAF7F0),
    onSurface = Color(0xFF1C1B17),
    surfaceVariant = Color(0xFFE8E1D4),
    onSurfaceVariant = Color(0xFF4C4639),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4EFE3),
    surfaceContainer = Color(0xFFEEE7D8),
    surfaceContainerHigh = Color(0xFFE8E0CF),
    surfaceContainerHighest = Color(0xFFDFD5BF),
    outline = Color(0xFF7D7663),
    outlineVariant = Color(0xFFCFC6AE),
    inverseSurface = Color(0xFF2E2B24),
    inverseOnSurface = Color(0xFFF2EDDF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    scrim = Color(0xFF000000)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF8FD0AB),
    onPrimary = Color(0xFF003825),
    primaryContainer = Color(0xFF1E4D36),
    onPrimaryContainer = Color(0xFFCDE9D8),
    inversePrimary = Color(0xFF2E6B4F),
    secondary = Color(0xFFE3C39A),
    onSecondary = Color(0xFF432C10),
    secondaryContainer = Color(0xFF5C421F),
    onSecondaryContainer = Color(0xFFF3E2C2),
    tertiary = Color(0xFF9ACFE0),
    onTertiary = Color(0xFF003542),
    tertiaryContainer = Color(0xFF1E4A56),
    onTertiaryContainer = Color(0xFFCDE8F0),
    background = Color(0xFF0E1511),
    onBackground = Color(0xFFE9E2D5),
    surface = Color(0xFF0E1511),
    onSurface = Color(0xFFE9E2D5),
    surfaceVariant = Color(0xFF2C332C),
    onSurfaceVariant = Color(0xFFC4CDBF),
    surfaceContainerLowest = Color(0xFF090E0B),
    surfaceContainerLow = Color(0xFF131B16),
    surfaceContainer = Color(0xFF17211B),
    surfaceContainerHigh = Color(0xFF1E2A22),
    surfaceContainerHighest = Color(0xFF28362C),
    outline = Color(0xFF8E9789),
    outlineVariant = Color(0xFF3E4A40),
    inverseSurface = Color(0xFFE9E2D5),
    inverseOnSurface = Color(0xFF1C1B17),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000)
)

private val MusiciumTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
        fontSize = 52.sp, lineHeight = 58.sp, letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
        fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
        fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp, lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium,
        fontSize = 14.sp, lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium,
        fontSize = 14.sp, lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 14.sp
    )
)

private val MusiciumShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SimpleMusicTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = MusiciumTypography,
        shapes = MusiciumShapes,
        content = content
    )
}

/** Fixed content color on track artwork tiles. */
val DiscOnAccent = Color.White

/**
 * Deterministic per-track artwork colour, drawn from a small brand-adjacent
 * palette (greens, amber, teal, clay) instead of the full rainbow, so a list
 * reads as one designed family. Same title always gets the same colour.
 */
private val ArtworkPalette = listOf(
    Color(0xFF2E6B4F), // vinyl green
    Color(0xFF8A6A3B), // warm amber-brown
    Color(0xFF3E6B7A), // slate teal
    Color(0xFF7A4A3E), // clay
    Color(0xFF4A5D7A), // slate blue
    Color(0xFF5C6B3E)  // olive
)

fun trackAccent(title: String): Color {
    val idx = (title.hashCode().and(0x7FFFFFFF)) % ArtworkPalette.size
    return ArtworkPalette[idx]
}
