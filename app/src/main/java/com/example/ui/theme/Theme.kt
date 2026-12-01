package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.compose.foundation.shape.RoundedCornerShape

private val HooBirriiColorScheme = darkColorScheme(
    primary = ElectricGold,
    onPrimary = NavyBackground,
    primaryContainer = GoldMutedContainer,
    onPrimaryContainer = ElectricGold,
    secondary = EmeraldGreen,
    onSecondary = NavyBackground,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldGreen,
    tertiary = GoldShimmerLight,
    onTertiary = NavyBackground,
    background = NavyBackground,
    onBackground = CrispWhite,
    surface = NavySurface,
    onSurface = CrispWhite,
    surfaceVariant = NavySurfaceElevated,
    onSurfaceVariant = SoftSlate,
    outline = GlassBorder,
    outlineVariant = MutedSlate,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = DangerRed
)

val HooBirriiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HooBirriiTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = HooBirriiColorScheme,
        typography = HooBirriiTypography,
        shapes = HooBirriiShapes,
        content = content
    )
}
