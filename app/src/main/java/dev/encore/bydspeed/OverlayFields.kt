package dev.encore.bydspeed

import java.util.Locale

object OverlayFields {
    const val DEFAULT = 1 or 64
    val names = listOf("预计可行驶", "剩余电量", "原车续航", "本次行程", "行程电耗", "行驶效率", "预留电量")

    fun valid(mask: Int) = (mask and ((1 shl names.size) - 1)).takeIf { it != 0 } ?: DEFAULT
    fun indices(mask: Int) = names.indices.filter { valid(mask) and (1 shl it) != 0 }

    fun format(s: RangeUiState): List<String> {
        fun number(value: Double, format: String) =
            if (value.isFinite()) String.format(Locale.ROOT, format, value) else "—"
        return listOf(
            if (s.fresh && s.blocks == 0) "学习中" else number(s.estimate, "%.0f km"),
            number(s.soc, "%.0f%%"), number(s.factoryRange, "%.0f km"),
            number(s.trip, "%.1f km"), number(s.tripConsumption, "%.1f kWh/100 km"),
            number(s.efficiency, "%.1f km/1%%"), "${s.reserve}%"
        )
    }
}
