package dev.encore.bydspeed

import android.content.Context
import androidx.compose.ui.graphics.lerp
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
    primary = Color(0xFF89BAFF), onPrimary = Color(0xFF08254B),
    secondary = Color(0xFFA9C7FF), onSecondary = Color(0xFF102A50),
    background = Color(0xFF0B111B), onBackground = Color(0xFFE5EDF8),
    surface = Color(0xFF151F2D), onSurface = Color(0xFFE5EDF8),
    surfaceVariant = Color(0xFF243243), onSurfaceVariant = Color(0xFFA7B6C9),
    outline = Color(0xFF455469), outlineVariant = Color(0xFF2A3748),
    error = Color(0xFFFFB4AB)
)
private val Day = lightColorScheme(
    primary = Color(0xFF245DA8), onPrimary = Color.White,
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

data class Palette(val id: String, val name: String, val bright: Color, val deep: Color, val accent: Color)

val palettes = listOf(
    Palette("blue", "蓝色", Color(0xFF89BAFF), Color(0xFF245DA8), Color(0xFFBEC6FF)),
    Palette("sky", "青蓝", Color(0xFF74D6F2), Color(0xFF006783), Color(0xFFA6C5FF)),
    Palette("mint", "薄荷", Color(0xFF72DDC3), Color(0xFF006956), Color(0xFFA0D6FF)),
    Palette("green", "松绿", Color(0xFF98D6A1), Color(0xFF286636), Color(0xFFCADF91)),
    Palette("lime", "青柠", Color(0xFFC0D97A), Color(0xFF546513), Color(0xFF89DBC2)),
    Palette("amber", "琥珀", Color(0xFFF5C56B), Color(0xFF805600), Color(0xFFFFB0A3)),
    Palette("coral", "珊瑚", Color(0xFFFFA784), Color(0xFF984520), Color(0xFFF5CF85)),
    Palette("rose", "玫瑰", Color(0xFFFFAAC4), Color(0xFF943659), Color(0xFFDEC0FF)),
    Palette("violet", "紫藤", Color(0xFFD1B4FF), Color(0xFF7043A2), Color(0xFFF3B4D6)),
    Palette("indigo", "靛蓝", Color(0xFFADB9FF), Color(0xFF414FAC), Color(0xFF8ADDE3)),
    Palette("slate", "雾灰", Color(0xFFBAC9DB), Color(0xFF496073), Color(0xFFC1C5DB)),
)

fun rangeColors(context: Context, dark: Boolean, id: String): ColorScheme {
    if (id == "dynamic" && Build.VERSION.SDK_INT >= 31)
        return if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    val p = palettes.find { it.id == id } ?: palettes.first()
    val base = if (dark) Night else Day
    val ink = Color(0xFF101B28)
    val primary = if (dark) p.bright else p.deep
    val secondary = if (dark) p.accent else lerp(p.accent, ink, .55f)
    val container = lerp(base.surface, primary, if (dark) .23f else .14f)
    return base.copy(primary = primary, onPrimary = if (dark) ink else Color.White,
        secondary = secondary, primaryContainer = container, onPrimaryContainer = base.onSurface,
        secondaryContainer = container, onSecondaryContainer = base.onSurface,
        surfaceTint = primary, surface = lerp(base.surface, primary, .035f))
}

@Composable
fun RangeTheme(mode: String = "dark", palette: String = "blue", content: @Composable () -> Unit) {
    val dark = when (mode) { "light" -> false; "system" -> isSystemInDarkTheme(); else -> true }
    val colors = rangeColors(LocalContext.current, dark, palette)
    MaterialTheme(colorScheme = colors, typography = RangeTypography) {
        Surface(color = colors.background, contentColor = colors.onBackground, content = content)
    }
}
