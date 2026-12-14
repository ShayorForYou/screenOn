package com.shayor.screenon

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * The app's single alarm (timer end, timeout mode's battery look, "still on" reminder), the
 * notifications' Turn off button, and the status notification's dim levels.
 */
class AutoOffReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TURN_OFF -> KeepAwake.disable(context)
            ACTION_DIM -> {
                val level = intent.getIntExtra(EXTRA_LEVEL, -1)
                when {
                    level == 0 -> KeepAwake.setDim(context, false)
                    level > 0 -> {
                        // Level first, so turning dimming on lands straight on it.
                        KeepAwake.setDimLevel(context, level)
                        if (!KeepAwake.refresh(context).dim) KeepAwake.setDim(context, true)
                    }
                }
            }
            else -> KeepAwake.onAlarm(context)
        }
    }

    companion object {
        const val ACTION_TURN_OFF = "com.shayor.screenon.TURN_OFF"
        const val ACTION_DIM = "com.shayor.screenon.DIM"
        const val EXTRA_LEVEL = "level"
    }
}

/** System events that can leave the state stale: a restart, an app update, exact-alarm access. */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            // A real restart turns it off and gives your own timeout back right away (then starts
            // a new session if start-on-boot is on).
            Intent.ACTION_BOOT_COMPLETED -> KeepAwake.onBoot(context)
            // Updates clear alarms (and stop the service); exact access changes how alarms are set.
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                KeepAwake.refresh(context)
                KeepAwake.schedule(context)
            }
        }
    }
}
