package com.screenon

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.text.SpannableString
import android.text.style.StyleSpan
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat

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

    /** One segment of the notification's dim bar: its tap area, and its label off and on the fill. */
    private class Stop(val cell: Int, val label: Int, val filled: Int)

    /** The bar's segments, in order: Off, then [KeepAwake.DIM_LEVELS]. */
    private val STOPS = arrayOf(
        Stop(R.id.step_0, R.id.step_0_label, R.id.step_0_on),
        Stop(R.id.step_1, R.id.step_1_label, R.id.step_1_on),
        Stop(R.id.step_2, R.id.step_2_label, R.id.step_2_on),
        Stop(R.id.step_3, R.id.step_3_label, R.id.step_3_on),
        Stop(R.id.step_4, R.id.step_4_label, R.id.step_4_on),
        Stop(R.id.step_5, R.id.step_5_label, R.id.step_5_on),
        Stop(R.id.step_6, R.id.step_6_label, R.id.step_6_on),
    )

    /**
     * The expanded body: the session line, then the dim levels as one rounded bar filled with
     * the accent from the start up to the chosen level, like the bar in the app, and the current
     * value beside the heading. A notification can't be dragged, so each segment is tapped.
     *
     * The fill is made of the segments' own backgrounds: a rounded piece where it starts, flat
     * pieces between, and a rounded piece on the chosen level. Colours come from resources that
     * follow the system's night mode, since the system draws the shade. Every segment's look is
     * set on every build, so a notification refreshed in place never keeps an old one filled.
     */
    private fun dimLevels(c: Context, text: String, chosen: Int): RemoteViews {
        val v = RemoteViews(c.packageName, R.layout.notif_dim)
        v.setTextViewText(R.id.notif_text, text)
        val off = c.getString(R.string.value_off)
        val levels = listOf(0) + KeepAwake.DIM_LEVELS
        val at = levels.indexOf(chosen).coerceAtLeast(0)
        // The row is mirrored in right-to-left layouts, so the rounded ends swap sides.
        val rtl = c.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val startPiece = if (rtl) R.drawable.notif_fill_right else R.drawable.notif_fill_left
        val endPiece = if (rtl) R.drawable.notif_fill_left else R.drawable.notif_fill_right
        v.setTextViewText(R.id.dim_value, if (levels[at] == 0) off else c.getString(R.string.dim_value, levels[at]))
        levels.forEachIndexed { i, level ->
            val stop = STOPS.getOrNull(i) ?: return@forEachIndexed
            val name = if (level == 0) off else "$level"
            val covered = i <= at
            v.setInt(
                stop.cell,
                "setBackgroundResource",
                when {
                    !covered -> 0
                    at == 0 -> R.drawable.notif_dim_pill
                    i == 0 -> startPiece
                    i == at -> endPiece
                    else -> R.drawable.notif_fill_mid
                },
            )
            v.setTextViewText(stop.label, name)
            // The chosen level is the bold one on the fill.
            v.setTextViewText(
                stop.filled,
                if (i == at) SpannableString(name).apply { setSpan(StyleSpan(Typeface.BOLD), 0, length, 0) } else name,
            )
            v.setViewVisibility(stop.label, if (covered) View.INVISIBLE else View.VISIBLE)
            v.setViewVisibility(stop.filled, if (covered) View.VISIBLE else View.GONE)
            v.setContentDescription(
                stop.cell, if (level == 0) c.getString(R.string.notif_dim_off) else c.getString(R.string.notif_dim_to, level)
            )
            v.setOnClickPendingIntent(stop.cell, setDim(c, level))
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
            .putExtra(AutoOffReceiver.EXTRA_LEVEL, level),
        FLAGS,
    )
}
