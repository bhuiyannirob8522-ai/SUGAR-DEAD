package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SugarPopColorScheme = lightColorScheme(
    primary = BerryPrimary,
    onPrimary = Color.White,
    primaryContainer = BerryContainer,
    onPrimaryContainer = OnBerryContainer,
    secondary = CaramelGold,
    onSecondary = Color(0xFF3F2600),
    secondaryContainer = CaramelContainer,
    onSecondaryContainer = OnCaramelContainer,
    tertiary = MintTertiary,
    onTertiary = Color.White,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = OnMintContainer,
    background = SoftBlushBg,
    onBackground = CocoaText,
    surface = CreamSurface,
    onSurface = CocoaText,
    surfaceVariant = BerryContainer,
    onSurfaceVariant = CocoaMuted,
    error = CoralWarning,
    onError = Color.White,
    outline = BoardFramePink,
)

private val SugarPopShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun SugarPopTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SugarPopColorScheme,
        typography = Typography,
        shapes = SugarPopShapes,
        content = content,
    )
}
