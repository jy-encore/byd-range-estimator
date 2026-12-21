package dev.encore.bydspeed

import android.content.*
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import java.io.IOException
import java.util.concurrent.Executors

/** Android lifecycle and service bridge; dashboard composables contain no vehicle I/O. */
class MainActivity : ComponentActivity() {
    private val ui = Handler(Looper.getMainLooper())
    private val exports = Executors.newSingleThreadExecutor()
    private var service: RangeService? = null
    private var bound = false
    private var resumed = false
    private var leaving = false
    private var external = false
    private var state by mutableStateOf(RangeUiState())
    private var preferences by mutableStateOf(RangePreferences())
    private var settingsOpen by mutableStateOf(false)
    private var overlayAllowed by mutableStateOf(false)
    private val exportDocument = registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        external = false
        uri?.let { export(it, false) }
    }
    private val prefs get() = getSharedPreferences("range", MODE_PRIVATE)
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            service = (binder as RangeService.LocalBinder).get()
            service?.setUiVisible(resumed, false)
            refresh()
        }
        override fun onServiceDisconnected(name: ComponentName) { service = null; state = RangeUiState(status = "采样服务已断开") }
    }
    private val tick = object : Runnable { override fun run() { refresh(); ui.postDelayed(this, 1000) } }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settingsOpen = savedInstanceState?.getBoolean("settingsOpen") ?: false
        preferences = loadPreferences()
        setContent {
            RangeTheme(preferences.theme, preferences.palette) {
                RangeDashboard(state, onStartStop = {
                    if (state.active) service?.stopSampling() else startSampling()
                    refresh()
                }, onSettings = { settingsOpen = true }, onExport = { exportLog() })
                if (settingsOpen) RangeSettings(preferences, state.active, overlayAllowed,
                    onDismiss = { settingsOpen = false }, onSave = { savePreferences(it); settingsOpen = false },
                    onPermission = { requestOverlay() }, onClear = { service?.resetHistory(); refresh() })
            }
        }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("settingsOpen", settingsOpen)
        super.onSaveInstanceState(outState)
    }
    private fun refresh() { service?.let { state = RangeUiState.from(it.snapshot()) } }
    private fun startSampling() { try { startForegroundService(Intent(this, RangeService::class.java).setAction("open")) } catch (e: Exception) { report(e) } }
    private fun loadPreferences() = with(prefs) {
        RangePreferences(
            host = getString("host", "127.0.0.1")!!, port = getInt("port", 5555),
            reserve = getInt("reserve", 5), boot = getBoolean("boot", true),
            overlay = getBoolean("overlay", true), theme = getString("theme", "dark")!!,
            palette = getString("palette", null) ?: if (getBoolean("dynamic", false)) "dynamic" else "blue",
            intervalPoints = getInt("intervalPoints", 5).coerceIn(1, 10),
            batteryCapacityKwh = getString("batteryCapacityKwh", "")?.toDoubleOrNull() ?: 0.0,
            transparency = getInt("transparency", 20).coerceIn(0, 100),
            fields = OverlayFields.valid(getInt("fields", OverlayFields.DEFAULT))
        )
    }
    private fun savePreferences(p: RangePreferences) {
        prefs.edit().putString("host", p.host).putInt("port", p.port).putInt("reserve", p.reserve)
            .putBoolean("boot", p.boot).putBoolean("overlay", p.overlay).putString("theme", p.theme)
            .putString("palette", p.palette).remove("dynamic").putInt("intervalPoints", p.intervalPoints)
            .putString("batteryCapacityKwh", p.batteryCapacityKwh.toString())
            .putInt("transparency", p.transparency).putInt("fields", p.fields).apply()
        service?.applyLearningSettings()
        refresh()
        preferences = p
    }
    private fun report(e: Exception) { state = state.copy(error = e.message ?: e.toString()) }
    private fun requestOverlay() {
        external = true
        try { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        catch (e: Exception) { external = false; report(e) }
    }
    private fun exportLog() {
        if (service == null) return
        external = true
        try { exportDocument.launch("byd-range-${System.currentTimeMillis()}.zip") } catch (e: ActivityNotFoundException) { external = false; saveDownloads() }
    }
    private fun saveDownloads() {
        if (Build.VERSION.SDK_INT < 29) { report(IOException("未安装文件选择器")); return }
        try {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "byd-range-${System.currentTimeMillis()}.zip")
                put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/BYDRange")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            export(contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: throw IOException("无法创建文件"), true)
        } catch (e: Exception) { report(e) }
    }
    private fun export(uri: Uri, pending: Boolean) {
        val task = service ?: return
        exports.execute {
            try {
                contentResolver.openOutputStream(uri, "w").use { task.export(it ?: throw IOException("无法打开文件")) }
                if (pending) contentResolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                ui.post { Toast.makeText(this, "日志已保存", Toast.LENGTH_LONG).show() }
            } catch (e: Exception) { if (pending) contentResolver.delete(uri, null, null); ui.post { report(e) } }
        }
    }
    override fun onResume() {
        super.onResume(); resumed = true; leaving = false; external = false
        overlayAllowed = Settings.canDrawOverlays(this)
        startSampling(); service?.setUiVisible(true, false)
        if (!prefs.getBoolean("overlayAsked", false) && !overlayAllowed) {
            prefs.edit().putBoolean("overlayAsked", true).apply()
            ui.postDelayed({ if (resumed) requestOverlay() }, 500)
        }
    }
    override fun onUserLeaveHint() { super.onUserLeaveHint(); if (!external) leaving = true }
    override fun onStart() { super.onStart(); if (!bound) bound = bindService(Intent(this, RangeService::class.java), connection, BIND_AUTO_CREATE); ui.post(tick) }
    override fun onStop() { resumed = false; service?.setUiVisible(false, leaving && !external && !isChangingConfigurations); ui.removeCallbacks(tick); super.onStop() }
    override fun onDestroy() { ui.removeCallbacksAndMessages(null); if (bound) unbindService(connection); service = null; exports.shutdown(); super.onDestroy() }
}
