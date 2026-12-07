package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightMinimalColorScheme = lightColorScheme(
    primary = CoralTitle,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFFFE4EC),
    onPrimaryContainer = CoralTitle,
    secondary = ElectricBlue,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFE0ECFF),
    onSecondaryContainer = ElectricBlue,
    tertiary = SlidePurple,
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFF3E8FF),
    onTertiaryContainer = SlidePurple,
    background = CleanWhite,
    onBackground = CrispInk,
    surface = CleanWhite,
    onSurface = CrispInk,
    surfaceVariant = SoftCloud,
    onSurfaceVariant = MutedSlate,
    surfaceContainerHigh = Color(0xFFE9EDF5),
    outline = SoftBorder,
    error = DemonCrimson,
    onError = PureWhite
)

private val DarkArcadeColorScheme = darkColorScheme(
    primary = CoralTitle,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFF4A1224),
    onPrimaryContainer = Color(0xFFFFB3C6),
    secondary = MoltenGold,
    onSecondary = VoidObsidian,
    tertiary = SlidePurple,
    onTertiary = PureWhite,
    background = VoidObsidian,
    onBackground = PureWhite,
    surface = DeepSpace,
    onSurface = PureWhite,
    surfaceVariant = CosmicSurface,
    onSurfaceVariant = MutedLavender,
    surfaceContainerHigh = CosmicSurfaceHigh,
    outline = CosmicOutline,
    error = DemonCrimson,
    onError = PureWhite
)

private val ArcadeShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SwipeArrowTheme(
    darkTheme: Boolean = false,
    useDynamicColor: Boolean = false,
    isRtl: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkArcadeColorScheme
        else -> LightMinimalColorScheme
    }

    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildSwipeArrowTypography(isRtl),
            shapes = ArcadeShapes,
            content = content
        )
    }
}
