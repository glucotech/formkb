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

private val PortalLightColorScheme = lightColorScheme(
    primary = Navy800,
    onPrimary = Color.White,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy900,
    secondary = Amber500,
    onSecondary = Navy900,
    secondaryContainer = Amber100,
    onSecondaryContainer = Color(0xFF3E2600),
    tertiary = EmeraldSuccess,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = Color(0xFF063822),
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FAFD),
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = Color(0xFFE1E7F2),
    surfaceContainerHighest = Color(0xFFD6DFEE),
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle,
    error = ErrorRedLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410002),
)

private val PortalDarkColorScheme = darkColorScheme(
    primary = Amber400,
    onPrimary = Navy900,
    primaryContainer = Navy600,
    onPrimaryContainer = Navy50,
    secondary = Amber400,
    onSecondary = Navy900,
    secondaryContainer = Color(0xFF4E3704),
    onSecondaryContainer = Amber200,
    tertiary = Color(0xFF4FD99E),
    onTertiary = Color(0xFF003923),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFB3F3D6),
    background = DarkBg,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF050D19),
    surfaceContainerLow = Color(0xFF0B182C),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF1F3659),
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = ErrorRedDark,
    onError = Color(0xFF690005),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFDAD6),
)

private val PortalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PortalSizeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    useDevanagariFont: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) PortalDarkColorScheme else PortalLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildTypography(useDevanagariFont),
        shapes = PortalShapes,
        content = content,
    )
}
