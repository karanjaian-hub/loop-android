package com.iankaranja.loop.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// FontFamily.Serif is a deliberate placeholder for a real bundled font
// (e.g. Fraunces) -- a known, tracked gap per the proposal, not an
// oversight. Swapping it later means changing this one declaration, not
// hunting through every screen.
private val DisplayFont = FontFamily.Serif
private val BodyFont = FontFamily.SansSerif

// Every size in sp, never dp -- sp respects the system font-scaling
// setting, dp does not. Given the target audience skews toward people
// managing multiple daily medications, respecting a larger system font
// size setting is an accessibility requirement here, not a nicety.
val LoopTypography = Typography(
    headlineLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 32.sp),
    headlineMedium = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 28.sp),
    headlineSmall = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
    bodyLarge = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 12.sp)
)
