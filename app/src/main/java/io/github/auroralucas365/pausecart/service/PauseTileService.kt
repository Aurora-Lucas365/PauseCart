package io.github.auroralucas365.pausecart.service

import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.auroralucas365.pausecart.MainActivity
import io.github.auroralucas365.pausecart.R
import io.github.auroralucas365.pausecart.core.Mode
import io.github.auroralucas365.pausecart.data.Preferences
import io.github.auroralucas365.pausecart.data.SettingsSnapshot
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** The system binds this tile while visible. No persistent foreground service. */
class PauseTileService : TileService() {
    private val prefs by lazy { Preferences(this) }
    private var listening: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        listening?.cancel()
        listening = MainScope().launch {
            prefs.observe().combine(ServiceRuntime.state) { cfg, state -> status(cfg, state.connected) }
                .distinctUntilChanged().collect { update(it) }
        }
    }

    override fun onStopListening() {
        listening?.cancel()
        listening = null
        super.onStopListening()
    }

    private enum class Status(val label: String) {
        SETUP("去设置"), PAUSED("已暂停"), ACTIVE("已开启")
    }

    private fun status(cfg: SettingsSnapshot, connected: Boolean) = when {
        !cfg.consent || !connected || cfg.modes.values.none { it == Mode.ENTRY } -> Status.SETUP
        cfg.paused -> Status.PAUSED
        else -> Status.ACTIVE
    }

    private fun update(status: Status) {
        val tile = qsTile ?: return
        tile.label = getString(R.string.tile_label)
        tile.state = if (status == Status.ACTIVE) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.contentDescription = "${tile.label}，${status.label}"
        if (Build.VERSION.SDK_INT >= 29) tile.subtitle = status.label
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) unlockAndRun { toggle() } else toggle()
    }

    private fun toggle() {
        val cfg = prefs.snapshot()
        if (status(cfg, ShoppingService.connected) == Status.SETUP) {
            val settings = Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            TileServiceCompat.startActivityAndCollapse(
                this, PendingIntentActivityWrapper(this, 1, settings, 0, false)
            )
        } else {
            prefs.paused = !cfg.paused
            update(status(prefs.snapshot(), ShoppingService.connected))
        }
    }
}
