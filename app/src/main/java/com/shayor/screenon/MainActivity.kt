package com.shayor.screenon

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.shayor.screenon.KeepAwake.Mode
import com.shayor.screenon.KeepAwake.Result
import com.shayor.screenon.ui.ScreenOnScreen
import com.shayor.screenon.ui.theme.Ink
import com.shayor.screenon.ui.theme.Mist
import com.shayor.screenon.ui.theme.ScreenonTheme
import com.shayor.screenon.ui.theme.ThemeMode
import com.shayor.screenon.ui.theme.ThemePrefs
import com.shayor.screenon.ui.theme.rememberThemeFade
import com.shayor.screenon.ui.theme.themeFade

class MainActivity : ComponentActivity() {

    /** Light, dark, or follow the system (the default); saved as soon as it changes. */
    private var themeMode by mutableStateOf(ThemeMode.AUTO)

    /** Set when we sent the user to grant WRITE_SETTINGS; finished in onResume. */
    private var enableAfterGrant = false

    /** Set when settings access was asked for while dimming is on; applied in onResume. */
    private var dimAfterGrant = false

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            // Both modes work either way; the status and reminder are just hidden if denied. The
            // mode to turn on was saved before asking, so it survives the activity being recreated.
            handle(KeepAwake.enable(this, KeepAwake.state.value.mode))
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        KeepAwake.refresh(this)
        themeMode = ThemePrefs.load(this)
        matchSplash(themeMode)
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val state by KeepAwake.state.collectAsState()
            val systemDark = isSystemInDarkTheme()
            fun darkFor(mode: ThemeMode) = when (mode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.AUTO -> systemDark
            }
            val dark = darkFor(themeMode)
            val fade = rememberThemeFade()
            // System bar icons and the window behind the app follow the chosen theme, not just the system's.
            LaunchedEffect(dark) { matchWindow(dark) }
            ScreenonTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().themeFade(fade)) {
                    ScreenOnScreen(
                        state = state,
                        onToggle = ::toggle,
                        onModeChange = { handle(KeepAwake.setMode(this@MainActivity, it)) },
                        onDurationChange = { KeepAwake.setDuration(this@MainActivity, it) },
                        onCustomDurationChange = { KeepAwake.setCustomDuration(this@MainActivity, it) },
                        onBatteryGuardChange = { KeepAwake.setBatteryGuard(this@MainActivity, it) },
                        onBatteryLevelChange = { KeepAwake.setBatteryLevel(this@MainActivity, it) },
                        onStartOnBootChange = { KeepAwake.setStartOnBoot(this@MainActivity, it) },
                        onDimChange = { on ->
                            // Only asks for access here; turning dimming on never starts a session.
                            val r = KeepAwake.setDim(this@MainActivity, on)
                            if (r == Result.NEEDS_PERMISSION) requestWriteSettings() else handle(r)
                        },
                        onDimLevelChange = { KeepAwake.setDimLevel(this@MainActivity, it) },
                        onDimPreview = ::previewBrightness,
                        onGrant = ::requestWriteSettings,
                        onPreciseTimer = ::requestExactAlarms,
                        onExpire = { KeepAwake.refresh(this@MainActivity) },
                        onAddTile = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ::addTile else null,
                        themeMode = themeMode,
                        onThemeModeChange = { mode, from ->
                            ThemePrefs.save(this@MainActivity, mode)
                            matchSplash(mode)
                            // Animates only when the palette really changes (Auto may already match).
                            if (darkFor(mode) != dark) fade.run(from) { themeMode = mode } else themeMode = mode
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        // Picks up anything that changed while we were away (timeout edited in Settings, etc.).
        val s = KeepAwake.refresh(this)
        // Re-arms the timer, e.g. as an exact alarm once that access was just granted.
        KeepAwake.schedule(this)
        // Finds a tile that is already in Quick Settings, so the "Add" link doesn't show for it.
        KeepAwake.probeTile(this)
        if (enableAfterGrant) {
            enableAfterGrant = false
            if (s.canWriteSettings && !s.active) enable(Mode.TIMEOUT)
        }
        if (dimAfterGrant) {
            dimAfterGrant = false
            val now = KeepAwake.state.value
            if (now.canWriteSettings && now.active && now.dim && !now.dimmed) KeepAwake.setDim(this, true)
        }
    }

    /** Status and navigation bar icons, and the window background, in the app's chosen theme. */
    private fun matchWindow(dark: Boolean) {
        val bars = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        window.setBackgroundDrawable(ColorDrawable((if (dark) Ink else Mist).toArgb()))
    }

    /** The next launch's splash in the app's chosen theme; the system remembers it (Android 12+). */
    private fun matchSplash(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        splashScreen.setSplashScreenTheme(
            when (mode) {
                ThemeMode.LIGHT -> R.style.Theme_Screenon_Light
                ThemeMode.DARK -> R.style.Theme_Screenon_Dark
                ThemeMode.AUTO -> Resources.ID_NULL // the manifest's theme, which follows the system
            }
        )
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_ENABLE_SERVICE -> enable(Mode.SERVICE)
            ACTION_GRANT_AND_ENABLE -> {
                if (KeepAwake.canWriteSettings(this)) enable(Mode.TIMEOUT)
                else requestWriteSettings(enableAfter = true)
            }
        }
    }

    private fun toggle() {
        val s = KeepAwake.refresh(this)
        if (s.active) handle(KeepAwake.disable(this)) else enable(s.mode)
    }

    private fun enable(mode: Mode) {
        // Timeout mode first needs settings access; ask for that before anything else.
        if (mode == Mode.TIMEOUT && !KeepAwake.canWriteSettings(this)) {
            handle(KeepAwake.enable(this, mode))
            return
        }
        if (shouldAskForNotifications()) {
            KeepAwake.setMode(this, mode) // read back when the answer comes in
            getPreferences(MODE_PRIVATE).edit { putBoolean(K_ASKED_NOTIFICATIONS, true) }
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        handle(KeepAwake.enable(this, mode))
    }

    /**
     * Asked once, the first time either mode is turned on: the status shows when the screen will
     * sleep again and the reminder catches a forgotten session. A "no" is respected; it can still
     * be changed in the system's app settings.
     */
    private fun shouldAskForNotifications(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED &&
            !getPreferences(MODE_PRIVATE).getBoolean(K_ASKED_NOTIFICATIONS, false)

    private fun handle(result: Result) {
        when (result) {
            Result.OK -> Unit
            Result.NEEDS_PERMISSION -> requestWriteSettings(
                enableAfter = !KeepAwake.state.value.active
            )
            Result.NEEDS_FOREGROUND, Result.FAILED ->
                Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestWriteSettings() = requestWriteSettings(enableAfter = false)

    private fun requestWriteSettings(enableAfter: Boolean) {
        enableAfterGrant = enableAfter
        dimAfterGrant = KeepAwake.state.value.dim
        try {
            startActivity(KeepAwake.writeSettingsIntent(this))
        } catch (_: Exception) {
            enableAfterGrant = false
            Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * While the dim slider is held, this window alone shows the chosen level, so it can be judged
     * without touching any setting. Null hands brightness back to the system.
     */
    private fun previewBrightness(percent: Int?) {
        window.attributes = window.attributes.apply {
            screenBrightness = percent
                ?.let { (KeepAwake.brightnessFor(it) / 255f).coerceAtLeast(0.01f) }
                ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }

    private fun requestExactAlarms() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        try {
            startActivity(KeepAwake.exactAlarmIntent(this))
        } catch (_: Exception) {
            Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show()
        }
    }

    private fun addTile() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(this, ScreenOnTileService::class.java),
            getString(R.string.tile_label),
            Icon.createWithResource(this, R.drawable.ic_screen_on),
            mainExecutor,
        ) { result ->
            if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
            ) {
                KeepAwake.setTileAdded(this, true)
            }
        }
    }

    companion object {
        const val ACTION_ENABLE_SERVICE = "com.shayor.screenon.ENABLE_SERVICE"
        const val ACTION_GRANT_AND_ENABLE = "com.shayor.screenon.GRANT_AND_ENABLE"
        private const val K_ASKED_NOTIFICATIONS = "asked_notifications"
    }
}
