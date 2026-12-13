package dev.encore.bydspeed

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Visual tuning: spacing, radius and motion live here. */
object RangeStyle {
    val CardRadius = 24.dp
    val CardPadding = 24.dp
    val Gap = 16.dp
    val PagePadding = 28.dp
    const val NumberMillis = 700
    const val EntranceMillis = 450
}

private val Night = darkColorScheme(
    primary = Color(0xFF78DED1), onPrimary = Color(0xFF003A38),
    secondary = Color(0xFFA9C7FF), onSecondary = Color(0xFF102A50),
    background = Color(0xFF0B111B), onBackground = Color(0xFFE5EDF8),
    surface = Color(0xFF151F2D), onSurface = Color(0xFFE5EDF8),
    surfaceVariant = Color(0xFF243243), onSurfaceVariant = Color(0xFFA7B6C9),
    outline = Color(0xFF455469), outlineVariant = Color(0xFF2A3748),
    error = Color(0xFFFFB4AB)
)
private val Day = lightColorScheme(
    primary = Color(0xFF006C66), onPrimary = Color.White,
    secondary = Color(0xFF3D6196), onSecondary = Color.White,
    background = Color(0xFFF2F6FA), onBackground = Color(0xFF162A3B),
    surface = Color(0xFFFCFDFE), onSurface = Color(0xFF162A3B),
    surfaceVariant = Color(0xFFE1EBF1), onSurfaceVariant = Color(0xFF526679),
    outline = Color(0xFF7C8E9C), outlineVariant = Color(0xFFD6E0E8)
)
private val RangeTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 76.sp, letterSpacing = (-3).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 32.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 18.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp)
)

@Composable
fun RangeTheme(mode: String = "dark", dynamic: Boolean = false, content: @Composable () -> Unit) {
    val dark = when (mode) { "light" -> false; "system" -> isSystemInDarkTheme(); else -> true }
    val context = LocalContext.current
    val colors = if (dynamic && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (dark) Night else Day
    MaterialTheme(colorScheme = colors, typography = RangeTypography) {
        Surface(color = colors.background, contentColor = colors.onBackground, content = content)
    }
}
