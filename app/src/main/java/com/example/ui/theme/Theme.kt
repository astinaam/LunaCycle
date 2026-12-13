package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CycleSemanticColors(
    val periodSolid: Color,
    val onPeriodSolid: Color,
    val periodPredictedStroke: Color,
    val periodPredictedFill: Color,
    val fertileFill: Color,
    val fertileAccent: Color,
    val onFertile: Color,
    val ovulationFill: Color,
    val ovulationAccent: Color,
    val onOvulation: Color,
    val lowerRiskFill: Color,
    val lowerRiskAccent: Color,
    val onLowerRisk: Color,
    val riskLowestBg: Color,
    val riskLowestFg: Color,
    val riskLowBg: Color,
    val riskLowFg: Color,
    val riskModerateBg: Color,
    val riskModerateFg: Color,
    val riskHighBg: Color,
    val riskHighFg: Color,
    val riskVeryHighBg: Color,
    val riskVeryHighFg: Color
)

private val LightCycleSemanticColors = CycleSemanticColors(
    periodSolid = PeriodSolidLight,
    onPeriodSolid = OnPeriodSolidLight,
    periodPredictedStroke = PeriodPredictedStrokeLight,
    periodPredictedFill = PeriodPredictedFillLight,
    fertileFill = FertileFillLight,
    fertileAccent = FertileAccentLight,
    onFertile = OnFertileLight,
    ovulationFill = OvulationFillLight,
    ovulationAccent = OvulationAccentLight,
    onOvulation = OnOvulationLight,
    lowerRiskFill = LowerRiskFillLight,
    lowerRiskAccent = LowerRiskAccentLight,
    onLowerRisk = OnLowerRiskLight,
    riskLowestBg = RiskLowestBgLight,
    riskLowestFg = RiskLowestFgLight,
    riskLowBg = RiskLowBgLight,
    riskLowFg = RiskLowFgLight,
    riskModerateBg = RiskModerateBgLight,
    riskModerateFg = RiskModerateFgLight,
    riskHighBg = RiskHighBgLight,
    riskHighFg = RiskHighFgLight,
    riskVeryHighBg = RiskVeryHighBgLight,
    riskVeryHighFg = RiskVeryHighFgLight
)

private val DarkCycleSemanticColors = CycleSemanticColors(
    periodSolid = PeriodSolidDark,
    onPeriodSolid = OnPeriodSolidDark,
    periodPredictedStroke = PeriodPredictedStrokeDark,
    periodPredictedFill = PeriodPredictedFillDark,
    fertileFill = FertileFillDark,
    fertileAccent = FertileAccentDark,
    onFertile = OnFertileDark,
    ovulationFill = OvulationFillDark,
    ovulationAccent = OvulationAccentDark,
    onOvulation = OnOvulationDark,
    lowerRiskFill = LowerRiskFillDark,
    lowerRiskAccent = LowerRiskAccentDark,
    onLowerRisk = OnLowerRiskDark,
    riskLowestBg = RiskLowestBgDark,
    riskLowestFg = RiskLowestFgDark,
    riskLowBg = RiskLowBgDark,
    riskLowFg = RiskLowFgDark,
    riskModerateBg = RiskModerateBgDark,
    riskModerateFg = RiskModerateFgDark,
    riskHighBg = RiskHighBgDark,
    riskHighFg = RiskHighFgDark,
    riskVeryHighBg = RiskVeryHighBgDark,
    riskVeryHighFg = RiskVeryHighFgDark
)

val LocalCycleColors = staticCompositionLocalOf { LightCycleSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = OnTerracottaPrimary,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SageSecondary,
    onSecondary = OnSageSecondary,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = AmberTertiary,
    onTertiary = OnAmberTertiary,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = AlabasterBg,
    onBackground = EspressoInk,
    surface = WarmSurface,
    onSurface = EspressoInk,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = WarmCocoa,
    surfaceContainerLowest = WarmSurface,
    surfaceContainerLow = WarmSurfaceContainer,
    surfaceContainer = WarmSurfaceVariant,
    outline = SoftStoneOutline,
    outlineVariant = SoftStoneOutline.copy(alpha = 0.6f)
)

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaPrimaryDark,
    onPrimary = OnTerracottaPrimaryDark,
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = OnTerracottaContainerDark,
    secondary = SageSecondaryDark,
    onSecondary = OnSageSecondaryDark,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = OnSageContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = OnAmberTertiaryDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    background = CharcoalBgDark,
    onBackground = CreamInkDark,
    surface = WarmSurfaceDark,
    onSurface = CreamInkDark,
    surfaceVariant = WarmSurfaceVariantDark,
    onSurfaceVariant = MutedTaupeDark,
    surfaceContainerLowest = CharcoalBgDark,
    surfaceContainerLow = WarmSurfaceDark,
    surfaceContainer = WarmSurfaceContainerDark,
    outline = StoneOutlineDark,
    outlineVariant = StoneOutlineDark.copy(alpha = 0.6f)
)

val LunaCycleShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LunaCycleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Use our intentional warm organic palette so phase colors stay harmonious and legible
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkCycleSemanticColors else LightCycleSemanticColors

    CompositionLocalProvider(LocalCycleColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LunaCycleTypography,
            shapes = LunaCycleShapes,
            content = content
        )
    }
}
