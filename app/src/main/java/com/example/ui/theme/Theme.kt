package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SahayatriLightScheme = lightColorScheme(
    primary = MetroPurple,
    onPrimary = Color.White,
    primaryContainer = MetroPurpleContainer,
    onPrimaryContainer = MetroPurpleDark,
    secondary = MetroAqua,
    onSecondary = Color.White,
    secondaryContainer = MetroAquaContainer,
    onSecondaryContainer = Color(0xFF004F56),
    tertiary = MetroPink,
    onTertiary = Color.White,
    tertiaryContainer = MetroPinkContainer,
    onTertiaryContainer = Color(0xFF880E4F),
    background = CrispBackground,
    onBackground = InkPrimary,
    surface = PureSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = OutlineSubtle,
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFEBEE),
    onErrorContainer = Color(0xFF8E0000)
)

private val SahayatriDarkScheme = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = MetroPurpleDark,
    primaryContainer = MetroPurple,
    onPrimaryContainer = MetroPurpleContainer,
    secondary = Color(0xFF80DEEA),
    onSecondary = Color(0xFF00363B),
    secondaryContainer = MetroAqua,
    onSecondaryContainer = MetroAquaContainer,
    tertiary = Color(0xFFF48FB1),
    onTertiary = Color(0xFF560027),
    tertiaryContainer = MetroPink,
    onTertiaryContainer = MetroPinkContainer,
    background = Color(0xFF10131C),
    onBackground = Color(0xFFF1F3F8),
    surface = Color(0xFF171B26),
    onSurface = Color(0xFFF1F3F8),
    surfaceVariant = Color(0xFF232938),
    onSurfaceVariant = Color(0xFFB8C0D0),
    outline = Color(0xFF363E52)
)

val SahayatriShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun SahayatriTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SahayatriDarkScheme else SahayatriLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SahayatriTypography,
        shapes = SahayatriShapes,
        content = content
    )
}
