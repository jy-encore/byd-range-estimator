package dev.encore.bydspeed

data class RangeUiState(
    val active: Boolean = false,
    val fresh: Boolean = false,
    val estimate: Double = Double.NaN,
    val soc: Double = Double.NaN,
    val factoryRange: Double = Double.NaN,
    val trip: Double = Double.NaN,
    val efficiency: Double = Double.NaN,
    val reserve: Int = 5,
    val blocks: Int = 0,
    val progress: Double = 0.0,
    val learnedPoints: Double = 0.0,
    val status: String = "正在连接",
    val learning: String = "等待连续采样",
    val error: String = "",
    val intervalPoints: Int = 5,
    val tripConsumption: Double = Double.NaN,
    val batteryCapacityKwh: Double = 0.0
) {
    companion object {
        fun from(s: RangeService.Snapshot) = RangeUiState(
            s.active, s.fresh, s.displayEstimate, s.soc, s.range, s.trip, s.efficiency,
            s.reserve, s.blocks, s.progress, s.learnedPoints, s.status, s.learning, s.error, s.intervalPoints,
            s.tripConsumption, s.batteryCapacityKwh
        )
        val Preview = RangeUiState(true, true, 165.0, 60.0, 210.0, 30.0, 3.0, 5, 2, 2.0, 10.0, "正在采样", "积累电量下降区间")
    }
}

data class RangePreferences(
    val host: String = "127.0.0.1", val port: Int = 5555, val reserve: Int = 5,
    val boot: Boolean = true, val overlay: Boolean = true,
    val theme: String = "dark", val palette: String = "blue", val intervalPoints: Int = 5,
    val batteryCapacityKwh: Double = 0.0,
    val transparency: Int = 20,
    val fields: Int = OverlayFields.DEFAULT
)
