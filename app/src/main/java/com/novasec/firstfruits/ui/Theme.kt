package com.novasec.firstfruits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Dawn {
    val Night = Color(0xFF0B1424)
    val Deep = Color(0xFF13233B)
    val Dusk = Color(0xFF2B2F52)
    val Ember = Color(0xFF8C4A3C)
    val Gold = Color(0xFFE9B872)
    val Cream = Color(0xFFF6EBD9)
    val Mist = Color(0xFFB9C2D3)
    val Card = Color(0x1FFFFFFF)
    val Sage = Color(0xFF8FBF9F)
}

private val colors = darkColorScheme(
    primary = Dawn.Gold,
    onPrimary = Dawn.Night,
    secondary = Dawn.Sage,
    background = Dawn.Night,
    onBackground = Dawn.Cream,
    surface = Dawn.Deep,
    onSurface = Dawn.Cream,
    surfaceVariant = Color(0xFF1C2C46),
    onSurfaceVariant = Dawn.Mist,
    outline = Color(0xFF3A4B66),
)

val Scripture = FontFamily.Serif

private val type = Typography(
    headlineLarge = TextStyle(fontFamily = Scripture, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = Scripture, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
)

@Composable
fun FirstfruitsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}

/** Night sky warming into first light. */
@Composable
fun DawnBackground(modifier: Modifier = Modifier, warm: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val brush = if (warm)
        Brush.verticalGradient(listOf(Dawn.Night, Dawn.Dusk, Dawn.Ember, Dawn.Gold.copy(alpha = 0.85f)))
    else
        Brush.verticalGradient(listOf(Dawn.Night, Dawn.Deep, Dawn.Dusk))
    CompositionLocalProvider(LocalContentColor provides Dawn.Cream) {
        Box(modifier.fillMaxSize().background(brush), content = content)
    }
}
