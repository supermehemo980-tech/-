package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentStyle
import com.example.data.model.AppThemeMode
import com.example.data.model.ButtonShapeStyle
import com.example.data.model.FontScaleOption

data class MoallemiThemeSpecs(
    val buttonCornerShape: RoundedCornerShape,
    val isDark: Boolean
)

val LocalMoallemiThemeSpecs = staticCompositionLocalOf {
    MoallemiThemeSpecs(buttonCornerShape = RoundedCornerShape(16.dp), isDark = false)
}

@Composable
fun MoallemiTheme(
    themeMode: AppThemeMode = AppThemeMode.WARM_PAPER,
    accentStyle: AccentStyle = AccentStyle.EMERALD,
    buttonShapeStyle: ButtonShapeStyle = ButtonShapeStyle.ROUNDED,
    fontScaleOption: FontScaleOption = FontScaleOption.STANDARD,
    content: @Composable () -> Unit
) {
    val isDark = themeMode == AppThemeMode.MIDNIGHT_STUDY

    val (primaryColor, primaryContainerColor, onPrimaryContainerColor) = when (accentStyle) {
        AccentStyle.EMERALD -> Triple(
            if (isDark) EmeraldPrimaryDark else EmeraldPrimary,
            if (isDark) Color(0xFF194B3A) else EmeraldContainer,
            if (isDark) Color(0xFFCFF6E4) else EmeraldOnContainer
        )
        AccentStyle.INDIGO -> Triple(
            if (isDark) IndigoPrimaryDark else IndigoPrimary,
            if (isDark) Color(0xFF23306F) else IndigoContainer,
            if (isDark) Color(0xFFDCE2FF) else IndigoOnContainer
        )
        AccentStyle.AMBER -> Triple(
            if (isDark) AmberPrimaryDark else AmberPrimary,
            if (isDark) Color(0xFF59380D) else AmberContainer,
            if (isDark) Color(0xFFFFE5C2) else AmberOnContainer
        )
        AccentStyle.CORAL -> Triple(
            if (isDark) CoralPrimaryDark else CoralPrimary,
            if (isDark) Color(0xFF61231B) else CoralContainer,
            if (isDark) Color(0xFFFFDCD6) else CoralOnContainer
        )
    }

    val colorScheme = when (themeMode) {
        AppThemeMode.WARM_PAPER -> lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryContainerColor,
            onPrimaryContainer = onPrimaryContainerColor,
            secondary = GoldSpark,
            onSecondary = Color(0xFF2B1800),
            secondaryContainer = GoldSparkSoft,
            onSecondaryContainer = Color(0xFF472800),
            tertiary = StreakFlame,
            background = WarmPaperBg,
            onBackground = WarmPaperOnSurface,
            surface = WarmPaperSurface,
            onSurface = WarmPaperOnSurface,
            surfaceVariant = WarmPaperSurfaceVariant,
            onSurfaceVariant = WarmPaperOnSurfaceVariant,
            outline = WarmPaperOutline
        )
        AppThemeMode.MIDNIGHT_STUDY -> darkColorScheme(
            primary = primaryColor,
            onPrimary = Color(0xFF06251B),
            primaryContainer = primaryContainerColor,
            onPrimaryContainer = onPrimaryContainerColor,
            secondary = AmberPrimaryDark,
            onSecondary = Color(0xFF2E1A00),
            secondaryContainer = Color(0xFF463216),
            onSecondaryContainer = Color(0xFFFFE2B5),
            tertiary = Color(0xFFFF8F6B),
            background = MidnightBg,
            onBackground = MidnightOnSurface,
            surface = MidnightSurface,
            onSurface = MidnightOnSurface,
            surfaceVariant = MidnightSurfaceVariant,
            onSurfaceVariant = MidnightOnSurfaceVariant,
            outline = MidnightOutline
        )
        AppThemeMode.FOREST_CALM -> lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryContainerColor,
            onPrimaryContainer = onPrimaryContainerColor,
            secondary = Color(0xFFC86D2D),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFFE8D6),
            onSecondaryContainer = Color(0xFF4A2206),
            tertiary = StreakFlame,
            background = ForestBg,
            onBackground = ForestOnSurface,
            surface = ForestSurface,
            onSurface = ForestOnSurface,
            surfaceVariant = ForestSurfaceVariant,
            onSurfaceVariant = ForestOnSurfaceVariant,
            outline = ForestOutline
        )
    }

    val buttonCorner = when (buttonShapeStyle) {
        ButtonShapeStyle.PILL -> RoundedCornerShape(50)
        ButtonShapeStyle.ROUNDED -> RoundedCornerShape(16.dp)
        ButtonShapeStyle.SHARP -> RoundedCornerShape(8.dp)
    }

    val shapes = Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )

    CompositionLocalProvider(
        LocalMoallemiThemeSpecs provides MoallemiThemeSpecs(
            buttonCornerShape = buttonCorner,
            isDark = isDark
        )
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildMoallemiTypography(fontScaleOption.multiplier),
            shapes = shapes,
            content = content
        )
    }
}
