package dev.encore.bydspeed

import androidx.compose.foundation.layout.*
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
    var host by remember { mutableStateOf(initial.host) }
    var port by remember { mutableStateOf(initial.port.toString()) }
    var reserve by remember { mutableStateOf(initial.reserve.toFloat()) }
    var interval by remember { mutableStateOf(initial.intervalPoints.toFloat()) }
    var capacity by remember { mutableStateOf(if (initial.batteryCapacityKwh > 0) initial.batteryCapacityKwh.toString() else "") }
    var capacityError by remember { mutableStateOf(false) }
    var boot by remember { mutableStateOf(initial.boot) }
    var overlay by remember { mutableStateOf(initial.overlay) }
    var theme by remember { mutableStateOf(initial.theme) }
    var dynamic by remember { mutableStateOf(initial.dynamic) }
    var error by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置") },
        text = {
            Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("外观", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("dark" to "深色", "light" to "浅色", "system" to "随系统").forEach { (id, name) ->
                        FilterChip(selected = theme == id, onClick = { theme = id }, label = { Text(name) })
                    }
                }
                ToggleRow("动态颜色", dynamic) { dynamic = it }
                HorizontalDivider()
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
                ToggleRow("开机自动采样", boot) { boot = it }
                ToggleRow("离开应用后显示悬浮窗", overlay) { overlay = it }
                TextButton(onClick = onPermission) { Text(if (overlayAllowed) "悬浮窗权限已开启" else "开启悬浮窗权限") }
                HorizontalDivider()
                Text("车辆连接", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(host, { host = it }, label = { Text("ADB 地址") }, enabled = !active, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(port, { port = it }, label = { Text("端口") }, enabled = !active, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { confirm = true }) { Text("清除学习记录", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = {
            val p = port.toIntOrNull()
            val kwh = if (capacity.isBlank()) 0.0 else capacity.trim().toDoubleOrNull()
            if (kwh == null || !kwh.isFinite() || (capacity.isNotBlank() && kwh <= 0)) capacityError = true
            else if (host.isBlank() || p == null || p !in 1..65535) error = "请输入有效的地址和 1–65535 的端口"
            else onSave(RangePreferences(host.trim(), p, reserve.toInt(), boot, overlay, theme, dynamic, interval.roundToInt(), kwh))
        }) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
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
