package org.runicbase.openbreath.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.runicbase.openbreath.R

private val DmSans = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium),
    Font(R.font.dm_sans_semibold, FontWeight.SemiBold)
)

@OptIn(ExperimentalTextApi::class)
private val Roboto = FontFamily(
    Font(R.font.roboto, FontWeight.Normal),
    Font(
        resId = R.font.roboto,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Medium.weight))
    )
)

private val BaseTypography = Typography(
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
)

val Typography = BaseTypography.copy(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = DmSans),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = DmSans),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = DmSans),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = DmSans),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = DmSans),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = DmSans),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = DmSans),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = DmSans),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = DmSans),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = Roboto),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = Roboto),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = Roboto),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = Roboto),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = Roboto),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = Roboto)
)
