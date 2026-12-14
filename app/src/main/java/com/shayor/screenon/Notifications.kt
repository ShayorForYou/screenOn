package com.shayor.screenon

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * The status notification (both modes) and the "still on" reminder. Everything here is built on
 * demand and handed to the system; nothing is kept in memory and no countdown is driven from the
 * app — the system draws the chronometer itself.
 */
internal object Notifications {

    /** Wake lock mode: the foreground service's own notification. */
    const val ID_SERVICE = 1

    /**
     * Timeout mode: a plain notification, as nothing is running. Kept apart from [ID_SERVICE] so a
     * service that is still shutting down can't take it with it when switching modes.
     */
    private const val ID_TIMEOUT = 2
    private const val ID_REMINDER = 3

    private const val CHANNEL_STATUS = "keep_awake"
    private const val CHANNEL_REMINDER = "still_on"

    /**
     * The session as it stands: shown in the status bar in both modes. Expanded, it also offers
     * the dim levels to tap (when settings access allows dimming at all).
     */
    fun status(c: Context, endsAt: Long?): Notification {
        ensureChannels(c)
        val text = if (endsAt != null) c.getString(R.string.notif_text_timed, KeepAwake.formatClock(c, endsAt))
        else c.getString(R.string.notif_text)
        val dim = KeepAwake.dimChoice(c)
        return NotificationCompat.Builder(c, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_screen_on)
            .setColor(ContextCompat.getColor(c, R.color.notif_accent))
            .setContentTitle(c.getString(R.string.notif_title))
            .setContentText(text)
            .apply {
                if (dim != null) {
                    setStyle(NotificationCompat.DecoratedCustomViewStyle())
                    setCustomBigContentView(dimLevels(c, text, dim))
                }
            }
            .setContentIntent(openApp(c))
            .addAction(0, c.getString(R.string.turn_off), turnOff(c))
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .apply {
                // A live countdown in the header, drawn by the system: no updates from us.
                if (endsAt != null) {
                    setWhen(endsAt).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
                } else {
                    setShowWhen(false)
                }
            }
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    /**
     * Brings the notifications in line with [s]. Wake lock mode's status belongs to its service,
     * so only timeout mode's is posted here. Without notification access the system drops the
     * posts, which is fine: the feature itself works the same.
     */
    fun sync(c: Context, s: KeepAwake.State) {
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        try {
            if (s.active && s.mode == KeepAwake.Mode.TIMEOUT) nm.notify(ID_TIMEOUT, status(c, s.endsAt))
            else nm.cancel(ID_TIMEOUT)
            // The service's notification is its own, but re-posting under its id refreshes it in
            // place (for a new dim level) without touching the service.
            if (s.active && s.mode == KeepAwake.Mode.SERVICE && ScreenOnService.isRunning(c)) {
                nm.notify(ID_SERVICE, status(c, s.endsAt))
            }
            if (!s.active || s.endsAt != null) nm.cancel(ID_REMINDER)
        } catch (_: SecurityException) {
            // Notification access withdrawn mid-call.
        }
    }

    /** A nudge that a session without a timer is still keeping the screen on. */
    fun remind(c: Context, since: Long) {
        ensureChannels(c)
        val hours = ((System.currentTimeMillis() - since) / 3_600_000L).toInt().coerceAtLeast(1)
        // A timeout-mode session can last days if the phone isn't restarted.
        val length = if (hours < 48) c.resources.getQuantityString(R.plurals.hours, hours, hours)
        else (hours / 24).let { c.resources.getQuantityString(R.plurals.days, it, it) }
        val n = NotificationCompat.Builder(c, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_screen_on)
            .setColor(ContextCompat.getColor(c, R.color.notif_accent))
            .setContentTitle(c.getString(R.string.reminder_title))
            .setContentText(c.getString(R.string.reminder_text, length))
            .setContentIntent(openApp(c))
            .addAction(0, c.getString(R.string.turn_off), turnOff(c))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            c.getSystemService(NotificationManager::class.java)?.notify(ID_REMINDER, n)
        } catch (_: SecurityException) {
            // No notification access: nothing to show.
        }
    }

    private fun ensureChannels(c: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        // Creating an existing channel is a no-op apart from refreshing its name and description.
        c.getSystemService(NotificationManager::class.java)?.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHANNEL_STATUS, c.getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW
                ).apply { setShowBadge(false) },
                NotificationChannel(
                    CHANNEL_REMINDER, c.getString(R.string.channel_reminder), NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = c.getString(R.string.channel_reminder_desc)
                    setShowBadge(false)
                },
            )
        )
    }

    /** The places for the dim levels, in the order of [KeepAwake.DIM_LEVELS]. */
    private val STEPS = intArrayOf(
        R.id.step_1, R.id.step_2, R.id.step_3, R.id.step_4, R.id.step_5, R.id.step_6, R.id.step_7,
    )

    /** Where the lit pill goes in each of [STEPS]. */
    private val LIT = intArrayOf(
        R.id.lit_1, R.id.lit_2, R.id.lit_3, R.id.lit_4, R.id.lit_5, R.id.lit_6, R.id.lit_7,
    )

    /**
     * The expanded body: the session in two lines, then dimming: its name and switch, over one bar
     * of levels to tap. There is no slider, as the shade takes any sideways drag as a swipe to
     * dismiss. Only the chosen level's pill is put in anew, which plays its arrival once.
     *
     * Its colours come from resources that follow the system's night mode, since the system draws
     * the shade.
     */
    private fun dimLevels(c: Context, text: String, chosen: Int): RemoteViews {
        val v = RemoteViews(c.packageName, R.layout.notif_dim)
        v.setTextViewText(R.id.notif_text, text)
        // The lit pill tells the level, unless an older version left one that isn't on the bar.
        val offBar = chosen != 0 && chosen !in KeepAwake.DIM_LEVELS
        v.setTextViewText(R.id.dim_value, if (offBar) c.getString(R.string.dim_value, chosen) else "")
        // The switch: off in one tap, or back to the last level when it's off already.
        val other = if (chosen == 0) KeepAwake.dimLevel(c) else 0
        v.setImageViewResource(R.id.dim_switch, if (chosen == 0) R.drawable.notif_switch_off else R.drawable.notif_switch_on)
        v.setContentDescription(
            R.id.dim_switch_area, if (other == 0) c.getString(R.string.notif_dim_off) else c.getString(R.string.notif_dim_to, other)
        )
        v.setOnClickPendingIntent(R.id.dim_switch_area, setDim(c, other))
        KeepAwake.DIM_LEVELS.forEachIndexed { i, level ->
            v.removeAllViews(LIT[i])
            if (level == chosen) {
                val pill = RemoteViews(c.packageName, R.layout.notif_level_on)
                pill.setTextViewText(R.id.level_on, c.getString(R.string.dim_value, level))
                v.addView(LIT[i], pill)
            }
            v.setContentDescription(STEPS[i], c.getString(R.string.notif_dim_to, level))
            v.setOnClickPendingIntent(STEPS[i], setDim(c, level))
        }
        return v
    }

    private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    private fun openApp(c: Context): PendingIntent =
        PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), FLAGS)

    private fun turnOff(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 1, Intent(c, AutoOffReceiver::class.java).setAction(AutoOffReceiver.ACTION_TURN_OFF), FLAGS
    )

    /** Picks a dim level from the notification; 0 turns dimming off. One request code per level. */
    private fun setDim(c: Context, level: Int): PendingIntent = PendingIntent.getBroadcast(
        c,
        100 + level,
        Intent(c, AutoOffReceiver::class.java)
            .setAction(AutoOffReceiver.ACTION_DIM)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND) // Someone is waiting on the tap.
            .putExtra(AutoOffReceiver.EXTRA_LEVEL, level),
        FLAGS,
    )
}
