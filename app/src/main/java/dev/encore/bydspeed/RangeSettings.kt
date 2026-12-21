package dev.encore.bydspeed

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.saveable.rememberSaveable
import android.os.Build
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun RangeSettings(
    initial: RangePreferences, active: Boolean, overlayAllowed: Boolean,
    onDismiss: () -> Unit, onSave: (RangePreferences) -> Unit,
    onPermission: () -> Unit, onClear: () -> Unit
) {
    var host by rememberSaveable { mutableStateOf(initial.host) }
    var port by rememberSaveable { mutableStateOf(initial.port.toString()) }
    var reserve by rememberSaveable { mutableStateOf(initial.reserve.toFloat()) }
    var interval by rememberSaveable { mutableStateOf(initial.intervalPoints.toFloat()) }
    var capacity by rememberSaveable { mutableStateOf(if (initial.batteryCapacityKwh > 0) initial.batteryCapacityKwh.toString() else "") }
    var capacityError by rememberSaveable { mutableStateOf(false) }
    var boot by rememberSaveable { mutableStateOf(initial.boot) }
    var overlay by rememberSaveable { mutableStateOf(initial.overlay) }
    var theme by rememberSaveable { mutableStateOf(initial.theme) }
    var palette by rememberSaveable { mutableStateOf(initial.palette) }
    var transparency by rememberSaveable { mutableStateOf(initial.transparency.toFloat()) }
    var fields by rememberSaveable { mutableIntStateOf(initial.fields) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    var error by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val pages = listOf("外观", "悬浮窗", "续航学习", "车辆连接")
    fun save() {
        val p = port.toIntOrNull()
        val kwh = if (capacity.isBlank()) 0.0 else capacity.trim().toDoubleOrNull()
        if (kwh == null || !kwh.isFinite() || (capacity.isNotBlank() && kwh <= 0)) {
            capacityError = true
            page = 2
        } else if (host.isBlank() || p == null || p !in 1..65535) {
            error = "请输入有效的地址和 1–65535 的端口"
            page = 3
        } else onSave(initial.copy(host = host.trim(), port = p, reserve = reserve.roundToInt(),
            boot = boot, overlay = overlay, theme = theme, palette = palette,
            intervalPoints = interval.roundToInt(), batteryCapacityKwh = kwh,
            transparency = transparency.roundToInt(), fields = fields))
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.padding(10.dp).sizeIn(maxWidth = 820.dp, maxHeight = 580.dp).fillMaxSize(),
            shape = RoundedCornerShape(24.dp)) {
            BoxWithConstraints {
                val wide = maxWidth >= 620.dp
                Row(Modifier.fillMaxSize().padding(if (wide) 20.dp else 12.dp)) {
                    if (wide) {
                        Column(Modifier.width(164.dp).verticalScroll(rememberScrollState()).padding(end = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("设置", Modifier.padding(12.dp), style = MaterialTheme.typography.titleLarge)
                            pages.forEachIndexed { index, title ->
                                NavigationDrawerItem(label = { Text(title) }, selected = index == page,
                                    onClick = { page = index })
                            }
                        }
                        VerticalDivider()
                        Spacer(Modifier.width(24.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        if (!wide) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            pages.forEachIndexed { index, title ->
                                FilterChip(page == index, { page = index }, { Text(title) })
                                Spacer(Modifier.width(4.dp))
                            }
                        }
                        key(page) {
                            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                when (page) {
                                    0 -> {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("dark" to "深色", "light" to "浅色", "system" to "随系统").forEach { (id, name) ->
                                                FilterChip(theme == id, { theme = id }, { Text(name) })
                                            }
                                        }
                                        PalettePicker(palette) { palette = it }
                                    }
                                    1 -> {
                                        ToggleRow("离开应用后显示悬浮窗", overlay) { overlay = it }
                                        TextButton(onClick = onPermission) { Text(if (overlayAllowed) "悬浮窗权限已开启" else "开启悬浮窗权限") }
                                        Text("背景透明度 ${transparency.roundToInt()}%")
                                        Slider(transparency, { transparency = it }, valueRange = 0f..100f, steps = 19)
                                        Text("显示信息", style = MaterialTheme.typography.titleMedium)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 3) {
                                            OverlayFields.names.forEachIndexed { index, label ->
                                                val bit = 1 shl index
                                                FilterChip(selected = fields and bit != 0, onClick = {
                                                    if (fields != bit) fields = fields xor bit
                                                }, label = { Text(label) })
                                            }
                                        }
                                    }
                                    2 -> {
                                        OutlinedTextField(capacity, { capacity = it; capacityError = false },
                                            label = { Text("电池容量（kWh）") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true, isError = capacityError,
                                            supportingText = { Text(if (capacityError) "请输入大于 0 的有效容量" else "填写电池包总电量，用于估算行程电耗") },
                                            modifier = Modifier.fillMaxWidth())
                                        Text("学习区间 ${interval.roundToInt()}%", style = MaterialTheme.typography.titleMedium)
                                        Slider(value = interval, onValueChange = { interval = it }, valueRange = 1f..10f, steps = 8)
                                        Text("区间越小，越容易受电量取整和短时波动影响，估算可能不准确。建议使用 5% 或以上。",
                                            style = MaterialTheme.typography.bodyMedium, color = if (interval < 5f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                        HorizontalDivider()
                                        Text("预留电量 ${reserve.toInt()}%", style = MaterialTheme.typography.titleMedium)
                                        Slider(value = reserve, onValueChange = { reserve = it }, valueRange = 0f..30f, steps = 29)
                                        TextButton(onClick = { confirm = true }) { Text("清除学习记录", color = MaterialTheme.colorScheme.error) }
                                    }
                                    3 -> {
                                        ToggleRow("开机自动采样", boot) { boot = it }
                                        OutlinedTextField(host, { host = it }, label = { Text("ADB 地址") }, enabled = !active, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(port, { port = it }, label = { Text("端口") }, enabled = !active, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                                        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onDismiss) { Text("取消") }
                            Spacer(Modifier.width(12.dp))
                            Button(onClick = { save() }) { Text("保存") }
                        }
                    }
                }
            }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("清除学习记录？") },
        text = { Text("清除后需要重新采集电量下降区间。") },
        confirmButton = { TextButton(onClick = { onClear(); confirm = false }) { Text("清除") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("取消") } })
}

@Composable private fun ToggleRow(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked, change)
    }
}

@Composable
private fun PalettePicker(selected: String, select: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val options = if (Build.VERSION.SDK_INT >= 31) {
        val system = rangeColors(LocalContext.current, true, "dynamic")
        palettes + Palette("dynamic", "动态取色", system.primary, system.onPrimary, system.tertiary)
    } else palettes
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("主题色", style = MaterialTheme.typography.titleMedium)
        Text((options.find { it.id == selected } ?: options.first()).name, color = colors.primary)
    }
    options.chunked(4).forEach { group ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            group.forEach { p ->
                val checked = p.id == selected
                Column(Modifier.weight(1f).selectable(checked) { select(p.id) },
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(shape = RoundedCornerShape(16.dp), color = colors.surfaceVariant) {
                        Canvas(Modifier.fillMaxWidth().height(64.dp).padding(6.dp).aspectRatio(1f)) {
                            val diameter = size.minDimension
                            val start = center - Offset(diameter / 2, diameter / 2)
                            val bounds = androidx.compose.ui.geometry.Size(diameter, diameter)
                            drawArc(p.bright, 180f, 180f, true, start, bounds)
                            drawArc(p.deep, 0f, 90f, true, start, bounds)
                            drawArc(p.accent, 90f, 90f, true, start, bounds)
                            if (checked) {
                                drawCircle(p.deep, diameter * .26f)
                                val mid = center + Offset(-.04f, .085f) * diameter
                                drawLine(Color.White, center + Offset(-.14f, -.015f) * diameter, mid, 2.dp.toPx())
                                drawLine(Color.White, mid, center + Offset(.14f, -.1f) * diameter, 2.dp.toPx())
                            }
                        }
                    }
                    Text(p.name, style = MaterialTheme.typography.bodyMedium)
                }
            }
            repeat(4 - group.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
