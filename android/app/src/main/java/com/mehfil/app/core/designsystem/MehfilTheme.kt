package com.mehfil.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography

val Navy = Color(0xFF070B1A)
val RoyalBlue = Color(0xFF1B4DFF)
val ElectricBlue = Color(0xFF00C2FF)
val Gold = Color(0xFFE8C36A)
val Purple = Color(0xFF8B5CFF)
val CardNavy = Color(0xFF12182C)
val SoftWhite = Color(0xFFF4F1EA)
val Muted = Color(0xFF9AA3C2)
val Danger = Color(0xFFFF5D73)

val MehfilGradient = Brush.verticalGradient(listOf(Color(0xFF10183A), Navy, Color(0xFF1A1030)))
val GoldGradient = Brush.horizontalGradient(listOf(Gold, Color(0xFFFFE7A3), Gold))
val BlueGradient = Brush.horizontalGradient(listOf(RoyalBlue, ElectricBlue))

private val Colors = darkColorScheme(
    primary = RoyalBlue,
    secondary = Gold,
    tertiary = Purple,
    background = Navy,
    surface = CardNavy,
    onPrimary = Color.White,
    onSecondary = Navy,
    onBackground = SoftWhite,
    onSurface = SoftWhite,
    error = Danger,
)

private val Type = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 34.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 14.sp),
)

@Composable
fun MehfilTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Type, content = content)
}
