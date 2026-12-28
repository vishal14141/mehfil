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

val Navy = Color(0xFF0A2A86)
val RoyalBlue = Color(0xFF1E5BFF)
val ElectricBlue = Color(0xFF7ED0FF)
val Gold = Color(0xFFFFB020)
val Purple = Color(0xFF7A5CFF)
val CardNavy = Color(0xFF1646C8)
val SoftWhite = Color(0xFFF7FBFF)
val Muted = Color(0xFFC5D7FF)
val Danger = Color(0xFFFF5D73)
val Orange = Color(0xFFFF9A1F)
val EquipGreen = Color(0xFF3DDC64)
val DeepPanel = Color(0xFF0C2478)
val SeatBlue = Color(0xFF2F74E8)

val MehfilGradient = Brush.verticalGradient(listOf(Color(0xFF1A4FD6), Color(0xFF0C2F96), Color(0xFF081E6E)))
val GoldGradient = Brush.horizontalGradient(listOf(Orange, Color(0xFFFFD27A), Orange))
val BlueGradient = Brush.horizontalGradient(listOf(RoyalBlue, ElectricBlue))

private val Colors = darkColorScheme(
    primary = RoyalBlue,
    secondary = Orange,
    tertiary = Purple,
    background = Navy,
    surface = CardNavy,
    onPrimary = Color.White,
    onSecondary = Color(0xFF3A2200),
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
