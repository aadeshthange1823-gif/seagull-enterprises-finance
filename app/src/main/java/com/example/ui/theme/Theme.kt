package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SeagullLightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = PureWhite,
    primaryContainer = NavySoft,
    onPrimaryContainer = NavyDeep,
    secondary = GoldPrimary,
    onSecondary = NavyDeep,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = GoldDeep,
    tertiary = StatusInfo,
    onTertiary = PureWhite,
    tertiaryContainer = StatusInfoSoft,
    onTertiaryContainer = NavyDeep,
    background = IvoryBackground,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    outline = OutlineHairline,
    outlineVariant = GoldBorder,
    error = StatusDanger,
    onError = PureWhite,
    errorContainer = StatusDangerSoft,
    onErrorContainer = StatusDanger
)

private val ColorGoldTintDark = androidx.compose.ui.graphics.Color(0xFF3A2F10)

private val SeagullDarkColorScheme = darkColorScheme(
    primary = GoldBright,
    onPrimary = NavyDeep,
    primaryContainer = NavyElevated,
    onPrimaryContainer = GoldSoft,
    secondary = GoldPrimary,
    onSecondary = NavyDeep,
    secondaryContainer = ColorGoldTintDark,
    onSecondaryContainer = GoldBright,
    tertiary = StatusInfoSoft,
    onTertiary = NavyDeep,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = NavyElevated,
    outlineVariant = GoldDeep,
    error = StatusDangerSoft,
    onError = StatusDanger,
    errorContainer = StatusDanger,
    onErrorContainer = PureWhite
)

val SeagullShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SeagullFinanceTheme(
    darkTheme: Boolean = false, // Banking apps default to crisp Navy/White/Gold light mode
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SeagullDarkColorScheme else SeagullLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SeagullTypography,
        shapes = SeagullShapes,
        content = content
    )
}
