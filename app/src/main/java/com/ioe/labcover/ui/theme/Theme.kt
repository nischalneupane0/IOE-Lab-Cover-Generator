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

// Deep Academic Navy & Slate palette tailored for IOE / TU engineering studio
private val AcademicNavy = Color(0xFF17457B)
private val AcademicNavyDark = Color(0xFF0E2C52)
private val AcademicNavyContainer = Color(0xFFD6E4F7)
private val SlateAccent = Color(0xFF3E5C76)
private val SlateContainer = Color(0xFFE3ECF5)
private val WarmAmber = Color(0xFFB45309)
private val WarmAmberContainer = Color(0xFFFEF3C7)
val NepalSaturdayAccent = Color(0xFFC62828)

private val LightColorScheme = lightColorScheme(
    primary = AcademicNavy,
    onPrimary = Color.White,
    primaryContainer = AcademicNavyContainer,
    onPrimaryContainer = AcademicNavyDark,
    secondary = SlateAccent,
    onSecondary = Color.White,
    secondaryContainer = SlateContainer,
    onSecondaryContainer = Color(0xFF16283B),
    tertiary = WarmAmber,
    onTertiary = Color.White,
    tertiaryContainer = WarmAmberContainer,
    onTertiaryContainer = Color(0xFF451A03),
    background = Color(0xFFF3F6FA),
    onBackground = Color(0xFF142133),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF142133),
    surfaceVariant = Color(0xFFE8EFF7),
    onSurfaceVariant = Color(0xFF495D75),
    outline = Color(0xFFB8C7DB),
    outlineVariant = Color(0xFFDCE5F0)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9AC5F8),
    onPrimary = Color(0xFF07254B),
    primaryContainer = Color(0xFF1A3E6E),
    onPrimaryContainer = Color(0xFFD6E4F7),
    secondary = Color(0xFFB6CAE0),
    onSecondary = Color(0xFF1B3147),
    secondaryContainer = Color(0xFF283E54),
    onSecondaryContainer = Color(0xFFD8E6F5),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    background = Color(0xFF0E141D),
    onBackground = Color(0xFFE5ECF5),
    surface = Color(0xFF151E2B),
    onSurface = Color(0xFFE5ECF5),
    surfaceVariant = Color(0xFF202C3D),
    onSurfaceVariant = Color(0xFFAABBD0),
    outline = Color(0xFF44556B),
    outlineVariant = Color(0xFF2A3749)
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
