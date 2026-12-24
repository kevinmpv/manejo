package com.kevinmpv.manejo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Harmonious Sage-Teal / Mist-Blue / Warm-Sand / Muted-Coral palette
val TealPrimary = Color(0xFF2DD4BF)
val TealLight = Color(0xFF5EEAD4)
val TealDeep = Color(0xFF0F766E)
val MistBlue = Color(0xFF7CB7E8)
val WarmSand = Color(0xFFE8A87C)
val MutedCoral = Color(0xFFE07A7F)

// Backward-compatible semantic aliases used across screens
val EmeraldPrimary = TealPrimary
val EmeraldLight = TealLight
val EmeraldDark = TealDeep
val SkyAccent = MistBlue
val AmberAccent = WarmSand
val RoseAlert = MutedCoral

val DarkBg = Color(0xFF0F1619)
val DarkSurface = Color(0xFF162025)
val DarkSurfaceHigh = Color(0xFF1E2B31)
val DarkOutline = Color(0xFF293941)

private val DarkColors = darkColorScheme(
    primary = TealPrimary,
    onPrimary = Color(0xFF052723),
    primaryContainer = Color(0xFF123936),
    onPrimaryContainer = TealLight,
    secondary = MistBlue,
    onSecondary = Color(0xFF0A2236),
    secondaryContainer = Color(0xFF163245),
    onSecondaryContainer = Color(0xFFCDE6FA),
    tertiary = WarmSand,
    onTertiary = Color(0xFF2D190B),
    tertiaryContainer = Color(0xFF3E291D),
    onTertiaryContainer = Color(0xFFF6D4BC),
    error = MutedCoral,
    background = DarkBg,
    onBackground = Color(0xFFEBF1F2),
    surface = DarkSurface,
    onSurface = Color(0xFFEBF1F2),
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = Color(0xFF94A8B0),
    outline = DarkOutline
)

private val LightColors = lightColorScheme(
    primary = TealDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCF0EB),
    onPrimaryContainer = Color(0xFF0B4641),
    secondary = Color(0xFF2E6F9E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDECF7),
    onSecondaryContainer = Color(0xFF123A58),
    tertiary = Color(0xFFC27143),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF8E5D8),
    onTertiaryContainer = Color(0xFF5D2F15),
    error = Color(0xFFC4535A),
    background = Color(0xFFF5F7F6),
    onBackground = Color(0xFF142126),
    surface = Color.White,
    onSurface = Color(0xFF142126),
    surfaceVariant = Color(0xFFE8EFED),
    onSurfaceVariant = Color(0xFF51666D),
    outline = Color(0xFFD1DDD9)
)

private val ManejoTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun ManejoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = ManejoTypography,
        content = content
    )
}
