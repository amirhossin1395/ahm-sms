package com.ahm.sms.ui
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

enum class AppThemeMode(val storageKey: String, val label: String) {
    LIGHT("light", "روشن"), DARK("dark", "تیره"), SYSTEM("system", "سیستم");
    companion object {
        fun fromStorage(value: String?): AppThemeMode = entries.firstOrNull { it.storageKey == value } ?: SYSTEM
    }
}
private val LightPalette = lightColorScheme(
    primary = Color(0xFF3859C7), onPrimary = Color.White,
    primaryContainer = Color(0xFFE5EAFF), onPrimaryContainer = Color(0xFF172B70),
    secondary = Color(0xFF58627D), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8EAF4), onSecondaryContainer = Color(0xFF252E49),
    tertiary = Color(0xFF087E83), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCBF2F0), onTertiaryContainer = Color(0xFF003738),
    background = Color(0xFFF5F6FA), onBackground = Color(0xFF171B28),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF171B28),
    surfaceVariant = Color(0xFFEAECF3), onSurfaceVariant = Color(0xFF626A7C),
    outline = Color(0xFFD4D8E3), outlineVariant = Color(0xFFE4E6ED),
    error = Color(0xFFBA1A1A), errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002)
)
private val DarkPalette = darkColorScheme(
    primary = Color(0xFFB4C3FF), onPrimary = Color(0xFF142B78),
    primaryContainer = Color(0xFF293F91), onPrimaryContainer = Color(0xFFE0E6FF),
    secondary = Color(0xFFC0C6DF), onSecondary = Color(0xFF293047),
    secondaryContainer = Color(0xFF3F4760), onSecondaryContainer = Color(0xFFDDE2FC),
    tertiary = Color(0xFF80D5D2), onTertiary = Color(0xFF003738),
    tertiaryContainer = Color(0xFF005052), onTertiaryContainer = Color(0xFF9CF0ED),
    background = Color(0xFF0D111B), onBackground = Color(0xFFE7E9F2),
    surface = Color(0xFF151B28), onSurface = Color(0xFFE7E9F2),
    surfaceVariant = Color(0xFF252D3D), onSurfaceVariant = Color(0xFFB7BECE),
    outline = Color(0xFF465064), outlineVariant = Color(0xFF30394B),
    error = Color(0xFFFFB4AB), errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6)
)
private val AhmShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

private val AhmTypography = Typography(
    displayLarge = TextStyle(fontSize = 57.sp, fontWeight = FontWeight.Bold, lineHeight = 64.sp),
    headlineLarge = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp)
)

@Composable
fun AhmSmsTheme(mode: AppThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(\n        colorScheme = if (dark) DarkPalette else LightPalette,\n        typography = AhmTypography,\n        shapes = AhmShapes,\n        content = content\n    )
}
