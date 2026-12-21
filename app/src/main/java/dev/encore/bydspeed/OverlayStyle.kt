package dev.encore.bydspeed

import android.content.Context
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb

fun overlayColor(context: Context, palette: String, transparency: Int): Int {
    val colors = rangeColors(context, true, palette)
    return lerp(colors.background, colors.primary, .22f)
        .copy(alpha = 1f - transparency.coerceIn(0, 100) / 100f).toArgb()
}
