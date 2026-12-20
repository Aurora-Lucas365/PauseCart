package io.github.auroralucas365.pausecart.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.*
import android.os.*
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import io.github.auroralucas365.pausecart.BuildConfig
import io.github.auroralucas365.pausecart.MainActivity
import io.github.auroralucas365.pausecart.core.*
import io.github.auroralucas365.pausecart.data.Preferences
import kotlinx.coroutines.*
import java.lang.ref.WeakReference

class ShoppingService : AccessibilityService() {
    private val scope = MainScope()
    private val visits = VisitGate()
    private lateinit var prefs: Preferences
    private var overlay: View? = null
    private var previewing = false
    private var activeId: Int? = null
    private var fallback: Job? = null
    private var enabled = false
    private val lock by lazy { getSystemService(KeyguardManager::class.java) }
    private val power by lazy { getSystemService(PowerManager::class.java) }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            leave()
            if (intent?.action == Intent.ACTION_USER_PRESENT && enabled) resolveLater()
        }
    }

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when {
            key == null || key == "consent" || key == "paused" -> visits.resetAll()
            key.startsWith("mode_") -> visits.reset(key.removePrefix("mode_"))
            key.startsWith("pass_") -> visits.reset(key.removePrefix("pass_"))
            else -> return@OnSharedPreferenceChangeListener
        }
        configure()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (!::prefs.isInitialized) {
            prefs = Preferences(this)
            prefs.listen(listener)
            val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_USER_PRESENT) }
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(screen, filter, RECEIVER_NOT_EXPORTED)
            else registerReceiver(screen, filter)
        }
        instance = WeakReference(this)
        configure()
    }

    private fun configure() {
        leave()
        val cfg = prefs.snapshot()
        enabled = cfg.consent && !cfg.paused && (cfg.modes.values.any { it == Mode.ENTRY } ||
            (BuildConfig.DEBUG && prefs.mode("$packageName.test") == Mode.ENTRY))
        ServiceRuntime.update { it.copy(connected = true, appliedSettings = cfg.signature) }
        if (enabled) resolveLater()
    }

    private fun selected(pkg: String?): Shop? {
        if (pkg == null) return null
        val shop = if (BuildConfig.DEBUG && pkg == "$packageName.test") Shop(pkg, "本机测试页")
            else Shops.find(pkg) ?: return null
        return shop.takeIf { prefs.mode(pkg) == Mode.ENTRY }
    }

    private fun interactive() = power.isInteractive && !lock.isKeyguardLocked

    private fun focused(): AccessibilityWindowInfo? = runCatching {
        val current = windows
        val top = current.firstOrNull { it.isFocused } ?: current.firstOrNull { it.isActive }
        top?.takeIf { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
    }.getOrNull()

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || (!enabled && !previewing)) return
        if (!interactive()) { leave(); return }
        val started = SystemClock.elapsedRealtime()
        val window = focused()
        if (window == null) { leave(); return }
        // Match the event against the actual foreground window, never against a
        // background app, toast, keyboard or our own overlay.
        val pkg = event.packageName?.toString()
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            window.id == event.windowId && !pkg.isNullOrBlank()) {
            accept(window.id, pkg, started)
        } else if (window.id != activeId) {
            if (activeId != null) leave()
            resolveLater()
        }
    }

    // A window may gain focus before Android delivers its package event. Reconcile
    // once on the leading edge. Never delay a newer, confirmed foreground event.
    private fun resolveLater() {
        if (fallback?.isActive == true) return
        val started = SystemClock.elapsedRealtime()
        fallback = scope.launch {
            delay(100)
            if (!interactive()) return@launch
            val window = focused() ?: return@launch
            val id = window.id
            if (id == activeId) return@launch
            val pkg = withContext(Dispatchers.IO) {
                // Only the owner package. No child traversal, text or view IDs.
                runCatching { window.root?.let { root ->
                    try { root.packageName?.toString() } finally { root.recycle() }
                } }.getOrNull()
            }
            if (pkg != null && interactive() && focused()?.id == id) {
                fallback = null
                accept(id, pkg, started)
            }
        }
    }

    private fun accept(id: Int, pkg: String, started: Long) {
        fallback?.cancel()
        fallback = null
        if (previewing && pkg == packageName) { activeId = id; return }
        val shop = if (enabled) selected(pkg) else null
        if (shop?.packageName != visits.active || previewing) hide()
        activeId = id
        visits.foreground(shop?.packageName, started)
        if (shop == null || overlay != null) return
        val now = System.currentTimeMillis()
        val until = prefs.passUntil(pkg)
        if (!visits.mayShow(pkg, now, until)) {
            if (until > now) ServiceRuntime.update {
                it.copy(lastPackage = pkg, lastEventAt = now, result = "15 分钟放行中", latencyMs = null)
            }
            return
        }
        ServiceRuntime.update { it.copy(lastPackage = pkg, lastEventAt = now, latencyMs = null) }
        show(shop, started)
    }

    private fun show(shop: Shop, started: Long, preview: Boolean = false) {
        if (overlay != null || !interactive()) return
        try {
            overlay = attachPanel(shop, preview, close = { hide() }, capture = {
                hide()
                startActivity(Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra("capture_source", shop.name))
            }, allow = {
                hide()
                prefs.pass(shop.packageName)
            })
            previewing = preview
            if (!preview) visits.markShown(shop.packageName)
            ServiceRuntime.update {
                if (preview) it.copy(overlay = true, windowCheck = "测试窗口已显示")
                else it.copy(overlay = true, result = "提醒已显示",
                    latencyMs = SystemClock.elapsedRealtime() - started)
            }
        } catch (error: RuntimeException) {
            ServiceRuntime.update {
                it.copy(overlay = false, windowCheck = "显示失败 · ${error.javaClass.simpleName}",
                    result = if (preview) it.result else "检测到应用，窗口显示失败")
            }
        }
    }

    private fun hide() {
        overlay?.let { view -> runCatching { getSystemService(WindowManager::class.java).removeView(view) } }
        overlay = null
        previewing = false
        ServiceRuntime.update { it.copy(overlay = false) }
    }

    private fun leave() {
        fallback?.cancel()
        fallback = null
        activeId = null
        visits.foreground(null, SystemClock.elapsedRealtime())
        hide()
    }

    override fun onInterrupt() = leave()

    override fun onUnbind(intent: Intent?): Boolean {
        enabled = false
        leave()
        instance = null
        if (::prefs.isInitialized) prefs.unlisten(listener)
        ServiceRuntime.update { it.copy(connected = false, appliedSettings = "") }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        scope.cancel()
        leave()
        if (::prefs.isInitialized) prefs.unlisten(listener)
        runCatching { unregisterReceiver(screen) }
        if (instance?.get() === this) {
            instance = null
            ServiceRuntime.update { it.copy(connected = false, appliedSettings = "") }
        }
        super.onDestroy()
    }

    companion object {
        private var instance: WeakReference<ShoppingService>? = null
        val connected get() = ServiceRuntime.state.value.connected
        val overlayVisible get() = ServiceRuntime.state.value.overlay
        val debugDiagnostic get() = ServiceRuntime.state.value.result
        fun preview(): Boolean {
            val service = instance?.get() ?: return false
            service.hide()
            service.show(Shops.all.first(), SystemClock.elapsedRealtime(), preview = true)
            return service.previewing
        }
    }
}
