package com.example.expressivewidgets.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.expressivewidgets.R

@OptIn(ExperimentalTextApi::class)
private val GoogleSans = FontFamily(
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

private fun textStyle(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
    letterSpacing: Float = 0f
) = TextStyle(
    fontFamily = GoogleSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp
)

val Typography = Typography(
    displayLarge = textStyle(57, 64, letterSpacing = -0.25f),
    displayMedium = textStyle(45, 52),
    displaySmall = textStyle(36, 44),
    headlineLarge = textStyle(32, 40),
    headlineMedium = textStyle(28, 36),
    headlineSmall = textStyle(24, 32),
    titleLarge = textStyle(22, 28),
    titleMedium = textStyle(16, 24, FontWeight.Medium, 0.15f),
    titleSmall = textStyle(14, 20, FontWeight.Medium, 0.1f),
    bodyLarge = textStyle(16, 24, letterSpacing = 0.5f),
    bodyMedium = textStyle(14, 20, letterSpacing = 0.25f),
    bodySmall = textStyle(12, 16, letterSpacing = 0.4f),
    labelLarge = textStyle(14, 20, FontWeight.Medium, 0.1f),
    labelMedium = textStyle(12, 16, FontWeight.Medium, 0.5f),
    labelSmall = textStyle(11, 16, FontWeight.Medium, 0.5f)
)
