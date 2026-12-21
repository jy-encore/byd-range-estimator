package dev.encore.bydspeed

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import java.util.Locale

private val LocalCompact = staticCompositionLocalOf { false }
@Composable
fun RangeDashboard(
    state: RangeUiState, onStartStop: () -> Unit, onSettings: () -> Unit, onExport: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // DiLink supplies different bounds in the wide and narrow panes.
        val compact = maxHeight < 800.dp || maxWidth < 960.dp
        val split = maxWidth >= 660.dp
        val inlineStatus = maxWidth >= 370.dp
        val actionsInHeader = compact && split
        CompositionLocalProvider(LocalCompact provides compact) {
            var entered by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { entered = true }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colors.background, colors.surface.copy(alpha = .65f))))) {
                AnimatedVisibility(entered, enter = fadeIn(tween(RangeStyle.EntranceMillis)) + slideInVertically(tween(RangeStyle.EntranceMillis)) { it / 24 }) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(if (compact) 12.dp else RangeStyle.PagePadding), verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else RangeStyle.Gap)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Glyph("route", colors.primary, Modifier.size(30.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("真实续航估算", style = if (split) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (actionsInHeader) {
                                TextButton(onClick = onExport) { Text("导出日志") }
                                FilledTonalButton(onClick = onStartStop) { Text(if (state.active) "停止采样" else "开始采样") }
                                Spacer(Modifier.width(12.dp))
                            }
                            if (inlineStatus) StatusBadge(state)
                            IconButton(onClick = onSettings) { Glyph("settings", colors.onSurfaceVariant, Modifier.size(24.dp).semantics { contentDescription = "设置" }) }
                        }
                        if (!inlineStatus) StatusBadge(state)
                        BoxWithConstraints {
                            val availableWidth = maxWidth
                            if (split) {
                                Row(horizontalArrangement = Arrangement.spacedBy(RangeStyle.Gap)) {
                                    HeroCard(state, Modifier.weight(1.18f).heightIn(min = if (compact) 292.dp else 400.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(RangeStyle.Gap)) {
                                        BatteryCard(state, Modifier.fillMaxWidth())
                                        Row(horizontalArrangement = Arrangement.spacedBy(RangeStyle.Gap)) {
                                            MetricCard("本次行程", state.trip, "km", "route", Modifier.weight(1f))
                                            MetricCard("行驶效率", state.efficiency, "km / 1% 电量", "efficiency", Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(RangeStyle.Gap)) {
                                    HeroCard(state, Modifier.fillMaxWidth())
                                    BatteryCard(state, Modifier.fillMaxWidth())
                                    if (availableWidth > 420.dp) Row(horizontalArrangement = Arrangement.spacedBy(RangeStyle.Gap)) {
                                        MetricCard("本次行程", state.trip, "km", "route", Modifier.weight(1f))
                                        MetricCard("行驶效率", state.efficiency, "km / 1% 电量", "efficiency", Modifier.weight(1f))
                                    } else {
                                        MetricCard("本次行程", state.trip, "km", "route", Modifier.fillMaxWidth())
                                        MetricCard("行驶效率", state.efficiency, "km / 1% 电量", "efficiency", Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }
                        LearningCard(state)
                        if (state.error.isNotBlank()) Text(state.error, color = colors.error, style = MaterialTheme.typography.bodyMedium)
                        if (!actionsInHeader) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalButton(onClick = onExport, modifier = Modifier.heightIn(min = 52.dp)) {
                                Glyph("export", colors.onSecondaryContainer, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("导出日志")
                            }
                            Spacer(Modifier.weight(1f))
                            Button(onClick = onStartStop, modifier = Modifier.heightIn(min = 52.dp)) {
                                Text(if (state.active) "停止采样" else "开始采样")
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun StatusBadge(s: RangeUiState) {
    val c = MaterialTheme.colorScheme
    Surface(color = c.primary.copy(alpha = .09f), shape = CircleShape) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(6.dp).background(if (s.fresh) c.primary else c.onSurfaceVariant, CircleShape))
            Text(s.status, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        }
    }
}

@Composable
private fun Panel(modifier: Modifier = Modifier, accent: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(modifier, shape = RoundedCornerShape(RangeStyle.CardRadius), color = c.surface,
        border = BorderStroke(1.dp, c.outlineVariant.copy(alpha = .5f)), shadowElevation = 2.dp) {
        Column(Modifier.background(Brush.linearGradient(listOf(c.primary.copy(alpha = if (accent) .14f else .035f), Color.Transparent)))
            .padding(if (LocalCompact.current) 14.dp else RangeStyle.CardPadding), verticalArrangement = Arrangement.spacedBy(if (LocalCompact.current) 6.dp else 12.dp), content = content)
    }
}

@Composable
private fun HeroCard(s: RangeUiState, modifier: Modifier) = Panel(modifier, true) {
    val c = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Glyph("range", c.primary, Modifier.size(22.dp)); Text("预计可行驶", style = MaterialTheme.typography.titleMedium, color = c.onSurfaceVariant)
    }
    Spacer(Modifier.height(if (LocalCompact.current) 4.dp else 18.dp))
    if (s.estimate.isFinite()) Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AnimatedNumber(s.estimate, 0, MaterialTheme.typography.displayLarge, c.onSurface)
        Text("km", color = c.onSurfaceVariant, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 12.dp))
    } else Text(if (s.fresh && s.blocks == 0) "学习中" else "—", style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp), color = c.onSurface)
    Text("至剩余电量 ${s.reserve}%", color = c.primary, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(if (LocalCompact.current) 4.dp else 20.dp))
    HorizontalDivider(color = c.outlineVariant.copy(alpha = .6f))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("原车续航", style = MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
            AnimatedNumber(s.factoryRange, 0, MaterialTheme.typography.titleLarge, c.onSurface)
            Text("km", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("本次行程电耗 · 估算", modifier = Modifier.weight(1f), style = if (LocalCompact.current) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
            AnimatedNumber(s.tripConsumption, 1, if (LocalCompact.current) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge, c.onSurface)
            Text("kWh/100 km", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        }
    }
    if (!LocalCompact.current || s.batteryCapacityKwh <= 0) Text(if (s.batteryCapacityKwh <= 0) "请在设置中填写电池容量" else "按本次行程已采集路段估算",
        style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
}

@Composable
private fun BatteryCard(s: RangeUiState, modifier: Modifier) = Panel(modifier) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Box(Modifier.size(if (LocalCompact.current) 100.dp else 156.dp).semantics { contentDescription = if (s.soc.isFinite()) "剩余电量 ${s.soc.toInt()}%" else "剩余电量不可用" }, contentAlignment = Alignment.Center) {
            val progress by animateFloatAsState(if (s.soc.isFinite()) (s.soc / 100).toFloat().coerceIn(0f, 1f) else 0f, tween(900), label = "battery")
            val ringColor = if (s.soc.isFinite() && s.soc <= s.reserve) c.error else c.primary
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx(); val inset = stroke / 2
                drawArc(c.outlineVariant.copy(alpha = .55f), -90f, 360f, false, Offset(inset, inset), Size(size.width - stroke, size.height - stroke), style = Stroke(stroke, cap = StrokeCap.Round))
                drawArc(Brush.sweepGradient(listOf(ringColor, c.secondary, ringColor)), -90f, progress * 360f, false, Offset(inset, inset), Size(size.width - stroke, size.height - stroke), style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedNumber(s.soc, 0, MaterialTheme.typography.headlineLarge.copy(fontSize = 42.sp), c.onSurface)
                Text("%", color = c.onSurfaceVariant)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Glyph("battery", c.primary, Modifier.size(26.dp))
            Text("剩余电量", style = MaterialTheme.typography.titleMedium)
            Text("预留 ${s.reserve}%", color = c.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun MetricCard(label: String, value: Double, unit: String, icon: String, modifier: Modifier) = Panel(modifier) {
    val c = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(icon, c.secondary, Modifier.size(20.dp))
        Text(label, color = c.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
    AnimatedNumber(value, 1, MaterialTheme.typography.headlineLarge, c.onSurface)
    Text(unit, color = c.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun LearningCard(s: RangeUiState) = Panel(Modifier.fillMaxWidth()) {
    val c = MaterialTheme.colorScheme
    val target = (s.progress / s.intervalPoints.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
    val fraction by animateFloatAsState(target, tween(800), label = "currentInterval")
    val progressText = String.format(Locale.ROOT, "%.1f / %d%%", s.progress, s.intervalPoints)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("当前区间学习进度", style = MaterialTheme.typography.titleMedium)
        Text(progressText, color = c.primary, style = MaterialTheme.typography.bodyMedium)
    }
    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
        .semantics { contentDescription = "当前区间学习进度 $progressText" }, color = c.primary, trackColor = c.outlineVariant)
    Text(if (target >= 1f) "正在确认区间数据" else s.learning, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
    if (s.blocks == 0) {
        HorizontalDivider(color = c.outlineVariant.copy(alpha = .6f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("首个有效学习区间", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            Text(String.format(Locale.ROOT, "%.0f%%", target * 100), style = MaterialTheme.typography.bodyMedium, color = c.secondary)
        }
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)
            .semantics { contentDescription = "首个有效学习区间进度" }, color = c.secondary, trackColor = c.outlineVariant)
    }
}

@Composable
private fun AnimatedNumber(value: Double, decimals: Int, style: androidx.compose.ui.text.TextStyle, color: Color) {
    if (!value.isFinite()) { Text("—", style = style, color = color); return }
    val number by animateFloatAsState(value.toFloat(), tween(RangeStyle.NumberMillis, easing = FastOutSlowInEasing), label = "number")
    Text(String.format(Locale.ROOT, "%.${decimals}f", number), style = style.copy(fontFeatureSettings = "tnum"), color = color, maxLines = 1)
}

/** Small local vectors avoid a large icons dependency. */
@Composable
fun Glyph(kind: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height; val stroke = Stroke(w * .075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            "battery" -> { drawRoundRect(color, Offset(w*.15f,h*.23f), Size(w*.65f,h*.54f), androidx.compose.ui.geometry.CornerRadius(w*.1f), style=stroke); drawLine(color,Offset(w*.9f,h*.4f),Offset(w*.9f,h*.6f),w*.08f); drawLine(color,Offset(w*.3f,h*.5f),Offset(w*.6f,h*.5f),w*.1f) }
            "settings" -> { drawCircle(color,w*.3f,style=stroke);drawCircle(color,w*.1f,style=stroke);for(i in 0..7){val a=i*Math.PI/4;drawLine(color,Offset((w/2+Math.cos(a)*w*.32).toFloat(),(h/2+Math.sin(a)*h*.32).toFloat()),Offset((w/2+Math.cos(a)*w*.43).toFloat(),(h/2+Math.sin(a)*h*.43).toFloat()),w*.08f)} }
            "export" -> {drawLine(color,Offset(w*.5f,h*.1f),Offset(w*.5f,h*.65f),w*.08f);val p=Path().apply{moveTo(w*.3f,h*.45f);lineTo(w*.5f,h*.65f);lineTo(w*.7f,h*.45f)};drawPath(p,color,style=stroke);drawLine(color,Offset(w*.15f,h*.85f),Offset(w*.85f,h*.85f),w*.08f)}
            "efficiency" -> {val p=Path().apply{moveTo(w*.6f,h*.08f);lineTo(w*.22f,h*.55f);lineTo(w*.48f,h*.55f);lineTo(w*.4f,h*.92f);lineTo(w*.8f,h*.4f);lineTo(w*.55f,h*.4f);close()};drawPath(p,color,style=stroke)}
            else -> {val p=Path().apply{moveTo(w*.2f,h*.85f);cubicTo(w*.1f,h*.2f,w*.9f,h*.8f,w*.8f,h*.15f)};drawPath(p,color,style=stroke);drawCircle(color,w*.08f,Offset(w*.2f,h*.85f));drawCircle(color,w*.08f,Offset(w*.8f,h*.15f))}
        }
    }
}

@Preview(name="Car Dark", widthDp=1280, heightDp=680)
@Composable private fun DarkPreview() { RangeTheme { RangeDashboard(RangeUiState.Preview, {}, {}, {}) } }
@Preview(name="Car Light", widthDp=1280, heightDp=680)
@Composable private fun LightPreview() { RangeTheme("light") { RangeDashboard(RangeUiState.Preview, {}, {}, {}) } }
@Preview(name="Phone Learning", widthDp=390, heightDp=844)
@Composable private fun PhonePreview() { RangeTheme { RangeDashboard(RangeUiState(active=true,fresh=true,soc=34.0,factoryRange=150.0,trip=17.5), {}, {}, {}) } }
