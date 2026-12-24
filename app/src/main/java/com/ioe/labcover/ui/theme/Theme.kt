package com.ioe.labcover.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Brand palette derived directly from logo.svg (#4F7DF3 -> #2A1E7A, #A9B8E8, #FFE27A -> #FFA41B)
private val LogoRoyalBlue = Color(0xFF3B5FE0)
private val LogoDeepIndigo = Color(0xFF2A1E7A)
private val LogoInkIndigo = Color(0xFF1E2268)
private val LogoPeriwinkleContainer = Color(0xFFE1E8FD)
private val LogoSparkleGoldDark = Color(0xFFD98200)
private val LogoSparkleGoldContainer = Color(0xFFFFF2C6)
val NepalSaturdayAccent = Color(0xFFC62828)

private val LightColorScheme = lightColorScheme(
    primary = LogoRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = LogoPeriwinkleContainer,
    onPrimaryContainer = LogoInkIndigo,
    secondary = LogoDeepIndigo,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9ECFB),
    onSecondaryContainer = LogoInkIndigo,
    tertiary = LogoSparkleGoldDark,
    onTertiary = Color.White,
    tertiaryContainer = LogoSparkleGoldContainer,
    onTertiaryContainer = Color(0xFF422700),
    background = Color(0xFFF4F6FC),
    onBackground = Color(0xFF151A36),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF151A36),
    surfaceVariant = Color(0xFFE9EEF9),
    onSurfaceVariant = Color(0xFF4D567B),
    outline = Color(0xFFB8C3E6),
    outlineVariant = Color(0xFFDDE3F4)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8EAAFA),
    onPrimary = Color(0xFF0E1848),
    primaryContainer = Color(0xFF26347A),
    onPrimaryContainer = Color(0xFFDFE7FF),
    secondary = Color(0xFFA9B8E8),
    onSecondary = Color(0xFF18204A),
    secondaryContainer = Color(0xFF222A56),
    onSecondaryContainer = Color(0xFFDCE3FA),
    tertiary = Color(0xFFFFD257),
    onTertiary = Color(0xFF3E2600),
    background = Color(0xFF0D1022),
    onBackground = Color(0xFFE8ECFA),
    surface = Color(0xFF141933),
    onSurface = Color(0xFFE8ECFA),
    surfaceVariant = Color(0xFF1E2547),
    onSurfaceVariant = Color(0xFFA9B4D8),
    outline = Color(0xFF454F7A),
    outlineVariant = Color(0xFF293159)
)

private val StudioTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun LabCoverTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = StudioTypography,
        content = content
    )
}
